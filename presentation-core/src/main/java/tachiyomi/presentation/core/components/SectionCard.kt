package tachiyomi.presentation.core.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

@Composable
fun LazyItemScope.SectionCard(
    titleRes: StringResource? = null,
    titleText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current
    val resolvedTitle = titleText ?: titleRes?.let { stringResource(it) }

    if (resolvedTitle != null && tokens.uiStyle != UiStyle.RETRO_Y2K_PIXEL) {
        Text(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            text = resolvedTitle,
            style = MaterialTheme.typography.titleSmall,
        )
    }

    if (tokens.uiStyle == UiStyle.MATERIAL_YOU) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 10.dp,
                    vertical = 3.dp,
                ),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                content()
            }
        }
    } else {
        ThemedCardContainer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 10.dp,
                    vertical = 3.dp,
                ),
            headerTitle = resolvedTitle,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentPadding = PaddingValues(12.dp),
            content = content,
        )
    }
}
