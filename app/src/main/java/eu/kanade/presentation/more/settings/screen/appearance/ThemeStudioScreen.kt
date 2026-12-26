package eu.kanade.presentation.more.settings.screen.appearance

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.materialkolor.PaletteStyle
import eu.kanade.domain.ui.model.CustomThemeConfig
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.theme.presets.BuiltInThemePresets
import eu.kanade.presentation.theme.presets.ThemeStylePreset
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.util.system.toast
import mihon.app.di.appGraph
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.ThemedCardContainer
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.themedSurface
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens
import tachiyomi.presentation.core.theme.UiStyle
import tachiyomi.presentation.core.util.collectAsState
import java.util.Locale
import kotlin.math.roundToInt

class ThemeStudioScreen : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val uiPreferences = remember { context.appGraph.uiPreferences }

        val useCustomEngine by uiPreferences.useCustomUiStyleEngine.collectAsState()
        val activeUiStyle by uiPreferences.uiStyle.collectAsState()
        val activePresetId by uiPreferences.activeStylePresetId.collectAsState()
        val customConfigsJson by uiPreferences.customThemeConfigsJson.collectAsState()

        val allCustomConfigs = remember(customConfigsJson) {
            CustomThemeConfig.mapFromJson(customConfigsJson)
        }
        val currentCustomConfig = remember(allCustomConfigs, activeUiStyle, activePresetId) {
            allCustomConfigs[activeUiStyle.name] ?: CustomThemeConfig(
                id = "custom_${activeUiStyle.name.lowercase()}",
                name = "Custom ${activeUiStyle.displayName}",
                uiStyleName = activeUiStyle.name,
                basePresetId = activePresetId,
            )
        }

        var undo by remember { mutableStateOf<Triple<String, UiStyle, String>?>(null) }
        fun saveUndo() {
            undo = Triple(customConfigsJson, activeUiStyle, activePresetId)
        }
        fun updateCurrentConfig(transform: (CustomThemeConfig) -> CustomThemeConfig) {
            uiPreferences.useCustomUiStyleEngine.set(true)
            val updated = transform(currentCustomConfig)
            val newMap = allCustomConfigs.toMutableMap().apply {
                put(activeUiStyle.name, updated)
            }
            saveUndo()
            uiPreferences.customThemeConfigsJson.set(CustomThemeConfig.mapToJson(newMap))
        }

        fun resetCurrentStyleCustomizations() {
            val newMap = allCustomConfigs.toMutableMap().apply {
                remove(activeUiStyle.name)
            }
            saveUndo()
            uiPreferences.customThemeConfigsJson.set(CustomThemeConfig.mapToJson(newMap))
        }

        var editingColorRole by remember { mutableStateOf<EditableColorRole?>(null) }

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = "Theme & UI Studio (11 Styles)",
                    navigateUp = navigator::pop,
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { contentPadding ->
            LazyColumn(
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                // 1. Live Interactive Preview Card
                item {
                    eriyomi.Actions {
                        eriyomi.Action("Reset bentuk") {
                            updateCurrentConfig {
                                it.copy(
                                    cornerRadiusDp = null,
                                    borderWidthDp = null,
                                    surfaceAlpha = null,
                                    shadowOffsetDp = null,
                                    blurRadiusDp = null,
                                    useBentoLibraryLayout = null,
                                )
                            }
                        }
                        eriyomi.Action("Reset gaya ini") { resetCurrentStyleCustomizations() }
                    }
                }
                if (undo != null) {
                    item {
                        OutlinedButton(onClick = {
                            undo?.let {
                                uiPreferences.uiStyle.set(it.second)
                                uiPreferences.activeStylePresetId.set(it.third)
                                uiPreferences.customThemeConfigsJson.set(it.first)
                            }
                            undo = null
                        }) { Text("Urungkan perubahan") }
                    }
                }
                item {
                    LiveThemePreviewShowcase(
                        activeStyle = activeUiStyle,
                        activePresetId = activePresetId,
                        useCustomEngine = useCustomEngine,
                        onEnableCustomEngine = { uiPreferences.useCustomUiStyleEngine.set(it) },
                    )
                }

                // 2. 11 UI Style Paradigm Selector
                item {
                    UiStyleParadigmSelectorSection(
                        selectedStyle = activeUiStyle,
                        onSelectStyle = { newStyle ->
                            uiPreferences.useCustomUiStyleEngine.set(true)
                            uiPreferences.uiStyle.set(newStyle)
                            val defaultPreset = BuiltInThemePresets.presetsForStyle(newStyle).firstOrNull()
                            if (defaultPreset != null) {
                                uiPreferences.activeStylePresetId.set(defaultPreset.id)
                            }
                        },
                    )
                }

                // 3. Curated Presets Carousel for the Active UI Style
                item {
                    val stylePresets = remember(activeUiStyle) {
                        BuiltInThemePresets.presetsForStyle(activeUiStyle)
                    }
                    StylePresetCarouselSection(
                        uiStyle = activeUiStyle,
                        presets = stylePresets,
                        selectedPresetId = activePresetId,
                        onSelectPreset = { preset ->
                            uiPreferences.useCustomUiStyleEngine.set(true)
                            uiPreferences.activeStylePresetId.set(preset.id)
                            // Clear manual color overrides so the chosen preset shines immediately
                            updateCurrentConfig {
                                it.copy(
                                    basePresetId = preset.id,
                                    generateFromSeed = false,
                                    primaryArgb = null,
                                    onPrimaryArgb = null,
                                    primaryContainerArgb = null,
                                    onPrimaryContainerArgb = null,
                                    secondaryArgb = null,
                                    onSecondaryArgb = null,
                                    secondaryContainerArgb = null,
                                    onSecondaryContainerArgb = null,
                                    tertiaryArgb = null,
                                    onTertiaryArgb = null,
                                    tertiaryContainerArgb = null,
                                    onTertiaryContainerArgb = null,
                                    backgroundArgb = null,
                                    onBackgroundArgb = null,
                                    surfaceArgb = null,
                                    onSurfaceArgb = null,
                                    surfaceContainerArgb = null,
                                    surfaceContainerHighArgb = null,
                                    outlineArgb = null,
                                    meshColor1Argb = null,
                                    meshColor2Argb = null,
                                    meshColor3Argb = null,
                                    shadowLightArgb = null,
                                    shadowDarkArgb = null,
                                )
                            }
                        },
                    )
                }

                // 4. Dynamic Seed Generator (MaterialKolor SPEC_2025)
                item {
                    val currentPrimaryArgb = MaterialTheme.colorScheme.primary.toArgb().toLong()
                    SeedPaletteGeneratorSection(
                        config = currentCustomConfig,
                        onToggleSeed = { enabled ->
                            updateCurrentConfig {
                                it.copy(
                                    generateFromSeed = enabled,
                                    seedColorArgb = it.seedColorArgb ?: currentPrimaryArgb,
                                )
                            }
                        },
                        onPickSeedColor = {
                            editingColorRole = EditableColorRole.SEED
                        },
                        onSelectPaletteStyle = { styleName ->
                            updateCurrentConfig {
                                it.copy(
                                    generateFromSeed = true,
                                    paletteStyleName = styleName,
                                )
                            }
                        },
                    )
                }

                // 5. Full Per-Role Custom Color Overrides
                item {
                    PerRoleColorCustomizerSection(
                        activeStyle = activeUiStyle,
                        config = currentCustomConfig,
                        onEditRole = { role -> editingColorRole = role },
                        onResetAllColors = {
                            updateCurrentConfig {
                                it.copy(
                                    generateFromSeed = false,
                                    primaryArgb = null,
                                    onPrimaryArgb = null,
                                    primaryContainerArgb = null,
                                    onPrimaryContainerArgb = null,
                                    secondaryArgb = null,
                                    onSecondaryArgb = null,
                                    secondaryContainerArgb = null,
                                    onSecondaryContainerArgb = null,
                                    tertiaryArgb = null,
                                    onTertiaryArgb = null,
                                    tertiaryContainerArgb = null,
                                    onTertiaryContainerArgb = null,
                                    backgroundArgb = null,
                                    onBackgroundArgb = null,
                                    surfaceArgb = null,
                                    onSurfaceArgb = null,
                                    surfaceContainerArgb = null,
                                    surfaceContainerHighArgb = null,
                                    outlineArgb = null,
                                    meshColor1Argb = null,
                                    meshColor2Argb = null,
                                    meshColor3Argb = null,
                                    shadowLightArgb = null,
                                    shadowDarkArgb = null,
                                    seedColorArgb = null,
                                )
                            }
                        },
                    )
                }

                // 6. Geometric & Optical Physics Dials
                item {
                    GeometricAndOpticalDialsSection(
                        activeStyle = activeUiStyle,
                        config = currentCustomConfig,
                        onUpdateConfig = ::updateCurrentConfig,
                    )
                }

                // 7. JSON Theme Import / Export
                item {
                    ThemeJsonShareSection(
                        config = currentCustomConfig,
                        onExport = {
                            val exported = CustomThemeConfig.toJson(currentCustomConfig)
                            context.getSystemService<ClipboardManager>()?.setPrimaryClip(
                                ClipData.newPlainText("Eriyomi Theme JSON", exported),
                            )
                            context.toast("Theme JSON copied to clipboard!")
                        },
                        onImport = {
                            val clipText = context.getSystemService<ClipboardManager>()
                                ?.primaryClip
                                ?.getItemAt(0)
                                ?.text
                                ?.toString()
                                .orEmpty()
                            val parsed = CustomThemeConfig.fromJson(clipText)
                            if (parsed != null &&
                                BuiltInThemePresets.presetsForStyle(parsed.uiStyle).any {
                                    it.id == parsed.basePresetId
                                }
                            ) {
                                uiPreferences.useCustomUiStyleEngine.set(true)
                                uiPreferences.uiStyle.set(parsed.uiStyle)
                                uiPreferences.activeStylePresetId.set(parsed.basePresetId)
                                val newMap = allCustomConfigs.toMutableMap().apply {
                                    put(parsed.uiStyle.name, parsed)
                                }
                                saveUndo()
                                uiPreferences.customThemeConfigsJson.set(CustomThemeConfig.mapToJson(newMap))
                                context.toast("Imported theme: ${parsed.name}")
                            } else {
                                context.toast("Clipboard does not contain valid Eriyomi Theme JSON")
                            }
                        },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }

        val roleToEdit = editingColorRole
        if (roleToEdit != null) {
            val initialColor = roleToEdit.currentColor(currentCustomConfig)
            ColorRolePickerDialog(
                role = roleToEdit,
                initialColor = initialColor,
                onDismiss = { editingColorRole = null },
                onConfirmColor = { chosenColor ->
                    val argbLong = chosenColor.toArgb().toLong() and 0xFFFFFFFFL
                    updateCurrentConfig { roleToEdit.applyColor(it, argbLong) }
                    editingColorRole = null
                },
                onClearRoleOverride = {
                    updateCurrentConfig { roleToEdit.applyColor(it, null) }
                    editingColorRole = null
                },
            )
        }
    }
}

private enum class EditableColorRole(val label: String, val description: String) {
    SEED("Dynamic Seed Color", "Master seed color used by MaterialKolor to generate all harmonious tones"),
    PRIMARY("Primary Accent", "Buttons, active indicators, selected borders & primary highlights"),
    SECONDARY("Secondary / Unread Badge", "Unread chapter count badge, navigation pill & secondary chips"),
    TERTIARY("Tertiary / Download Badge", "Downloaded chapter badge & complementary status highlights"),
    BACKGROUND("Canvas Background", "Main screen backdrop color behind all content"),
    SURFACE("Card / Surface Fill", "Primary fill color for Manga cards, dialogs & sheets"),
    SURFACE_CONTAINER("Container / NavBar", "Navigation bar, Bento compartments & elevated containers"),
    OUTLINE("Border / Ink / Hard Shadow", "Neobrutalist offset shadow, structural borders & dividers"),
    MESH_1("Aurora Mesh Color #1", "Top-left radial gradient orb for Aurora Mesh backdrop"),
    MESH_2("Aurora Mesh Color #2", "Center-right radial gradient orb for Aurora Mesh backdrop"),
    MESH_3("Aurora Mesh Color #3", "Bottom radial gradient orb for Aurora Mesh backdrop"),
    SHADOW_LIGHT("Top-Left Light Highlight", "Extruded highlight for Neumorphism, Claymorphism & Retro bevels"),
    SHADOW_DARK("Bottom-Right Dark Shadow", "Extruded shade for Neumorphism, Claymorphism & Glass shadows"),
    ;

    @Composable
    fun currentColor(config: CustomThemeConfig): Color {
        val scheme = MaterialTheme.colorScheme
        val tokens = LocalSurfaceStyleTokens.current
        val rawArgb = when (this) {
            SEED -> config.seedColorArgb
            PRIMARY -> config.primaryArgb
            SECONDARY -> config.secondaryArgb
            TERTIARY -> config.tertiaryArgb
            BACKGROUND -> config.backgroundArgb
            SURFACE -> config.surfaceArgb
            SURFACE_CONTAINER -> config.surfaceContainerArgb
            OUTLINE -> config.outlineArgb
            MESH_1 -> config.meshColor1Argb
            MESH_2 -> config.meshColor2Argb
            MESH_3 -> config.meshColor3Argb
            SHADOW_LIGHT -> config.shadowLightArgb
            SHADOW_DARK -> config.shadowDarkArgb
        }
        if (rawArgb != null) return Color(rawArgb.toInt())
        return when (this) {
            SEED, PRIMARY -> scheme.primary
            SECONDARY -> scheme.secondary
            TERTIARY -> scheme.tertiary
            BACKGROUND -> scheme.background
            SURFACE -> scheme.surface
            SURFACE_CONTAINER -> scheme.surfaceContainer
            OUTLINE -> scheme.outline
            MESH_1 -> tokens.meshColor1
            MESH_2 -> tokens.meshColor2
            MESH_3 -> tokens.meshColor3
            SHADOW_LIGHT -> tokens.shadowLightColor
            SHADOW_DARK -> tokens.shadowDarkColor
        }
    }

    fun applyColor(config: CustomThemeConfig, argb: Long?): CustomThemeConfig {
        return when (this) {
            SEED -> config.copy(seedColorArgb = argb, generateFromSeed = argb != null)
            PRIMARY -> config.copy(primaryArgb = argb)
            SECONDARY -> config.copy(secondaryArgb = argb)
            TERTIARY -> config.copy(tertiaryArgb = argb)
            BACKGROUND -> config.copy(backgroundArgb = argb)
            SURFACE -> config.copy(surfaceArgb = argb)
            SURFACE_CONTAINER -> config.copy(surfaceContainerArgb = argb)
            OUTLINE -> config.copy(outlineArgb = argb)
            MESH_1 -> config.copy(meshColor1Argb = argb)
            MESH_2 -> config.copy(meshColor2Argb = argb)
            MESH_3 -> config.copy(meshColor3Argb = argb)
            SHADOW_LIGHT -> config.copy(shadowLightArgb = argb)
            SHADOW_DARK -> config.copy(shadowDarkArgb = argb)
        }
    }
}

@Composable
private fun LiveThemePreviewShowcase(
    activeStyle: UiStyle,
    activePresetId: String,
    useCustomEngine: Boolean,
    onEnableCustomEngine: (Boolean) -> Unit,
) {
    val preset = remember(activePresetId, activeStyle) {
        BuiltInThemePresets.findPreset(activePresetId, activeStyle)
    }

    ThemedCardContainer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        headerTitle = "LIVE PREVIEW • ${activeStyle.displayName}",
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeStyle.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${preset.name} — ${activeStyle.tagline}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = useCustomEngine,
                onCheckedChange = onEnableCustomEngine,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mini Simulated Bento / Manga Spotlight Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Simulated Manga Cover Card
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(108.dp)
                    .themedSurface(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                    .padding(6.dp),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Pill(
                        text = "12",
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Pill(
                        text = "DL",
                        color = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Text(
                    text = "MANGA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }

            // Simulated Spotlight Info & Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Continue Reading: Ch. 142",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Warna, garis dan permukaan langsung berubah di pratinjau.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = "Primary Accent",
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Pill(
                        text = "Outline",
                        color = MaterialTheme.colorScheme.outline,
                        contentColor = MaterialTheme.colorScheme.surface,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun UiStyleParadigmSelectorSection(
    selectedStyle: UiStyle,
    onSelectStyle: (UiStyle) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = "1. Select UI Architecture (11 Paradigms)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(UiStyle.entries, key = { it.name }) { style ->
                val isSelected = style == selectedStyle
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectStyle(style) },
                    label = {
                        Text(
                            text = "${style.ordinal + 1}. ${style.displayName}",
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun StylePresetCarouselSection(
    uiStyle: UiStyle,
    presets: List<ThemeStylePreset>,
    selectedPresetId: String,
    onSelectPreset: (ThemeStylePreset) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = "2. Curated Color Presets for ${uiStyle.displayName}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(presets, key = { it.id }) { preset ->
                val selected = preset.id == selectedPresetId
                PresetSwatchCard(
                    preset = preset,
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                )
            }
        }
    }
}

@Composable
private fun PresetSwatchCard(
    preset: ThemeStylePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.5.dp else 1.dp

    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorDot(preset.light.primary)
                ColorDot(preset.light.secondary)
                ColorDot(preset.light.tertiary)
                ColorDot(preset.dark.background)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeedPaletteGeneratorSection(
    config: CustomThemeConfig,
    onToggleSeed: (Boolean) -> Unit,
    onPickSeedColor: () -> Unit,
    onSelectPaletteStyle: (String) -> Unit,
) {
    val paletteStyles = remember {
        listOf(
            PaletteStyle.Expressive.name,
            PaletteStyle.TonalSpot.name,
            PaletteStyle.Vibrant.name,
            PaletteStyle.Neutral.name,
            PaletteStyle.Rainbow.name,
            PaletteStyle.FruitSalad.name,
            PaletteStyle.Monochrome.name,
            PaletteStyle.Fidelity.name,
        )
    }

    ThemedCardContainer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        headerTitle = "DYNAMIC SEED GENERATOR",
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "3. Generate Palette from Master Seed Color",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Uses MaterialKolor SPEC_2025 to compute all tonal surfaces from 1 seed color",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = config.generateFromSeed,
                onCheckedChange = onToggleSeed,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val seedColor = EditableColorRole.SEED.currentColor(config)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(seedColor)
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(onClick = onPickSeedColor),
            )
            OutlinedButton(onClick = onPickSeedColor) {
                Text("Pick Seed Color (${seedColor.toHexString()})")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            paletteStyles.forEach { styleName ->
                FilterChip(
                    selected = config.paletteStyleName == styleName,
                    onClick = { onSelectPaletteStyle(styleName) },
                    label = { Text(styleName) },
                )
            }
        }
    }
}

@Composable
private fun PerRoleColorCustomizerSection(
    activeStyle: UiStyle,
    config: CustomThemeConfig,
    onEditRole: (EditableColorRole) -> Unit,
    onResetAllColors: () -> Unit,
) {
    val roles = remember(activeStyle) {
        buildList {
            add(EditableColorRole.PRIMARY)
            add(EditableColorRole.SECONDARY)
            add(EditableColorRole.TERTIARY)
            add(EditableColorRole.BACKGROUND)
            add(EditableColorRole.SURFACE)
            add(EditableColorRole.SURFACE_CONTAINER)
            add(EditableColorRole.OUTLINE)
            if (activeStyle == UiStyle.AURORA_MESH) {
                add(EditableColorRole.MESH_1)
                add(EditableColorRole.MESH_2)
                add(EditableColorRole.MESH_3)
            }
            if (activeStyle in
                setOf(UiStyle.NEUMORPHISM, UiStyle.CLAYMORPHISM, UiStyle.RETRO_Y2K_PIXEL, UiStyle.GLASSMORPHISM)
            ) {
                add(EditableColorRole.SHADOW_LIGHT)
                add(EditableColorRole.SHADOW_DARK)
            }
        }
    }

    ThemedCardContainer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        headerTitle = "CUSTOM COLOR ROLES",
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "4. Full Per-Role Color Customizer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Tap any role below to customize its exact Hex / RGB color",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onResetAllColors) {
                Text("Reset")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        roles.forEachIndexed { index, role ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
            }
            val color = role.currentColor(config)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditRole(role) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = role.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = role.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = color.toHexString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun GeometricAndOpticalDialsSection(
    activeStyle: UiStyle,
    config: CustomThemeConfig,
    onUpdateConfig: ((CustomThemeConfig) -> CustomThemeConfig) -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current

    ThemedCardContainer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        headerTitle = "GEOMETRY & SURFACE PHYSICS",
        contentPadding = PaddingValues(12.dp),
    ) {
        Text(
            text = "5. Surface Geometry & Layout Dials",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Corner Radius Slider
        val cornerVal = config.cornerRadiusDp ?: activeStyle.defaultCornerRadiusDp
        LabeledSlider(
            label = "Corner Radius",
            valueText = "${cornerVal.roundToInt()} dp",
            value = cornerVal,
            valueRange = 0f..36f,
            onValueChange = { newVal ->
                onUpdateConfig { it.copy(cornerRadiusDp = newVal) }
            },
        )

        // Border Width Slider
        val borderVal = config.borderWidthDp ?: activeStyle.defaultBorderWidthDp
        LabeledSlider(
            label = "Border / Bevel Thickness",
            valueText = String.format(Locale.US, "%.1f dp", borderVal),
            value = borderVal,
            valueRange = 0f..5f,
            onValueChange = { newVal ->
                onUpdateConfig { it.copy(borderWidthDp = newVal) }
            },
        )

        // Surface Opacity Slider
        val alphaVal = config.surfaceAlpha ?: activeStyle.defaultSurfaceAlpha
        LabeledSlider(
            label = "Surface / Glass Opacity",
            valueText = "${(alphaVal * 100).roundToInt()}%",
            value = alphaVal,
            valueRange = 0.35f..1f,
            onValueChange = { newVal ->
                onUpdateConfig { it.copy(surfaceAlpha = newVal) }
            },
        )

        // Shadow Offset Slider
        val shadowVal = config.shadowOffsetDp ?: activeStyle.defaultShadowOffsetDp
        LabeledSlider(
            label = "Shadow / Extrusion Offset",
            valueText = "${shadowVal.roundToInt()} dp",
            value = shadowVal,
            valueRange = 0f..10f,
            onValueChange = { newVal ->
                onUpdateConfig { it.copy(shadowOffsetDp = newVal) }
            },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Bento Library Spotlight Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bento Asymmetric Spotlight in Library",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Spans the top active manga across 2 columns as a featured Bento hero card",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = tokens.useBentoLibraryLayout,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(useBentoLibraryLayout = enabled) }
                },
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun ThemeJsonShareSection(
    config: CustomThemeConfig,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    ThemedCardContainer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        headerTitle = "SHARE / BACKUP THEME",
        contentPadding = PaddingValues(12.dp),
    ) {
        Text(
            text = "6. Export or Import Custom Theme JSON",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Share your custom ${config.uiStyle.displayName} palette and geometry settings via clipboard",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onExport,
                modifier = Modifier.weight(1f),
            ) {
                Text("Copy Theme JSON")
            }
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.weight(1f),
            ) {
                Text("Paste & Import")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorRolePickerDialog(
    role: EditableColorRole,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirmColor: (Color) -> Unit,
    onClearRoleOverride: () -> Unit,
) {
    var red by remember(initialColor) { mutableFloatStateOf(initialColor.red * 255f) }
    var green by remember(initialColor) { mutableFloatStateOf(initialColor.green * 255f) }
    var blue by remember(initialColor) { mutableFloatStateOf(initialColor.blue * 255f) }
    val currentColor = Color(
        red = (red.roundToInt().coerceIn(0, 255)) / 255f,
        green = (green.roundToInt().coerceIn(0, 255)) / 255f,
        blue = (blue.roundToInt().coerceIn(0, 255)) / 255f,
        alpha = 1f,
    )
    var hexInput by remember(initialColor) { mutableStateOf(initialColor.toHexString().removePrefix("#")) }

    val curatedSwatches = remember {
        listOf(
            Color(0xFFE63946), Color(0xFFDC2626), Color(0xFFEA580C), Color(0xFFD97706),
            Color(0xFFF59E0B), Color(0xFF65A30D), Color(0xFF16A34A), Color(0xFF059669),
            Color(0xFF0D9488), Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF0058CA),
            Color(0xFF4F46E5), Color(0xFF5E6AD2), Color(0xFFBE185D), Color(0xFFDB2777),
            Color(0xFF000000), Color(0xFF0E0E11), Color(0xFF18181B), Color(0xFF1E293B),
            Color(0xFFE6E9EF), Color(0xFFF4F1EA), Color(0xFFFAFAFA), Color(0xFFFFFFFF),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = role.label, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(currentColor)
                            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                            hexInput = clean
                            if (clean.length == 6) {
                                val rgb = clean.toLongOrNull(16)
                                if (rgb != null) {
                                    red = ((rgb shr 16) and 0xFF).toFloat()
                                    green = ((rgb shr 8) and 0xFF).toFloat()
                                    blue = (rgb and 0xFF).toFloat()
                                }
                            }
                        },
                        label = { Text("Hex (#RRGGBB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                LabeledSlider(
                    label = "Red (R)",
                    valueText = "${red.roundToInt()}",
                    value = red,
                    valueRange = 0f..255f,
                    onValueChange = {
                        red = it
                        hexInput = Color(
                            red = red.roundToInt() / 255f,
                            green = green.roundToInt() / 255f,
                            blue = blue.roundToInt() / 255f,
                        ).toHexString().removePrefix("#")
                    },
                )
                LabeledSlider(
                    label = "Green (G)",
                    valueText = "${green.roundToInt()}",
                    value = green,
                    valueRange = 0f..255f,
                    onValueChange = {
                        green = it
                        hexInput = Color(
                            red = red.roundToInt() / 255f,
                            green = green.roundToInt() / 255f,
                            blue = blue.roundToInt() / 255f,
                        ).toHexString().removePrefix("#")
                    },
                )
                LabeledSlider(
                    label = "Blue (B)",
                    valueText = "${blue.roundToInt()}",
                    value = blue,
                    valueRange = 0f..255f,
                    onValueChange = {
                        blue = it
                        hexInput = Color(
                            red = red.roundToInt() / 255f,
                            green = green.roundToInt() / 255f,
                            blue = blue.roundToInt() / 255f,
                        ).toHexString().removePrefix("#")
                    },
                )

                Text(
                    text = "Quick Anti-Slop Swatches",
                    style = MaterialTheme.typography.labelMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    curatedSwatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable {
                                    red = swatch.red * 255f
                                    green = swatch.green * 255f
                                    blue = swatch.blue * 255f
                                    hexInput = swatch.toHexString().removePrefix("#")
                                },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmColor(currentColor) }) {
                Text("Apply Color")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClearRoleOverride) {
                    Text("Default")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}

private fun Color.toHexString(): String {
    val r = (red * 255).roundToInt().coerceIn(0, 255)
    val g = (green * 255).roundToInt().coerceIn(0, 255)
    val b = (blue * 255).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}
