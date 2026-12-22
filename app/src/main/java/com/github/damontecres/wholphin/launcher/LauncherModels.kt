package com.github.damontecres.wholphin.launcher

/**
 * Lightweight metadata for an installed Android app.
 * Intentionally holds no Drawable/Bitmap instances so the full list stays cheap in RAM.
 */
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isTvApp: Boolean,
    val isSystemApp: Boolean,
    val hasBanner: Boolean,
)
