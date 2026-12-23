package com.madblocker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.madblocker.data.model.ProtectionState
import com.madblocker.data.model.ThemeMode
import com.madblocker.ui.apps.AppsScreen
import com.madblocker.ui.apps.AppsViewModel
import com.madblocker.ui.blocklist.BlocklistScreen
import com.madblocker.ui.blocklist.BlocklistViewModel
import com.madblocker.ui.components.MadBlockerBottomBar
import com.madblocker.ui.components.NavDestination
import com.madblocker.ui.home.HomeScreen
import com.madblocker.ui.home.HomeViewModel
import com.madblocker.ui.settings.SettingsScreen
import com.madblocker.ui.settings.SettingsViewModel
import com.madblocker.ui.theme.MadBlockerTheme
import com.madblocker.utils.LocaleHelper
import com.madblocker.vpn.MadBlockerVpnService
import com.madblocker.vpn.VpnStateHolder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val lang = runCatching {
            val app = newBase.applicationContext as? MadBlockerApp
            if (app != null) runBlocking { app.settingsRepository.language.first().code } else "en"
        }.getOrDefault("en")
        super.attachBaseContext(LocaleHelper.applyLocale(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MadBlockerApp

        setContent {
            val themeMode by app.settingsRepository.themeMode.collectAsState(initial = ThemeMode.DARK)
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: NavDestination.HOME.route

            // Request notification permission on Android 13+ for foreground VPN notification
            val notificationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // VPN permission launcher
            val vpnPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    MadBlockerVpnService.start(this@MainActivity)
                } else {
                    VpnStateHolder.setError(getString(R.string.error_vpn_denied))
                }
            }

            val factory = remember {
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return when (modelClass) {
                            HomeViewModel::class.java -> HomeViewModel(app.appSelectionRepository) as T
                            AppsViewModel::class.java -> AppsViewModel(app.appSelectionRepository) as T
                            BlocklistViewModel::class.java -> BlocklistViewModel(
                                app.blocklistRepository,
                                app.sponsorBlockRepository
                            ) as T
                            SettingsViewModel::class.java -> SettingsViewModel(
                                app.settingsRepository,
                                app.blocklistRepository
                            ) as T
                            else -> throw IllegalArgumentException("Unknown ViewModel: $modelClass")
                        }
                    }
                }
            }

            val homeVm: HomeViewModel = viewModel(factory = factory)
            val appsVm: AppsViewModel = viewModel(factory = factory)
            val blocklistVm: BlocklistViewModel = viewModel(factory = factory)
            val settingsVm: SettingsViewModel = viewModel(factory = factory)

            MadBlockerTheme(themeMode = themeMode) {
                Scaffold(
                    bottomBar = {
                        MadBlockerBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { dest ->
                                navController.navigate(dest.route) {
                                    popUpTo(NavDestination.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        NavHost(
                            navController = navController,
                            startDestination = NavDestination.HOME.route
                        ) {
                            composable(NavDestination.HOME.route) {
                                HomeScreen(
                                    viewModel = homeVm,
                                    isDarkTheme = themeMode == ThemeMode.DARK,
                                    onPowerToggle = { state, selectedApps ->
                                        when (state) {
                                            ProtectionState.PROTECTED, ProtectionState.CONNECTING -> {
                                                MadBlockerVpnService.stop(this@MainActivity)
                                            }
                                            ProtectionState.DISCONNECTED, ProtectionState.ERROR -> {
                                                if (selectedApps == 0) {
                                                    VpnStateHolder.setError(
                                                        getString(R.string.hint_select_apps_first)
                                                    )
                                                } else {
                                                    val prepareIntent = VpnService.prepare(this@MainActivity)
                                                    if (prepareIntent != null) {
                                                        vpnPermissionLauncher.launch(prepareIntent)
                                                    } else {
                                                        MadBlockerVpnService.start(this@MainActivity)
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onOpenApps = {
                                        navController.navigate(NavDestination.APPS.route) {
                                            popUpTo(NavDestination.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenSettings = {
                                        navController.navigate(NavDestination.SETTINGS.route) {
                                            popUpTo(NavDestination.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }

                            composable(NavDestination.APPS.route) {
                                val currentState by VpnStateHolder.state.collectAsState()
                                AppsScreen(
                                    viewModel = appsVm,
                                    isVpnActive = currentState == ProtectionState.PROTECTED,
                                    onSelectionSavedWhileActive = { count ->
                                        if (count == 0) {
                                            MadBlockerVpnService.stop(this@MainActivity)
                                        } else {
                                            MadBlockerVpnService.reload(this@MainActivity)
                                        }
                                    }
                                )
                            }

                            composable(NavDestination.BLOCKLIST.route) {
                                BlocklistScreen(viewModel = blocklistVm)
                            }

                            composable(NavDestination.SETTINGS.route) {
                                SettingsScreen(
                                    viewModel = settingsVm,
                                    onLanguageChanged = {
                                        recreate()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
