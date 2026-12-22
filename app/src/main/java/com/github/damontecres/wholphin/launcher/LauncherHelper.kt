package com.github.damontecres.wholphin.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.github.damontecres.wholphin.R
import timber.log.Timber

/**
 * Helpers for managing Nigiro's Android TV Home launcher alias and system intents.
 */
object LauncherHelper {
    const val LAUNCHER_HOME_ALIAS_CLASS = "com.github.damontecres.wholphin.LauncherHomeAlias"

    fun homeAliasComponent(context: Context): ComponentName =
        ComponentName(context.packageName, LAUNCHER_HOME_ALIAS_CLASS)

    fun isLauncherAliasEnabled(context: Context): Boolean =
        when (context.packageManager.getComponentEnabledSetting(homeAliasComponent(context))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            -> true
            else -> false
        }

    fun setLauncherAliasEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val state =
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
        context.packageManager.setComponentEnabledSetting(
            homeAliasComponent(context),
            state,
            PackageManager.DONT_KILL_APP,
        )
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val homeIntent =
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
        val resolved =
            try {
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            } catch (ex: Exception) {
                Timber.w(ex, "Could not resolve default launcher")
                null
            }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openSystemSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startIntentSafely(context, intent, context.getString(R.string.launcher_tv_settings))
    }

    fun openHomeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val canHandle =
            try {
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
            } catch (_: Exception) {
                false
            }
        if (canHandle) {
            startIntentSafely(context, intent, context.getString(R.string.launcher_choose_default))
        } else {
            openSystemSettings(context)
        }
    }

    fun openAppInfo(
        context: Context,
        packageName: String,
    ) {
        val intent =
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startIntentSafely(context, intent, packageName)
    }

    fun requestUninstall(
        context: Context,
        packageName: String,
    ) {
        val intent =
            Intent(
                Intent.ACTION_DELETE,
                Uri.fromParts("package", packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startIntentSafely(context, intent, packageName)
    }

    private fun startIntentSafely(
        context: Context,
        intent: Intent,
        label: String,
    ) {
        try {
            context.startActivity(intent)
        } catch (ex: Exception) {
            Timber.e(ex, "Failed to start intent %s", intent)
            Toast
                .makeText(
                    context,
                    context.getString(R.string.launcher_launch_error, label),
                    Toast.LENGTH_SHORT,
                ).show()
        }
    }
}
