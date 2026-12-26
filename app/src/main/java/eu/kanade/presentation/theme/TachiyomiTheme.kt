package eu.kanade.presentation.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eriyomi.eri
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.CustomThemeConfig
import eu.kanade.presentation.theme.colorscheme.BaseColorScheme
import eu.kanade.presentation.theme.colorscheme.CatppuccinColorScheme
import eu.kanade.presentation.theme.colorscheme.GreenAppleColorScheme
import eu.kanade.presentation.theme.colorscheme.LavenderColorScheme
import eu.kanade.presentation.theme.colorscheme.MidnightDuskColorScheme
import eu.kanade.presentation.theme.colorscheme.MonetColorScheme
import eu.kanade.presentation.theme.colorscheme.MonochromeColorScheme
import eu.kanade.presentation.theme.colorscheme.NordColorScheme
import eu.kanade.presentation.theme.colorscheme.StrawberryColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import eu.kanade.presentation.theme.colorscheme.TakoColorScheme
import eu.kanade.presentation.theme.colorscheme.TealTurqoiseColorScheme
import eu.kanade.presentation.theme.colorscheme.TidalWaveColorScheme
import eu.kanade.presentation.theme.colorscheme.TokyoNightColorScheme
import eu.kanade.presentation.theme.colorscheme.YinYangColorScheme
import eu.kanade.presentation.theme.colorscheme.YotsubaColorScheme
import eu.kanade.presentation.theme.presets.ThemeStyleResolver
import mihon.app.di.appGraph
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.SurfaceStyleTokens
import tachiyomi.presentation.core.theme.ThemeFontFamily
import tachiyomi.presentation.core.theme.UiStyle
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun TachiyomiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val size = context.eri().getInt("text", 100)
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides
            androidx.compose.ui.unit.Density(density.density, density.fontScale * size / 100f),
    ) {
        EriyomiTheme(appTheme, amoled, content)
    }
}

@Composable
private fun EriyomiTheme(appTheme: AppTheme?, amoled: Boolean?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }

    val prefAppTheme by uiPreferences.appTheme.collectAsState()
    val prefAmoled by uiPreferences.themeDarkAmoled.collectAsState()
    val useCustomEngine by uiPreferences.useCustomUiStyleEngine.collectAsState()
    val activeUiStyle by uiPreferences.uiStyle.collectAsState()
    val activePresetId by uiPreferences.activeStylePresetId.collectAsState()
    val customConfigsJson by uiPreferences.customThemeConfigsJson.collectAsState()

    if (appTheme == null && useCustomEngine) {
        val isDark = isSystemInDarkTheme()
        val isAmoled = amoled ?: prefAmoled
        val customConfig = remember(customConfigsJson, activeUiStyle) {
            CustomThemeConfig.mapFromJson(customConfigsJson)[activeUiStyle.name]
        }
        val (colorScheme, surfaceTokens) = remember(
            activeUiStyle,
            activePresetId,
            customConfig,
            isDark,
            isAmoled,
        ) {
            ThemeStyleResolver.resolve(
                uiStyle = activeUiStyle,
                presetId = activePresetId,
                customConfig = customConfig,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        }

        val shapes = remember(surfaceTokens.cornerRadius, activeUiStyle) {
            buildShapesForRadius(surfaceTokens.cornerRadius.value, activeUiStyle)
        }
        val typography = remember(activeUiStyle) {
            buildTypographyForStyle(activeUiStyle)
        }

        CompositionLocalProvider(LocalSurfaceStyleTokens provides surfaceTokens) {
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                shapes = shapes,
                typography = typography,
                content = content,
            )
        }
    } else {
        BaseTachiyomiTheme(
            appTheme = appTheme ?: prefAppTheme,
            isAmoled = amoled ?: prefAmoled,
            content = content,
        )
    }
}

@Composable
fun TachiyomiPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseTachiyomiTheme(appTheme, isAmoled, content)

