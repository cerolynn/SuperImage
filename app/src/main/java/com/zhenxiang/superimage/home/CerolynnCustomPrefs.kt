package com.zhenxiang.superimage.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.zhenxiang.realesrgan.UpscalingModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class BeforeAfterStyle(val id: String, val label: String) {
    AI_ON_OFF("ai_on_off", "Before / After AI On-Off"),
    SPLIT_COMPARE("split", "Belah Tengah Sebelum | Sesudah"),
    GLOW_FOCUS("glow", "Fokus Cahaya HD");

    companion object {
        fun fromId(id: String?): BeforeAfterStyle = values().firstOrNull { it.id == id } ?: SPLIT_COMPARE
    }
}

data class FeatureCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accentColor: Color,
    val secondaryGlow: Color,
    val defaultModel: UpscalingModel,
    val previewStyle: PreviewStyle,
    val defaultCategories: List<String>,
    val customImagePath: String? = null,
    val beforeAfterStyle: BeforeAfterStyle = BeforeAfterStyle.SPLIT_COMPARE
)

enum class PreviewStyle { ANIME, PHOTO, PORTRAIT, VECTOR }

data class HomeHeaderConfig(
    val appTitle: String = "Cerolynn AI",
    val appSubtitle: String = "Creative & Offline AI Studio",
    val customLogoPath: String? = null
)

object CerolynnPrefsRepository {
    private const val PREF_NAME = "cerolynn_custom_v2_prefs"
    private const val KEY_CUSTOM_CATEGORIES = "custom_categories"
    private const val KEY_FEATURE_OVERRIDES = "feature_overrides_json"
    private const val KEY_HOME_TITLE = "home_title"
    private const val KEY_HOME_SUBTITLE = "home_subtitle"
    private const val KEY_HOME_LOGO_PATH = "home_logo_path"
    private const val KEY_OUTPUT_FOLDER = "output_folder_name"

    const val MAX_IMAGE_BYTES = 100L * 1024L * 1024L // 100 MB
    const val DEFAULT_OUTPUT_FOLDER = "Cerolynn AI"

    val defaultCategories = listOf("Semua", "Enhancer", "Anime & Ilustrasi", "Foto & Potret", "Vektor & Desain")

    val hardcodedFeatures = listOf(
        FeatureCardItem(
            id = "anime_hd",
            title = "Anime & Ilustrasi",
            subtitle = "Pertajam line-art, karakter anime & stiker 4x–16x tanpa pecah.",
            badge = "Anime 4x",
            accentColor = Color(0xFF7AA2F7),
            secondaryGlow = Color(0xFFBB9AF7),
            defaultModel = UpscalingModel.X4_PLUS_ANIME,
            previewStyle = PreviewStyle.ANIME,
            defaultCategories = listOf("Enhancer", "Anime & Ilustrasi")
        ),
        FeatureCardItem(
            id = "photo_hd",
            title = "Peningkatan Foto",
            subtitle = "Jernihkan foto buram & wallpaper menjadi resolusi tinggi tajam.",
            badge = "Realis HD",
            accentColor = Color(0xFF38BDF8),
            secondaryGlow = Color(0xFF818CF8),
            defaultModel = UpscalingModel.X4_PLUS,
            previewStyle = PreviewStyle.PHOTO,
            defaultCategories = listOf("Enhancer", "Foto & Potret")
        ),
        FeatureCardItem(
            id = "portrait_restore",
            title = "Sempurnakan Potret",
            subtitle = "Pulihkan detail wajah dan tekstur alami foto potret.",
            badge = "Potret Pro",
            accentColor = Color(0xFFF472B6),
            secondaryGlow = Color(0xFFC084FC),
            defaultModel = UpscalingModel.X2_PLUS,
            previewStyle = PreviewStyle.PORTRAIT,
            defaultCategories = listOf("Enhancer", "Foto & Potret")
        ),
        FeatureCardItem(
            id = "vector_hd",
            title = "Vektor & Logo HD",
            subtitle = "Perhalus tepi logo & tipografi datar sebelum di-trace vektor.",
            badge = "Logo Bersih",
            accentColor = Color(0xFF34D399),
            secondaryGlow = Color(0xFF60A5FA),
            defaultModel = UpscalingModel.X4_PLUS_ANIME,
            previewStyle = PreviewStyle.VECTOR,
            defaultCategories = listOf("Enhancer", "Vektor & Desain")
        )
    )

