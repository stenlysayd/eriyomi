package tachiyomi.data.source

import androidx.paging.PagingState
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mihon.domain.manga.model.toDomainManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.repository.SourcePagingSource

class SourceSearchPagingSource(
    source: suspend () -> Source,
    private val query: String,
    private val filters: FilterList,
    networkToLocalManga: NetworkToLocalManga,
) : BaseSourcePagingSource(source, networkToLocalManga) {
    override suspend fun requestNextPage(source: Source, currentPage: Int): MangasPage {
        return source.getSearchManga(currentPage, query, filters)
    }
}

class SourcePopularPagingSource(
    source: suspend () -> Source,
    networkToLocalManga: NetworkToLocalManga,
) : BaseSourcePagingSource(source, networkToLocalManga) {
    override suspend fun requestNextPage(source: Source, currentPage: Int): MangasPage {
        return source.getPopularManga(currentPage)
    }
}

class SourceLatestPagingSource(
    source: suspend () -> Source,
    networkToLocalManga: NetworkToLocalManga,
) : BaseSourcePagingSource(source, networkToLocalManga) {
    override suspend fun requestNextPage(source: Source, currentPage: Int): MangasPage {
        return source.getLatestUpdates(currentPage)
    }
}

abstract class BaseSourcePagingSource(
    private val source: suspend () -> Source,
    private val networkToLocalManga: NetworkToLocalManga,
) : SourcePagingSource() {

    private val seenManga = hashSetOf<String>()

    abstract suspend fun requestNextPage(source: Source, currentPage: Int): MangasPage

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, Manga> {
        val page = params.key ?: 1

        return try {
            val source = source()
            // Some catalogues repeat a page before returning new titles.
            // Bound the requests for sources that never signal the end.
            for (offset in 0..3) {
                val current = page + offset
                val response = withContext(Dispatchers.IO) { requestNextPage(source, current.toInt()) }
                if (response.mangas.isEmpty()) {
                    if (current == 1L) throw NoResultsException()
                    break
                }
                val fresh = response.mangas.distinctBy { it.url }.filterNot { it.url in seenManga }
                if (fresh.isNotEmpty()) {
                    val manga = networkToLocalManga(fresh.map { it.toDomainManga(source.id) })
                    seenManga.addAll(manga.map { it.url })
                    return LoadResult.Page(
                        data = manga,
                        prevKey = null,
                        nextKey = if (response.hasNextPage) current + 1 else null,
                    )
                }
                if (!response.hasNextPage) break
            }
            LoadResult.Page(data = emptyList(), prevKey = null, nextKey = null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    // This forward-only source has no prepend key to recover earlier pages.
    override fun getRefreshKey(state: PagingState<Long, Manga>): Long? = null
}

class NoResultsException : Exception()
