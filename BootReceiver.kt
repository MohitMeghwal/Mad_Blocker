package com.madblocker.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.madblocker.MadBlockerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? MadBlockerApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val autoReconnect = app.settingsRepository.autoReconnect.first()
                val wasProtected = app.settingsRepository.wasProtected.first()
                val vpnAlreadyPrepared = VpnService.prepare(context) == null
                if (autoReconnect && wasProtected && vpnAlreadyPrepared) {
                    MadBlockerVpnService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
