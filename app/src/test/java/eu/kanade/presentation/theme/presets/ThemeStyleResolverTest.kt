package eu.kanade.presentation.theme.presets

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import eu.kanade.domain.ui.model.CustomThemeConfig
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import tachiyomi.presentation.core.theme.UiStyle

@Execution(ExecutionMode.CONCURRENT)
class ThemeStyleResolverTest {

    @Test
    fun `all 11 UI paradigms have 4 curated presets each (44 total)`() {
        UiStyle.entries.shouldHaveSize(11)
        BuiltInThemePresets.allPresets.shouldHaveSize(44)

        UiStyle.entries.forEach { style ->
            val presets = BuiltInThemePresets.presetsForStyle(style)
            presets.shouldHaveSize(4)
        }
    }

    @Test
    fun `resolver produces valid ColorScheme and SurfaceStyleTokens for all 44 presets in light and dark modes`() {
        BuiltInThemePresets.allPresets.forEach { preset ->
            val (lightScheme, lightTokens) = ThemeStyleResolver.resolve(
                uiStyle = preset.uiStyle,
                presetId = preset.id,
                customConfig = null,
                isDark = false,
                isAmoled = false,
            )
            val (darkScheme, darkTokens) = ThemeStyleResolver.resolve(
                uiStyle = preset.uiStyle,
                presetId = preset.id,
                customConfig = null,
                isDark = true,
                isAmoled = false,
            )

            lightTokens.uiStyle shouldBe preset.uiStyle
            darkTokens.uiStyle shouldBe preset.uiStyle
            lightScheme.primary shouldNotBe Color.Unspecified
            darkScheme.primary shouldNotBe Color.Unspecified

            if (preset.uiStyle == UiStyle.OLED_DARK) {
                darkScheme.background shouldBe Color.Black
            }
        }
    }

    @Test
    fun `custom per-role color overrides and geometry dials apply accurately`() {
        val customPrimary = Color(0xFFE63946)
        val customSecondary = Color(0xFFFFB703)
        val customTertiary = Color(0xFF10B981)
        val customBackground = Color(0xFF101216)
        val customSurface = Color(0xFF1A1D24)
        val customOutline = Color(0xFFF4F4F6)

        val config = CustomThemeConfig(
            id = "custom_neo",
            name = "My Custom Neobrutalism",
            uiStyleName = UiStyle.NEOBRUTALISM.name,
            basePresetId = "neo_bauhaus_sun",
            primaryArgb = customPrimary.toArgb().toLong(),
            secondaryArgb = customSecondary.toArgb().toLong(),
            tertiaryArgb = customTertiary.toArgb().toLong(),
            backgroundArgb = customBackground.toArgb().toLong(),
            surfaceArgb = customSurface.toArgb().toLong(),
            outlineArgb = customOutline.toArgb().toLong(),
            cornerRadiusDp = 8f,
            borderWidthDp = 3f,
            surfaceAlpha = 0.85f,
            shadowOffsetDp = 6f,
            useBentoLibraryLayout = true,
        )

        val (scheme, tokens) = ThemeStyleResolver.resolve(
            uiStyle = UiStyle.NEOBRUTALISM,
            presetId = "neo_bauhaus_sun",
            customConfig = config,
            isDark = true,
            isAmoled = false,
        )

        scheme.primary shouldBe customPrimary
        scheme.secondary shouldBe customSecondary
        scheme.tertiary shouldBe customTertiary
        scheme.background shouldBe customBackground
        scheme.surface shouldBe customSurface
        scheme.outline shouldBe customOutline

        tokens.cornerRadius.value shouldBe 8f
        tokens.borderWidth.value shouldBe 3f
        tokens.surfaceAlpha shouldBe 0.85f
        tokens.shadowOffset.value shouldBe 6f
        tokens.useBentoLibraryLayout shouldBe true

        // Verify JSON round-trip
        val json = CustomThemeConfig.toJson(config)
        val decoded = CustomThemeConfig.fromJson(json)
        decoded shouldBe config
    }

    @Test
    fun `computeStreakAndHeatmap calculates current streak, best streak, and 84-day grid accurately`() {
        val today = java.time.LocalDate.of(2026, 10, 11)
        val zone = java.time.ZoneId.systemDefault()
        fun historyAt(daysAgo: Long, durationMins: Long, id: Long): tachiyomi.domain.history.model.History {
            val epochMillis = today.minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli() + 3600_000L
            return tachiyomi.domain.history.model.History(
                id = id,
                chapterId = id,
                readAt = kotlin.time.Instant.fromEpochMilliseconds(epochMillis),
                readDuration = durationMins * 60_000L,
            )
        }

        val records = listOf(
            // 3-day current streak (today, yesterday, 2 days ago)
            historyAt(0, 25, 1),
            historyAt(0, 15, 2),
            historyAt(1, 30, 3),
            historyAt(2, 10, 4),
            // 4-day older streak (10..13 days ago)
            historyAt(10, 20, 5),
            historyAt(11, 20, 6),
            historyAt(12, 20, 7),
            historyAt(13, 20, 8),
        )

        val result = eu.kanade.tachiyomi.ui.stats.StatsViewModel.computeStreakAndHeatmap(records, today)
        result.currentStreakDays shouldBe 3
        result.bestStreakDays shouldBe 4
        result.activeDaysCount shouldBe 7
        result.chaptersReadLast84Days shouldBe 8
        result.dailyActivities.shouldHaveSize(84)
        result.dailyActivities.last().chaptersReadCount shouldBe 2
    }
}
