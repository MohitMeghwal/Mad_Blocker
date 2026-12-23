package com.madblocker

import android.app.Application
import com.madblocker.database.MadBlockerDatabase
import com.madblocker.dns.DnsFilterEngine
import com.madblocker.repository.AppSelectionRepository
import com.madblocker.repository.BlocklistRepository
import com.madblocker.repository.SettingsRepository
import com.madblocker.sponsorblock.SponsorBlockApi
import com.madblocker.sponsorblock.SponsorBlockRepository
import com.madblocker.utils.PreferencesManager
import com.madblocker.vpn.VpnStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MadBlockerApp : Application() {
    lateinit var database: MadBlockerDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var blocklistRepository: BlocklistRepository
        private set
    lateinit var appSelectionRepository: AppSelectionRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var dnsFilterEngine: DnsFilterEngine
        private set
    lateinit var sponsorBlockRepository: SponsorBlockRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = MadBlockerDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        blocklistRepository = BlocklistRepository(
            context = this,
            blockRuleDao = database.blockRuleDao(),
            activityLogDao = database.activityLogDao()
        )
        appSelectionRepository = AppSelectionRepository(
            context = this,
            selectedAppDao = database.selectedAppDao()
        )
        settingsRepository = SettingsRepository(preferencesManager)
        dnsFilterEngine = DnsFilterEngine(blocklistRepository)
        sponsorBlockRepository = SponsorBlockRepository(
            api = SponsorBlockApi(),
            settingsRepository = settingsRepository
        )

        appScope.launch {
            blocklistRepository.ensureLoaded()
            val blocked = blocklistRepository.blockedCountFlow.first()
            val allowed = blocklistRepository.allowedCountFlow.first()
            VpnStateHolder.seedCounters(blocked, allowed)
        }
    }
}
