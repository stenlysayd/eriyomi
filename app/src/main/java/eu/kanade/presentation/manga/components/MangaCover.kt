package eu.kanade.presentation.manga.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.tachiyomi.R
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

enum class MangaCover(val ratio: Float) {
    Square(1f / 1f),
    Book(2f / 3f),
    ;

    @Composable
    operator fun invoke(
        data: Any?,
        modifier: Modifier = Modifier,
        contentDescription: String = "",
        shape: Shape = MaterialTheme.shapes.extraSmall,
        onClick: (() -> Unit)? = null,
    ) {
        val tokens = LocalSurfaceStyleTokens.current
        val effectiveShape = when (tokens.uiStyle) {
            UiStyle.RETRO_Y2K_PIXEL -> RectangleShape
            UiStyle.NEOBRUTALISM -> RoundedCornerShape(tokens.cornerRadius.coerceAtMost(4.dp))
            UiStyle.CLAYMORPHISM -> RoundedCornerShape(12.dp)
            UiStyle.LIQUID_GLASS, UiStyle.GLASSMORPHISM -> RoundedCornerShape(8.dp)
            UiStyle.MINIMALISM -> RoundedCornerShape(1.dp)
            UiStyle.BENTO_GRID -> RoundedCornerShape(10.dp)
            else -> shape
        }

        val borderModifier = when (tokens.uiStyle) {
            UiStyle.NEOBRUTALISM -> Modifier.border(1.5.dp, tokens.borderColor, effectiveShape)
            UiStyle.RETRO_Y2K_PIXEL -> Modifier.border(1.dp, tokens.borderColor, effectiveShape)
            UiStyle.LIQUID_GLASS, UiStyle.GLASSMORPHISM -> Modifier.border(
                0.75.dp,
                Color.White.copy(alpha = if (tokens.isDark) 0.35f else 0.65f),
                effectiveShape,
            )
            UiStyle.BENTO_GRID -> Modifier.border(0.75.dp, tokens.borderColor.copy(alpha = 0.35f), effectiveShape)
            UiStyle.OLED_DARK -> Modifier.border(0.75.dp, tokens.borderColor.copy(alpha = 0.6f), effectiveShape)
            else -> Modifier
        }

        AsyncImage(
            model = data,
            placeholder = ColorPainter(CoverPlaceholderColor),
            error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
            contentDescription = contentDescription,
            modifier = modifier
                .aspectRatio(ratio)
                .then(borderModifier)
                .clip(effectiveShape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentScale = ContentScale.Crop,
        )
    }
}

private val CoverPlaceholderColor = Color(0x1F888888)
