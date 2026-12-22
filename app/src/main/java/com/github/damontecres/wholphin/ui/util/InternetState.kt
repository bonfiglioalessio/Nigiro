package com.github.damontecres.wholphin.ui.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import timber.log.Timber
import kotlin.time.Duration.Companion.seconds

// The Wi-Fi takes a few seconds to come back when the TV wakes up
private val OFFLINE_DELAY = 5.seconds

/**
 * Whether the TV has a working internet connection, as checked by Android itself. It is about the internet, not about
 * the Jellyfin server, which is on the local network.
 */
@Composable
fun rememberInternetAvailable(): State<Boolean> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(initialValue = true, context, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            internetAvailableFlow(context.applicationContext).collectLatest { available ->
                if (!available) delay(OFFLINE_DELAY)
                value = available
            }
        }
    }
}

private fun internetAvailableFlow(context: Context): Flow<Boolean> {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (manager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return flowOf(true)
    return callbackFlow {
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                }

                override fun onLost(network: Network) {
                    trySend(false)
                }
            }
        val registered =
            try {
                manager.registerDefaultNetworkCallback(callback)
                true
            } catch (ex: RuntimeException) {
                Timber.w(ex, "Could not watch the network state")
                false
            }
        // The callback isn't called at all while there is no network
        trySend(!registered || manager.activeNetwork != null)
        awaitClose { if (registered) manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