@Composable
private fun BaseTachiyomiTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val scheme = remember(appTheme, isDark, isAmoled) {
        getThemeColorScheme(
            context = context,
            appTheme = appTheme,
            isDark = isDark,
            isAmoled = isAmoled,
        )
    }
    val defaultTokens = remember(isDark, scheme) {
        SurfaceStyleTokens(
            uiStyle = UiStyle.MATERIAL_YOU,
            isDark = isDark,
            borderColor = scheme.outline,
        )
    }
    CompositionLocalProvider(LocalSurfaceStyleTokens provides defaultTokens) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}

private fun buildShapesForRadius(baseRadiusDp: Float, style: UiStyle): Shapes {
    if (style == UiStyle.RETRO_Y2K_PIXEL) {
        val zero = RoundedCornerShape(0.dp)
        return Shapes(
            extraSmall = zero,
            small = zero,
            medium = zero,
            large = zero,
            extraLarge = zero,
        )
    }
    val xs = (baseRadiusDp * 0.25f).coerceAtLeast(0f).dp
    val sm = (baseRadiusDp * 0.5f).coerceAtLeast(0f).dp
    val md = baseRadiusDp.coerceAtLeast(0f).dp
    val lg = (baseRadiusDp * 1.25f).coerceAtLeast(0f).dp
    val xl = (baseRadiusDp * 1.6f).coerceAtLeast(0f).dp
    return Shapes(
        extraSmall = RoundedCornerShape(xs),
        small = RoundedCornerShape(sm),
        medium = RoundedCornerShape(md),
        large = RoundedCornerShape(lg),
        extraLarge = RoundedCornerShape(xl),
    )
}

