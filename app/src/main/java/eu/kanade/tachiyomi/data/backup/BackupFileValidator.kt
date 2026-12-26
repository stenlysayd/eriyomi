package eu.kanade.tachiyomi.data.backup

import android.net.Uri
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.manga.interactor.GetFavorites
import tachiyomi.domain.source.service.SourceManager

@Inject
class BackupFileValidator(
    private val sourceManager: SourceManager,
    private val trackerManager: TrackerManager,
    private val favorites: GetFavorites,
    private val backupDecoder: BackupDecoder,
) {

    /**
     * Checks for critical backup file data.
     *
     * @return List of missing sources or missing trackers.
     */
    suspend fun validate(uri: Uri): Results {
        val trackerIds = mutableSetOf<Int>()
        val existing = favorites.await().mapTo(hashSetOf()) { it.source to it.url }
        val rows = mutableListOf<String>()
        val ids = mutableSetOf<Long>()
        var space = 0L
        var conflicts = 0
        // Exercise the domain conversion and keys in isolation before allowing any writes.
        val backup = android.database.sqlite.SQLiteDatabase.create(
            null as android.database.sqlite.SQLiteDatabase.CursorFactory?,
        ).use { scratch ->
            scratch.execSQL("CREATE TABLE preview(src INTEGER, url TEXT, PRIMARY KEY(src,url))")
            backupDecoder.decodeMetadata(uri, BackupManga.serializer()) { manga ->
                val title = manga.getMangaImpl()
                val key = title.source to title.url
                ids.add(title.source)
                scratch.execSQL("INSERT INTO preview VALUES (?,?)", arrayOf<Any>(title.source, title.url))
                manga.chapters.forEach { it.toChapterImpl() }
                manga.history.forEach { it.getHistoryImpl() }
                manga.tracking.forEach { it.getTrackImpl() }
                manga.tracking.mapTo(trackerIds) { it.syncId }
                val status = if (key in existing) {
                    conflicts++
                    "Gabung"
                } else {
                    "Baru"
                }
                space += 4096L + 1024L * manga.chapters.size + 256L * manga.history.size
                rows.add(
                    "$status · ${title.title} · ${manga.chapters.size} bab · ${manga.chapters.count {
                        it.bookmark
                    }} favorit",
                )
            }.backup
        }

        require(
            rows.isNotEmpty() || backup.backupCategories.isNotEmpty() || backup.backupPreferences.isNotEmpty() ||
                backup.backupExtensionStores.isNotEmpty() || backup.backupSourcePreferences.isNotEmpty(),
        ) { "Arsip kosong" }
        val sources = ids.associateWith { it.toString() } + backup.backupSources.associate { it.sourceId to it.name }
        val missingSources = sources
            .filterKeys { sourceManager.get(it) == null }
            .map { (id, name) ->
                // Some backups store the id as the name, and sources without a stub were backed up with no name
                if (name.isBlank() || name.toLongOrNull() != null) {
                    sourceManager.getOrStub(id).toString()
                } else {
                    name
                }
            }
            .distinct()
            .sorted()

        val missingTrackers = trackerIds
            .mapNotNull { id ->
                val service = trackerManager.get(id.toLong())
                if (service == null) "ID $id" else service.name.takeUnless { service.isLoggedIn }
            }
            .sorted()

        return Results(missingSources, missingTrackers, rows, conflicts, space)
    }

    data class Results(
        val missingSources: List<String>,
        val missingTrackers: List<String>,
        val rows: List<String>,
        val conflicts: Int,
        val space: Long,
    )
}
