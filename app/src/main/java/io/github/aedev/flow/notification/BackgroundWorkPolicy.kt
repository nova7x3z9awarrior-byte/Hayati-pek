package io.github.aedev.flow.notification

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

object BackgroundWorkPolicy {
    private const val TAG = "BackgroundWorkPolicy"

    /** True when the OS will let background workers use the network on their own schedule. */
    fun isBackgroundWorkUnrestricted(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Opens system battery-optimization settings so the user can allow background work without
     * requesting restricted background-exemption permissions in the manifest.
     */
    fun requestUnrestrictedBackgroundWork(context: Context): Boolean =
        startSettingsActivity(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))

    private fun startSettingsActivity(
        context: Context,
        intent: Intent,
    ): Boolean =
        try {
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity for ${intent.action}: ${e.message}")
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Denied opening ${intent.action}: ${e.message}")
            false
        }
}
