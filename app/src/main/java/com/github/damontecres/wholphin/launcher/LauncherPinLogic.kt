package com.github.damontecres.wholphin.launcher

/**
 * Pure Kotlin helpers for default pinning, pin ordering, reordering, and hiding installed apps.
 */
object LauncherPinLogic {
    val DEFAULT_PRIORITY_PACKAGES =
        listOf(
            "org.smarttube.stable",
            "io.gh.reisxd.tizentube.cobalt",
            "com.google.android.youtube.tv",
            "com.disney.disneyplus",
            "com.dazn",
            "it.rainet.androidtv",
            "it.mediaset.infinitytv",
            "com.spotify.tv.android",
            "tv.twitch.android.app",
            "com.amazon.amazonvideo.livingroom",
            "com.netflix.ninja",
            "com.nuvio.app",
            "com.stremio.one",
            "it.telecomitalia.cubovision",
        )

    fun computeDefaultPinnedPackages(
        installed: List<InstalledApp>,
        maxCount: Int = 8,
    ): List<String> {
        if (maxCount <= 0) return emptyList()
        val byPackage = installed.associateBy { it.packageName }
        val result = mutableListOf<String>()
        for (pkg in DEFAULT_PRIORITY_PACKAGES) {
            if (result.size >= maxCount) break
            if (pkg in byPackage) {
                result.add(pkg)
            }
        }
        if (result.size < maxCount) {
            val selected = result.toSet()
            installed
                .filter { it.isTvApp && it.packageName !in selected }
                .sortedBy { it.label.lowercase() }
                .take(maxCount - result.size)
                .forEach { result.add(it.packageName) }
        }
        return result
    }

    fun resolvePinnedApps(
        installed: List<InstalledApp>,
        savedPins: List<String>?,
        hidden: Set<String>,
    ): List<InstalledApp> {
        val byPackage = installed.associateBy { it.packageName }
        val order = savedPins ?: computeDefaultPinnedPackages(installed)
        return order
            .asSequence()
            .distinct()
            .filterNot { it in hidden }
            .mapNotNull { byPackage[it] }
            .toList()
    }

    fun togglePin(
        currentPins: List<String>,
        packageName: String,
    ): List<String> =
        if (packageName in currentPins) {
            currentPins.filterNot { it == packageName }
        } else {
            currentPins + packageName
        }

    fun movePin(
        currentPins: List<String>,
        packageName: String,
        delta: Int,
    ): List<String> {
        val index = currentPins.indexOf(packageName)
        if (index < 0 || delta == 0) return currentPins
        val target = (index + delta).coerceIn(0, currentPins.lastIndex)
        if (target == index) return currentPins
        return currentPins.toMutableList().apply {
            val moved = removeAt(index)
            add(target, moved)
        }
    }

    fun toggleHidden(
        currentHidden: Set<String>,
        packageName: String,
    ): Set<String> =
        if (packageName in currentHidden) {
            currentHidden - packageName
        } else {
            currentHidden + packageName
        }
}
