package com.github.damontecres.wholphin.launcher

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

data class LoadedAppArt(
    val bitmap: ImageBitmap,
    val isBanner: Boolean,
)

/**
 * Bounded LRU cache for downscaled app banners/icons so launcher art stays tiny on 2 GB TVs.
 *
 * Reading another app's art opens its resources under a process-wide lock of the framework, which the UI thread needs
 * too: several apps at once froze Home for 240 ms. So they are read one at a time, and only once: the downscaled art
 * is kept on disk until the app is updated.
 */
object AppArtCache {
    private const val MAX_ENTRIES = 24
    private const val BANNER_MAX_WIDTH = 240
    private const val BANNER_MAX_HEIGHT = 135
    private const val ICON_MAX_SIZE = 96
    private const val DISK_DIR = "app_art"

    private val cache = LruCache<String, LoadedAppArt>(MAX_ENTRIES)
    private val decodeMutex = Mutex()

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
            val appContext = context.applicationContext
            val file = diskFile(appContext, packageName, activityName, preferBanner)
            val loaded =
                file?.let(::readFromDisk)
                    ?: decodeMutex.withLock {
                        decodeArt(appContext, packageName, activityName, preferBanner)
                            ?.also { art -> file?.let { writeToDisk(it, art) } }
                    }
            if (loaded != null) {
                synchronized(cache) {
                    cache.put(key, loaded)
                }
            }
            loaded
        }
    }

    /** Named after the app's last update, so new art is read after it. Null if the app is gone */
    private fun diskFile(
        context: Context,
        packageName: String,
        activityName: String,
        preferBanner: Boolean,
    ): File? =
        try {
            val updated = context.packageManager.getPackageInfo(packageName, 0).lastUpdateTime
            val name = "${packageName}_${activityName.hashCode()}_${preferBanner}_$updated"
            File(File(context.cacheDir, DISK_DIR), name)
        } catch (ex: Exception) {
            Timber.w(ex, "Could not get package info for %s", packageName)
            null
        }

    private fun readFromDisk(file: File): LoadedAppArt? =
        listOf(true, false).firstNotNullOfOrNull { isBanner ->
            val source = artFile(file, isBanner)
            if (!source.exists()) return@firstNotNullOfOrNull null
            // Banners without transparency stay RGB_565, as when they were first read
            val options =
                BitmapFactory.Options().apply {
                    if (isBanner) inPreferredConfig = Bitmap.Config.RGB_565
                }
            BitmapFactory.decodeFile(source.path, options)?.let { LoadedAppArt(it.asImageBitmap(), isBanner) }
        }

    private fun writeToDisk(
        file: File,
        art: LoadedAppArt,
    ) {
        try {
            val dir = file.parentFile ?: return
            dir.mkdirs()
            // Art of the previous version of the app
            val prefix = file.name.substringBeforeLast('_') + "_"
            dir.listFiles { old -> old.name.startsWith(prefix) }?.forEach { it.delete() }
            val temp = File(dir, "${file.name}.tmp")
            temp.outputStream().use { art.bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
            temp.renameTo(artFile(file, art.isBanner))
        } catch (ex: Exception) {
            Timber.w(ex, "Could not save app art %s", file.name)
        }
    }

    private fun artFile(
        file: File,
        isBanner: Boolean,
    ) = File(file.path + if (isBanner) ".banner" else ".icon")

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
