package eriyomi

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaUpdate
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun CoverAccent(manga: Manga?, content: @Composable () -> Unit) {
    val c = LocalContext.current
    var accent by remember(manga?.id) { mutableStateOf<Color?>(null) }
    if (manga != null && c.eri().getBoolean("accent", false)) {
        LaunchedEffect(manga.thumbnailUrl, manga.coverLastModified) {
            accent = withContext(Dispatchers.IO) {
                val cache = c.appGraph.coverCache
                val file =
                    cache.getCustomCoverFile(manga.id).takeIf { it.exists() } ?: cache.getCoverFile(manga.thumbnailUrl)
                file?.let {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 32 }
                    val bitmap = BitmapFactory.decodeFile(it.path, opts) ?: return@let null
                    val color = Color(bitmap.getPixel(bitmap.width / 2, bitmap.height / 3))
                    bitmap.recycle()
                    color
                }
            }
        }
    }
    val color = accent
    val scheme = MaterialTheme.colorScheme
    if (color == null || (maxOf(color.luminance(), scheme.surface.luminance()) + 0.05f) /
        (minOf(color.luminance(), scheme.surface.luminance()) + 0.05f) < 4.5f
    ) {
        content()
    } else {
        MaterialTheme(
            colorScheme = scheme.copy(
                primary = color,
                onPrimary = if (color.luminance() >=
                    0.18f
                ) {
                    Color.Black
                } else {
                    Color.White
                },
            ),
            content = content,
        )
    }
}

@Composable
fun EditionLink(manga: Manga) {
    val nav = LocalNavigator.currentOrThrow
    TextButton(onClick = { nav.push(Editions(manga.id)) }) { Text("Versi bab · Catatan · Terkait") }
}

