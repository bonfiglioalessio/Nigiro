package com.github.damontecres.wholphin.services

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.github.damontecres.wholphin.data.CurrentUser
import com.github.damontecres.wholphin.data.model.JellyfinServer
import kotlinx.serialization.Serializable
import org.acra.ACRA
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages navigating for setup
 */
@Singleton
class SetupNavigationManager
    @Inject
    constructor(
        private val navigationManager: NavigationManager,
    ) {
        var backStack: MutableList<SetupDestination> = mutableStateListOf(SetupDestination.Loading)

        /**
         * Go to the specified [SetupDestination]
         */
        fun navigateTo(destination: SetupDestination) {
            backStack[0] = destination
            while (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
            log()
        }

        /** Whether the session is still being restored and nothing is shown yet */
        val isLoading: Boolean get() = backStack.singleOrNull() == SetupDestination.Loading

        /** Whether the installed apps are shown as Home because the server can't be reached */
        val isOffline: Boolean get() = backStack.singleOrNull() == SetupDestination.OfflineApps

        /**
         * Push a temporary destination (eg offline Apps) above the current setup screen, or go back to it if it is
         * already in the back stack: a destination can't be there twice.
         */
        fun push(destination: SetupDestination) {
            val index = backStack.indexOf(destination)
            if (index >= 0) {
                while (backStack.size > index + 1) {
                    backStack.removeLastOrNull()
                }
            } else {
                backStack.add(destination)
            }
            log()
        }

        private fun log() {
            val dest = backStack.lastOrNull().toString()
            Timber.i("Current setup destination: %s", dest)
            ACRA.errorReporter.putCustomData("setupDestination", dest)
        }
    }

@Serializable
sealed interface SetupDestination : NavKey {
    @Serializable
    data object Loading : SetupDestination

    @Serializable
    data object ServerList : SetupDestination

    @Serializable
    data class UserList(
        val server: JellyfinServer,
    ) : SetupDestination

    @Serializable
    data class AppContent(
        val current: CurrentUser,
    ) : SetupDestination

    @Serializable
    data object OfflineApps : SetupDestination
}
