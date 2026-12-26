package tachiyomi.presentation.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Semantic surface & spatial tokens injected via [LocalSurfaceStyleTokens] across all screens.
 */
@Immutable
data class SurfaceStyleTokens(
    val uiStyle: UiStyle = UiStyle.MATERIAL_YOU,
    val presetId: String = "m3_mihon_ocean",
    val isDark: Boolean = false,
    val cornerRadius: Dp = 16.dp,
    val borderWidth: Dp = 0.dp,
    val surfaceAlpha: Float = 1f,
    val shadowOffset: Dp = 2.dp,
    val blurRadius: Dp = 0.dp,
    val borderColor: Color = Color(0xFF757780),
    val shadowLightColor: Color = Color(0xFFFFFFFF),
    val shadowDarkColor: Color = Color(0xFF000000),
    val meshColor1: Color = Color(0xFF0F766E),
    val meshColor2: Color = Color(0xFF1E3A8A),
    val meshColor3: Color = Color(0xFF064E3B),
    val useBentoLibraryLayout: Boolean = false,
)

val LocalSurfaceStyleTokens = staticCompositionLocalOf { SurfaceStyleTokens() }
