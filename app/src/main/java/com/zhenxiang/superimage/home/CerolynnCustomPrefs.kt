package com.zhenxiang.superimage.home

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class HomeHeaderConfig(
    val title: String = "Cerolynn AI",
    val subtitle: String = "Hello My creator, feels free to use my facility without limit",
    val customLogoPath: String? = null,
    val gridColumns: Int = 2,
    val bannerUri: String? = null,
    val bannerIsVideo: Boolean = false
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
    val accentPreset: String = "Default Cyan",
    val frameStyle: String = "Cyber Border",
    val blurStrength: Float = 0.75f,
    val entranceAnimEnabled: Boolean = true,
    val speedPreset: Int = 0, // 0 = Rendah (Aman RAM 4GB), 1 = Sedang, 2 = Cepat
    val touchSoundMode: String = "Off",
    val touchSoundUri: String? = null,
    val touchAnimTemplate: String = "Off",
    val touchAnimUri: String? = null,
    val launcherIconMode: String = "Default",
    val customLauncherIconPath: String? = null
)

object CerolynnPrefsRepository {
    private const val PREFS_NAME = "cerolynn_custom_ui_prefs"
    private const val KEY_HOME_HEADER = "home_header_json"
    private const val KEY_CATEGORIES = "categories_json"
    private const val KEY_FEATURES_OVERRIDE = "features_override_json"
    private const val KEY_OUTPUT_FOLDER = "output_folder_name"
    private const val KEY_APP_SETTINGS = "app_settings_json"

    val defaultCategories = listOf("Semua", "Enhancer", "Anime & Ilustrasi", "Foto & Potret", "Vektor & Desain", "Tools")

    val availableTags = listOf("Tidak Ada", "HD", "AI", "TOOLS", "PRO", "ANIME")
    val availableSheenColors = listOf("Putih" to 0xFFFFFFFF, "Cyan" to 0xFF70A5FF, "Emas" to 0xFFFFD166, "Ungu" to 0xFFE0A8FF, "Mint" to 0xFF64E6B8, "Merah" to 0xFFFF6B8B)

    val defaultFeatures = listOf(
        FeatureCardItem(
            id = "anime_hd",
            title = "Anime & Ilustrasi",
            subtitle = "Pertajam line-art, karakter anime & stiker 4× tanpa pecah.",
            tagText = "ANIME",
            defaultCategories = listOf("Semua", "Enhancer", "Anime & Ilustrasi"),
            accentColor = Color(0xFF70A5FF),
            statusVerb = "Mempertajam"
        ),
        FeatureCardItem(
            id = "photo_hd",
            title = "Realistic & Portrait",
            subtitle = "Pulihkan detail foto nyata & wajah (tumpuk otak Realis 4× & Potret 2×).",
            tagText = "HD",
            defaultCategories = listOf("Semua", "Enhancer", "Foto & Potret"),
            accentColor = Color(0xFFE0A8FF),
            statusVerb = "Memulihkan detail"
        ),
        FeatureCardItem(
            id = "vector_hd",
            title = "Vektor & Logo HD",
            subtitle = "Perhalus tepi logo & tipografi datar sebelum di-trace vektor.",
            tagText = "TOOLS",
            defaultCategories = listOf("Semua", "Vektor & Desain"),
            accentColor = Color(0xFF64E6B8),
            statusVerb = "Menghaluskan vektor"
        ),
        FeatureCardItem(
            id = "bg_remover",
            title = "AI Background Remover",
            subtitle = "Hapus latar belakang foto otomatis 100% offline jadi PNG transparan.",
            tagText = "AI",
            defaultCategories = listOf("Semua", "Tools", "Vektor & Desain"),
            accentColor = Color(0xFFFFB86C),
            statusVerb = "Menghapus latar"
        )
    )

