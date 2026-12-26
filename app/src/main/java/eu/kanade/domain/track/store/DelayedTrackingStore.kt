package eu.kanade.domain.track.store

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

@Inject
@SingleIn(AppScope::class)
class DelayedTrackingStore(context: Context) {

    /**
     * Preference file where queued tracking updates are stored.
     */
    private val preferences by lazy { context.getSharedPreferences("tracking_queue", Context.MODE_PRIVATE) }

    @Synchronized
    fun add(trackId: Long, lastChapterRead: Double, account: String, remote: Double? = null) {
        val key = trackId.toString()
        val prior = preferences.getFloat(key, 0f)
        if (preferences.getString("account.$key", account) != account) return
        preferences.edit {
            putFloat(key, maxOf(prior, lastChapterRead.toFloat()))
            putString("account.$key", account)
            if (remote != null) putFloat("remote.$key", remote.toFloat())
        }
    }

    @Synchronized
    fun remove(trackId: Long) {
        preferences.edit {
            remove(trackId.toString())
            remove("account.$trackId")
            remove("remote.$trackId")
        }
    }

    fun getItems(): List<DelayedTrackingItem> = preferences.all.mapNotNull {
        val id = it.key.toLongOrNull() ?: return@mapNotNull null
        DelayedTrackingItem(
            id,
            it.value as Float,
            preferences.getString("account.$id", "").orEmpty(),
            if (preferences.contains("remote.$id")) preferences.getFloat("remote.$id", 0f) else null,
        )
    }

    data class DelayedTrackingItem(
        val trackId: Long,
        val lastChapterRead: Float,
        val account: String,
        val remote: Float?,
    )
}
