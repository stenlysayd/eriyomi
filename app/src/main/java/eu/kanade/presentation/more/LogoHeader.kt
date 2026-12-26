package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import tachiyomi.presentation.core.components.ThemedCardContainer
import tachiyomi.presentation.core.components.themedSurface
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle

@Composable
fun LogoHeader(
    iconPadding: PaddingValues = PaddingValues(),
) {
    val tokens = LocalSurfaceStyleTokens.current

    if (tokens.uiStyle == UiStyle.MATERIAL_YOU) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_mihon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(iconPadding)
                    .size(48.dp),
            )
            HorizontalDivider()
        }
    } else {
        ThemedCardContainer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            headerTitle = if (tokens.uiStyle == UiStyle.RETRO_Y2K_PIXEL) "SYSTEM INFORMATION" else null,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Icon + Title & Subtitle Column
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .themedSurface(
                                tokens = tokens,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = if (tokens.uiStyle == UiStyle.NEOBRUTALISM) 1.0f else 0.40f,
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mihon),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Eriyomi",
                            style = when (tokens.uiStyle) {
                                UiStyle.NEOBRUTALISM -> MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                )
                                UiStyle.RETRO_Y2K_PIXEL -> MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                else -> MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Manga & Webtoon",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right: Compact Paradigm Badge Pill
                val styleBadgeText = when (tokens.uiStyle) {
                    UiStyle.NEOBRUTALISM -> "⬡ NEOBRUTAL"
                    UiStyle.GLASSMORPHISM -> "✦ GLASS"
                    UiStyle.LIQUID_GLASS -> "✦ LIQUID"
                    UiStyle.NEUMORPHISM -> "☯ NEUMORPHIC"
                    UiStyle.MINIMALISM -> "— MINIMAL"
                    UiStyle.BENTO_GRID -> "🗂 BENTO"
                    UiStyle.OLED_DARK -> "⬛ OLED"
                    UiStyle.AURORA_MESH -> "🌌 AURORA"
                    UiStyle.CLAYMORPHISM -> "☁ CLAY"
                    UiStyle.RETRO_Y2K_PIXEL -> "💾 Y2K 8-BIT"
                    UiStyle.MATERIAL_YOU -> "M3"
                }

                Box(
                    modifier = Modifier
                        .themedSurface(
                            tokens = tokens,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                                alpha = if (tokens.uiStyle == UiStyle.NEOBRUTALISM) 1.0f else 0.45f,
                            ),
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = styleBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (tokens.uiStyle == UiStyle.RETRO_Y2K_PIXEL) FontFamily.Monospace else null,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}
