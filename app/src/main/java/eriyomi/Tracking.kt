package eriyomi

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import mihon.domain.extension.model.ExtensionStore
import tachiyomi.domain.track.model.Track

@Composable
fun TrackPanel() {
    val c = LocalContext.current
    val g = c.appGraph
    val scope = rememberCoroutineScope()
    var queue by remember { mutableStateOf(g.delayed.getItems()) }
    var tracks by remember { mutableStateOf(emptyMap<Long, Track?>()) }
    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(queue) {
        tracks = withContext(Dispatchers.IO) { queue.associate { it.trackId to g.tracks.awaitOne(it.trackId) } }
    }
    LazyColumn {
        items(g.trackerManager.trackers) { Text("${it.name} · " + if (it.isLoggedIn) "Terhubung" else "Perlu login") }
        item {
            Text(
                "Antrean · ${queue.size} · Pergantian akun menahan kiriman. Gunakan server untuk memperbarui tautan saja.",
            )
        }
        item {
            if (message.isNotEmpty()) Text(message)
            if (!sending) Action("Segarkan antrean") { queue = g.delayed.getItems() }
        }
        items(queue, key = { it.trackId }) { pending ->
            val track = tracks[pending.trackId]
            Text(
                "${track?.title.orEmpty()} · ${track?.let {
                    g.trackerManager.get(it.trackerId)?.name
                }} · ${pending.lastChapterRead}",
            )
            if (pending.remote != null) Text("Konflik · server ${pending.remote}")
            if (!sending) {
                Actions {
                    fun send(direction: String?) {
                        if (track == null || sending) return
                        sending = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    g.trackChapter.await(
                                        c,
                                        track.mangaId,
                                        pending.lastChapterRead.toDouble(),
                                        false,
                                        track.id,
                                        direction,
                                    )
                                }
                            } finally {
                                queue = g.delayed.getItems()
                                val remaining = queue.find { it.trackId == pending.trackId }
                                message = when {
                                    remaining == null -> "Sinkronisasi selesai"
                                    remaining.remote != null -> "Periksa kembali progres server"
                                    else -> "Masih dalam antrean. Periksa akun dan koneksi."
                                }
                                sending = false
                            }
                        }
                    }
                    if (track == null) {
                        Text("Tautan belum tersedia")
                    } else if (pending.remote != null) {
                        Action("Gunakan server") { send("remote") }
                        Action("Timpa server") { send("local") }
                    } else {
                        Action("Kirim") { send(null) }
                    }
                    Action("Batal") {
                        g.delayed.remove(pending.trackId)
                        queue = g.delayed.getItems()
                    }
                }
            }
        }
    }
}

@Composable
fun RepoStatus() {
    val g = LocalContext.current.appGraph
    val stores by g.extensionStoreRepository.getAllAsFlow().collectAsState(initial = emptyList<ExtensionStore>())
    Text("Repositori · ${stores.size}")
    val scope = rememberCoroutineScope()
    stores.forEach {
        val store = it
        var status by remember(store.indexUrl) { mutableStateOf("Periksa indeks") }
        Text("${it.name} · ${if (it.isLegacy) "Indeks lama" else "Indeks modern"}")
        Text(it.indexUrl)
        Text(
            "Penerbit · ${it.signingKey.takeUnless { key ->
                key == "NO_SIGNING_KEY" || key.isBlank()
            } ?: "Tidak tersedia"}",
        )
        Action(status) {
            if (status != "Memeriksa…") {
                status = "Memeriksa…"
                scope.launch {
                    status = g.indexService.getExtensions(store).fold(
                        { entries -> "Berhasil · ${entries.size} ekstensi" },
                        { error -> "Gagal · ${error.javaClass.simpleName}" },
                    )
                }
            }
        }
    }
}