class Editions(private val id: Long) : Screen() {
    @Composable
    override fun Content() {
        val nav = LocalNavigator.currentOrThrow
        val available by LocalContext.current.appGraph.sourceManager.sources.collectAsState(initial = emptyList())
        val online = remember(available) { available.associateBy { it.id } }
        val c = LocalContext.current
        val prefs = c.eri()
        val g = c.appGraph
        val scope = rememberCoroutineScope()
        var main by remember { mutableStateOf<Manga?>(null) }
        var library by remember { mutableStateOf(emptyList<Manga>()) }
        var order by remember {
            mutableStateOf(prefs.getString("ed.$id", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() })
        }
        var chapters by remember { mutableStateOf(emptyList<Chapter>()) }
        var alias by remember { mutableStateOf(prefs.getString("alias.$id", "").orEmpty()) }
        var notes by remember { mutableStateOf("") }
        var group by remember { mutableStateOf(prefs.getString("group.$id", "").orEmpty()) }
        var all by remember { mutableStateOf(false) }
        var hide by remember { mutableStateOf(prefs.getBoolean("hide.$id", false)) }
        var query by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("") }
        LaunchedEffect(id) {
            withContext(Dispatchers.IO) {
                library = g.getFavorites.await()
                main = g.getTitle.await(id)
                notes = main?.notes.orEmpty()
                if (main == null) status = "Judul sudah tidak tersedia"
            }
        }
        val m = main
        if (m == null) {
            Scaffold(topBar = { AppBar(title = "Versi bab", navigateUp = nav::pop, scrollBehavior = it) }) { padding ->
                if (status.isEmpty()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(padding))
                } else {
                    Text(status, Modifier.padding(padding).padding(16.dp))
                }
            }
            return
        }
        val sources = remember(library, m) { (library + m).associateBy { it.id } }
        val ids = (order + id).distinct().filter { it in sources }
        LaunchedEffect(ids) { chapters = withContext(Dispatchers.IO) { ids.flatMap { g.chapters.await(it) } } }
        val versions = remember(chapters, group, all, ids) {
            chapters.groupBy { ch ->
                if (all) "single-${ch.id}" else ch.editionKey() ?: "single-${ch.id}"
            }.values.map { alternatives ->
                alternatives.sortedWith(
                    compareByDescending<Chapter> { group.isNotEmpty() && it.scanlator == group }
                        .thenBy { ids.indexOf(it.mangaId) },
                ).first() to alternatives.size
            }.sortedByDescending { it.first.chapterNumber }
        }
        fun reorder(next: List<Long>) {
            order = next
            val edit = prefs.edit()
            if (next.size == 1) edit.remove("ed.$id") else edit.putString("ed.$id", next.joinToString(","))
            edit.apply()
        }
        val recommended = remember(library, m, hide) {
            if (hide) {
                emptyList()
            } else {
                library.filter {
                    it.source == m.source && it.id != id &&
                        (
                            (m.author != null && m.author == it.author) ||
                                m.genre.orEmpty().intersect(it.genre.orEmpty().toSet()).size >= 2
                            )
                }.take(8)
            }
        }
        Scaffold(topBar = { AppBar(title = m.title, navigateUp = nav::pop, scrollBehavior = it) }) { padding ->
            LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
                item {
                    Text("Metadata pribadi", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(alias, { alias = it.take(150) }, label = { Text("Alias di Rak Eriyomi") })
                    OutlinedTextField(notes, { notes = it.take(8192) }, label = { Text("Catatan") })
                    Actions {
                        Action("Simpan") {
                            scope.launch {
                                if (g.updateTitle.await(MangaUpdate(id) { this.notes = notes })) {
                                    prefs.edit().putString("alias.$id", alias.trim().ifBlank { null }).apply()
                                    status = "Disimpan"
                                } else {
                                    status = "Gagal menyimpan"
                                }
                            }
                        }
                        Action("Judul asli") {
                            alias = ""
                            prefs.edit().remove("alias.$id").apply()
                        }
                        Action("Pulihkan sampul") {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    if (g.coverCache.deleteCustomCover(
                                            id,
                                        )
                                    ) {
                                        g.updateTitle.awaitUpdateCoverLastModified(id)
                                    }
                                }
                                status = "Sampul sumber dipilih"
                            }
                        }
                    }
                    Text(status.ifEmpty { "Ubah sampul melalui gambar di halaman detail." })
                    Action("Sembunyikan terkait", hide) {
                        hide = !hide
                        prefs.edit().putBoolean("hide.$id", hide).apply()
                    }
                    if (!hide && online.get(m.source) != null) {
                        Text("Terkait di pustaka · ${online.get(m.source)}")
                        Actions {
                            recommended.forEach { item -> Action(item.title) { nav.push(MangaScreen(item.id)) } }
                        }
                    }
                    Text(
                        "Gabungan virtual · sentuh nama untuk memprioritaskan",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    ids.forEach { other ->
                        val item = sources.getValue(other)
                        Actions {
                            Action("${item.title} · ${online.get(item.source)}", other == ids.first()) {
                                reorder(listOf(other) + (ids - other))
                            }
                            if (other != id) Action("Pisahkan") { reorder(ids - other) }
                        }
                    }
                    OutlinedTextField(query, { query = it }, label = { Text("Cari edisi di pustaka") })
                    if (query.isNotBlank()) {
                        val candidates = library.filter {
                            it.id !in ids && it.title.contains(query.trim(), true)
                        }.take(10)
                        if (candidates.isEmpty()) Text("Tidak ada edisi lain yang cocok")
                        candidates.forEach { other ->
                            Action("+ ${other.title} · ${online.get(other.source)}") {
                                reorder(ids + other.id)
                                query = ""
                            }
                        }
                    }
                    Actions {
                        Action("Semua versi", all) { all = !all }
                        chapters.mapNotNull { it.scanlator }.distinct().sorted().forEach { name ->
                            Action(name, name == group) {
                                group = if (group == name) "" else name
                                prefs.edit().putString("group.$id", group).apply()
                            }
                        }
                    }
                }
                if (versions.isEmpty()) item { Text("Belum ada bab untuk edisi ini") }
                items(versions, { it.first.id }) { (ch, n) ->
                    OutlinedCard(
                        onClick = { c.startActivity(ReaderActivity.newIntent(c, ch.mangaId, ch.id)) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    ) {
                        Text("${ch.name} · ${ch.scanlator.orEmpty()}", Modifier.padding(8.dp))
                        Text("${sources[ch.mangaId]?.let { online.get(it.source) }} · $n versi", Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}
