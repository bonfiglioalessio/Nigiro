package com.github.damontecres.wholphin.launcher

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.hilt.DefaultCoroutineScope
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Discovers installed Android TV / sideloaded apps and persists launcher pins and hidden apps.
 */
@Singleton
class InstalledAppsRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        @param:DefaultCoroutineScope private val scope: CoroutineScope,
        private val keyValueService: KeyValueService,
    ) {
        private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
        val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

        val pinnedPackages: StateFlow<List<String>?> =
            keyValueService
                .get<List<String>>(KEY_PINNED_APPS)
                .stateIn(scope, SharingStarted.Eagerly, null)

        val hiddenPackages: StateFlow<Set<String>> =
            keyValueService
                .get<Set<String>>(KEY_HIDDEN_APPS, emptySet())
                .stateIn(scope, SharingStarted.Eagerly, emptySet())

        val pinnedApps: StateFlow<List<InstalledApp>> =
            combine(installedApps, pinnedPackages, hiddenPackages) { installed, savedPins, hidden ->
                LauncherPinLogic.resolvePinnedApps(installed, savedPins, hidden)
            }.stateIn(scope, SharingStarted.Eagerly, emptyList())

        private val packageReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    receiverContext: Context?,
                    intent: Intent?,
                ) {
                    AppArtCache.clear()
                    refresh()
                }
            }

        init {
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addDataScheme("package")
                }
            try {
                ContextCompat.registerReceiver(
                    context,
                    packageReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED,
                )
            } catch (ex: Exception) {
                Timber.w(ex, "Could not register package broadcast receiver")
            }
            refresh()
        }

        fun refresh() {
            scope.launch {
                val apps =
                    withContext(WholphinDispatchers.IO) {
                        queryInstalledApps()
                    }
                _installedApps.value = apps
            }
        }

        fun launchApp(app: InstalledApp): Boolean {
            val pm = context.packageManager
            val intent =
                pm.getLeanbackLaunchIntentForPackage(app.packageName)
                    ?: pm.getLaunchIntentForPackage(app.packageName)
                    ?: Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(app.packageName, app.activityName)
                    }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(intent)
                true
            } catch (ex: Exception) {
                Timber.e(ex, "Failed to launch %s", app.packageName)
                Toast
                    .makeText(
                        context,
                        context.getString(R.string.launcher_launch_error, app.label),
                        Toast.LENGTH_SHORT,
                    ).show()
                false
            }
        }

        fun togglePin(packageName: String) {
            scope.launch {
                val base = currentEffectivePins()
                val updated = LauncherPinLogic.togglePin(base, packageName)
                keyValueService.save(KEY_PINNED_APPS, updated)
            }
        }

        fun movePin(
            packageName: String,
            delta: Int,
        ) {
            scope.launch {
                val base = currentEffectivePins()
                val updated = LauncherPinLogic.movePin(base, packageName, delta)
                if (updated != base || pinnedPackages.value == null) {
                    keyValueService.save(KEY_PINNED_APPS, updated)
                }
            }
        }

        fun toggleHidden(packageName: String) {
            scope.launch {
                val updated = LauncherPinLogic.toggleHidden(hiddenPackages.value, packageName)
                keyValueService.save(KEY_HIDDEN_APPS, updated)
            }
        }

        private fun currentEffectivePins(): List<String> =
            pinnedPackages.value ?: LauncherPinLogic.computeDefaultPinnedPackages(installedApps.value)

        private fun queryInstalledApps(): List<InstalledApp> {
            val pm = context.packageManager
            val ownPackage = context.packageName
            val resultByPackage = linkedMapOf<String, InstalledApp>()

            val tvIntent =
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                }
            val mobileIntent =
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }

            val tvMatches =
                try {
                    pm.queryIntentActivities(tvIntent, 0)
                } catch (ex: Exception) {
                    Timber.w(ex, "Error querying LEANBACK_LAUNCHER apps")
                    emptyList()
                }
            for (info in tvMatches) {
                val activityInfo = info.activityInfo ?: continue
                val pkg = activityInfo.packageName ?: continue
                if (pkg == ownPackage || pkg in resultByPackage) continue
                val appInfo = activityInfo.applicationInfo
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                resultByPackage[pkg] =
                    InstalledApp(
                        packageName = pkg,
                        activityName = activityInfo.name,
                        label = label,
                        isTvApp = true,
                        isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        hasBanner = activityInfo.banner != 0 || appInfo.banner != 0,
                    )
            }

            val mobileMatches =
                try {
                    pm.queryIntentActivities(mobileIntent, 0)
                } catch (ex: Exception) {
                    Timber.w(ex, "Error querying LAUNCHER apps")
                    emptyList()
                }
            for (info in mobileMatches) {
                val activityInfo = info.activityInfo ?: continue
                val pkg = activityInfo.packageName ?: continue
                if (pkg == ownPackage || pkg in resultByPackage) continue
                val appInfo = activityInfo.applicationInfo
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                resultByPackage[pkg] =
                    InstalledApp(
                        packageName = pkg,
                        activityName = activityInfo.name,
                        label = label,
                        isTvApp = false,
                        isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        hasBanner = activityInfo.banner != 0 || appInfo.banner != 0,
                    )
            }

            return resultByPackage.values.sortedBy { it.label.lowercase() }
        }

        companion object {
            private const val KEY_PINNED_APPS = "launcher_pinned_apps"
            private const val KEY_HIDDEN_APPS = "launcher_hidden_apps"
        }
    }
