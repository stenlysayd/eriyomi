package eriyomi

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import java.io.ByteArrayOutputStream

@Composable
fun ToolsPanel() {
    val c = LocalContext.current
    val g = c.appGraph
    val prefs = c.eri()
    var version by remember { mutableIntStateOf(0) }
    var size by remember { mutableStateOf("…") }
    var message by remember { mutableStateOf("") }
    var clear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var encrypt by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val select = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { input = it }
    val output =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            val src = input
            if (uri != null && src != null && uri != src) {
                scope.launch {
                    busy = true
                    val secret = password.toCharArray()
                    password = ""
                    confirm = ""
                    message = try {
                        withContext(Dispatchers.IO) {
                            val bytes = checkNotNull(c.contentResolver.openInputStream(src)).use { stream ->
                                val temp = ByteArrayOutputStream()
                                val buffer = ByteArray(65536)
                                while (true) {
                                    val count = stream.read(buffer)
                                    if (count < 0) break
                                    require(temp.size() + count <= 16 * 1024 * 1024 + 52) { "Maksimum 16 MiB" }
                                    temp.write(buffer, 0, count)
                                }
                                temp.toByteArray()
                            }
                            val data = if (encrypt) {
                                require(bytes.size <= 16 * 1024 * 1024)
                                g.validator.validate(src)
                                Vault.seal(bytes, secret).also { check(Vault.open(it, secret).contentEquals(bytes)) }
                            } else {
                                Vault.open(bytes, secret)
                            }
                            checkNotNull(c.contentResolver.openOutputStream(uri, "wt")).use { it.write(data) }
                            checkNotNull(c.contentResolver.openInputStream(uri)).use {
                                check(it.readBytes().contentEquals(data))
                            }
                            if (encrypt) {
                                "Uji buka dan baca ulang berhasil"
                            } else {
                                "Siap dipulihkan · ${g.validator.validate(
                                    uri,
                                ).rows.size} judul. Pilih berkas di Data dan penyimpanan."
                            }
                        }
                    } catch (
                        _: Exception,
                    ) {
                        "Gagal. Periksa sandi, izin, ukuran, dan format berkas."
                    } finally {
                        secret.fill(' ')
                        busy = false
                        input = null
                    }
                }
            }
        }
    LaunchedEffect(version) { size = withContext(Dispatchers.IO) { g.chapterCache.readableSize } }
    @Composable fun options(key: String, default: Int, values: List<Int>, names: List<String>) {
        Actions {
            values.forEachIndexed { i, n ->
                Action(names[i], prefs.getInt(key, default) == n) {
                    prefs.edit().putInt(key, n).apply()
                    version++
                }
            }
        }
    }
    val downloads by g.downloadManager.queueState.collectAsState()
    LazyColumn {
        if (downloads.isNotEmpty()) {
            item {
                Text("Antrean unduhan · estimasi 500 KiB per halaman, tanpa arsip sementara")
            }
        }
        items(downloads.size) { index ->
            val download = downloads[index]
            val state by download.statusFlow.collectAsState()
            val pages by download.pagesFlow.collectAsState()
            val remaining = pages?.let { (it.size - download.downloadedImages) * 500L }
            Text("${download.chapter.name} · ${remaining?.let { "$it KiB" } ?: "ukuran belum diketahui"}")
            if (state == eu.kanade.tachiyomi.data.download.model.Download.State.ERROR) {
                Action("Ulangi · ${download.failure ?: "unduhan gagal"}") {
                    scope.launch { g.downloadManager.startDownloadNow(download.chapter.id) }
                }
            }
        }
        item {
            key(version) {
                Text("Pramuat gambar")
                options("data", 2, listOf(0, 1, 2), listOf("Mati", "2 halaman", "Wi-Fi saja"))
                Text("Jeda per halaman")
                options("interval", 5, listOf(3, 5, 10, 15, 30), listOf("3 dtk", "5 dtk", "10 dtk", "15 dtk", "30 dtk"))
                Text("Gambar daring tersimpan · ${prefs.getLong("bytes", 0) / 1024} KiB · Cache $size")
                Text("Batas cache setelah aplikasi dibuka ulang")
                options("cache", 250, listOf(100, 250, 500, 1024), listOf("100 MiB", "250 MiB", "500 MiB", "1 GiB"))
                Actions {
                    Action("Hapus cache") { clear = true }
                    Action("Pindai unduhan") {
                        g.downloadCache.invalidateCache()
                        message = "Pemindaian diminta"
                    }
                }
                Text("Ukuran teks setelah layar dibuka ulang")
                options("text", 100, listOf(90, 100, 110, 125), listOf("90%", "100%", "110%", "125%"))
                mapOf(
                    "mask" to "Samarkan notifikasi",
                    "accent" to "Aksen sampul",
                    "motion" to "Kurangi animasi",
                ).forEach { (k, name) ->
                    val on = prefs.getBoolean(k, k == "mask")
                    Action(name, on) {
                        prefs.edit().putBoolean(k, !on).apply()
                        version++
                    }
                }
            }
            HorizontalDivider()
            Text("Cadangan terverifikasi terakhir · ${date(prefs.getLong("backup", 0))}")
            Text("Cadangan Eriyomi · AES-GCM", style = MaterialTheme.typography.titleMedium)
            Text(
                "Buat .tachibk dari Data dan penyimpanan. Pilih salinannya di sini (maks. 16 MiB). Tanpa sandi, cadangan tidak dapat dibuka. Hasil dekripsi dan berkas asli tetap berupa teks atau data tanpa enkripsi.",
            )
            if (!busy) {
                Actions {
                    Action("Enkripsi", encrypt) {
                        encrypt = true
                        input = null
                    }
                    Action("Dekripsi", !encrypt) {
                        encrypt = false
                        input = null
                    }
                    Action(if (input == null) "Pilih berkas" else "Ganti berkas") { select.launch(arrayOf("*/*")) }
                }
                OutlinedTextField(
                    password,
                    {
                        password = it
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text("Frasa sandi · minimal 12 karakter") },
                )
                if (encrypt) {
                    OutlinedTextField(
                        confirm,
                        {
                            confirm = it
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Ulangi sandi") },
                    )
                }
                Button(
                    onClick = {
                        output.launch("Eriyomi-${System.currentTimeMillis()}." + if (encrypt) "ery" else "tachibk")
                    },
                    enabled = input != null && password.length >= 12 && (!encrypt || confirm == password),
                ) {
                    Text("Simpan dan uji baca ulang")
                }
            } else {
                LinearProgressIndicator()
            }
            Text(message)
        }
        val report = c.getSharedPreferences("restore_report", 0).all.values.map { it.toString() }.sortedDescending()
        item { Text("Laporan pemulihan terakhir · ${report.size}") }
        items(report.size) { Text(report[it]) }
    }
    if (clear) {
        AlertDialog(
            onDismissRequest = { clear = false },
            title = { Text("Hapus cache pembaca $size?") },
            text = { Text("Unduhan dan cadangan tetap disimpan.") },
            confirmButton = {
                TextButton(onClick = {
                    clear = false
                    scope.launch {
                        withContext(Dispatchers.IO) { g.chapterCache.clear() }
                        version++
                    }
                }) { Text("Hapus cache") }
            },
            dismissButton = { TextButton(onClick = { clear = false }) { Text("Batal") } },
        )
    }
}
