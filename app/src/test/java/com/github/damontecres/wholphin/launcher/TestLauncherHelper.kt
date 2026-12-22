package com.github.damontecres.wholphin.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestLauncherHelper {
    private val own = "com.github.bonfiglioalessio.nigiro"

    @Test
    fun anotherInstalledLauncher_isUsable() {
        assertTrue(LauncherHelper.isUsableOtherLauncher("dev.plume", 0, own))
    }

    @Test
    fun nigiroAndSystemFallback_areNotUsable() {
        assertFalse(LauncherHelper.isUsableOtherLauncher(own, 0, own))
        assertFalse(LauncherHelper.isUsableOtherLauncher("com.android.tv.settings", -1000, own))
        assertFalse(LauncherHelper.isUsableOtherLauncher(null, 0, own))
    }
}
