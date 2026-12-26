package eriyomi

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import org.json.JSONArray
import org.json.JSONObject
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.Manga
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun recordSession(context: Context, manga: Long, chapter: Long, end: Long, duration: Long) {
    context.getSharedPreferences("sessions", 0).edit().putString("$end.$chapter", "$manga,$duration").apply()
}

@Composable
fun SessionsPanel(library: List<LibraryManga>) {
    val c = LocalContext.current
    val sessions = c.getSharedPreferences("sessions", 0)
    var version by remember { mutableIntStateOf(0) }
    var delete by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val rows = remember(version) {
        sessions.all.map { (k, value) ->
            val day = Instant.ofEpochMilli(k.substringBefore('.').toLong()).atZone(ZoneId.systemDefault()).toLocalDate()
            Triple(day, k, value.toString().substringAfter(',').toLong())
        }.sortedByDescending { it.second }
    }
    val days = rows.groupBy { it.first }
    val streak = generateSequence(
        if (today in
            days
        ) {
            today
        } else {
            today.minusDays(1)
        },
    ) { it.minusDays(1) }.takeWhile { it in days }.count()
    val first = today.minusDays(77L + today.dayOfWeek.value - 1)
    LazyColumn {
        item {
            Text("${rows.size} sesi · ${rows.sumOf { it.third } / 60000} menit · $streak hari beruntun")
            Text("${rows.size - rows.distinctBy { it.second.substringAfter('.') }.size} sesi di bab yang pernah dibuka")
            Text(
                "Riwayat lama · estimasi dari ${library.count {
                    it.lastRead != null
                }} judul, tidak dihitung sebagai sesi baru",
            )
            Text("12 minggu · Senin sampai Minggu")
        }
        items(12) { week ->
            val start = first.plusWeeks(week.toLong())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${start.dayOfMonth}/${start.monthValue}", Modifier.width(60.dp))
                repeat(7) { offset ->
                    val day = start.plusDays(offset.toLong())
                    val count = days[day]?.size ?: 0
                    Text(
                        if (day > today) {
                            " "
                        } else if (count > 0) {
                            "$count"
                        } else {
                            "·"
                        },
                        color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
        item {
            Actions { listOf(1, 7, 30, 84).forEach { Action("Hapus $it hari") { delete = it } } }
        }
        items(rows) { Text("${date(it.second.substringBefore('.').toLong())} · ${it.third / 1000} detik") }
    }
    if (delete >
        0
    ) {
        AlertDialog(
            onDismissRequest = { delete = 0 },
            title = { Text("Hapus sesi $delete hari terakhir?") },
            text = { Text("Riwayat dan progres baca tetap tersimpan.") },
            confirmButton = {
                TextButton(onClick = {
                    val edit = sessions.edit()
                    rows.filter { it.first > today.minusDays(delete.toLong()) }.forEach { edit.remove(it.second) }
                    edit.apply()
                    version++
                    delete = 0
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { delete = 0 }) { Text("Batal") } },
        )
    }
}

@Composable
fun MarkButton(manga: Manga, chapter: Chapter, page: Int) {
    val c = LocalContext.current
    var show by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("") }
    FilledTonalButton(onClick = { show = true }) { Text("Tandai halaman $page") }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(chapter.name) },
            text = { OutlinedTextField(label, { label = it.take(240) }, label = { Text("Label atau catatan") }) },
            confirmButton = {
                TextButton(onClick = {
                    val mark = JSONObject().put("source", manga.source.toString()).put("url", manga.url)
                        .put("chapter", chapter.url).put("title", manga.title).put("name", chapter.name)
                        .put("page", page).put("note", label)
                    c.getSharedPreferences(
                        "marks",
                        0,
                    ).edit().putString(java.util.UUID.randomUUID().toString(), mark.toString()).apply()
                    label = ""
                    show = false
                }) { Text("Simpan") }
            },
        )
    }
}

@Composable
fun MarksPanel() {
    val c = LocalContext.current
    val store = c.getSharedPreferences("marks", 0)
    val scope = rememberCoroutineScope()
    var marks by remember { mutableStateOf(store.all.toMap()) }
    var undo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var notice by remember { mutableStateOf("") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                notice = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = JSONObject().put("eriyomi", 1).put(
                            "marks",
                            JSONArray(
                                marks.values.map {
                                    JSONObject(it.toString())
                                },
                            ),
                        )
                        checkNotNull(c.contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use {
                            it.write(data.toString())
                        }
                        "Penanda disimpan"
                    }.getOrElse { "Ekspor gagal" }
                }
            }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                notice = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = checkNotNull(c.contentResolver.openInputStream(uri)).bufferedReader().use {
                            val buf = CharArray(2_000_001)
                            var n = 0
                            while (n < buf.size) {
                                val size = it.read(buf, n, buf.size - n)
                                if (size < 0) break
                                n += size
                            }
                            require(n < buf.size)
                            JSONObject(String(buf, 0, n))
                        }
                        require(data.getInt("eriyomi") == 1)
                        val arr = data.getJSONArray("marks")
                        val edit = store.edit()
                        val seen = marks.values.mapTo(hashSetOf()) { it.toString() }
                        repeat(arr.length()) {
                            val mark = arr.getJSONObject(it)
                            require(mark.getInt("page") in 1..100000 && mark.getString("note").length <= 240)
                            mark.getString("source").toLong()
                            listOf("url", "chapter", "name", "title").forEach { key -> mark.getString(key) }
                            if (seen.add(
                                    mark.toString(),
                                )
                            ) {
                                edit.putString(java.util.UUID.randomUUID().toString(), mark.toString())
                            }
                        }
                        edit.apply()
                        marks = store.all.toMap()
                        "Impor selesai"
                    }.getOrElse { "Berkas penanda tidak valid" }
                }
            }
        }
    }
    LazyColumn {
        item {
            Actions {
                Action("Ekspor JSON") { export.launch("Eriyomi-penanda.json") }
                Action("Impor") { restore.launch(arrayOf("application/json", "text/plain")) }
                undo?.let { old ->
                    Action("Urungkan") {
                        store.edit().putString(old.first, old.second).apply()
                        marks = store.all.toMap()
                        undo = null
                    }
                }
            }
            Text(notice.ifEmpty { "Untuk menambah penanda, buka menu saat membaca." })
        }
        items(marks.keys.sorted()) { id ->
            val json = marks[id].toString()
            val m = JSONObject(json)
            Text("${m.getString("title")} · ${m.getString("name")} · hlm. ${m.getInt("page")}")
            Text(m.getString("note"))
            Actions {
                Action("Buka") {
                    scope.launch {
                        val chapter = withContext(Dispatchers.IO) {
                            val title = c.appGraph.getTitle.subscribe(
                                m.getString("url"),
                                m.getString("source").toLong(),
                            ).first()
                            title?.let { c.appGraph.chapters.await(it.id).find { it.url == m.getString("chapter") } }
                        }
                        if (chapter == null) {
                            notice = "Bab belum tersedia di pustaka"
                        } else {
                            c.startActivity(
                                ReaderActivity.newIntent(c, chapter.mangaId, chapter.id).putExtra(
                                    "page_index",
                                    m.getInt("page") - 1,
                                ),
                            )
                        }
                    }
                }
                Action("Hapus") {
                    undo = id to json
                    store.edit().remove(id).apply()
                    marks = store.all.toMap()
                }
            }
        }
    }
}
