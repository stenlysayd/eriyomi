package eu.kanade.domain.track.interactor

import android.content.Context
import dev.zacsweers.metro.Inject
import eu.kanade.domain.track.model.toDbTrack
import eu.kanade.domain.track.model.toDomainTrack
import eu.kanade.domain.track.service.DelayedTrackingUpdateWorker
import eu.kanade.domain.track.store.DelayedTrackingStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.withLock
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.track.interactor.GetTracks
import tachiyomi.domain.track.interactor.UpsertTrack

@Inject
class TrackChapter(
    private val getTracks: GetTracks,
    private val trackerManager: TrackerManager,
    private val upsertTrack: UpsertTrack,
    private val delayedTrackingStore: DelayedTrackingStore,
) {

    suspend fun await(
        context: Context,
        mangaId: Long,
        chapterNumber: Double,
        setupJobOnFailure: Boolean = true,
        only: Long? = null,
        direction: String? = null,
    ) {
        coroutineScope {
            val tracks = getTracks.await(mangaId)
            if (tracks.isEmpty()) return@coroutineScope

            tracks.mapNotNull { track ->
                if (only != null && only != track.id) return@mapNotNull null
                val service = trackerManager.get(track.trackerId)
                if (service == null || !service.isLoggedIn ||
                    (only == null && chapterNumber <= track.lastChapterRead)
                ) {
                    return@mapNotNull null
                }

                async {
                    runCatching {
                        lock.withLock {
                            fun fingerprint() = java.security.MessageDigest.getInstance("SHA-256")
                                .digest("${service.id}|${service.getUsername()}|${track.remoteId}".toByteArray())
                                .joinToString("") { "%02x".format(it) }
                            val owner = fingerprint()
                            val queued = delayedTrackingStore.getItems().find { it.trackId == track.id }
                            if (only != null && queued == null) return@withLock
                            if (queued != null && queued.account != owner) return@withLock
                            if (queued?.remote != null && direction == null) {
                                // Keep the latest local progress while waiting for a conflict decision.
                                delayedTrackingStore.add(track.id, chapterNumber, owner, queued.remote.toDouble())
                                return@withLock
                            }
                            val target = maxOf(chapterNumber, queued?.lastChapterRead?.toDouble() ?: 0.0)
                            try {
                                val remote = service.refresh(track.toDbTrack()).toDomainTrack(idRequired = true)!!
                                if (!service.isLoggedIn || fingerprint() != owner) return@withLock
                                if (only != null && queued !in delayedTrackingStore.getItems()) return@withLock
                                if (direction == "local" && queued?.remote != remote.lastChapterRead.toFloat()) {
                                    // The server changed again after the conflict was shown.
                                    delayedTrackingStore.add(track.id, target, owner, remote.lastChapterRead)
                                    return@withLock
                                }
                                if (remote.lastChapterRead != target && direction == null &&
                                    (
                                        remote.lastChapterRead != track.lastChapterRead ||
                                            remote.status == service.getRereadingStatus()
                                        )
                                ) {
                                    delayedTrackingStore.add(track.id, target, owner, remote.lastChapterRead)
                                    return@withLock
                                }
                                val updated = if (direction == "remote" || remote.lastChapterRead == target) {
                                    remote
                                } else {
                                    val local = remote.copy(lastChapterRead = target)
                                    service.update(local.toDbTrack(), true).toDomainTrack() ?: local
                                }
                                upsertTrack.await(updated)
                                check(getTracks.awaitOne(track.id)?.lastChapterRead == updated.lastChapterRead)
                                delayedTrackingStore.remove(track.id)
                            } catch (e: Exception) {
                                if (e is kotlinx.coroutines.CancellationException) throw e
                                if (only != null && queued !in delayedTrackingStore.getItems()) return@withLock
                                delayedTrackingStore.add(track.id, target, owner)
                                if (setupJobOnFailure) DelayedTrackingUpdateWorker.setupTask(context)
                                throw e
                            }
                        }
                    }
                }
            }
                .awaitAll()
                .mapNotNull { it.exceptionOrNull() }
                .forEach { logcat(LogPriority.WARN, it) }
        }
    }
    private companion object {
        val lock = kotlinx.coroutines.sync.Mutex()
    }
}
