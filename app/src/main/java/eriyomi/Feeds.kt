package eriyomi

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import mihon.domain.manga.model.toDomainManga
import org.json.JSONArray
import org.json.JSONObject
import tachiyomi.domain.source.interactor.GetRemoteManga

private fun flatten(filters: List<*>): List<Filter<*>> = filters.filterIsInstance<Filter<*>>().flatMap {
    if (it is Filter.Group<*>) flatten(it.state) else listOf(it)
}

private fun snapshot(filters: FilterList): JSONArray = JSONArray().apply {
    flatten(filters).forEach {
        val value = if (it is Filter.Sort) it.state?.let { v -> "${v.index},${v.ascending}" } else it.state
        put(JSONObject().put("key", it.name).put("value", value))
    }
}

private fun restore(source: Source, data: JSONArray): FilterList {
    val list = source.getFilterList()
    val filters = flatten(list)
    require(filters.size == data.length())
    filters.forEachIndexed { i, filter ->
        val stored = data.getJSONObject(i)
        require(stored.getString("key") == filter.name)
        when (filter) {
            is Filter.Text -> filter.state = stored.getString("value")
            is Filter.TriState -> filter.state = stored.getInt("value")
            is Filter.CheckBox -> filter.state = stored.getBoolean("value")
            is Filter.Select<*> -> filter.state = stored.getInt("value").also { require(it in filter.values.indices) }
            is Filter.Sort -> filter.state = if (!stored.has("value")) {
                null
            } else {
                val v = stored.getString("value")
                val index = v.substringBefore(',').toInt()
                require(index in filter.values.indices)
                Filter.Sort.Selection(index, v.substringAfter(',').toBooleanStrict())
            }
            else -> Unit
        }
    }
    return list
}

@Composable
fun FeedActions(
    source: Source,
    query: String,
    appliedFilters: FilterList,
    filters: FilterList,
    onTag: (String) -> Unit,
    onFeeds: () -> Unit,
) {
    val c = LocalContext.current
    val privateMode by remember(source.id) {
        c.appGraph.incognitoState.subscribe(source.id)
    }.collectAsState(initial = true)
    var expand by remember { mutableStateOf(false) }
    val tags = filters.filterIsInstance<Filter.Group<*>>().filter { group ->
        listOf("genre", "tag", "tema").any { group.name.contains(it, true) }
    }.flatMap { flatten(it.state) }.map { it.name }.distinct()
    if (tags.isNotEmpty()) {
        Action("Tag", expand) { expand = !expand }
        if (expand) tags.forEach { name -> Action(name) { onTag(name) } }
    }
    Action("Simpan feed") {
        if (!privateMode) {
            val obj = JSONObject().put("source", source.id.toString()).put("label", source.name)
                .put("query", query).put("filters", snapshot(appliedFilters)).put("order", System.currentTimeMillis())
            c.getSharedPreferences("feed", Context.MODE_PRIVATE).edit()
                .putString(java.util.UUID.randomUUID().toString(), obj.toString()).apply()
            onFeeds()
        } else {
            android.widget.Toast.makeText(c, "Keluar dari mode privat dahulu", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    Action("Feed") { onFeeds() }
}

@Composable
fun FeedPanel() {
    val c = LocalContext.current
    val nav = LocalNavigator.currentOrThrow
    val prefs = c.getSharedPreferences("feed", 0)
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf(prefs.all.toMap()) }
    var busy by remember { mutableStateOf(emptySet<String>()) }
    LazyColumn {
        item { Text("Simpan pencarian dari Jelajah. Segarkan tiap panel untuk mengambil halaman pertama.") }
        items(rows.keys.sortedByDescending { JSONObject(rows[it].toString()).optLong("order") }, { it }) { id ->
            val data = JSONObject(rows[id].toString())
            val query = data.getString("query")
            val description = when (query) {
                GetRemoteManga.QUERY_POPULAR -> "Populer"
                GetRemoteManga.QUERY_LATEST -> "Terbaru"
                else -> query.ifBlank { "Pencarian berfilter" }
            }
            fun save() {
                prefs.edit().putString(id, data.toString()).apply()
                rows = prefs.all.toMap()
            }
            ElevatedCard(Modifier.padding(vertical = 6.dp).fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "${data.getString("label")} · $description",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text("Terakhir berhasil · ${date(data.optLong("time"))}")
                    if (id in busy) {
                        LinearProgressIndicator()
                    } else {
                        Actions {
                            Action("Segarkan") {
                                busy = busy + id
                                scope.launch {
                                    try {
                                        val result = withContext(Dispatchers.IO) {
                                            val source =
                                                checkNotNull(
                                                    c.appGraph.sourceManager.get(data.getString("source").toLong()),
                                                )
                                            if (c.appGraph.incognitoState.await(source.id)) {
                                                return@withContext null
                                            }
                                            val list = when (query) {
                                                GetRemoteManga.QUERY_POPULAR -> source.getPopularManga(1)
                                                GetRemoteManga.QUERY_LATEST -> source.getLatestUpdates(1)
                                                else -> source.getSearchManga(
                                                    1,
                                                    query,
                                                    restore(source, data.getJSONArray("filters")),
                                                )
                                            }
                                            val mangas = c.appGraph.toLocal(
                                                list.mangas.distinctBy {
                                                    it.url
                                                }.map { it.toDomainManga(source.id) },
                                            )
                                            JSONArray(
                                                mangas.map {
                                                    JSONObject().put("id", it.id).put("title", it.title)
                                                },
                                            )
                                        }
                                        if (result == null) {
                                            android.widget.Toast.makeText(
                                                c,
                                                "Keluar dari mode privat dahulu",
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                            return@launch
                                        }
                                        data.put(
                                            "items",
                                            result,
                                        ).put("time", System.currentTimeMillis()).remove("error")
                                        save()
                                    } catch (ex: Exception) {
                                        if (ex is kotlinx.coroutines.CancellationException) throw ex
                                        data.put(
                                            "error",
                                            "Gagal memuat · ${ex.javaClass.simpleName}. Hasil sebelumnya dipertahankan.",
                                        )
                                        save()
                                    } finally {
                                        busy = busy - id
                                    }
                                }
                            }
                            Action("Ke atas") {
                                data.put("order", System.currentTimeMillis())
                                save()
                            }
                            Action("Hapus") {
                                prefs.edit().remove(id).apply()
                                rows = prefs.all.toMap()
                            }
                        }
                    }
                    if (data.has("error")) Text(data.getString("error"), color = MaterialTheme.colorScheme.error)
                    data.optJSONArray("items")?.let { list ->
                        if (list.length() == 0) Text("Tidak ada hasil")
                        repeat(list.length()) { i ->
                            val result = list.getJSONObject(i)
                            TextButton(onClick = {
                                nav.push(MangaScreen(result.getLong("id"), true))
                            }) { Text(result.getString("title")) }
                        }
                    }
                }
            }
        }
    }
}
