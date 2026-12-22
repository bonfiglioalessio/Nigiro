package com.github.damontecres.wholphin.launcher

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.min
import kotlin.math.roundToInt

data class LoadedAppArt(
    val bitmap: ImageBitmap,
    val isBanner: Boolean,
)

/**
 * Bounded LRU cache for downscaled app banners/icons so launcher art stays tiny on 2 GB TVs.
 */
object AppArtCache {
    private const val MAX_ENTRIES = 24
    private const val BANNER_MAX_WIDTH = 240
    private const val BANNER_MAX_HEIGHT = 135
    private const val ICON_MAX_SIZE = 96

    private val cache = LruCache<String, LoadedAppArt>(MAX_ENTRIES)

    suspend fun loadArt(
        context: Context,
        packageName: String,
        activityName: String,
        preferBanner: Boolean,
    ): LoadedAppArt? {
        val key = "$packageName/$activityName/$preferBanner"
        synchronized(cache) {
            cache.get(key)?.let { return it }
        }
        return withContext(WholphinDispatchers.IO) {
            synchronized(cache) {
                cache.get(key)?.let { return@withContext it }
            }
            val loaded = decodeArt(context.applicationContext, packageName, activityName, preferBanner)
            if (loaded != null) {
                synchronized(cache) {
                    cache.put(key, loaded)
                }
            }
            loaded
        }
    }

    fun clear() {
        synchronized(cache) {
            cache.evictAll()
        }
    }

    private fun decodeArt(
        context: Context,
        packageName: String,
        activityName: String,
        preferBanner: Boolean,
    ): LoadedAppArt? {
        val pm = context.packageManager
        val component = ComponentName(packageName, activityName)
        if (preferBanner) {
            val banner =
                try {
                    pm.getActivityBanner(component) ?: pm.getApplicationBanner(packageName)
                } catch (_: Exception) {
                    null
                }
            if (banner != null) {
                return drawableToBitmap(banner, BANNER_MAX_WIDTH, BANNER_MAX_HEIGHT, preferRgb565 = true)?.let {
                    LoadedAppArt(it.asImageBitmap(), isBanner = true)
                }
            }
        }
        val icon =
            try {
                pm.getActivityIcon(component)
            } catch (_: Exception) {
                try {
                    pm.getApplicationIcon(packageName)
                } catch (ex: Exception) {
                    Timber.w(ex, "Could not load icon for %s", packageName)
                    null
                }
            }
        return icon?.let {
            drawableToBitmap(it, ICON_MAX_SIZE, ICON_MAX_SIZE)?.let { bmp ->
                LoadedAppArt(bmp.asImageBitmap(), isBanner = false)
            }
        }
    }

    private fun drawableToBitmap(
        drawable: Drawable,
        maxWidth: Int,
        maxHeight: Int,
        preferRgb565: Boolean = false,
    ): Bitmap? =
        try {
            val srcW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidth
            val srcH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeight
            val scale = min(maxWidth.toFloat() / srcW.toFloat(), maxHeight.toFloat() / srcH.toFloat()).coerceAtMost(1f)
            val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
            val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
            @Suppress("DEPRECATION")
            val config =
                if (preferRgb565 && drawable.opacity == PixelFormat.OPAQUE) {
                    Bitmap.Config.RGB_565
                } else {
                    Bitmap.Config.ARGB_8888
                }
            val bitmap = Bitmap.createBitmap(targetW, targetH, config)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            bitmap
        } catch (ex: Exception) {
            Timber.w(ex, "Could not convert drawable to bitmap")
            null
        }
}
