package com.zhenxiang.superimage.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object CerolynnSettingsNavState {
    var route by mutableStateOf("root")
    var directEntryFromBanner by mutableStateOf(false)
}

data class HomeHeaderConfig(
    val title: String = "Cerolynn AI",
    val subtitle: String = "Hello My creator, feels free to use my facility without limit",
    val customLogoPath: String? = null,
    val gridColumns: Int = 2,
    val bannerUri: String? = null,
    val bannerIsVideo: Boolean = false,
    val bannerClickAction: String = "settings:system_info"
)

data class FeatureCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val tagText: String,
    val defaultCategories: List<String>,
    val accentColor: Color,
    val customCoverPath: String? = null,
    val statusVerb: String = "Mempertajam",
    val sheenEnabled: Boolean = true,
    val sheenColorHex: Long = 0xFFFFFFFF
)

data class CerolynnAppSettings(
    val accentMode: String = "None", // "None" atau "Custom"
    val customAccentHex: Long = 0xFF70A5FF,
    val frameStyle: String = "Cyber Border",
    val blurStrength: Float = 0.75f,
    val entranceAnimEnabled: Boolean = true,
    val speedPreset: Int = 0,
    val touchSoundMode: String = "None",
    val touchSoundUri: String? = null,
    val touchAnimTemplate: String = "Off",
    val touchAnimUri: String? = null,
    val launcherIconMode: String = "Default",
    val customLauncherIconPath: String? = null
) {
    val accentPreset: String get() = if (accentMode == "Custom") "Custom" else "Default Cyan"
}

object CerolynnPrefsRepository {
    private const val PREFS_NAME = "cerolynn_custom_ui_prefs"
    private const val KEY_HOME_HEADER = "home_header_json"
    private const val KEY_CATEGORIES = "categories_json"
    private const val KEY_FEATURES_OVERRIDE = "features_override_json"
    private const val KEY_OUTPUT_FOLDER = "output_folder_name"
    private const val KEY_APP_SETTINGS = "app_settings_json"

    var settingsRevision by mutableStateOf(0)
    @Volatile private var cachedAppSettings: CerolynnAppSettings? = null
    @Volatile private var cachedHeaderConfig: HomeHeaderConfig? = null
    @Volatile private var cachedCategories: List<String>? = null

    fun invalidateCache() {
        cachedAppSettings = null
        cachedHeaderConfig = null
        cachedCategories = null
        settingsRevision++
    }

    val defaultCategories = listOf("Semua", "Enhancer", "Anime & Ilustrasi", "Foto & Potret", "Vektor & Desain", "Tools")
    val availableTags = listOf("Tidak Ada", "HD", "AI", "TOOLS", "PRO", "ANIME")
    val availableSheenColors = listOf("Putih" to 0xFFFFFFFF, "Cyan" to 0xFF70A5FF, "Emas" to 0xFFFFD166, "Ungu" to 0xFFE0A8FF, "Mint" to 0xFF64E6B8, "Merah" to 0xFFFF6B8B)
    val customAccentSwatches = listOf(
        "Cyan Biru" to 0xFF70A5FF,
        "Ungu Neon" to 0xFFC084FC,
        "Hijau Mint" to 0xFF34D399,
        "Kuning Emas" to 0xFFFBBF24,
        "Merah Rose" to 0xFFFB7185,
        "Oranye" to 0xFFFB923C,
        "Biru Tua" to 0xFF2563EB,
        "Pink Neon" to 0xFFF472B6
    )

    val defaultFeatures = listOf(
        FeatureCardItem("anime_hd", "Anime & Ilustrasi", "Pertajam line-art, karakter anime & stiker 4× tanpa pecah.", "ANIME", listOf("Semua", "Enhancer", "Anime & Ilustrasi"), Color(0xFF70A5FF), statusVerb = "Mempertajam"),
        FeatureCardItem("photo_hd", "Realistic & Portrait", "Pulihkan detail foto nyata & wajah (tumpuk otak Realis 4× & Potret 2×).", "HD", listOf("Semua", "Enhancer", "Foto & Potret"), Color(0xFFE0A8FF), statusVerb = "Memulihkan detail"),
        FeatureCardItem("vector_hd", "Vektor & Logo HD", "Perhalus tepi logo & tipografi datar sebelum di-trace vektor.", "TOOLS", listOf("Semua", "Vektor & Desain"), Color(0xFF64E6B8), statusVerb = "Menghaluskan vektor"),
        FeatureCardItem("bg_remover", "AI Background Remover", "Hapus latar belakang foto otomatis 100% offline jadi PNG transparan.", "AI", listOf("Semua", "Tools", "Vektor & Desain"), Color(0xFFFFB86C), statusVerb = "Menghapus latar")
    )

