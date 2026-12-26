package tachiyomi.presentation.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

@Composable
fun BadgeGroup(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraSmall,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current
    val effectiveShape = when (tokens.uiStyle) {
        UiStyle.RETRO_Y2K_PIXEL -> RectangleShape
        UiStyle.NEOBRUTALISM -> RoundedCornerShape(2.dp)
        UiStyle.CLAYMORPHISM -> RoundedCornerShape(12.dp)
        UiStyle.LIQUID_GLASS, UiStyle.GLASSMORPHISM -> RoundedCornerShape(6.dp)
        UiStyle.MINIMALISM -> RectangleShape
        else -> shape
    }
    val borderModifier = when (tokens.uiStyle) {
        UiStyle.NEOBRUTALISM -> Modifier.border(1.5.dp, tokens.borderColor, effectiveShape)
        UiStyle.RETRO_Y2K_PIXEL -> Modifier.border(1.dp, tokens.borderColor, effectiveShape)
        UiStyle.LIQUID_GLASS, UiStyle.GLASSMORPHISM -> Modifier.border(
            0.5.dp,
            tokens.borderColor.copy(alpha = 0.4f),
            effectiveShape,
        )
        else -> Modifier
    }
    Row(
        modifier = modifier
            .then(borderModifier)
            .clip(effectiveShape),
    ) {
        content()
    }
}

@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    textColor: Color = MaterialTheme.colorScheme.onSecondary,
    shape: Shape = RectangleShape,
) {
    val tokens = LocalSurfaceStyleTokens.current
    val textStyle = when (tokens.uiStyle) {
        UiStyle.RETRO_Y2K_PIXEL -> MaterialTheme.typography.bodySmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
        UiStyle.NEOBRUTALISM -> MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.Black,
        )
        else -> MaterialTheme.typography.bodySmall
    }
    Text(
        text = text,
        modifier = modifier
            .clip(shape)
            .background(color)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        color = textColor,
        fontWeight = textStyle.fontWeight ?: FontWeight.Medium,
        maxLines = 1,
        style = textStyle,
    )
}

@Composable
fun Badge(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    iconColor: Color = MaterialTheme.colorScheme.onSecondary,
    shape: Shape = RectangleShape,
) {
    val iconContentPlaceholder = "[icon]"
    val text = buildAnnotatedString {
        appendInlineContent(iconContentPlaceholder)
    }
    val inlineContent = mapOf(
        Pair(
            iconContentPlaceholder,
            InlineTextContent(
                Placeholder(
                    width = MaterialTheme.typography.bodySmall.fontSize,
                    height = MaterialTheme.typography.bodySmall.fontSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) {
                Icon(
                    imageVector = imageVector,
                    tint = iconColor,
                    contentDescription = null,
                )
            },
        ),
    )

    Text(
        text = text,
        inlineContent = inlineContent,
        modifier = modifier
            .clip(shape)
            .background(color)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        color = iconColor,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        style = MaterialTheme.typography.bodySmall,
    )
}