private fun buildTypographyForStyle(style: UiStyle): Typography {
    val base = Typography()
    return when (style) {
        UiStyle.RETRO_Y2K_PIXEL -> {
            val mono = FontFamily.Monospace
            Typography(
                displayLarge = base.displayLarge.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                displayMedium = base.displayMedium.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                displaySmall = base.displaySmall.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                headlineLarge = base.headlineLarge.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                headlineMedium = base.headlineMedium.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                headlineSmall = base.headlineSmall.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.25.sp,
                ),
                titleLarge = base.titleLarge.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.25.sp,
                ),
                titleMedium = base.titleMedium.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.25.sp,
                ),
                titleSmall = base.titleSmall.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                ),
                bodyLarge = base.bodyLarge.copy(fontFamily = mono, fontWeight = FontWeight.Normal),
                bodyMedium = base.bodyMedium.copy(fontFamily = mono, fontWeight = FontWeight.Normal),
                bodySmall = base.bodySmall.copy(fontFamily = mono, fontWeight = FontWeight.Normal),
                labelLarge = base.labelLarge.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                labelMedium = base.labelMedium.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                labelSmall = base.labelSmall.copy(
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
            )
        }
        UiStyle.NEOBRUTALISM -> {
            val sans = FontFamily.SansSerif
            Typography(
                displayLarge = base.displayLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp,
                ),
                displayMedium = base.displayMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.75).sp,
                ),
                displaySmall = base.displaySmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                ),
                headlineLarge = base.headlineLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                ),
                headlineMedium = base.headlineMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.25).sp,
                ),
                headlineSmall = base.headlineSmall.copy(fontFamily = sans, fontWeight = FontWeight.ExtraBold),
                titleLarge = base.titleLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                ),
                titleMedium = base.titleMedium.copy(fontFamily = sans, fontWeight = FontWeight.ExtraBold),
                titleSmall = base.titleSmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                bodyLarge = base.bodyLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                bodyMedium = base.bodyMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                bodySmall = base.bodySmall.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                labelLarge = base.labelLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                ),
                labelMedium = base.labelMedium.copy(fontFamily = sans, fontWeight = FontWeight.ExtraBold),
                labelSmall = base.labelSmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
            )
        }
        UiStyle.MINIMALISM -> {
            val sans = FontFamily.SansSerif
            Typography(
                displayLarge = base.displayLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.5.sp,
                ),
                displayMedium = base.displayMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.25.sp,
                ),
                displaySmall = base.displaySmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp,
                ),
                headlineLarge = base.headlineLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.sp,
                ),
                headlineMedium = base.headlineMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.75.sp,
                ),
                headlineSmall = base.headlineSmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                ),
                titleLarge = base.titleLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                ),
                titleMedium = base.titleMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.25.sp,
                ),
                titleSmall = base.titleSmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp,
                ),
                bodyLarge = base.bodyLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.25.sp,
                ),
                bodyMedium = base.bodyMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.2.sp,
                ),
                bodySmall = base.bodySmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.1.sp,
                ),
                labelLarge = base.labelLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.sp,
                ),
                labelMedium = base.labelMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.75.sp,
                ),
                labelSmall = base.labelSmall.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                ),
            )
        }
        UiStyle.CLAYMORPHISM -> {
            val sans = FontFamily.SansSerif
            Typography(
                displayLarge = base.displayLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                displayMedium = base.displayMedium.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                displaySmall = base.displaySmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                headlineLarge = base.headlineLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                headlineMedium = base.headlineMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                headlineSmall = base.headlineSmall.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleLarge = base.titleLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleMedium = base.titleMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleSmall = base.titleSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                bodyLarge = base.bodyLarge.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                bodyMedium = base.bodyMedium.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                bodySmall = base.bodySmall.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                labelLarge = base.labelLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                labelMedium = base.labelMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                labelSmall = base.labelSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
            )
        }
        UiStyle.BENTO_GRID -> {
            val sans = FontFamily.SansSerif
            Typography(
                displayLarge = base.displayLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                displayMedium = base.displayMedium.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                displaySmall = base.displaySmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                headlineLarge = base.headlineLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                headlineMedium = base.headlineMedium.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                headlineSmall = base.headlineSmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                titleLarge = base.titleLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                titleMedium = base.titleMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleSmall = base.titleSmall.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                bodyLarge = base.bodyLarge.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                bodyMedium = base.bodyMedium.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                bodySmall = base.bodySmall.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                labelLarge = base.labelLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
                labelMedium = base.labelMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                labelSmall = base.labelSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
            )
        }
        UiStyle.LIQUID_GLASS, UiStyle.GLASSMORPHISM, UiStyle.AURORA_MESH -> {
            val sans = FontFamily.SansSerif
            Typography(
                displayLarge = base.displayLarge.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                ),
                displayMedium = base.displayMedium.copy(
                    fontFamily = sans,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.25).sp,
                ),
                displaySmall = base.displaySmall.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                headlineLarge = base.headlineLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                headlineMedium = base.headlineMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                headlineSmall = base.headlineSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                titleLarge = base.titleLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleMedium = base.titleMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                titleSmall = base.titleSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                bodyLarge = base.bodyLarge.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                bodyMedium = base.bodyMedium.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                bodySmall = base.bodySmall.copy(fontFamily = sans, fontWeight = FontWeight.Normal),
                labelLarge = base.labelLarge.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
                labelMedium = base.labelMedium.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
                labelSmall = base.labelSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium),
            )
        }
        else -> base
    }
}

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else {
        colorSchemes.getOrDefault(appTheme, TachiyomiColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
        overrideDarkSurfaceContainers = appTheme != AppTheme.MONET,
    )
}

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.DEFAULT to TachiyomiColorScheme,
    AppTheme.CATPPUCCIN to CatppuccinColorScheme,
    AppTheme.TOKYONIGHT to TokyoNightColorScheme,
    AppTheme.GREEN_APPLE to GreenAppleColorScheme,
    AppTheme.LAVENDER to LavenderColorScheme,
    AppTheme.MIDNIGHT_DUSK to MidnightDuskColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.NORD to NordColorScheme,
    AppTheme.STRAWBERRY_DAIQUIRI to StrawberryColorScheme,
    AppTheme.TAKO to TakoColorScheme,
    AppTheme.TEALTURQUOISE to TealTurqoiseColorScheme,
    AppTheme.TIDAL_WAVE to TidalWaveColorScheme,
    AppTheme.YINYANG to YinYangColorScheme,
    AppTheme.YOTSUBA to YotsubaColorScheme,
)
