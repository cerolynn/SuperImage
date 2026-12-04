package com.zhenxiang.superimage.home

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.zhenxiang.realesrgan.UpscalingModel
import org.json.JSONArray
import org.json.JSONObject

data class FeatureCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accentColor: Color,
    val secondaryGlow: Color,
    val defaultModel: UpscalingModel,
    val previewStyle: PreviewStyle,
    val defaultCategories: List<String>
)

enum class PreviewStyle {
    ANIME,
    PHOTO,
    PORTRAIT,
    VECTOR
}

object FeatureHubRepository {
    private const val PREF_NAME = "cerolynn_feature_hub_prefs"
    private const val KEY_CUSTOM_CATEGORIES = "custom_categories"
    private const val KEY_FEATURE_CATEGORIES = "feature_categories_map"

    val defaultCategories = listOf(
        "Semua",
        "Enhancer",
        "Anime & Ilustrasi",
        "Foto & Potret",
        "Vektor & Desain"
    )

    val builtInFeatures = listOf(
        FeatureCardItem(
            id = "anime_hd",
            title = "Peningkatan Anime & Ilustrasi",
            subtitle = "Pertajam garis line-art, karakter anime, stiker, dan karya ilustrasi digital tanpa pecah.",
            badge = "Anime 4x",
            accentColor = Color(0xFF7AA2F7),
            secondaryGlow = Color(0xFFBB9AF7),
            defaultModel = UpscalingModel.X4_PLUS_ANIME,
            previewStyle = PreviewStyle.ANIME,
            defaultCategories = listOf("Enhancer", "Anime & Ilustrasi")
        ),
        FeatureCardItem(
            id = "photo_hd",
            title = "Peningkatan Foto HD",
            subtitle = "Ubah foto buram, wallpaper, dan aset desain menjadi resolusi tinggi hingga 16x lipat.",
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
            subtitle = "Pulihkan detail wajah, tekstur alami, dan ketajaman foto keluarga atau klien.",
            badge = "Potret Pro",
            accentColor = Color(0xFFF472B6),
            secondaryGlow = Color(0xFFC084FC),
            defaultModel = UpscalingModel.X2_PLUS,
            previewStyle = PreviewStyle.PORTRAIT,
            defaultCategories = listOf("Enhancer", "Foto & Potret")
        ),
        FeatureCardItem(
            id = "vector_hd",
            title = "HD Vektor & Logo Bersih",
            subtitle = "Tingkatkan ketajaman logo, tipografi, dan grafik datar sebelum di-trace menjadi vektor.",
            badge = "Desain & Logo",
            accentColor = Color(0xFF34D399),
            secondaryGlow = Color(0xFF60A5FA),
            defaultModel = UpscalingModel.X4_PLUS_ANIME,
            previewStyle = PreviewStyle.VECTOR,
            defaultCategories = listOf("Enhancer", "Vektor & Desain")
        )
    )

    fun loadCategories(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM_CATEGORIES, null) ?: return defaultCategories
        return try {
            val arr = JSONArray(raw)
            val custom = (0 until arr.length()).map { arr.getString(it) }
            (defaultCategories + custom).distinct()
        } catch (_: Exception) {
            defaultCategories
        }
    }

    fun addCategory(context: Context, name: String): List<String> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return loadCategories(context)
        val current = loadCategories(context).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(trimmed)
            val customOnly = current.filterNot { defaultCategories.contains(it) }
            val arr = JSONArray(customOnly)
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_CATEGORIES, arr.toString())
                .apply()
        }
        return current
    }

    fun loadFeatureCategoryMap(context: Context): Map<String, Set<String>> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_FEATURE_CATEGORIES, null)
        val savedMap = mutableMapOf<String, Set<String>>()
        if (raw != null) {
            try {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = obj.getJSONArray(key)
                    savedMap[key] = (0 until arr.length()).map { arr.getString(it) }.toSet()
                }
            } catch (_: Exception) {
            }
        }
        return builtInFeatures.associate { feature ->
            feature.id to (savedMap[feature.id] ?: feature.defaultCategories.toSet())
        }
    }

    fun saveFeatureCategories(context: Context, featureId: String, categories: Set<String>): Map<String, Set<String>> {
        val updated = loadFeatureCategoryMap(context).toMutableMap()
        updated[featureId] = categories
        val obj = JSONObject()
        updated.forEach { (k, v) ->
            obj.put(k, JSONArray(v.toList()))
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FEATURE_CATEGORIES, obj.toString())
            .apply()
        return updated
    }
}
