package com.zhenxiang.superimage.home

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil.imageLoader
import com.zhenxiang.superimage.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object CerolynnHardwareProfile {
    var totalRamMb: Long = 4096L; private set
    var isTabletOrHighRam: Boolean = false; private set
    val cardCacheSizePx: Int get() = if (isTabletOrHighRam) 512 else 360
    val previewMaxDimensionPx: Int get() = if (isTabletOrHighRam) 2160 else 1080

    fun init(context: Context) {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        totalRamMb = mi.totalMem / 1048576L
        val swDp = context.resources.configuration.smallestScreenWidthDp
        isTabletOrHighRam = totalRamMb >= 5500L || swDp >= 600
    }

    fun getFreeRamMb(context: Context): Long {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return mi.availMem / 1048576L
    }
}

object CerolynnAssetCache {
    private val featureBitmaps = ConcurrentHashMap<String, ImageBitmap>()
    var isWarmed by mutableStateOf(false); private set

    private val defaultDrawables = mapOf(
        "anime_hd" to R.drawable.ic_feat_default_anime,
        "photo_hd" to R.drawable.ic_feat_default_photo,
        "vector_hd" to R.drawable.ic_feat_default_vector,
        "bg_remover" to R.drawable.ic_feat_default_bg
    )

    suspend fun prewarm(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        CerolynnHardwareProfile.init(appCtx)
        CerolynnPrefsRepository.loadAppSettings(appCtx)
        CerolynnPrefsRepository.loadHomeHeaderConfig(appCtx)
        CerolynnPrefsRepository.loadCategories(appCtx)
        CerolynnPrefsRepository.loadFeatures(appCtx)
        CerolynnSoundManager.prewarm(appCtx)
        warmFeatureBitmaps(appCtx)
        isWarmed = true
    }

    private fun warmFeatureBitmaps(appCtx: Context) {
        val targetPx = CerolynnHardwareProfile.cardCacheSizePx
        val cfg = if (CerolynnHardwareProfile.isTabletOrHighRam) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        defaultDrawables.forEach { (id, resId) ->
            if (!featureBitmaps.containsKey(id)) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeResource(appCtx.resources, resId, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > targetPx * 2) sample *= 2
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = cfg
                    }
                    BitmapFactory.decodeResource(appCtx.resources, resId, opts)?.let { bmp ->
                        featureBitmaps[id] = bmp.asImageBitmap()
                    }
                }
            }
        }
    }

    fun getFeatureBitmap(featureId: String): ImageBitmap? = featureBitmaps[featureId]

    fun onUpscaleStarted(context: Context) {
        val appCtx = context.applicationContext
        val lowFree = CerolynnHardwareProfile.getFreeRamMb(appCtx) < 1200L
        if (!CerolynnHardwareProfile.isTabletOrHighRam || lowFree) {
            featureBitmaps.clear()
            runCatching { appCtx.imageLoader.memoryCache?.clear() }
            System.gc()
        }
    }

    suspend fun onUpscaleFinished(context: Context) = withContext(Dispatchers.IO) {
        if (featureBitmaps.isEmpty()) {
            warmFeatureBitmaps(context.applicationContext)
        }
    }
}
