package com.github.damontecres.wholphin.launcher

import android.content.Context
import android.content.SharedPreferences

/**
 * Pure crash-loop detection logic: returns true when [threshold] starts occur within [windowMs].
 */
internal class CrashLoopDetector(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val threshold: Int = DEFAULT_THRESHOLD,
) {
    /**
     * Evaluates the new start at [nowMs] against [existingTimestamps].
     * Returns a pair of (isCrashLoop, updatedTimestampsToPersist).
     */
    fun recordStart(
        existingTimestamps: List<Long>,
        nowMs: Long,
    ): Pair<Boolean, List<Long>> {
        val recent =
            existingTimestamps
                .filter { it in (nowMs - windowMs)..nowMs }
                .plus(nowMs)
        return if (recent.size >= threshold) {
            true to emptyList()
        } else {
            false to recent
        }
    }

    fun parseTimestamps(raw: String?): List<Long> =
        raw
            ?.split(',')
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?: emptyList()

    fun formatTimestamps(timestamps: List<Long>): String = timestamps.joinToString(",")

    companion object {
        const val DEFAULT_WINDOW_MS = 15_000L
        const val DEFAULT_THRESHOLD = 3
    }
}

/**
 * Guards against startup crash loops when Nigiro is set as the TV's default Home launcher.
 */
object LauncherSafeMode {
    private const val PREFS_NAME = "nigiro_launcher_guard"
    private const val KEY_TIMESTAMPS = "recent_start_timestamps"

    private val detector = CrashLoopDetector()

    fun recordStartAndCheckLoop(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!LauncherHelper.isDefaultLauncher(context)) return false
        val prefs = prefs(context)
        val existing = detector.parseTimestamps(prefs.getString(KEY_TIMESTAMPS, null))
        val (triggered, updated) = detector.recordStart(existing, nowMs)
        prefs
            .edit()
            .putString(KEY_TIMESTAMPS, detector.formatTimestamps(updated))
            .commit()
        return triggered
    }

    fun markStartupHealthy(context: Context) {
        prefs(context)
            .edit()
            .remove(KEY_TIMESTAMPS)
            .apply()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
