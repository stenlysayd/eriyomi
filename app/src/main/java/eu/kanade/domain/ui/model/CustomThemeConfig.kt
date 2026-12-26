package eu.kanade.domain.ui.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tachiyomi.presentation.core.theme.UiStyle

/**
 * Serializable theme configuration supporting both built-in curated presets for each of the
 * 11 [UiStyle] paradigms and full per-role custom color overrides + geometry adjustments.
 */
@Serializable
data class CustomThemeConfig(
    val id: String = "default",
    val name: String = "Custom Theme",
    val uiStyleName: String = UiStyle.MATERIAL_YOU.name,
    val basePresetId: String = "m3_mihon_ocean",
    val generateFromSeed: Boolean = false,
    val seedColorArgb: Long? = null,
    val paletteStyleName: String = "Expressive",
    // Per-role custom color overrides (ARGB Long, e.g., 0xFF0058CA)
    val primaryArgb: Long? = null,
    val onPrimaryArgb: Long? = null,
    val primaryContainerArgb: Long? = null,
    val onPrimaryContainerArgb: Long? = null,
    val secondaryArgb: Long? = null,
    val onSecondaryArgb: Long? = null,
    val secondaryContainerArgb: Long? = null,
    val onSecondaryContainerArgb: Long? = null,
    val tertiaryArgb: Long? = null,
    val onTertiaryArgb: Long? = null,
    val tertiaryContainerArgb: Long? = null,
    val onTertiaryContainerArgb: Long? = null,
    val backgroundArgb: Long? = null,
    val onBackgroundArgb: Long? = null,
    val surfaceArgb: Long? = null,
    val onSurfaceArgb: Long? = null,
    val surfaceContainerArgb: Long? = null,
    val surfaceContainerHighArgb: Long? = null,
    val outlineArgb: Long? = null,
    // Paradigm-specific tokens (Shadows & Aurora Mesh)
    val shadowLightArgb: Long? = null,
    val shadowDarkArgb: Long? = null,
    val meshColor1Argb: Long? = null,
    val meshColor2Argb: Long? = null,
    val meshColor3Argb: Long? = null,
    // Geometric & optical overrides
    val cornerRadiusDp: Float? = null,
    val borderWidthDp: Float? = null,
    val surfaceAlpha: Float? = null,
    val shadowOffsetDp: Float? = null,
    val blurRadiusDp: Float? = null,
    val useBentoLibraryLayout: Boolean? = null,
) {
    val uiStyle: UiStyle
        get() = runCatching { UiStyle.valueOf(uiStyleName) }.getOrDefault(UiStyle.MATERIAL_YOU)

    fun hasColorOverrides(): Boolean {
        return generateFromSeed ||
            primaryArgb != null ||
            secondaryArgb != null ||
            tertiaryArgb != null ||
            backgroundArgb != null ||
            surfaceArgb != null ||
            surfaceContainerArgb != null ||
            outlineArgb != null ||
            meshColor1Argb != null ||
            meshColor2Argb != null ||
            meshColor3Argb != null
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun toJson(config: CustomThemeConfig): String =
            runCatching { json.encodeToString(serializer(), config) }.getOrDefault("")

        fun fromJson(raw: String): CustomThemeConfig? =
            if (raw.isBlank() || raw.length > 32768) {
                null
            } else {
                runCatching {
                    val parsed = Json.decodeFromString(serializer(), raw)
                    require(raw.contains("uiStyleName") && parsed.uiStyleName in UiStyle.entries.map { it.name })
                    require(parsed.name.length in 1..128 && parsed.id.length <= 128)
                    require(parsed.surfaceAlpha?.let { it in 0f..1f } != false)
                    require(
                        listOfNotNull(
                            parsed.cornerRadiusDp,
                            parsed.borderWidthDp,
                            parsed.shadowOffsetDp,
                            parsed.blurRadiusDp,
                        ).all { it in 0f..128f },
                    )
                    parsed
                }.getOrNull()
            }

        fun mapToJson(map: Map<String, CustomThemeConfig>): String =
            runCatching {
                val list = map.values.toList()
                json.encodeToString(kotlinx.serialization.builtins.ListSerializer(serializer()), list)
            }.getOrDefault("")

        fun mapFromJson(raw: String): Map<String, CustomThemeConfig> {
            if (raw.isBlank()) return emptyMap()
            return runCatching {
                val list = json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(serializer()), raw)
                list.associateBy { it.uiStyleName }
            }.getOrDefault(emptyMap())
        }
    }
}
