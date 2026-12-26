package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.library.LibraryItem
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.presentation.core.theme.LocalSurfaceStyleTokens

@Composable
internal fun LibraryComfortableGrid(
    items: List<LibraryItem>,
    columns: Int,
    contentPadding: PaddingValues,
    selection: Set<Long>,
    onClick: (LibraryManga) -> Unit,
    onLongClick: (LibraryManga) -> Unit,
    onClickContinueReading: ((LibraryManga) -> Unit)?,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    val tokens = LocalSurfaceStyleTokens.current
    val useBentoSpotlight = tokens.useBentoLibraryLayout

    LazyLibraryGrid(
        modifier = Modifier.fillMaxSize(),
        columns = columns,
        contentPadding = contentPadding,
    ) {
        globalSearchItem(searchQuery, onGlobalSearchClicked)

        itemsIndexed(
            items = items,
            key = { _, item -> item.libraryManga.manga.id },
            span = { index, _ ->
                if (useBentoSpotlight && index == 0) {
                    GridItemSpan(maxLineSpan.coerceAtMost(2).coerceAtLeast(1))
                } else {
                    GridItemSpan(1)
                }
            },
            contentType = { index, _ ->
                if (useBentoSpotlight && index == 0) {
                    "library_bento_spotlight_item"
                } else {
                    "library_comfortable_grid_item"
                }
            },
        ) { index, libraryItem ->
            val manga = libraryItem.libraryManga.manga
            val cover = MangaCover(
                mangaId = manga.id,
                sourceId = manga.source,
                isMangaFavorite = manga.favorite,
                url = manga.thumbnailUrl,
                lastModified = manga.coverLastModified,
            )
            val resumeCallback: (() -> Unit)? = if (onClickContinueReading != null && libraryItem.unreadCount > 0) {
                { onClickContinueReading(libraryItem.libraryManga) }
            } else {
                null
            }

            if (useBentoSpotlight && index == 0) {
                MangaBentoSpotlightItem(
                    isSelected = manga.id in selection,
                    title = manga.title,
                    unreadCount = libraryItem.unreadCount,
                    coverData = cover,
                    coverBadgeStart = {
                        DownloadsBadge(count = libraryItem.badges.downloadCount)
                        UnreadBadge(count = libraryItem.badges.unreadCount)
                    },
                    coverBadgeEnd = {
                        LanguageBadge(
                            isLocal = libraryItem.badges.isLocal,
                            sourceLanguage = libraryItem.badges.sourceLanguage,
                        )
                    },
                    onLongClick = { onLongClick(libraryItem.libraryManga) },
                    onClick = { onClick(libraryItem.libraryManga) },
                    onClickContinueReading = resumeCallback,
                )
            } else {
                MangaComfortableGridItem(
                    isSelected = manga.id in selection,
                    title = manga.title,
                    coverData = cover,
                    coverBadgeStart = {
                        DownloadsBadge(count = libraryItem.badges.downloadCount)
                        UnreadBadge(count = libraryItem.badges.unreadCount)
                    },
                    coverBadgeEnd = {
                        LanguageBadge(
                            isLocal = libraryItem.badges.isLocal,
                            sourceLanguage = libraryItem.badges.sourceLanguage,
                        )
                    },
                    onLongClick = { onLongClick(libraryItem.libraryManga) },
                    onClick = { onClick(libraryItem.libraryManga) },
                    onClickContinueReading = resumeCallback,
                )
            }
        }
    }
}
