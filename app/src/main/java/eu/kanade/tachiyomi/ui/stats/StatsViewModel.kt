package eu.kanade.tachiyomi.ui.stats

import androidx.compose.ui.util.fastDistinctBy
import androidx.compose.ui.util.fastFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.core.util.fastCountNot
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tachiyomi.domain.history.interactor.GetHistory
import tachiyomi.domain.history.interactor.GetTotalReadDuration
import tachiyomi.domain.history.model.History
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_HAS_UNREAD
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_NON_READ
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.track.interactor.GetTracksPerManga
import tachiyomi.domain.track.model.Track
import tachiyomi.source.local.isLocal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class StatsViewModel(
    private val downloadManager: DownloadManager,
    private val getHistory: GetHistory,
    private val getLibraryManga: GetLibraryManga,
    private val getTotalReadDuration: GetTotalReadDuration,
    private val getTracksPerManga: GetTracksPerManga,
    private val preferences: LibraryPreferences,
    private val trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<StatsScreenState>
        field = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)

    private val loggedInTrackers by lazy { trackerManager.loggedInTrackers() }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val libraryManga = getLibraryManga.await()

            val distinctLibraryManga = libraryManga.fastDistinctBy { it.id }

            val mangaTrackMap = getMangaTrackMap(distinctLibraryManga)
            val scoredMangaTrackerMap = getScoredMangaTrackMap(mangaTrackMap)

            val meanScore = getTrackMeanScore(scoredMangaTrackerMap)

            val overviewStatData = StatsData.Overview(
                libraryMangaCount = distinctLibraryManga.size,
                completedMangaCount = distinctLibraryManga.count {
                    it.manga.status.toInt() == SManga.COMPLETED && it.unreadCount == 0L
                },
                totalReadDuration = getTotalReadDuration.await(),
            )

            val allHistoryRecords = buildMap<Long, History> {
                distinctLibraryManga.forEach { manga ->
                    getHistory.await(manga.id).forEach { history ->
                        if (history.readAt != null) {
                            put(history.id, history)
                        }
                    }
                }
                getHistory.subscribe("").firstOrNull()?.forEach { relation ->
                    if (relation.readAt != null && !containsKey(relation.id)) {
                        put(
                            relation.id,
                            History(
                                id = relation.id,
                                chapterId = relation.chapterId,
                                readAt = relation.readAt,
                                readDuration = relation.readDuration,
                            ),
                        )
                    }
                }
            }.values.toList()

            val streakAndHeatmapData = computeStreakAndHeatmap(allHistoryRecords)

            val titlesStatData = StatsData.Titles(
                globalUpdateItemCount = getGlobalUpdateItemCount(libraryManga),
                startedMangaCount = distinctLibraryManga.count { it.hasStarted },
                localMangaCount = distinctLibraryManga.count { it.manga.isLocal() },
            )

            val chaptersStatData = StatsData.Chapters(
                totalChapterCount = distinctLibraryManga.sumOf { it.totalChapters }.toInt(),
                readChapterCount = distinctLibraryManga.sumOf { it.readCount }.toInt(),
                downloadCount = downloadManager.getDownloadCount(),
            )

            val trackersStatData = StatsData.Trackers(
                trackedTitleCount = mangaTrackMap.count { it.value.isNotEmpty() },
                meanScore = meanScore,
                trackerCount = loggedInTrackers.size,
            )

            state.update {
                StatsScreenState.Success(
                    overview = overviewStatData,
                    streakAndHeatmap = streakAndHeatmapData,
                    titles = titlesStatData,
                    chapters = chaptersStatData,
                    trackers = trackersStatData,
                )
            }
        }
    }

    companion object {
        private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

        fun computeStreakAndHeatmap(
            historyRecords: List<History>,
            today: LocalDate = LocalDate.now(),
        ): StatsData.StreakAndHeatmap {
            val zoneId = java.time.ZoneId.systemDefault()
            val byDate: Map<LocalDate, List<History>> = historyRecords
                .filter { it.readAt != null }
                .groupBy {
                    java.time.Instant.ofEpochMilli(it.readAt!!.toEpochMilliseconds())
                        .atZone(zoneId)
                        .toLocalDate()
                }

            val activeDatesSorted: List<LocalDate> = byDate.keys.sorted()
            val activeDateSet: Set<LocalDate> = byDate.keys

            // Compute current streak (ending today or yesterday)
            var currentStreak = 0
            var cursor = if (today in activeDateSet) today else today.minusDays(1)
            while (cursor in activeDateSet) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }

            // Compute best streak across all active dates
            var bestStreak = 0
            var runningStreak = 0
            var prevDate: LocalDate? = null
            for (date in activeDatesSorted) {
                if (prevDate == null || date == prevDate.plusDays(1)) {
                    runningStreak++
                } else if (date != prevDate) {
                    runningStreak = 1
                }
                if (runningStreak > bestStreak) {
                    bestStreak = runningStreak
                }
                prevDate = date
            }

            // Build 84-day (12-week) activity grid ending at `today`
            val startDate = today.minusDays(83)
            var totalChapters84d = 0
            val dailyActivities = (0L until 84L).map { offset ->
                val date = startDate.plusDays(offset)
                val entries = byDate[date].orEmpty()
                val chaptersCount = entries.size
                val durationMillis = entries.sumOf { it.readDuration.coerceAtLeast(0L) }
                totalChapters84d += chaptersCount

                val minutes = durationMillis / 60_000L
                val intensity = when {
                    chaptersCount == 0 && durationMillis <= 0L -> 0
                    chaptersCount >= 10 || minutes >= 60 -> 4
                    chaptersCount >= 5 || minutes >= 30 -> 3
                    chaptersCount >= 2 || minutes >= 12 -> 2
                    else -> 1
                }

                StatsData.DailyReadActivity(
                    dateEpochDay = date.toEpochDay(),
                    dateLabel = date.format(shortDateFormatter),
                    chaptersReadCount = chaptersCount,
                    readDurationMillis = durationMillis,
                    intensityLevel = intensity,
                )
            }

            return StatsData.StreakAndHeatmap(
                currentStreakDays = currentStreak,
                bestStreakDays = bestStreak,
                activeDaysCount = activeDateSet.size,
                chaptersReadLast84Days = totalChapters84d,
                dailyActivities = dailyActivities,
            )
        }
    }

    private fun getGlobalUpdateItemCount(libraryManga: List<LibraryManga>): Int {
        val includedCategories = preferences.updateCategories.get().map { it.toLong() }
        val excludedCategories = preferences.updateCategoriesExclude.get().map { it.toLong() }
        val updateRestrictions = preferences.autoUpdateMangaRestrictions.get()

        return libraryManga.filter {
            val included = includedCategories.isEmpty() || it.categories.intersect(includedCategories).isNotEmpty()
            val excluded = it.categories.intersect(excludedCategories).isNotEmpty()
            included && !excluded
        }
            .fastCountNot {
                (MANGA_NON_COMPLETED in updateRestrictions && it.manga.status.toInt() == SManga.COMPLETED) ||
                    (MANGA_HAS_UNREAD in updateRestrictions && it.unreadCount != 0L) ||
                    (MANGA_NON_READ in updateRestrictions && it.totalChapters > 0 && !it.hasStarted)
            }
    }

    private suspend fun getMangaTrackMap(libraryManga: List<LibraryManga>): Map<Long, List<Track>> {
        val loggedInTrackerIds = loggedInTrackers.map { it.id }.toHashSet()
        if (loggedInTrackerIds.isEmpty()) return emptyMap()

        val tracksPerManga = getTracksPerManga.await()
        return libraryManga.associate { manga ->
            val tracks = tracksPerManga[manga.id].orEmpty()
                .fastFilter { it.trackerId in loggedInTrackerIds }

            manga.id to tracks
        }
    }

    private fun getScoredMangaTrackMap(mangaTrackMap: Map<Long, List<Track>>): Map<Long, List<Track>> {
        return mangaTrackMap.mapNotNull { (mangaId, tracks) ->
            val trackList = tracks.mapNotNull { track ->
                track.takeIf { it.score > 0.0 }
            }
            if (trackList.isEmpty()) return@mapNotNull null
            mangaId to trackList
        }.toMap()
    }

    private fun getTrackMeanScore(scoredMangaTrackMap: Map<Long, List<Track>>): Double {
        return scoredMangaTrackMap
            .map { (_, tracks) ->
                tracks.map(::get10PointScore).average()
            }
            .fastFilter { !it.isNaN() }
            .average()
    }

    private fun get10PointScore(track: Track): Double {
        val service = trackerManager.get(track.trackerId)!!
        return service.get10PointScore(track)
    }
}
