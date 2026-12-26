package eriyomi

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.browse.migration.manga.MigrateMangaScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import mihon.domain.manga.model.toDomainManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaUpdate
import tachiyomi.presentation.core.components.material.Scaffold
import kotlin.time.Clock

class Migration(private val source: Long) : Screen() {
    @Composable
    override fun Content() {
        val nav = LocalNavigator.currentOrThrow
        val c = LocalContext.current
        val g = c.appGraph
        val prefs = c.getSharedPreferences("migration", 0)
        val scope = rememberCoroutineScope()
        val online by g.sourceManager.sources.collectAsState(initial = emptyList())
        var target by remember { mutableStateOf<Long?>(null) }
        var titles by remember { mutableStateOf(emptyList<Manga>()) }
        var checked by remember { mutableStateOf(emptyList<Manga>()) }
        var options by remember { mutableStateOf(emptyMap<Long, List<Manga>>()) }
        var chosen by remember { mutableStateOf(emptyMap<Long, Manga>()) }
        var errors by remember { mutableStateOf(emptySet<Long>()) }
        var busy by remember { mutableStateOf(false) }
        var confirm by remember { mutableStateOf(false) }
        var revision by remember { mutableIntStateOf(0) }
        var message by remember { mutableStateOf("") }
        LaunchedEffect(revision) {
            titles = withContext(Dispatchers.IO) { g.getFavorites.await().filter { it.source == source } }
        }
        fun runBatch(move: Boolean) {
            val dest = online.find { it.id == target } ?: return
            busy = true
            scope.launch {
                try {
                    errors = emptySet()
                    checked.forEach { old ->
                        try {
                            val next = chosen[old.id]
                            if (!move) {
                                val candidates = withContext(Dispatchers.IO) {
                                    val matches = dest.getSearchManga(1, old.title, dest.getFilterList()).mangas
                                    g.toLocal(matches.distinctBy { it.url }.map { it.toDomainManga(dest.id) })
                                        .filterNot {
                                            it.favorite
                                        }.sortedByDescending { it.title.equals(old.title, true) }
                                }
                                options = options + (old.id to candidates)
                            } else if (next != null) {
                                withContext(Dispatchers.IO) {
                                    check(
                                        g.getTitle.await(old.id)?.favorite == true &&
                                            g.getTitle.await(next.id)?.favorite == false,
                                    )
                                    g.migrate(old, next, replace = true, preserveOriginal = true)
                                    check(
                                        g.getTitle.await(next.id)?.favorite == true &&
                                            g.getTitle.await(old.id)?.favorite == false,
                                    )
                                    prefs.edit().putString("${old.id}", "${next.id}|${old.title}").apply()
                                }
                            }
                        } catch (ex: Exception) {
                            if (ex is kotlinx.coroutines.CancellationException) throw ex
                            errors = errors + old.id
                        }
                    }
                    if (move) {
                        revision++
                        chosen = emptyMap()
                        checked = emptyList()
                        options = emptyMap()
                    }
                    message = "Selesai · ${errors.size} gagal"
                } finally {
                    busy = false
                }
            }
        }
        Scaffold(topBar = { AppBar(title = "Pindah sumber", navigateUp = nav::pop, scrollBehavior = it) }) { padding ->
            LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
                item {
                    Text(
                        "Pilih tujuan dan judul. Hanya kandidat yang kamu pilih akan dipindah. Unduhan dan tautan pelacak lama tetap di sumber asal.",
                    )
                    if (busy) {
                        LinearProgressIndicator()
                    } else {
                        Actions {
                            online.filter { it.id != source && it.id != 0L }.forEach { dest ->
                                Action(dest.toString(), dest.id == target) {
                                    target = dest.id
                                    options = emptyMap()
                                    chosen =
                                        emptyMap()
                                }
                            }
                        }
                        Actions {
                            Action("Semua") { checked = titles }
                            Action("Manual") { nav.push(MigrateMangaScreen(source)) }
                            if (target != null &&
                                checked.isNotEmpty()
                            ) {
                                Action("Cari ${checked.size} judul") { runBatch(false) }
                            }
                            if (chosen.isNotEmpty()) Action("Pindah ${chosen.size}") { confirm = true }
                        }
                    }
                    Text(message)
                    if (!busy) {
                        prefs.all.forEach { (key, info) ->
                            Action("Pulihkan keanggotaan rak · ${info.toString().substringAfter('|')}") {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        val newId = info.toString().substringBefore('|').toLong()
                                        g.updateTitle.awaitAll(
                                            listOf(
                                                MangaUpdate(key.toLong()) {
                                                    favoriteAt =
                                                        Clock.System.now()
                                                },
                                                MangaUpdate(newId) { favoriteAt = null },
                                            ),
                                        )
                                    }
                                    if (ok) {
                                        prefs.edit().remove(key).apply()
                                        revision++
                                    }
                                }
                            }
                        }
                    }
                }
                items(titles, { it.id }) { old ->
                    Action(old.title, old in checked) {
                        if (!busy) {
                            checked = if (old in checked) checked - old else checked + old
                            chosen = chosen - old.id
                        }
                    }
                    if (old.id in errors) Text("Gagal · periksa sumber")
                    if (old in checked) {
                        options[old.id]?.let { matches ->
                            if (matches.isEmpty()) Text("Tidak ada kandidat baru")
                            matches.forEach { candidate ->
                                Action(
                                    "${candidate.title} · ${candidate.author.orEmpty()}",
                                    chosen[old.id] == candidate,
                                ) {
                                    if (!busy) {
                                        chosen = if (chosen[old.id] == candidate) {
                                            chosen - old.id
                                        } else {
                                            chosen.filterValues { it.id != candidate.id } + (old.id to candidate)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Pindahkan ${chosen.size} judul?") },
                text = {
                    Text("Pembatalan mengembalikan keanggotaan rak. Salinan progres pada tujuan tetap tersimpan.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirm = false
                        runBatch(true)
                    }) { Text("Pindahkan") }
                },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
            )
        }
    }
}