    fun getOutputFolderName(context: Context): String {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_OUTPUT_FOLDER, "Cerolynn AI")?.trim().orEmpty()
        return if (raw.isEmpty() || raw.contains("OutputFolderName")) "Cerolynn AI" else raw
    }

    fun setOutputFolderName(context: Context, folderName: String) {
        val clean = folderName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").ifEmpty { "Cerolynn AI" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_OUTPUT_FOLDER, clean).apply()
    }

    fun loadAppSettings(context: Context): CerolynnAppSettings {
        cachedAppSettings?.let { return it }
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_APP_SETTINGS, null) ?: return CerolynnAppSettings()
        return runCatching {
            val obj = JSONObject(raw)
            val savedSound = obj.optString("touchSoundMode", "None")
            CerolynnAppSettings(
                accentMode = obj.optString("accentMode", "None"),
                customAccentHex = obj.optLong("customAccentHex", 0xFF70A5FF),
                frameStyle = obj.optString("frameStyle", "Cyber Border"),
                blurStrength = obj.optDouble("blurStrength", 0.75).toFloat().coerceIn(0f, 1f),
                entranceAnimEnabled = obj.optBoolean("entranceAnimEnabled", true),
                speedPreset = obj.optInt("speedPreset", 0).coerceIn(0, 2),
                touchSoundMode = if (savedSound == "Off") "None" else savedSound,
                touchSoundUri = obj.optString("touchSoundUri").takeIf { it.isNotBlank() },
                touchAnimTemplate = obj.optString("touchAnimTemplate", "Off"),
                touchAnimUri = obj.optString("touchAnimUri").takeIf { it.isNotBlank() },
                launcherIconMode = obj.optString("launcherIconMode", "Default"),
                customLauncherIconPath = obj.optString("customLauncherIconPath").takeIf { it.isNotBlank() }
            )
        }.getOrDefault(CerolynnAppSettings()).also { cachedAppSettings = it }
    }

    fun saveAppSettings(context: Context, s: CerolynnAppSettings) {
        cachedAppSettings = s
        val obj = JSONObject().apply {
            put("accentMode", s.accentMode); put("customAccentHex", s.customAccentHex)
            put("frameStyle", s.frameStyle); put("blurStrength", s.blurStrength.toDouble())
            put("entranceAnimEnabled", s.entranceAnimEnabled); put("speedPreset", s.speedPreset)
            put("touchSoundMode", s.touchSoundMode); put("touchSoundUri", s.touchSoundUri ?: "")
            put("touchAnimTemplate", s.touchAnimTemplate); put("touchAnimUri", s.touchAnimUri ?: "")
            put("launcherIconMode", s.launcherIconMode); put("customLauncherIconPath", s.customLauncherIconPath ?: "")
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_APP_SETTINGS, obj.toString()).apply()
        settingsRevision++
    }

    fun loadHomeHeaderConfig(context: Context): HomeHeaderConfig {
        cachedHeaderConfig?.let { return it }
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_HOME_HEADER, null) ?: return HomeHeaderConfig()
        return runCatching {
            val obj = JSONObject(raw)
            HomeHeaderConfig(
                title = obj.optString("title", "Cerolynn AI").ifBlank { "Cerolynn AI" },
                subtitle = obj.optString("subtitle", "Hello My creator, feels free to use my facility without limit"),
                customLogoPath = obj.optString("customLogoPath").takeIf { it.isNotBlank() && File(it).exists() },
                gridColumns = obj.optInt("gridColumns", 2).coerceIn(2, 5),
                bannerUri = obj.optString("bannerUri").takeIf { it.isNotBlank() && File(it).exists() },
                bannerIsVideo = obj.optBoolean("bannerIsVideo", false),
                bannerClickAction = obj.optString("bannerClickAction", "settings:system_info")
            )
        }.getOrDefault(HomeHeaderConfig()).also { cachedHeaderConfig = it }
    }

    fun saveHomeHeaderConfig(context: Context, config: HomeHeaderConfig) {
        cachedHeaderConfig = config
        val obj = JSONObject().apply {
            put("title", config.title); put("subtitle", config.subtitle)
            put("customLogoPath", config.customLogoPath ?: "")
            put("gridColumns", config.gridColumns.coerceIn(2, 5))
            put("bannerUri", config.bannerUri ?: ""); put("bannerIsVideo", config.bannerIsVideo); put("bannerClickAction", config.bannerClickAction)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_HOME_HEADER, obj.toString()).apply()
        settingsRevision++
    }

    fun loadCategories(context: Context): List<String> {
        cachedCategories?.let { return it }
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_CATEGORIES, null) ?: return defaultCategories
        return runCatching {
            val arr = JSONArray(raw); val list = mutableListOf<String>()
            for (i in 0 until arr.length()) { val item = arr.getString(i).trim(); if (item.isNotEmpty() && !list.contains(item)) list.add(item) }
            if (!list.contains("Semua")) list.add(0, "Semua"); list
        }.getOrDefault(defaultCategories).also { cachedCategories = it }
    }

    fun addCategory(context: Context, newCategory: String): List<String> {
        val clean = newCategory.trim(); val current = loadCategories(context).toMutableList()
        if (clean.isNotEmpty() && !current.any { it.equals(clean, ignoreCase = true) }) {
            current.add(clean)
            cachedCategories = current
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_CATEGORIES, JSONArray().apply { current.forEach { put(it) } }.toString()).apply()
        }
        return current
    }

    fun removeCategory(context: Context, category: String): List<String> {
        val clean = category.trim()
        if (clean.isEmpty() || clean.equals("Semua", ignoreCase = true)) return loadCategories(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = loadCategories(context).filterNot { it.equals(clean, ignoreCase = true) }.toMutableList()
        if (!updated.contains("Semua")) updated.add(0, "Semua")
        cachedCategories = updated
        prefs.edit().putString(KEY_CATEGORIES, JSONArray().apply { updated.forEach { put(it) } }.toString()).apply()

        val rawFeat = prefs.getString(KEY_FEATURES_OVERRIDE, null)
        if (!rawFeat.isNullOrBlank()) {
            runCatching {
                val map = JSONObject(rawFeat)
                val keys = map.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val itemObj = map.optJSONObject(k) ?: continue
                    val arr = itemObj.optJSONArray("categories") ?: continue
                    val filtered = JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.getString(i)
                        if (!item.equals(clean, ignoreCase = true)) filtered.put(item)
                    }
                    if (filtered.length() == 0) filtered.put("Semua")
                    itemObj.put("categories", filtered)
                }
                prefs.edit().putString(KEY_FEATURES_OVERRIDE, map.toString()).apply()
            }
        }
        settingsRevision++
        return updated
    }

    fun removeCategory(context: Context, category: String): List<String> {
        val clean = category.trim()
        if (clean.isEmpty() || clean.equals("Semua", ignoreCase = true)) return loadCategories(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = loadCategories(context).filterNot { it.equals(clean, ignoreCase = true) }.toMutableList()
        if (!updated.contains("Semua")) updated.add(0, "Semua")
        cachedCategories = updated
        prefs.edit().putString(KEY_CATEGORIES, JSONArray().apply { updated.forEach { put(it) } }.toString()).apply()

        val rawFeat = prefs.getString(KEY_FEATURES_OVERRIDE, null)
        if (!rawFeat.isNullOrBlank()) {
            runCatching {
                val map = JSONObject(rawFeat)
                val keys = map.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val itemObj = map.optJSONObject(k) ?: continue
                    val arr = itemObj.optJSONArray("categories") ?: continue
                    val filtered = JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.getString(i)
                        if (!item.equals(clean, ignoreCase = true)) filtered.put(item)
                    }
                    if (filtered.length() == 0) filtered.put("Semua")
                    itemObj.put("categories", filtered)
                }
                prefs.edit().putString(KEY_FEATURES_OVERRIDE, map.toString()).apply()
            }
        }
        settingsRevision++
        return updated
    }

    fun loadFeatures(context: Context): List<FeatureCardItem> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_FEATURES_OVERRIDE, null) ?: return defaultFeatures
        val map = runCatching { JSONObject(raw) }.getOrNull() ?: return defaultFeatures
        return defaultFeatures.map { base ->
            val itemObj = map.optJSONObject(base.id) ?: return@map base
            val catsArr = itemObj.optJSONArray("categories")
            val cats = if (catsArr != null) (0 until catsArr.length()).map { catsArr.getString(it) }.ifEmpty { base.defaultCategories } else base.defaultCategories
            val coverPath = itemObj.optString("customCoverPath").takeIf { it.isNotBlank() && File(it).exists() }
            base.copy(
                title = itemObj.optString("title", base.title).ifBlank { base.title },
                subtitle = itemObj.optString("subtitle", base.subtitle).ifBlank { base.subtitle },
                tagText = itemObj.optString("tagText", base.tagText),
                defaultCategories = cats,
                customCoverPath = coverPath,
                statusVerb = itemObj.optString("statusVerb", base.statusVerb).ifBlank { base.statusVerb },
                sheenEnabled = itemObj.optBoolean("sheenEnabled", true),
                sheenColorHex = itemObj.optLong("sheenColorHex", 0xFFFFFFFF)
            )
        }
    }

    fun saveFeatureOverride(context: Context, item: FeatureCardItem): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY_FEATURES_OVERRIDE, "{}") ?: "{}") }.getOrDefault(JSONObject())
        root.put(item.id, JSONObject().apply {
            put("title", item.title); put("subtitle", item.subtitle); put("tagText", item.tagText)
            put("categories", JSONArray().apply { item.defaultCategories.forEach { put(it) } })
            put("customCoverPath", item.customCoverPath ?: ""); put("statusVerb", item.statusVerb)
            put("sheenEnabled", item.sheenEnabled); put("sheenColorHex", item.sheenColorHex)
        })
        prefs.edit().putString(KEY_FEATURES_OVERRIDE, root.toString()).apply()
        return loadFeatures(context)
    }

    fun resetFeatureToDefault(context: Context, featureId: String): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY_FEATURES_OVERRIDE, "{}") ?: "{}") }.getOrDefault(JSONObject())
        root.remove(featureId); prefs.edit().putString(KEY_FEATURES_OVERRIDE, root.toString()).apply()
        return loadFeatures(context)
    }

    fun copyMediaToInternal(context: Context, sourceUri: Uri, fileName: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "cerolynn_media").apply { mkdirs() }
            val outFile = File(dir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    fun saveBannerImage16x9(context: Context, sourceUri: Uri, normCenterX: Float, normCenterY: Float, zoom: Float): String? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 2048 || opts.outHeight / sample > 2048) sample *= 2
            val bmp = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            val targetRatio = 16f / 9f
            val baseW: Float; val baseH: Float
            if (bmp.width.toFloat() / bmp.height.toFloat() > targetRatio) {
                baseH = bmp.height.toFloat(); baseW = baseH * targetRatio
            } else {
                baseW = bmp.width.toFloat(); baseH = baseW / targetRatio
            }
            val z = zoom.coerceIn(1f, 3f)
            val cropW = (baseW / z).toInt().coerceIn(16, bmp.width)
            val cropH = (baseH / z).toInt().coerceIn(9, bmp.height)
            val left = ((bmp.width * normCenterX.coerceIn(0f, 1f)) - cropW / 2f).toInt().coerceIn(0, bmp.width - cropW)
            val top = ((bmp.height * normCenterY.coerceIn(0f, 1f)) - cropH / 2f).toInt().coerceIn(0, bmp.height - cropH)
            val cropped = Bitmap.createBitmap(bmp, left, top, cropW, cropH)
            val dir = File(context.filesDir, "cerolynn_media").apply { mkdirs() }
            val outFile = File(dir, "home_banner_${System.currentTimeMillis()}.jpg")
            dir.listFiles()?.filter { it.name.startsWith("home_banner_") }?.forEach { it.delete() }
            FileOutputStream(outFile).use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            cropped.recycle(); bmp.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun saveCroppedSquareBitmap(context: Context, sourceUri: Uri, fileName: String, maxSizePx: Int = 512): String? = runCatching {
        val outFile = File(File(context.filesDir, "cerolynn_covers").apply { mkdirs() }, fileName)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input) ?: return null
            val side = minOf(bmp.width, bmp.height)
            val sc = Bitmap.createScaledBitmap(Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side), maxSizePx, maxSizePx, true)
            FileOutputStream(outFile).use { sc.compress(Bitmap.CompressFormat.PNG, 95, it) }
        }
        outFile.absolutePath
    }.getOrNull()
}
