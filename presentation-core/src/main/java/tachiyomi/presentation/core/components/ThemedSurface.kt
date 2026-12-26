package tachiyomi.presentation.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.SurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

/**
 * Multi-paradigm surface modifier that renders the exact shadow, refraction, bevel,
 * inner clay highlight, or hard offset border for all 11 [UiStyle] paradigms.
 */
@Composable
fun Modifier.themedSurface(
    tokens: SurfaceStyleTokens = LocalSurfaceStyleTokens.current,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    cornerRadiusOverride: Dp? = null,
): Modifier {
    val primaryColor = MaterialTheme.colorScheme.primary
    val radiusDp = cornerRadiusOverride ?: tokens.cornerRadius

    return when (tokens.uiStyle) {
        UiStyle.NEOBRUTALISM -> {
            val offsetDp = tokens.shadowOffset.coerceAtLeast(2.dp)
            val borderDp = tokens.borderWidth.coerceAtLeast(2.dp)
            this
                .padding(end = offsetDp, bottom = offsetDp)
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val offsetPx = offsetDp.toPx()
                    val strokePx = borderDp.toPx()
                    // 1. Hard offset shadow (zero blur)
                    drawRoundRect(
                        color = tokens.borderColor,
                        topLeft = Offset(offsetPx, offsetPx),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // 2. Solid surface fill
                    drawRoundRect(
                        color = containerColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // 3. Crisp ink border
                    drawRoundRect(
                        color = tokens.borderColor,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
        }

        UiStyle.GLASSMORPHISM -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val strokePx = tokens.borderWidth.coerceAtLeast(1.dp).toPx()
                    // Soft ambient drop shadow
                    drawRoundRect(
                        color = tokens.shadowDarkColor.copy(alpha = if (tokens.isDark) 0.35f else 0.10f),
                        topLeft = Offset(0f, 4.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // Frosted translucent surface
                    drawRoundRect(
                        color = containerColor.copy(alpha = tokens.surfaceAlpha.coerceIn(0.45f, 0.88f)),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // Diagonal specular glass highlight border
                    val specularBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.32f else 0.75f),
                            primaryColor.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    drawRoundRect(
                        brush = specularBrush,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .clip(shape)
        }

        UiStyle.NEUMORPHISM -> {
            val offsetDp = tokens.shadowOffset.coerceIn(3.dp, 8.dp)
            this
                .padding(offsetDp)
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val offsetPx = offsetDp.toPx()
                    // 1. Top-left light extruded shadow
                    drawRoundRect(
                        color = tokens.shadowLightColor.copy(alpha = if (tokens.isDark) 0.35f else 0.78f),
                        topLeft = Offset(-offsetPx * 0.65f, -offsetPx * 0.65f),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // 2. Bottom-right dark extruded shadow
                    drawRoundRect(
                        color = tokens.shadowDarkColor.copy(alpha = if (tokens.isDark) 0.58f else 0.38f),
                        topLeft = Offset(offsetPx * 0.75f, offsetPx * 0.75f),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // 3. Soft UI surface fill
                    drawRoundRect(
                        color = containerColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                }
                .clip(RoundedCornerShape(radiusDp))
        }

        UiStyle.MINIMALISM -> {
            this.drawBehind {
                val strokePx = tokens.borderWidth.coerceAtLeast(0.5.dp).toPx()
                // Hairline top structural divider, zero box clutter
                drawLine(
                    color = tokens.borderColor.copy(alpha = 0.45f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = strokePx,
                )
            }
        }

        UiStyle.BENTO_GRID -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val strokePx = tokens.borderWidth.coerceAtLeast(1.dp).toPx()
                    drawRoundRect(
                        color = containerColor,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    drawRoundRect(
                        color = tokens.borderColor.copy(alpha = if (tokens.isDark) 0.45f else 0.35f),
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .clip(shape)
        }

        UiStyle.MATERIAL_YOU -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .clip(shape)
                .background(containerColor, shape)
        }

        UiStyle.OLED_DARK -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val strokePx = tokens.borderWidth.coerceAtLeast(1.dp).toPx()
                    drawRoundRect(
                        color = containerColor,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    drawRoundRect(
                        color = tokens.borderColor.copy(alpha = 0.75f),
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .clip(shape)
        }

        UiStyle.AURORA_MESH -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val strokePx = tokens.borderWidth.coerceAtLeast(1.dp).toPx()
                    drawRoundRect(
                        color = containerColor.copy(alpha = tokens.surfaceAlpha.coerceIn(0.60f, 0.90f)),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    val auroraBorder = Brush.linearGradient(
                        colors = listOf(
                            tokens.meshColor1.copy(alpha = 0.50f),
                            tokens.meshColor2.copy(alpha = 0.35f),
                            tokens.meshColor3.copy(alpha = 0.50f),
                        ),
                    )
                    drawRoundRect(
                        brush = auroraBorder,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .clip(shape)
        }

        UiStyle.CLAYMORPHISM -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .padding(bottom = 4.dp)
                .drawWithContent {
                    val cornerPx = radiusDp.toPx()
                    // 1. Soft outer clay drop shadow
                    drawRoundRect(
                        color = tokens.shadowDarkColor.copy(alpha = if (tokens.isDark) 0.50f else 0.32f),
                        topLeft = Offset(2.dp.toPx(), 5.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // 2. Matte clay body fill
                    drawRoundRect(
                        color = containerColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    val clip = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(Offset.Zero, size),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                            ),
                        )
                    }
                    clipPath(clip) {
                        this@drawWithContent.drawContent()
                        // 3. Inner top-left puffy highlight
                        val innerStroke = 4.dp.toPx()
                        drawRoundRect(
                            color = tokens.shadowLightColor.copy(alpha = if (tokens.isDark) 0.25f else 0.72f),
                            topLeft = Offset(innerStroke / 2f, innerStroke / 2f),
                            size = Size(size.width + innerStroke, size.height + innerStroke),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = innerStroke),
                        )
                        // 4. Inner bottom-right clay shade
                        drawRoundRect(
                            color = tokens.shadowDarkColor.copy(alpha = if (tokens.isDark) 0.45f else 0.35f),
                            topLeft = Offset(-innerStroke, -innerStroke),
                            size = Size(size.width + innerStroke / 2f, size.height + innerStroke / 2f),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = innerStroke * 1.2f),
                        )
                    }
                }
                .clip(shape)
        }

        UiStyle.RETRO_Y2K_PIXEL -> {
            this.drawBehind {
                val bevelPx = tokens.borderWidth.coerceAtLeast(2.dp).toPx()
                // Classic 90s/Y2K stepped pixel bevel box
                drawRect(color = containerColor, size = size)
                // Top & Left highlight bevel
                drawLine(
                    color = tokens.shadowLightColor,
                    start = Offset(0f, bevelPx / 2f),
                    end = Offset(size.width, bevelPx / 2f),
                    strokeWidth = bevelPx,
                )
                drawLine(
                    color = tokens.shadowLightColor,
                    start = Offset(bevelPx / 2f, 0f),
                    end = Offset(bevelPx / 2f, size.height),
                    strokeWidth = bevelPx,
                )
                // Bottom & Right dark bevel
                drawLine(
                    color = tokens.borderColor,
                    start = Offset(0f, size.height - bevelPx / 2f),
                    end = Offset(size.width, size.height - bevelPx / 2f),
                    strokeWidth = bevelPx,
                )
                drawLine(
                    color = tokens.borderColor,
                    start = Offset(size.width - bevelPx / 2f, 0f),
                    end = Offset(size.width - bevelPx / 2f, size.height),
                    strokeWidth = bevelPx,
                )
            }
        }

        UiStyle.LIQUID_GLASS -> {
            val shape = RoundedCornerShape(radiusDp)
            this
                .drawBehind {
                    val cornerPx = radiusDp.toPx()
                    val strokePx = tokens.borderWidth.coerceAtLeast(1.5.dp).toPx()
                    // Caustic bottom lens glow
                    drawRoundRect(
                        color = primaryColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
                        topLeft = Offset(0f, 5.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // Translucent liquid lens fill
                    val lensFill = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.58f),
                            containerColor.copy(alpha = tokens.surfaceAlpha.coerceIn(0.45f, 0.82f)),
                            containerColor.copy(alpha = (tokens.surfaceAlpha + 0.10f).coerceIn(0.55f, 0.90f)),
                        ),
                    )
                    drawRoundRect(
                        brush = lensFill,
                        size = size,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // Sweep refractive specular rim
                    val refractiveRim = Brush.sweepGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.55f else 0.90f),
                            primaryColor.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = if (tokens.isDark) 0.45f else 0.80f),
                            primaryColor.copy(alpha = 0.25f),
                            Color.White.copy(alpha = if (tokens.isDark) 0.55f else 0.90f),
                        ),
                    )
                    drawRoundRect(
                        brush = refractiveRim,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .clip(shape)
        }
    }
}

/**
 * Ambient atmospheric canvas rendered inside [tachiyomi.presentation.core.components.material.Scaffold]
 * when [UiStyle.AURORA_MESH], [UiStyle.GLASSMORPHISM], [UiStyle.LIQUID_GLASS], or [UiStyle.RETRO_Y2K_PIXEL] is active.
 */
@Composable
fun ThemedScaffoldBackdrop(
    tokens: SurfaceStyleTokens = LocalSurfaceStyleTokens.current,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .drawBehind {
                when (tokens.uiStyle) {
                    UiStyle.NEOBRUTALISM -> {
                        // Authentic brutalist halftone / polka dot drafting paper grid
                        val stepPx = 20.dp.toPx()
                        val dotRadiusPx = 1.6.dp.toPx()
                        val dotColor = tokens.borderColor.copy(alpha = if (tokens.isDark) 0.12f else 0.08f)
                        var x = stepPx / 2f
                        while (x < size.width) {
                            var y = stepPx / 2f
                            while (y < size.height) {
                                drawCircle(
                                    color = dotColor,
                                    radius = dotRadiusPx,
                                    center = Offset(x, y),
                                )
                                y += stepPx
                            }
                            x += stepPx
                        }
                    }

                    UiStyle.BENTO_GRID -> {
                        // Blueprint architectural modular grid with hairline lines and intersection crosses
                        val gridStepPx = 32.dp.toPx()
                        val gridLineColor = tokens.borderColor.copy(alpha = if (tokens.isDark) 0.09f else 0.05f)
                        val tickColor = tokens.borderColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)
                        var gx = gridStepPx
                        while (gx < size.width) {
                            drawLine(
                                color = gridLineColor,
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height),
                                strokeWidth = 1f,
                            )
                            gx += gridStepPx
                        }
                        var gy = gridStepPx
                        while (gy < size.height) {
                            drawLine(
                                color = gridLineColor,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1f,
                            )
                            gy += gridStepPx
                        }
                        // Corner tick marks at grid intersections
                        val tickLen = 3.dp.toPx()
                        gx = gridStepPx
                        while (gx < size.width) {
                            gy = gridStepPx
                            while (gy < size.height) {
                                drawLine(tickColor, Offset(gx - tickLen, gy), Offset(gx + tickLen, gy), 1.5f)
                                drawLine(tickColor, Offset(gx, gy - tickLen), Offset(gx, gy + tickLen), 1.5f)
                                gy += gridStepPx
                            }
                            gx += gridStepPx
                        }
                    }

                    UiStyle.CLAYMORPHISM -> {
                        // Soft pastel marshmallow cloud blooms
                        val r1 = size.minDimension * 0.75f
                        val r2 = size.minDimension * 0.70f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.meshColor1.copy(alpha = if (tokens.isDark) 0.22f else 0.28f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.15f, size.height * 0.12f),
                                radius = r1,
                            ),
                            radius = r1,
                            center = Offset(size.width * 0.15f, size.height * 0.12f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.meshColor2.copy(alpha = if (tokens.isDark) 0.20f else 0.25f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.40f),
                                radius = r2,
                            ),
                            radius = r2,
                            center = Offset(size.width * 0.88f, size.height * 0.40f),
                        )
                    }

                    UiStyle.NEUMORPHISM -> {
                        // Sculpted ambient light field: upper-left highlight, bottom-right soft depth
                        val rLight = size.minDimension * 0.90f
                        val rDark = size.minDimension * 0.90f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.shadowLightColor.copy(alpha = if (tokens.isDark) 0.14f else 0.28f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.10f, size.height * 0.05f),
                                radius = rLight,
                            ),
                            radius = rLight,
                            center = Offset(size.width * 0.10f, size.height * 0.05f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.shadowDarkColor.copy(alpha = if (tokens.isDark) 0.25f else 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.90f, size.height * 0.95f),
                                radius = rDark,
                            ),
                            radius = rDark,
                            center = Offset(size.width * 0.90f, size.height * 0.95f),
                        )
                    }

                    UiStyle.AURORA_MESH -> {
                        val r1 = size.minDimension * 0.78f
                        val r2 = size.minDimension * 0.72f
                        val r3 = size.minDimension * 0.82f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.meshColor1.copy(alpha = if (tokens.isDark) 0.36f else 0.42f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.14f),
                                radius = r1,
                            ),
                            radius = r1,
                            center = Offset(size.width * 0.18f, size.height * 0.14f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.meshColor2.copy(alpha = if (tokens.isDark) 0.32f else 0.38f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.32f),
                                radius = r2,
                            ),
                            radius = r2,
                            center = Offset(size.width * 0.85f, size.height * 0.32f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.meshColor3.copy(alpha = if (tokens.isDark) 0.30f else 0.36f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.45f, size.height * 0.82f),
                                radius = r3,
                            ),
                            radius = r3,
                            center = Offset(size.width * 0.45f, size.height * 0.82f),
                        )
                    }

                    UiStyle.GLASSMORPHISM, UiStyle.LIQUID_GLASS -> {
                        val orbRadius = size.minDimension * 0.65f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (tokens.isDark) 0.18f else 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.82f, size.height * 0.15f),
                                radius = orbRadius,
                            ),
                            radius = orbRadius,
                            center = Offset(size.width * 0.82f, size.height * 0.15f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondaryColor.copy(alpha = if (tokens.isDark) 0.15f else 0.12f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.15f, size.height * 0.75f),
                                radius = orbRadius,
                            ),
                            radius = orbRadius,
                            center = Offset(size.width * 0.15f, size.height * 0.75f),
                        )
                    }

                    UiStyle.RETRO_Y2K_PIXEL -> {
                        // Subtle CRT scanline / pixel grid texture
                        val stepPx = 6.dp.toPx().coerceAtLeast(8f)
                        val lineAlpha = if (tokens.isDark) 0.06f else 0.04f
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = tokens.borderColor.copy(alpha = lineAlpha),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f,
                            )
                            y += stepPx
                        }
                    }

                    UiStyle.OLED_DARK -> {
                        // Deep infinite abyss with subtle edge starlight
                        val auraRadius = size.minDimension * 0.60f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.borderColor.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, 0f),
                                radius = auraRadius,
                            ),
                            radius = auraRadius,
                            center = Offset(size.width * 0.5f, 0f),
                        )
                    }

                    else -> Unit
                }
            },
        content = content,
    )
}

