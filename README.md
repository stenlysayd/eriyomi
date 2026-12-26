# Eriyomi

Pembaca komik Android untuk pemasangan berdampingan dengan Tachiyomi. Basis [Mihon v0.21.3](https://github.com/mihonapp/mihon/tree/v0.21.3), commit `feadad5e1e2bf638be6e2ca317d11657b09d4596`. Perubahan Eriyomi dan port lokal MyMihon dijelaskan dalam [catatan perubahan](CHANGELOG-ERIYOMI.md). Atribusi dan [dokumentasi asal](docs/upstream/README.md) dipertahankan.

## Pengembangan

Gunakan JDK 21, SDK Android 37.2 dan Gradle wrapper di repositori ini. Jalankan dari PowerShell dengan ANDROID_HOME atau local.properties yang menunjuk SDK.

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:testDebugUnitTest :domain:testDebugUnitTest
```

Paket rilis `io.github.stenlysayd.eriyomi`. Varian debug memakai akhiran `.dev`. Kunci distribusi disiapkan terpisah pada tahap rilis. Jangan menyimpan rahasia di Git. Alur distribusi upstream diarsipkan di luar direktori workflow aktif.

## Memulai

1. Gunakan folder terpisah untuk Eriyomi. Pertahankan instalasi dan folder Tachiyomi.
2. Ekspor cadangan komik dari Tachiyomi, simpan salinan, lalu pilih pemulihan melalui Data dan penyimpanan. Periksa daftar sebelum menulis. Pengaturan aplikasi, repositori dan sumber tidak dipilih secara bawaan.
3. Bandingkan jumlah judul, bab, histori dan progres. Arsip standar tidak membawa gambar unduhan atau data tambahan Rak Eriyomi. Ekspor penanda berlabel secara terpisah.
4. Buka Lainnya → Eriyomi · Rak dan alat untuk rak pintar, pembaruan, sumber, feed, penanda, statistik sesi, pelacak serta alat cadangan. Pada detail komik tersedia Versi bab, Catatan dan Terkait.
5. Baca [privasi](PRIVACY.md) sebelum menambahkan ekstensi atau pelacak. Tidak ada katalog bawaan. Fitur anime ditunda.
