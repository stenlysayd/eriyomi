package tachiyomi.domain.history.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.service.getChapterSort
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.manga.interactor.GetManga

@Inject
class GetNextChapters(
    private val getChaptersByMangaId: GetChaptersByMangaId,
    private val getManga: GetManga,
    private val historyRepository: HistoryRepository,
) {

    suspend fun await(onlyUnread: Boolean = true): List<Chapter> {
        val history = historyRepository.getLastHistory() ?: return emptyList()
        return await(history.mangaId, history.chapterId, onlyUnread)
    }

    suspend fun await(mangaId: Long, onlyUnread: Boolean = true): List<Chapter> {
        val manga = getManga.await(mangaId) ?: return emptyList()
        val chapters = getChaptersByMangaId.await(mangaId, applyScanlatorFilter = true)
            .sortedWith(getChapterSort(manga, sortDescending = false))

        return if (onlyUnread) {
            chapters.filterNot { it.read }
        } else {
            chapters
        }
    }

    suspend fun await(
        mangaId: Long,
        fromChapterId: Long,
        onlyUnread: Boolean = true,
    ): List<Chapter> {
        // Locate the history anchor before filtering out completed chapters.
        return chaptersFrom(await(mangaId, onlyUnread = false), fromChapterId, onlyUnread)
    }
}

internal fun chaptersFrom(chapters: List<Chapter>, fromChapterId: Long, onlyUnread: Boolean): List<Chapter> {
    val index = chapters.indexOfFirst { it.id == fromChapterId }
    val start = when {
        index < 0 -> 0
        chapters[index].read -> index + 1
        else -> index
    }
    val remaining = chapters.subList(start, chapters.size)
    return if (onlyUnread) remaining.filterNot { it.read } else remaining
}