/**
 * Divider separating items inside a card or group, styled specifically for each [UiStyle].
 */
@Composable
fun ThemedCardItemDivider(
    tokens: SurfaceStyleTokens = LocalSurfaceStyleTokens.current,
    modifier: Modifier = Modifier,
) {
    when (tokens.uiStyle) {
        UiStyle.NEOBRUTALISM -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 1.5.dp,
                color = tokens.borderColor.copy(alpha = 0.85f),
            )
        }
        UiStyle.RETRO_Y2K_PIXEL -> {
            // Windows 95 classic 2-line chiseled groove (dark top line, light bottom highlight)
            Column(modifier = modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF808080)))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFFFFFFF).copy(alpha = 0.65f)))
            }
        }
        UiStyle.GLASSMORPHISM, UiStyle.LIQUID_GLASS -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 0.5.dp,
                color = tokens.borderColor.copy(alpha = 0.20f),
            )
        }
        UiStyle.BENTO_GRID -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 1.dp,
                color = tokens.borderColor.copy(alpha = 0.12f),
            )
        }
        UiStyle.NEUMORPHISM -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 1.dp,
                color = tokens.shadowDarkColor.copy(alpha = 0.18f),
            )
        }
        UiStyle.OLED_DARK -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 1.dp,
                color = tokens.borderColor.copy(alpha = 0.35f),
            )
        }
        else -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )
        }
    }
}

/**
 * Retro / Y2K Window Header strip rendered on top of cards when [UiStyle.RETRO_Y2K_PIXEL] is active.
 */
@Composable
fun RetroWindowHeaderBar(
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            ),
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.weight(1f),
        )
        // Classic 3 window control squares ([_][□][X])
        repeat(3) {
            Spacer(modifier = Modifier.width(3.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}

/**
 * Container card that automatically adapts to all 11 [UiStyle] paradigms.
 */
@Composable
fun ThemedCardContainer(
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current
    Column(
        modifier = modifier.themedSurface(
            tokens = tokens,
            containerColor = containerColor,
        ),
    ) {
        if (tokens.uiStyle == UiStyle.RETRO_Y2K_PIXEL && !headerTitle.isNullOrBlank()) {
            RetroWindowHeaderBar(title = headerTitle)
            Spacer(modifier = Modifier.height(2.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}