    fun getOutputFolderName(context: Context): String {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OUTPUT_FOLDER, DEFAULT_OUTPUT_FOLDER)?.trim()
        return if (raw.isNullOrEmpty()) DEFAULT_OUTPUT_FOLDER else raw
    }

    fun setOutputFolderName(context: Context, folderName: String) {
        val clean = folderName.trim().ifEmpty { DEFAULT_OUTPUT_FOLDER }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_OUTPUT_FOLDER, clean).apply()
    }

    fun loadHomeHeaderConfig(context: Context): HomeHeaderConfig {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val logoPath = p.getString(KEY_HOME_LOGO_PATH, null)?.takeIf { File(it).exists() }
        return HomeHeaderConfig(
            appTitle = p.getString(KEY_HOME_TITLE, "Cerolynn AI") ?: "Cerolynn AI",
            appSubtitle = p.getString(KEY_HOME_SUBTITLE, "Creative & Offline AI Studio") ?: "Creative & Offline AI Studio",
            customLogoPath = logoPath
        )
    }

    fun saveHomeHeaderConfig(context: Context, config: HomeHeaderConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_HOME_TITLE, config.appTitle.trim().ifEmpty { "Cerolynn AI" })
            .putString(KEY_HOME_SUBTITLE, config.appSubtitle.trim().ifEmpty { "Creative & Offline AI Studio" })
            .putString(KEY_HOME_LOGO_PATH, config.customLogoPath)
            .apply()
    }

    fun resetHomeHeaderConfig(context: Context): HomeHeaderConfig {
        val old = loadHomeHeaderConfig(context)
        old.customLogoPath?.let { runCatching { File(it).delete() } }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_HOME_TITLE).remove(KEY_HOME_SUBTITLE).remove(KEY_HOME_LOGO_PATH).apply()
        return HomeHeaderConfig()
    }

    fun loadCategories(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_CATEGORIES, null) ?: return defaultCategories
        return try {
            val arr = JSONArray(raw)
            val custom = (0 until arr.length()).map { arr.getString(it) }
            (defaultCategories + custom).distinct()
        } catch (_: Exception) { defaultCategories }
    }

    fun addCategory(context: Context, name: String): List<String> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return loadCategories(context)
        val current = loadCategories(context).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(trimmed)
            val customOnly = current.filterNot { defaultCategories.contains(it) }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_CUSTOM_CATEGORIES, JSONArray(customOnly).toString()).apply()
        }
        return current
    }

    fun loadFeatures(context: Context): List<FeatureCardItem> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FEATURE_OVERRIDES, null) ?: return hardcodedFeatures
        val rootObj = try { JSONObject(raw) } catch (_: Exception) { return hardcodedFeatures }

        return hardcodedFeatures.map { base ->
            val ov = rootObj.optJSONObject(base.id) ?: return@map base
            val customPath = ov.optString("imagePath", "").takeIf { it.isNotEmpty() && File(it).exists() }
            val accentInt = if (ov.has("accentColor")) ov.getInt("accentColor") else base.accentColor.toArgb()
            val secInt = if (ov.has("secondaryGlow")) ov.getInt("secondaryGlow") else base.secondaryGlow.toArgb()
            val catsArr = ov.optJSONArray("categories")
            val cats = if (catsArr != null) {
                (0 until catsArr.length()).map { catsArr.getString(it) }
            } else base.defaultCategories

            base.copy(
                title = ov.optString("title", base.title).ifEmpty { base.title },
                subtitle = ov.optString("subtitle", base.subtitle).ifEmpty { base.subtitle },
                customImagePath = customPath,
                accentColor = Color(accentInt),
                secondaryGlow = Color(secInt),
                beforeAfterStyle = BeforeAfterStyle.fromId(ov.optString("beforeAfterStyle", base.beforeAfterStyle.id)),
                defaultCategories = cats
            )
        }
    }

    fun saveFeatureOverride(context: Context, updated: FeatureCardItem): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val rootObj = try {
            JSONObject(prefs.getString(KEY_FEATURE_OVERRIDES, "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }

        val ov = JSONObject().apply {
            put("title", updated.title)
            put("subtitle", updated.subtitle)
            put("imagePath", updated.customImagePath ?: "")
            put("accentColor", updated.accentColor.toArgb())
            put("secondaryGlow", updated.secondaryGlow.toArgb())
            put("beforeAfterStyle", updated.beforeAfterStyle.id)
            put("categories", JSONArray(updated.defaultCategories))
        }
        rootObj.put(updated.id, ov)
        prefs.edit().putString(KEY_FEATURE_OVERRIDES, rootObj.toString()).apply()
        return loadFeatures(context)
    }

    fun resetFeatureToDefault(context: Context, featureId: String): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val rootObj = try {
            JSONObject(prefs.getString(KEY_FEATURE_OVERRIDES, "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }
        rootObj.optJSONObject(featureId)?.optString("imagePath")?.takeIf { it.isNotEmpty() }?.let {
            runCatching { File(it).delete() }
        }
        rootObj.remove(featureId)
        prefs.edit().putString(KEY_FEATURE_OVERRIDES, rootObj.toString()).apply()
        return loadFeatures(context)
    }

    fun checkUriSizeWithinLimit(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        return cursor.getLong(idx) <= MAX_IMAGE_BYTES
                    }
                }
            }
            true
        } catch (_: Exception) { true }
    }

    fun extractGlowColors(bitmap: Bitmap): Pair<Color, Color> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        var bestSatScore = -1f
        var vibrantColor = android.graphics.Color.rgb(168, 199, 250)
        val hsv = FloatArray(3)

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val px = scaled.getPixel(x, y)
                if (android.graphics.Color.alpha(px) < 128) continue
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                rSum += r; gSum += g; bSum += b; count++

                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val score = hsv[1] * 0.7f + (1f - kotlin.math.abs(hsv[2] - 0.65f)) * 0.3f
                if (score > bestSatScore && hsv[2] > 0.2f) {
                    bestSatScore = score
                    hsv[1] = hsv[1].coerceAtLeast(0.55f)
                    hsv[2] = hsv[2].coerceIn(0.65f, 0.95f)
                    vibrantColor = android.graphics.Color.HSVToColor(hsv)
                }
            }
        }
        if (scaled != bitmap) scaled.recycle()
        val avgColor = if (count > 0) {
            android.graphics.Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        } else vibrantColor
        return Pair(Color(vibrantColor), Color(avgColor))
    }
}

    fun loadCategories(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_CATEGORIES, null) ?: return defaultCategories
        return try {
            val arr = JSONArray(raw)
            val custom = (0 until arr.length()).map { arr.getString(it) }
            (defaultCategories + custom).distinct()
        } catch (_: Exception) { defaultCategories }
    }

    fun addCategory(context: Context, name: String): List<String> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return loadCategories(context)
        val current = loadCategories(context).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(trimmed)
            val customOnly = current.filterNot { defaultCategories.contains(it) }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_CUSTOM_CATEGORIES, JSONArray(customOnly).toString()).apply()
        }
        return current
    }

    fun loadFeatures(context: Context): List<FeatureCardItem> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FEATURE_OVERRIDES, null) ?: return hardcodedFeatures
        val rootObj = try { JSONObject(raw) } catch (_: Exception) { return hardcodedFeatures }

        return hardcodedFeatures.map { base ->
            val ov = rootObj.optJSONObject(base.id) ?: return@map base
            val customPath = ov.optString("imagePath", "").takeIf { it.isNotEmpty() && File(it).exists() }
            val accentInt = if (ov.has("accentColor")) ov.getInt("accentColor") else base.accentColor.toArgb()
            val secInt = if (ov.has("secondaryGlow")) ov.getInt("secondaryGlow") else base.secondaryGlow.toArgb()
            val catsArr = ov.optJSONArray("categories")
            val cats = if (catsArr != null) {
                (0 until catsArr.length()).map { catsArr.getString(it) }
            } else base.defaultCategories

            base.copy(
                title = ov.optString("title", base.title).ifEmpty { base.title },
                subtitle = ov.optString("subtitle", base.subtitle).ifEmpty { base.subtitle },
                customImagePath = customPath,
                accentColor = Color(accentInt),
                secondaryGlow = Color(secInt),
                beforeAfterStyle = BeforeAfterStyle.fromId(ov.optString("beforeAfterStyle", base.beforeAfterStyle.id)),
                defaultCategories = cats
            )
        }
    }

    fun saveFeatureOverride(context: Context, updated: FeatureCardItem): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val rootObj = try {
            JSONObject(prefs.getString(KEY_FEATURE_OVERRIDES, "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }

        val ov = JSONObject().apply {
            put("title", updated.title)
            put("subtitle", updated.subtitle)
            put("imagePath", updated.customImagePath ?: "")
            put("accentColor", updated.accentColor.toArgb())
            put("secondaryGlow", updated.secondaryGlow.toArgb())
            put("beforeAfterStyle", updated.beforeAfterStyle.id)
            put("categories", JSONArray(updated.defaultCategories))
        }
        rootObj.put(updated.id, ov)
        prefs.edit().putString(KEY_FEATURE_OVERRIDES, rootObj.toString()).apply()
        return loadFeatures(context)
    }

    fun resetFeatureToDefault(context: Context, featureId: String): List<FeatureCardItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val rootObj = try {
            JSONObject(prefs.getString(KEY_FEATURE_OVERRIDES, "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }
        rootObj.optJSONObject(featureId)?.optString("imagePath")?.takeIf { it.isNotEmpty() }?.let {
            runCatching { File(it).delete() }
        }
        rootObj.remove(featureId)
        prefs.edit().putString(KEY_FEATURE_OVERRIDES, rootObj.toString()).apply()
        return loadFeatures(context)
    }

    fun checkUriSizeWithinLimit(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        return cursor.getLong(idx) <= MAX_IMAGE_BYTES
                    }
                }
            }
            true
        } catch (_: Exception) { true }
    }

    fun extractGlowColors(bitmap: Bitmap): Pair<Color, Color> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        var bestSatScore = -1f
        var vibrantColor = android.graphics.Color.rgb(168, 199, 250)
        val hsv = FloatArray(3)

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val px = scaled.getPixel(x, y)
                if (android.graphics.Color.alpha(px) < 128) continue
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                rSum += r; gSum += g; bSum += b; count++

                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val score = hsv[1] * 0.7f + (1f - kotlin.math.abs(hsv[2] - 0.65f)) * 0.3f
                if (score > bestSatScore && hsv[2] > 0.2f) {
                    bestSatScore = score
                    hsv[1] = hsv[1].coerceAtLeast(0.55f)
                    hsv[2] = hsv[2].coerceIn(0.65f, 0.95f)
                    vibrantColor = android.graphics.Color.HSVToColor(hsv)
                }
            }
        }
        if (scaled != bitmap) scaled.recycle()
        val avgColor = if (count > 0) {
            android.graphics.Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        } else vibrantColor
        return Pair(Color(vibrantColor), Color(avgColor))
    }
}
