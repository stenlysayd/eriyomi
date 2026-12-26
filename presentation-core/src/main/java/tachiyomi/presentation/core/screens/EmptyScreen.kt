package tachiyomi.presentation.core.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import dev.icerock.moko.resources.StringResource
import tachiyomi.presentation.core.components.ActionButton
import tachiyomi.presentation.core.components.ThemedCardContainer
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.themedSurface
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.random.Random

data class EmptyScreenAction(
    val stringRes: StringResource,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun EmptyScreen(
    stringRes: StringResource,
    modifier: Modifier = Modifier,
    actions: List<EmptyScreenAction>? = null,
) {
    EmptyScreen(
        message = stringResource(stringRes),
        modifier = modifier,
        actions = actions,
    )
}

@Composable
fun EmptyScreen(
    message: String,
    modifier: Modifier = Modifier,
    actions: List<EmptyScreenAction>? = null,
) {
    val face = remember { getRandomErrorFace() }
    val tokens = LocalSurfaceStyleTokens.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (tokens.uiStyle == UiStyle.MATERIAL_YOU) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = face,
                    modifier = Modifier.secondaryItemAlpha(),
                    style = MaterialTheme.typography.displayMedium,
                )
            }

            Text(
                text = message,
                modifier = Modifier
                    .paddingFromBaseline(top = 24.dp)
                    .secondaryItemAlpha(),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )

            if (!actions.isNullOrEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(top = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    actions.fastForEach {
                        ActionButton(
                            modifier = Modifier.weight(1f),
                            title = stringResource(it.stringRes),
                            icon = it.icon,
                            onClick = it.onClick,
                        )
                    }
                }
            }
        } else {
            ThemedCardContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                headerTitle = if (tokens.uiStyle == UiStyle.RETRO_Y2K_PIXEL) "SYSTEM ALERT" else null,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .themedSurface(
                                tokens = tokens,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = if (tokens.uiStyle == UiStyle.NEOBRUTALISM) 1.0f else 0.40f,
                                ),
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = face,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = if (tokens.uiStyle ==
                                        UiStyle.NEOBRUTALISM
                                    ) {
                                        FontWeight.Black
                                    } else {
                                        FontWeight.Bold
                                    },
                                    fontFamily = if (tokens.uiStyle ==
                                        UiStyle.RETRO_Y2K_PIXEL
                                    ) {
                                        FontFamily.Monospace
                                    } else {
                                        null
                                    },
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Text(
                        text = message,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        style = when (tokens.uiStyle) {
                            UiStyle.NEOBRUTALISM -> MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 18.sp,
                            )
                            UiStyle.RETRO_Y2K_PIXEL -> MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp,
                            )
                            else -> MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 18.sp,
                            )
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (!actions.isNullOrEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                        ) {
                            actions.fastForEach {
                                ActionButton(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(it.stringRes),
                                    icon = it.icon,
                                    onClick = it.onClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ErrorFaces = listOf(
    "(･o･;)",
    "Σ(ಠ_ಠ)",
    "ಥ_ಥ",
    "(˘･_･˘)",
    "(；￣Д￣)",
    "(･Д･。",
    "(╬ಠ益ಠ)",
    "(╥﹏╥)",
    "(⋟﹏⋞)",
    "Ò︵Ó",
    " ˙ᯅ˙)",
    "(¬_¬)",
)

private fun getRandomErrorFace(): String {
    return ErrorFaces[Random.nextInt(ErrorFaces.size)]
}
