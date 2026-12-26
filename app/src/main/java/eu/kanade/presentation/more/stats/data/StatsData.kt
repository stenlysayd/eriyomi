package eu.kanade.presentation.more.stats.data

sealed interface StatsData {

    data class Overview(
        val libraryMangaCount: Int,
        val completedMangaCount: Int,
        val totalReadDuration: Long,
    ) : StatsData

    data class Titles(
        val globalUpdateItemCount: Int,
        val startedMangaCount: Int,
        val localMangaCount: Int,
    ) : StatsData

    data class Chapters(
        val totalChapterCount: Int,
        val readChapterCount: Int,
        val downloadCount: Int,
    ) : StatsData

    data class Trackers(
        val trackedTitleCount: Int,
        val meanScore: Double,
        val trackerCount: Int,
    ) : StatsData

    data class DailyReadActivity(
        val dateEpochDay: Long,
        val dateLabel: String,
        val chaptersReadCount: Int,
        val readDurationMillis: Long,
        val intensityLevel: Int,
    )

    data class StreakAndHeatmap(
        val currentStreakDays: Int,
        val bestStreakDays: Int,
        val activeDaysCount: Int,
        val chaptersReadLast84Days: Int,
        val dailyActivities: List<DailyReadActivity>,
    ) : StatsData
}
