package eriyomi

import android.content.Context
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_HAS_UNREAD
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_NON_READ
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_OUTSIDE_RELEASE_PERIOD
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import kotlin.time.Clock

data class UpdatePlan(val ready: List<LibraryManga>, val reasons: Map<Long, String>)

fun Context.planUpdates(libraryManga: List<LibraryManga>, categoryId: Long = -1L): UpdatePlan {
    val context = this
    val libraryPreferences = appGraph.libraryPreferences
    val fetchInterval = appGraph.fetchInterval
    val listToUpdate = if (categoryId != -1L) {
        libraryManga.filter { categoryId in it.categories }
    } else {
        val includedCategories = libraryPreferences.updateCategories.get().map { it.toLong() }
        val excludedCategories = libraryPreferences.updateCategoriesExclude.get().map { it.toLong() }

        libraryManga.filter {
            val included = includedCategories.isEmpty() || it.categories.intersect(includedCategories).isNotEmpty()
            val excluded = it.categories.intersect(excludedCategories).isNotEmpty()
            included && !excluded
        }
    }

    val restrictions = libraryPreferences.autoUpdateMangaRestrictions.get()
    val skippedUpdates = mutableListOf<Pair<Manga, String?>>()
    val timeZone = TimeZone.currentSystemDefault()
    val fetchWindowUpperBound = fetchInterval.getWindow(
        Clock.System.now().toLocalDateTime(timeZone).date,
        timeZone,
    ).endInclusive

    val allowed = listToUpdate
        .filter {
            when {
                it.manga.updateStrategy == UpdateStrategy.ONLY_FETCH_ONCE && it.totalChapters > 0L -> {
                    skippedUpdates.add(
                        it.manga to context.stringResource(MR.strings.skipped_reason_not_always_update),
                    )
                    false
                }

                MANGA_NON_COMPLETED in restrictions && it.manga.status.toInt() == SManga.COMPLETED -> {
                    skippedUpdates.add(it.manga to context.stringResource(MR.strings.skipped_reason_completed))
                    false
                }

                MANGA_HAS_UNREAD in restrictions && it.unreadCount != 0L -> {
                    skippedUpdates.add(it.manga to context.stringResource(MR.strings.skipped_reason_not_caught_up))
                    false
                }

                MANGA_NON_READ in restrictions && it.totalChapters > 0L && !it.hasStarted -> {
                    skippedUpdates.add(it.manga to context.stringResource(MR.strings.skipped_reason_not_started))
                    false
                }

                MANGA_OUTSIDE_RELEASE_PERIOD in restrictions &&
                    it.manga.nextUpdate.let { next -> next != null && next > fetchWindowUpperBound } -> {
                    skippedUpdates.add(
                        it.manga to context.stringResource(MR.strings.skipped_reason_not_in_release_period),
                    )
                    false
                }

                else -> true
            }
        }
        .sortedBy { it.manga.title }

    val reasons = skippedUpdates.associate { it.first.id to it.second.orEmpty() }.toMutableMap()
    val includedIds = listToUpdate.mapTo(hashSetOf()) { it.id }
    libraryManga.filterNot { it.id in includedIds }.forEach { reasons[it.id] = "Kategori dikecualikan" }
    return UpdatePlan(allowed, reasons)
}
