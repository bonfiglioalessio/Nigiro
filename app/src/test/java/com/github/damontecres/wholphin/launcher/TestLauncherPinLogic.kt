package com.github.damontecres.wholphin.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TestLauncherPinLogic {
    private fun app(
        pkg: String,
        label: String,
        isTvApp: Boolean = true,
        isSystemApp: Boolean = false,
    ) = InstalledApp(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        isTvApp = isTvApp,
        isSystemApp = isSystemApp,
        hasBanner = isTvApp,
    )

    @Test
    fun computeDefaultPinnedPackages_prioritizesKnownAppsThenFillsTvApps() {
        val installed =
            listOf(
                app("com.zebra.tv", "Zebra"),
                app("com.alpha.tv", "Alpha"),
                app("com.mobile.only", "AAA Mobile", isTvApp = false),
                app("com.disney.disneyplus", "Disney+"),
                app("org.smarttube.stable", "SmartTube"),
                app("com.spotify.tv.android", "Spotify"),
            )

        val defaults = LauncherPinLogic.computeDefaultPinnedPackages(installed, maxCount = 4)

        assertEquals(
            listOf(
                "org.smarttube.stable",
                "com.disney.disneyplus",
                "com.spotify.tv.android",
                "com.alpha.tv",
            ),
            defaults,
        )
    }

    @Test
    fun resolvePinnedApps_usesDefaultsWhenSavedIsNullAndRespectsHidden() {
        val installed =
            listOf(
                app("org.smarttube.stable", "SmartTube"),
                app("com.disney.disneyplus", "Disney+"),
                app("com.dazn", "DAZN"),
            )

        val resolved =
            LauncherPinLogic.resolvePinnedApps(
                installed = installed,
                savedPins = null,
                hidden = setOf("com.disney.disneyplus"),
            )

        assertEquals(listOf("org.smarttube.stable", "com.dazn"), resolved.map { it.packageName })
    }

    @Test
    fun resolvePinnedApps_honorsExplicitEmptyListAndDropsUninstalled() {
        val installed =
            listOf(
                app("org.smarttube.stable", "SmartTube"),
                app("com.dazn", "DAZN"),
            )

        assertEquals(
            emptyList<InstalledApp>(),
            LauncherPinLogic.resolvePinnedApps(installed, emptyList(), emptySet()),
        )

        val custom =
            LauncherPinLogic.resolvePinnedApps(
                installed = installed,
                savedPins = listOf("com.dazn", "com.removed.app", "org.smarttube.stable", "com.dazn"),
                hidden = emptySet(),
            )
        assertEquals(listOf("com.dazn", "org.smarttube.stable"), custom.map { it.packageName })
    }

    @Test
    fun togglePin_addsAndRemoves() {
        val initial = listOf("a", "b")
        assertEquals(listOf("a", "b", "c"), LauncherPinLogic.togglePin(initial, "c"))
        assertEquals(listOf("b"), LauncherPinLogic.togglePin(initial, "a"))
    }

    @Test
    fun movePin_movesAndClampsBounds() {
        val initial = listOf("a", "b", "c")
        assertEquals(listOf("a", "b", "c"), LauncherPinLogic.movePin(initial, "a", -1))
        assertEquals(listOf("a", "b", "c"), LauncherPinLogic.movePin(initial, "c", 1))
        assertEquals(listOf("b", "a", "c"), LauncherPinLogic.movePin(initial, "a", 1))
        assertEquals(listOf("a", "c", "b"), LauncherPinLogic.movePin(initial, "c", -1))
        assertEquals(initial, LauncherPinLogic.movePin(initial, "missing", 1))
    }

    @Test
    fun toggleHidden_addsAndRemoves() {
        val initial = setOf("x")
        assertEquals(setOf("x", "y"), LauncherPinLogic.toggleHidden(initial, "y"))
        assertEquals(emptySet<String>(), LauncherPinLogic.toggleHidden(initial, "x"))
    }
}
