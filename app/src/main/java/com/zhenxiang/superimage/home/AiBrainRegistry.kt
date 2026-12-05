package com.zhenxiang.superimage.home

import com.zhenxiang.realesrgan.UpscalingModel

enum class AiEngineType {
    REAL_ESRGAN,
    BG_REMOVER_LOCAL
}

data class AiBrainSpec(
    val id: String,
    val featureId: String,
    val displayName: String,
    val badge: String,
    val scale: Int,
    val engineType: AiEngineType,
    val esrganModel: UpscalingModel? = null,
    val defaultStatusVerb: String = "Mempertajam"
)

object AiBrainRegistry {
    /**
     * PUSAT DAFTAR OTAK AI CEROLYNN AI
     * Untuk menambah model AI offline baru di masa depan, cukup tambahkan 1 entri di list ini.
     */
    val allBrains: List<AiBrainSpec> = listOf(
        AiBrainSpec(
            id = "anime_4x",
            featureId = "anime_hd",
            displayName = "Anime & Ilustrasi 4x",
            badge = "Anime 4x",
            scale = 4,
            engineType = AiEngineType.REAL_ESRGAN,
            esrganModel = UpscalingModel.X4_PLUS_ANIME,
            defaultStatusVerb = "Mempertajam"
        ),
        AiBrainSpec(
            id = "realis_4x",
            featureId = "photo_hd",
            displayName = "Realis HD 4x",
            badge = "Realis 4x",
            scale = 4,
            engineType = AiEngineType.REAL_ESRGAN,
            esrganModel = UpscalingModel.X4_PLUS,
            defaultStatusVerb = "Memulihkan detail"
        ),
        AiBrainSpec(
            id = "portrait_2x",
            featureId = "photo_hd",
            displayName = "Potret Pro 2x (Hemat RAM)",
            badge = "Potret 2x",
            scale = 2,
            engineType = AiEngineType.REAL_ESRGAN,
            esrganModel = UpscalingModel.X2_PLUS,
            defaultStatusVerb = "Menyempurnakan wajah"
        ),
        AiBrainSpec(
            id = "vector_4x",
            featureId = "vector_hd",
            displayName = "Vektor & Logo Tajam 4x",
            badge = "Vektor 4x",
            scale = 4,
            engineType = AiEngineType.REAL_ESRGAN,
            esrganModel = UpscalingModel.X4_PLUS_ANIME,
            defaultStatusVerb = "Menghaluskan vektor"
        ),
        AiBrainSpec(
            id = "bg_remover_offline",
            featureId = "bg_remover",
            displayName = "AI Cutout Lokal v1",
            badge = "Cutout PNG",
            scale = 1,
            engineType = AiEngineType.BG_REMOVER_LOCAL,
            esrganModel = null,
            defaultStatusVerb = "Menghapus latar"
        )
    )

    fun brainsForFeature(featureId: String): List<AiBrainSpec> =
        allBrains.filter { it.featureId == featureId }.ifEmpty { listOf(allBrains.first()) }

    fun findById(id: String): AiBrainSpec =
        allBrains.find { it.id == id } ?: allBrains.first()
}
