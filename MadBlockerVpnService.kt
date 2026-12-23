package com.madblocker.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.madblocker.MadBlockerApp
import com.madblocker.MainActivity
import com.madblocker.R
import com.madblocker.utils.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream

class MadBlockerVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null
    private var statsJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeAppCount: Int = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn(userInitiated = true)
                return START_NOT_STICKY
            }
            ACTION_RELOAD, ACTION_START, null -> {
                // Android requires a foreground service to promote itself promptly.
                // Do this synchronously before database or network work begins.
                createNotificationChannel()
                startForegroundSafely(
                    buildNotification(0, VpnStateHolder.blockedCount.value)
                )
                startOrReloadVpn()
                return START_STICKY
            }
            else -> {
                createNotificationChannel()
                startForegroundSafely(
                    buildNotification(0, VpnStateHolder.blockedCount.value)
                )
                startOrReloadVpn()
                return START_STICKY
            }
        }
    }

    private fun startOrReloadVpn() {
        VpnStateHolder.setConnecting()

        serviceScope.launch {
            val app = application as MadBlockerApp
            val selectedPackages = app.appSelectionRepository.getSelectedPackageNames()

            if (selectedPackages.isEmpty()) {
                VpnStateHolder.setError(getString(R.string.hint_select_apps_first))
                stopSelf()
                return@launch
            }

            if (!NetworkUtils.hasInternetConnection(this@MadBlockerVpnService)) {
                VpnStateHolder.setError(getString(R.string.error_no_internet))
                stopSelf()
                return@launch
            }

            activeAppCount = selectedPackages.size
            getSystemService(NotificationManager::class.java)?.notify(
                NOTIFICATION_ID,
                buildNotification(activeAppCount, VpnStateHolder.blockedCount.value)
            )

            // Ensure blocklist and upstream DNS are loaded before accepting traffic
            app.blocklistRepository.ensureLoaded()
            val upstream = app.settingsRepository.upstreamDns.first()
            app.dnsFilterEngine.setUpstreamDns(upstream)

            closeInterface()

            val established = runCatching {
                val builder = Builder()
                    .setSession("MAD BLOCKER")
                    .setMtu(1500)
                    .addAddress(VPN_ADDRESS, 32)
                    .addDnsServer(VPN_DNS_SERVER)
                    .addRoute(VPN_DNS_SERVER, 32)

                // Per-application VPN allowlisting
                selectedPackages.forEach { pkg ->
                    if (pkg != packageName) {
                        runCatching { builder.addAllowedApplication(pkg) }
                    }
                }

                builder.establish()
            }.getOrNull()

            if (established == null) {
                VpnStateHolder.setError(getString(R.string.error_vpn_failed))
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@launch
            }

            vpnInterface = established
            app.settingsRepository.setWasProtected(true)
            registerNetworkCallback()
            VpnStateHolder.setProtected()
            observeNotificationUpdates()
            startTunnelLoop(established)
        }
    }

    private fun startTunnelLoop(pfd: ParcelFileDescriptor) {
        tunnelJob?.cancel()
        val app = application as MadBlockerApp

        tunnelJob = serviceScope.launch(Dispatchers.IO) {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val buffer = ByteArray(32767)

            try {
                while (isActive && vpnInterface === pfd) {
                    val length = input.read(buffer)
                    if (length <= 0) continue

                    val udpPacket = Ipv4PacketUtils.parseUdpIpv4(buffer, length) ?: continue
                    if (udpPacket.dstPort != 53) continue

                    val dnsResponse = app.dnsFilterEngine.processQuery(
                        queryBytes = udpPacket.payload,
                        protectSocket = { socket -> protect(socket) },
                        protectTcpSocket = { socket -> protect(socket) }
                    ) ?: continue

                    val responsePacket = Ipv4PacketUtils.buildUdpIpv4Response(udpPacket, dnsResponse)
                    synchronized(output) {
                        output.write(responsePacket)
                    }
                }
            } catch (_: Exception) {
                // Interface closed during stop/reload
            }
        }
    }

    private fun observeNotificationUpdates() {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            VpnStateHolder.blockedCount.collect { blocked ->
                if (VpnStateHolder.state.value == com.madblocker.data.model.ProtectionState.PROTECTED) {
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(activeAppCount, blocked))
                }
            }
        }
    }

    private fun registerNetworkCallback() {
        unregisterNetworkCallback()
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                (application as? MadBlockerApp)?.dnsFilterEngine?.clearCache()
            }

            override fun onLost(network: Network) {
                // Clear cache on Wi-Fi <-> cellular transitions to avoid stale routes
                (application as? MadBlockerApp)?.dnsFilterEngine?.clearCache()
            }
        }
        networkCallback = callback
        runCatching {
            cm.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
        }
    }

    private fun unregisterNetworkCallback() {
        val cb = networkCallback ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        runCatching { cm?.unregisterNetworkCallback(cb) }
        networkCallback = null
    }

    private fun closeInterface() {
        tunnelJob?.cancel()
        tunnelJob = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    private fun stopVpn(userInitiated: Boolean) {
        statsJob?.cancel()
        unregisterNetworkCallback()
        closeInterface()
        VpnStateHolder.setDisconnected()
        if (userInitiated) {
            serviceScope.launch {
                (application as? MadBlockerApp)?.settingsRepository?.setWasProtected(false)
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopVpn(userInitiated = true)
        super.onRevoke()
    }

    override fun onDestroy() {
        unregisterNetworkCallback()
        closeInterface()
        statsJob?.cancel()
        serviceScope.cancel()
        if (VpnStateHolder.state.value == com.madblocker.data.model.ProtectionState.PROTECTED) {
            VpnStateHolder.setDisconnected()
        }
        super.onDestroy()
    }

    private fun startForegroundSafely(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(appCount: Int, blockedCount: Long): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MadBlockerVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text, appCount, blockedCount))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val ACTION_START = "com.madblocker.action.START"
        const val ACTION_STOP = "com.madblocker.action.STOP"
        const val ACTION_RELOAD = "com.madblocker.action.RELOAD"
        private const val CHANNEL_ID = "madblocker_vpn_channel"
        private const val NOTIFICATION_ID = 1001
        private const val VPN_ADDRESS = "10.111.222.1"
        private const val VPN_DNS_SERVER = "10.111.222.2"

        fun start(context: Context) {
            val intent = Intent(context, MadBlockerVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun reload(context: Context) {
            val intent = Intent(context, MadBlockerVpnService::class.java).apply {
                action = ACTION_RELOAD
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MadBlockerVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