    fun getOutputFolderName(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_OUTPUT_FOLDER, "Cerolynn AI")?.trim().orEmpty()
        return if (raw.isEmpty() || raw.contains("OutputFolderName")) "Cerolynn AI" else raw
    }

    fun setOutputFolderName(context: Context, folderName: String) {
        val clean = folderName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val finalName = if (clean.isEmpty()) "Cerolynn AI" else clean
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_OUTPUT_FOLDER, finalName).apply()
    }

    fun loadAppSettings(context: Context): CerolynnAppSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_APP_SETTINGS, null) ?: return CerolynnAppSettings()
        return runCatching {
            val obj = JSONObject(raw)
            CerolynnAppSettings(
                accentPreset = obj.optString("accentPreset", "Default Cyan"),
                frameStyle = obj.optString("frameStyle", "Cyber Border"),
                blurStrength = obj.optDouble("blurStrength", 0.75).toFloat().coerceIn(0f, 1f),
                entranceAnimEnabled = obj.optBoolean("entranceAnimEnabled", true),
                speedPreset = obj.optInt("speedPreset", 0).coerceIn(0, 2),
                touchSoundMode = obj.optString("touchSoundMode", "Off"),
                touchSoundUri = obj.optString("touchSoundUri").takeIf { it.isNotBlank() },
                touchAnimTemplate = obj.optString("touchAnimTemplate", "Off"),
                touchAnimUri = obj.optString("touchAnimUri").takeIf { it.isNotBlank() },
                launcherIconMode = obj.optString("launcherIconMode", "Default"),
                customLauncherIconPath = obj.optString("customLauncherIconPath").takeIf { it.isNotBlank() }
            )
        }.getOrDefault(CerolynnAppSettings())
    }

    fun saveAppSettings(context: Context, s: CerolynnAppSettings) {
        val obj = JSONObject().apply {
            put("accentPreset", s.accentPreset)
            put("frameStyle", s.frameStyle)
            put("blurStrength", s.blurStrength.toDouble())
            put("entranceAnimEnabled", s.entranceAnimEnabled)
            put("speedPreset", s.speedPreset)
            put("touchSoundMode", s.touchSoundMode)
            put("touchSoundUri", s.touchSoundUri ?: "")
            put("touchAnimTemplate", s.touchAnimTemplate)
            put("touchAnimUri", s.touchAnimUri ?: "")
            put("launcherIconMode", s.launcherIconMode)
            put("customLauncherIconPath", s.customLauncherIconPath ?: "")
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_APP_SETTINGS, obj.toString()).apply()
    }

    fun loadHomeHeaderConfig(context: Context): HomeHeaderConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_HOME_HEADER, null) ?: return HomeHeaderConfig()
        return runCatching {
            val obj = JSONObject(raw)
            HomeHeaderConfig(
                title = obj.optString("title", "Cerolynn AI").ifBlank { "Cerolynn AI" },
                subtitle = obj.optString("subtitle", "Hello My creator, feels free to use my facility without limit"),
                customLogoPath = obj.optString("customLogoPath").takeIf { it.isNotBlank() && File(it).exists() },
                gridColumns = obj.optInt("gridColumns", 2).coerceIn(2, 5),
                bannerUri = obj.optString("bannerUri").takeIf { it.isNotBlank() },
                bannerIsVideo = obj.optBoolean("bannerIsVideo", false)
            )
        }.getOrDefault(HomeHeaderConfig())
    }

    fun saveHomeHeaderConfig(context: Context, config: HomeHeaderConfig) {
        val obj = JSONObject().apply {
            put("title", config.title)
            put("subtitle", config.subtitle)
            put("customLogoPath", config.customLogoPath ?: "")
            put("gridColumns", config.gridColumns.coerceIn(2, 5))
            put("bannerUri", config.bannerUri ?: "")
            put("bannerIsVideo", config.bannerIsVideo)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_HOME_HEADER, obj.toString()).apply()
    }

    fun loadCategories(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CATEGORIES, null) ?: return defaultCategories
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.getString(i).trim()
                if (item.isNotEmpty() && !list.contains(item)) list.add(item)
            }
            if (!list.contains("Semua")) list.add(0, "Semua")
            list
        }.getOrDefault(defaultCategories)
    }

    fun addCategory(context: Context, newCategory: String): List<String> {
        val clean = newCategory.trim()
        val current = loadCategories(context).toMutableList()
        if (clean.isNotEmpty() && !current.any { it.equals(clean, ignoreCase = true) }) {
            current.add(clean)
            val arr = JSONArray().apply { current.forEach { put(it) } }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_CATEGORIES, arr.toString()).apply()
        }
        return current
    }

    fun loadFeatures(context: Context): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_FEATURES_OVERRIDE, null) ?: return defaultFeatures
        val map = runCatching { JSONObject(raw) }.getOrNull() ?: return defaultFeatures
        return defaultFeatures.map { base ->
            val itemObj = map.optJSONObject(base.id) ?: return@map base
            val catsArr = itemObj.optJSONArray("categories")
            val cats = if (catsArr != null) {
                (0 until catsArr.length()).map { catsArr.getString(it) }.ifEmpty { base.defaultCategories }
            } else base.defaultCategories
            val coverPath = itemObj.optString("customCoverPath").takeIf { it.isNotBlank() && File(it).exists() }
            val loadedTag = itemObj.optString("tagText", base.tagText)
            base.copy(
                title = itemObj.optString("title", base.title).ifBlank { base.title },
                subtitle = itemObj.optString("subtitle", base.subtitle).ifBlank { base.subtitle },
                tagText = loadedTag,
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
        val obj = JSONObject().apply {
            put("title", item.title)
            put("subtitle", item.subtitle)
            put("tagText", item.tagText)
            put("categories", JSONArray().apply { item.defaultCategories.forEach { put(it) } })
            put("customCoverPath", item.customCoverPath ?: "")
            put("statusVerb", item.statusVerb)
            put("sheenEnabled", item.sheenEnabled)
            put("sheenColorHex", item.sheenColorHex)
        }
        root.put(item.id, obj)
        prefs.edit().putString(KEY_FEATURES_OVERRIDE, root.toString()).apply()
        return loadFeatures(context)
    }

    fun resetFeatureToDefault(context: Context, featureId: String): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY_FEATURES_OVERRIDE, "{}") ?: "{}") }.getOrDefault(JSONObject())
        root.remove(featureId)
        prefs.edit().putString(KEY_FEATURES_OVERRIDE, root.toString()).apply()
        return loadFeatures(context)
    }

    fun saveCroppedSquareBitmap(context: Context, sourceUri: Uri, fileName: String, maxSizePx: Int = 512): String? {
        return runCatching {
            val dir = File(context.filesDir, "cerolynn_covers").apply { mkdirs() }
            val outFile = File(dir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val bmp = android.graphics.BitmapFactory.decodeStream(input) ?: return null
                val side = minOf(bmp.width, bmp.height)
                val x = (bmp.width - side) / 2
                val y = (bmp.height - side) / 2
                val square = android.graphics.Bitmap.createBitmap(bmp, x, y, side, side)
                val scaled = android.graphics.Bitmap.createScaledBitmap(square, maxSizePx, maxSizePx, true)
                FileOutputStream(outFile).use { out ->
                    scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, out)
                }
            }
            outFile.absolutePath
        }.getOrNull()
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
}
