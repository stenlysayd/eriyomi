package tachiyomi.domain.history.interactor

import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class GetNextChaptersTest {
    private val chapters = (1L..5L).map { Chapter.create().copy(id = it, read = it == 2L || it == 4L) }

    @Test
    fun completedAnchorSkipsOlderGaps() {
        check(chaptersFrom(chapters, 2, true).map { it.id } == listOf(3L, 5L))
        check(chaptersFrom(chapters, 2, false) == chapters.drop(2))
    }

    @Test
    fun unfinishedAnchorResumesAtCurrentChapter() {
        check(chaptersFrom(chapters, 3, true).map { it.id } == listOf(3L, 5L))
        check(chaptersFrom(chapters, 3, false) == chapters.drop(2))
    }

    @Test
    fun missingAnchorKeepsFirstChapter() {
        check(chaptersFrom(chapters, 99, false) == chapters)
        check(chaptersFrom(emptyList(), 99, true).isEmpty())
    }
}
