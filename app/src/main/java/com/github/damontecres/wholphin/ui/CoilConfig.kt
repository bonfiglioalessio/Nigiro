package com.github.damontecres.wholphin.ui

import android.app.ActivityManager
import android.os.Process
import androidx.compose.runtime.Composable
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.CacheStrategy
import coil3.network.ConnectivityChecker
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.Options
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import timber.log.Timber
import java.util.concurrent.TimeUnit
import kotlin.time.ExperimentalTime

@Composable
fun CoilConfig(
    prefs: AppPreferences,
    okHttpClient: OkHttpClient,
    debugLogging: Boolean,
    enableCache: Boolean = true,
) = CoilConfig(
    diskCacheSizeBytes =
        prefs.advancedPreferences.imageDiskCacheSizeBytes.let {
            if (it < AppPreference.ImageDiskCacheSize.min * AppPreference.MEGA_BIT) {
                AppPreference.ImageDiskCacheSize.defaultValue * AppPreference.MEGA_BIT
            } else {
                it
            }
        },
    okHttpClient = okHttpClient,
    debugLogging = debugLogging,
    enableCache = enableCache,
)

/**
 * Configure Coil image loading
 */
@OptIn(ExperimentalTime::class, ExperimentalCoilApi::class)
@Composable
fun CoilConfig(
    diskCacheSizeBytes: Long,
    okHttpClient: OkHttpClient,
    debugLogging: Boolean,
    enableCache: Boolean = true,
) {
    setSingletonImageLoaderFactory { ctx ->
        // Images get their own request queue (connections are still shared): OkHttp allows 5
        // requests per host per dispatcher, and scrolling a grid queues 10-15 posters on the
        // Jellyfin server, which would leave opening a title or starting playback waiting behind them.
        // Built inside the singleton factory so Activity recreation/recomposition never allocates a new Dispatcher.
        val imageClient =
            okHttpClient
                .newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .dispatcher(
                    Dispatcher().apply {
                        maxRequests = 16
                        maxRequestsPerHost = 6
                    },
                ).build()
        val client =
            if (debugLogging) {
                imageClient
                    .newBuilder()
                    .addInterceptor {
                        val start = System.currentTimeMillis()
                        val req = it.request()
                        val res = it.proceed(req)
                        val time = System.currentTimeMillis() - start
                        Timber.v("${time}ms - ${req.url}")
                        res
                    }.build()
            } else {
                imageClient
            }
        Timber.i("Image diskCacheSizeBytes=$diskCacheSizeBytes")
        coilImageLoaderCreated = true
        ImageLoader
            .Builder(ctx)
            .apply {
                if (enableCache) {
                    // Based on the standard heap (memoryClass), not the large heap the app requests: on a TV with
                    // 2 GB of RAM a percentage of largeMemoryClass (512 MB) would keep ~70 MB of bitmaps around
                    val memoryClassMb =
                        ctx.getSystemService(ActivityManager::class.java)?.memoryClass ?: 128
                    val memPercent = if (Process.is64Bit()) 0.25 else 0.22
                    val maxBytes = (memoryClassMb * 1024L * 1024L * memPercent).toLong().coerceAtMost(96L * 1024 * 1024)
                    Timber.i("Image memory cache %s MB (memoryClass=%s MB)", maxBytes / (1024 * 1024), memoryClassMb)
                    memoryCache(MemoryCache.Builder().maxSizeBytes(maxBytes).build())
                    diskCache(
                        DiskCache
                            .Builder()
                            .directory(ctx.cacheDir.resolve("coil3_image_cache"))
                            .maxSizeBytes(diskCacheSizeBytes)
                            .build(),
                    )
                } else {
                    memoryCache(null)
                    diskCache(null)
                }
            }.crossfade(false)
            .logger(if (debugLogging) DebugLogger() else null)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        cacheStrategy = { WholphinCacheStrategy(CacheControlCacheStrategy()) },
                        callFactory = { client },
                        // Disable connectivity checker which may be unreliable for VPNs and/or some versions of Android
                        connectivityChecker = { ConnectivityChecker { true } },
                    ),
                )
            }.build()
    }
}

/**
 * This [CacheStrategy] always prefers the cached response for Trickplay images,
 * otherwise the decision is delegated to the provided [CacheStrategy]
 *
 * The expectation is that Trickplay images will be prefetched so the cache will always be warm
 */
@OptIn(ExperimentalCoilApi::class)
private class WholphinCacheStrategy(
    private val delegate: CacheStrategy,
) : CacheStrategy {
    override suspend fun read(
        cacheResponse: NetworkResponse,
        networkRequest: NetworkRequest,
        options: Options,
    ): CacheStrategy.ReadResult =
        if (networkRequest.url.contains("/Trickplay/")) {
            CacheStrategy.ReadResult(cacheResponse)
        } else {
            delegate.read(cacheResponse, networkRequest, options)
        }

    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): CacheStrategy.WriteResult =
        if (networkResponse.code !in 200..299) {
            CacheStrategy.WriteResult.DISABLED
        } else {
            delegate.write(cacheResponse, networkRequest, networkResponse, options)
        }
}

/**
 * True once the configured singleton ImageLoader exists. Code outside composition (e.g.
 * [com.github.damontecres.wholphin.WholphinApplication.onTrimMemory]) must check it before
 * touching `context.imageLoader`, otherwise Coil would create a default, unconfigured loader.
 */
@Volatile
var coilImageLoaderCreated: Boolean = false
