package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Preview
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

@Composable
fun SwitchPreferenceWidget(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean = false,
    onCheckedChanged: (Boolean) -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current
    val switchColors = when (tokens.uiStyle) {
        UiStyle.NEOBRUTALISM -> SwitchDefaults.colors(
            checkedThumbColor = tokens.borderColor,
            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
            checkedBorderColor = tokens.borderColor,
            uncheckedThumbColor = tokens.borderColor.copy(alpha = 0.7f),
            uncheckedTrackColor = MaterialTheme.colorScheme.surface,
            uncheckedBorderColor = tokens.borderColor,
        )
        UiStyle.OLED_DARK -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = Color.Gray,
            uncheckedTrackColor = Color.Black,
            uncheckedBorderColor = tokens.borderColor,
        )
        UiStyle.RETRO_Y2K_PIXEL -> SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.primary,
            checkedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            checkedBorderColor = tokens.borderColor,
            uncheckedThumbColor = tokens.borderColor.copy(alpha = 0.6f),
            uncheckedTrackColor = MaterialTheme.colorScheme.surface,
            uncheckedBorderColor = tokens.borderColor,
        )
        else -> SwitchDefaults.colors()
    }

    TextPreferenceWidget(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = icon,
        widget = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = switchColors,
                modifier = Modifier.padding(start = TrailingWidgetBuffer),
            )
        },
        onPreferenceClick = { onCheckedChanged(!checked) },
    )
}

@PreviewLightDark
@Composable
private fun SwitchPreferenceWidgetPreview() {
    TachiyomiPreviewTheme {
        Surface {
            Column {
                SwitchPreferenceWidget(
                    title = "Text preference with icon",
                    subtitle = "Text preference summary",
                    icon = MaterialSymbols.Rounded.Preview,
                    checked = true,
                    onCheckedChanged = {},
                )
                SwitchPreferenceWidget(
                    title = "Text preference",
                    subtitle = "Text preference summary",
                    checked = false,
                    onCheckedChanged = {},
                )
                SwitchPreferenceWidget(
                    title = "Text preference no summary",
                    checked = false,
                    onCheckedChanged = {},
                )
                SwitchPreferenceWidget(
                    title = "Another text preference no summary",
                    checked = false,
                    onCheckedChanged = {},
                )
            }
        }
    }
}
