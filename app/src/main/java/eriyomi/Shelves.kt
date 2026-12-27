package eriyomi

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.data.library.LibraryUpdateWorker
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.service.getChapterSort
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.presentation.core.components.material.Scaffold
import java.text.DateFormat
import java.util.Date

fun Context.eri() = getSharedPreferences("eriyomi", Context.MODE_PRIVATE)
fun date(ms: Long) = if (ms > 0) DateFormat.getDateTimeInstance(3, 3).format(Date(ms)) else "—"

@Composable
fun Actions(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp), content = content)
}

@Composable
fun Action(label: String, selected: Boolean = false, click: () -> Unit) {
    FilterChip(selected, click, { Text(label) })
}

class Shelves(private val start: String = "Rak") : Screen() {
    @Composable
    override fun Content() {
        val c = LocalContext.current
        val graph = c.appGraph
        val nav = LocalNavigator.currentOrThrow
        val available by LocalContext.current.appGraph.sourceManager.sources.collectAsState(initial = emptyList())
        val online = remember(available) { available.associateBy { it.id } }
        val prefs = c.eri()
        val scope = rememberCoroutineScope()
        var tab by rememberSaveable { mutableStateOf(start) }
        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable { mutableStateOf("Semua") }
        var revision by remember { mutableIntStateOf(0) }
        var notice by remember { mutableStateOf("") }
        var excluded by remember { mutableStateOf(emptySet<Long>()) }
        var library by remember { mutableStateOf<List<LibraryManga>?>(null) }
        var counts by remember { mutableStateOf(emptyMap<Long, Int>()) }
        var categories by remember { mutableStateOf(emptyMap<Long, String>()) }
        var plan by remember { mutableStateOf(UpdatePlan(emptyList(), emptyMap())) }
        var offline by remember { mutableStateOf(emptySet<Long>()) }
        val needsLibrary = tab !in listOf("Feed", "Penanda", "Pelacak", "Alat")
        val needsOffline = tab == "Rak" && filter == "Unduhan belum dibaca"
        var scanning by remember { mutableStateOf(false) }
        var failedOnly by rememberSaveable { mutableStateOf(false) }
        suspend fun unreadDownloads(manga: Manga): List<Chapter> {
            val unread = graph.chapters.await(manga.id).filterNot { it.read }
            val downloaded = graph.downloadManager.getDownloadedChapterIds(unread, manga)
            return unread.filter { it.id in downloaded }.sortedWith(getChapterSort(manga, sortDescending = false))
        }
        LaunchedEffect(revision, tab, needsOffline) {
            if (!needsLibrary) return@LaunchedEffect
            scanning = needsOffline
            try {
                withContext(Dispatchers.IO) {
                    val all = graph.library.await()
                    if (tab == "Sesi" || tab == "Sumber") {
                        library = all
                        return@withContext
                    }
                    categories = graph.getCategories.await().associate { it.id to it.name }
                    counts = graph.downloadManager.getDownloadCounts(all.map { it.manga })
                    if (tab == "Pembaruan") plan = c.planUpdates(all)
                    if (needsOffline) {
                        offline = all.filter { (counts[it.id] ?: 0) > 0 && unreadDownloads(it.manga).isNotEmpty() }
                            .mapTo(mutableSetOf()) { it.id }
                    }
                    library = all
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                notice = "Gagal memuat data. Ketuk tab untuk mencoba lagi."
            } finally {
                scanning = false
            }
        }
        fun resume(id: Long? = null) {
            scope.launch {
                val chapter = withContext(Dispatchers.IO) {
                    if (id == null) {
                        graph.nextChapters.await().firstOrNull()
                    } else {
                        val manga = library?.find { it.id == id }?.manga
                        if (needsOffline && manga != null) {
                            unreadDownloads(manga).firstOrNull()
                        } else {
                            graph.nextChapters.await(id).firstOrNull()
                        }
                    }
                }
                if (chapter == null) {
                    notice = "Tidak ada bab berikutnya"
                } else {
                    c.startActivity(ReaderActivity.newIntent(c, chapter.mangaId, chapter.id))
                }
            }
        }
        fun update(retry: Boolean) {
            scope.launch {
                notice = if (plan.ready.none { it.id !in excluded && (!retry || prefs.contains("failed.${it.id}")) }) {
                    "Tidak ada judul yang memenuhi syarat"
                } else if (excluded.size > 1000) {
                    "Maksimal 1.000 pengecualian per proses"
                } else if (LibraryUpdateWorker.startNow(
                        c.workManager,
                        except = excluded.toLongArray(),
                        retry = retry,
                    )
                ) {
                    excluded = emptySet()
                    "Pembaruan dijadwalkan"
                } else {
                    "Pembaruan sedang berjalan"
                }
            }
        }
        val all = library.orEmpty()
        val hidden = remember(all, revision) {
            val combined = all.associate { entry ->
                entry.id to prefs.getString("ed.${entry.id}", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }
            }.filterValues { it.size > 1 }
            combined.flatMap { (parent, children) -> children - parent }.toSet() - combined.keys
        }
        val calendar = tab == "Rak" && filter == "Kalender"
        val shown = remember(all, query, filter, revision, tab, offline, failedOnly) {
            if (!needsLibrary || tab == "Sesi") return@remember emptyList<LibraryManga>()
            all.filter { row ->
                if (tab == "Rak" && filter == "Semua" && query.isBlank() && row.id in hidden) return@filter false
                if (tab == "Pembaruan" && failedOnly && !prefs.contains("failed.${row.id}")) return@filter false
                val m = row.manga
                (
                    m.title.contains(
                        query,
                        true,
                    ) || prefs.getString("alias.${row.id}", "").orEmpty().contains(query, true)
                    ) &&
                    (
                        tab != "Rak" || when (filter) {
                            "Belum tuntas" -> (row.hasStarted || row.lastRead != null) && row.unreadCount > 0
                            "Unduhan belum dibaca" -> row.id in offline
                            "Kalender" -> m.nextUpdate != null
                            else -> true
                        }
                        )
            }.sortedWith(
                compareByDescending<LibraryManga> { prefs.getBoolean("pin.${it.id}", false) }
                    .thenBy { if (calendar) it.manga.nextUpdate else null }.thenBy { it.manga.title },
            )
        }
        Scaffold(topBar = { AppBar(title = "Eriyomi", navigateUp = nav::pop, scrollBehavior = it) }) { padding ->
            Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
                val sections = listOf(
                    "Rak", "Kategori", "Pembaruan", "Sumber", "Feed", "Penanda", "Sesi", "Pelacak", "Alat",
                )
                PrimaryScrollableTabRow(selectedTabIndex = sections.indexOf(tab), edgePadding = 0.dp) {
                    sections.forEach { section ->
                        Tab(
                            selected = tab == section,
                            text = { Text(section) },
                            onClick = {
                                tab = section
                                notice = ""
                                revision++
                            },
                        )
                    }
                }
                if (notice.isNotEmpty()) Text(notice)
                if (needsLibrary && library == null) {
                    if (notice.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
                    return@Column
                }
                when (tab) {
                    "Feed" -> FeedPanel()
                    "Penanda" -> MarksPanel()
                    "Sesi" -> SessionsPanel(all)
                    "Pelacak" -> TrackPanel()
                    "Alat" -> ToolsPanel()
                    else -> {
                        OutlinedTextField(
                            query,
                            { query = it },
                            Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Cari ${shown.size} judul atau alias") },
                        )
                        if (tab == "Rak") {
                            Actions {
                                if (!needsOffline) Action("Lanjut baca") { resume() }
                                listOf("Semua", "Belum tuntas", "Unduhan belum dibaca", "Kalender").forEach {
                                    Action(it, it == filter) { filter = it }
                                }
                                Action("Simpan rak") {
                                    prefs.edit().putStringSet(
                                        "shelves",
                                        prefs.getStringSet("shelves", emptySet()).orEmpty() + "$filter|$query",
                                    ).apply()
                                    revision++
                                }
                            }
                            key(revision) {
                                Actions {
                                    prefs.getStringSet("shelves", emptySet()).orEmpty().sorted().forEach { spec ->
                                        Action(spec.replaceFirst("|", " · ")) {
                                            query = spec.substringAfter("|")
                                            filter = spec.substringBefore("|")
                                        }
                                        Action("Hapus") {
                                            prefs.edit().putStringSet(
                                                "shelves",
                                                prefs.getStringSet("shelves", emptySet()).orEmpty() - spec,
                                            ).apply()
                                            revision++
                                        }
                                    }
                                }
                            }
                        }
                        if (tab == "Pembaruan") {
                            Text(
                                "Seluruh pustaka · ${plan.ready.count {
                                    it.id !in excluded
                                }} siap. Pencarian hanya menyaring tampilan.",
                            )
                            Actions {
                                Action("Jalankan sekali") { update(false) }
                                Action("Ulang yang gagal") { update(true) }
                                Action("Hanya gagal", failedOnly) { failedOnly = !failedOnly }
                                if (excluded.isNotEmpty()) Action("Reset pengecualian") { excluded = emptySet() }
                                Action("Segarkan") { revision++ }
                            }
                        }
                        if (scanning && needsOffline) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            return@Column
                        }
                        if (shown.isEmpty()) {
                            Text(
                                if (all.isEmpty()) {
                                    "Pustaka masih kosong. Tambahkan komik dari Jelajah."
                                } else {
                                    "Tidak ada judul yang cocok."
                                },
                                Modifier.padding(vertical = 16.dp),
                            )
                            if (all.isNotEmpty()) {
                                Action("Tampilkan semua") {
                                    query = ""
                                    if (tab == "Rak") filter = "Semua"
                                    if (tab == "Pembaruan") failedOnly = false
                                }
                            }
                        }
                        @Composable fun row(entry: LibraryManga) {
                            val m = entry.manga
                            val id = entry.id
                            val title = prefs.getString("alias.$id", null) ?: m.title
                            val reason = plan.reasons[id]
                            val fail = prefs.getString("failed.$id", null)
                            ElevatedCard(onClick = {
                                nav.push(MangaScreen(id))
                            }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    val editions = prefs.getString("ed.$id", "").orEmpty().split(",").mapNotNull {
                                        it.toLongOrNull()
                                    }
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    if (editions.size > 1) Text("${editions.size} edisi · Gabungan virtual")
                                    Text("${entry.unreadCount} belum dibaca · ${counts[id] ?: 0} offline")
                                    if (calendar) {
                                        Text("Prediksi · ${date(m.nextUpdate?.toEpochMilliseconds() ?: 0)}")
                                    }
                                    if (tab == "Pembaruan") {
                                        Text(reason ?: if (id in excluded) "Dikecualikan" else "Siap")
                                        if (fail != null) Text("Gagal · $fail")
                                        if (reason == null) {
                                            Action("Lewati sekali", id in excluded) {
                                                excluded = if (id in excluded) excluded - id else excluded + id
                                            }
                                        }
                                    } else {
                                        Actions {
                                            Action("Lanjut") { resume(id) }
                                            Action("Edisi dan catatan") { nav.push(Editions(id)) }
                                            val pinned = prefs.getBoolean("pin.$id", false)
                                            Action("Semat", pinned) {
                                                prefs.edit().putBoolean("pin.$id", !pinned).apply()
                                                revision++
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        key(tab) {
                            val list = androidx.compose.foundation.lazy.rememberLazyListState()
                            val saved = remember(revision) { prefs.all }
                            LazyColumn(state = list) {
                                if (tab == "Sumber") {
                                    shown.groupBy { it.manga.source }.forEach { (id, group) ->
                                        item {
                                            val src = online.get(id)
                                            Text(
                                                src?.toString() ?: "Sumber hilang · $id",
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                "${group.size} judul · Berhasil terakhir ${date(
                                                    prefs.getLong("ok.$id", 0),
                                                )}",
                                            )
                                            Action("Pindah sumber") { nav.push(Migration(id)) }
                                        }
                                    }
                                    item { RepoStatus() }
                                } else if (tab == "Kategori") {
                                    (categories + (0L to "Tanpa kategori")).entries.sortedByDescending {
                                        saved["cat.${it.key}"] ==
                                            true
                                    }.forEach { (id, label) ->
                                        val group = shown.filter {
                                            id in it.categories ||
                                                (id == 0L && it.categories.isEmpty())
                                        }
                                        if (group.isEmpty()) return@forEach
                                        val folded = saved["fold.$id"] == true
                                        val pinned = saved["cat.$id"] == true
                                        item {
                                            Actions {
                                                Action("$label · ${group.size}", !folded || query.isNotEmpty()) {
                                                    prefs.edit().putBoolean("fold.$id", !folded).apply()
                                                    revision++
                                                }
                                                Action("Semat", pinned) {
                                                    prefs.edit().putBoolean("cat.$id", !pinned).apply()
                                                    revision++
                                                }
                                            }
                                        }
                                        if (!folded || query.isNotEmpty()) items(group, { "$id-${it.id}" }) { row(it) }
                                    }
                                } else {
                                    items(shown, { it.id }) { row(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryActions() {
    val c = LocalContext.current
    val nav = LocalNavigator.currentOrThrow
    val scope = rememberCoroutineScope()
    var next by remember { mutableStateOf<tachiyomi.domain.chapter.model.Chapter?>(null) }
    var title by remember { mutableStateOf("") }
    val privateMode by c.appGraph.basePreferences.incognitoMode.changes().collectAsState(initial = true)
    androidx.lifecycle.compose.LifecycleResumeEffect(privateMode) {
        val job = scope.launch {
            if (!privateMode) {
                withContext(Dispatchers.IO) {
                    val ch = c.appGraph.nextChapters.await().firstOrNull()
                    title = ch?.let { c.appGraph.getTitle.await(it.mangaId)?.title }.orEmpty()
                    next = ch
                }
            }
        }
        onPauseOrDispose { job.cancel() }
    }
    Actions {
        if (!privateMode) {
            next?.let { ch ->
                Action("Lanjut · ${title.take(22)}") { c.startActivity(ReaderActivity.newIntent(c, ch.mangaId, ch.id)) }
            }
        }
        Action("Rak pintar") { nav.push(Shelves()) }
        Action("Pratinjau pembaruan") { nav.push(Shelves("Pembaruan")) }
    }
}
