package com.madblocker.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.madblocker.data.model.AppInfo
import com.madblocker.database.SelectedAppDao
import com.madblocker.database.SelectedAppEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AppSelectionRepository(
    private val context: Context,
    private val selectedAppDao: SelectedAppDao
) {
    val selectedCountFlow: Flow<Int> = selectedAppDao.observeCount()

    suspend fun getSelectedPackageNames(): Set<String> = withContext(Dispatchers.IO) {
        selectedAppDao.getAllPackageNames().toSet()
    }

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selected = selectedAppDao.getAllPackageNames().toSet()
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val apps = ArrayList<AppInfo>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
            apps.add(
                AppInfo(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    isSelected = pkg in selected
                )
            )
        }

        apps.sortedBy { it.appName.lowercase() }
    }

    suspend fun saveSelection(selectedApps: List<AppInfo>) = withContext(Dispatchers.IO) {
        selectedAppDao.deleteAll()
        val entities = selectedApps.filter { it.isSelected }.map {
            SelectedAppEntity(
                packageName = it.packageName,
                appName = it.appName
            )
        }
        if (entities.isNotEmpty()) {
            selectedAppDao.insertAll(entities)
        }
    }
}
