# Catatan perubahan Eriyomi

## 1.0.1 (2)

- Rak memakai tab yang mengikuti bagian aktif. Filter offline membuka bab lokal yang belum dibaca. Pratinjau pembaruan bisa menampilkan kegagalan saja dan mereset pengecualian sekali jalan.
- Feed menyimpan mode dan filter yang aktif. Populer dan Terbaru memakai permintaan masing-masing. Mode privat per sumber menahan penyimpanan dan penyegaran feed.
- Jelajah melewati halaman yang seluruhnya duplikat dalam batas sejumlah percobaan. Lanjut baca mencari bab berikutnya dari posisi terakhir.
- Penanda bisa dicari menurut judul, bab, dan catatan. Impor JSON skema 1 memvalidasi arsip sebelum menulis dan melewati penanda yang sudah ada.
- Antrean pelacak mempertahankan progres terbaru ketika konflik tertahan dan meminta keputusan lagi jika progres server berubah.
- Edisi mengenali penanda bab khusus dalam bahasa Indonesia dan menyamakan nomor jilid yang diawali nol.

## 1.0.0

15 Desember 2026 · Basis Mihon v0.21.3 · Calon versi 1.0.0 (1) · `io.github.stenlysayd.eriyomi`

Tahap ini mencakup kode komik. Aplikasi tetap dapat dipasang terpisah dari Tachiyomi. Identitas publik, tema awal dan nomor versi dapat ditinjau sebelum rilis. Belum ada pemasangan di HP, publikasi, atau penggantian kunci. F20 tetap di luar cakupan.

## Urutan prioritas dan jalur uji

Kolom terakhir menunjukkan batas atau pemeriksaan yang masih dibutuhkan sebelum menyebut fitur siap rilis. Alur bawaan Mihon dipertahankan untuk pembaca, pustaka, unduhan, penyimpanan, migrasi manual, ekstensi, dan pelacak. Implementasi tambahan ada di [modul aplikasi](app/src/main/java/eriyomi) dan titik integrasi UI serta layanan Mihon.

### Inti

| ID | Implementasi dan lokasi | Pemeriksaan atau batas |
|---|---|---|
| F01 | Data dan penyimpanan → Pulihkan. Pratinjau judul, jumlah bab, penanda, sumber, pelacak, konflik dan perkiraan ruang. Kembali untuk batal. Laporan per judul di Alat. | Uji cadangan asli 0.15.3 dua kali. Transaksi per kelompok. Pembatalan setelah penulisan tidak mengembalikan kelompok yang telah disimpan. |
| F02 | Ekspor selektif, jadwal, UUID, waktu sukses, validasi baca ulang sebelum rotasi. Simulasi konversi model dan pemeriksaan kunci melalui SQLite sementara. | Simulasi belum mencakup seluruh skema basis data. Uji pemulihan penuh di instalasi percobaan. Data Rak Eriyomi dan unduhan tidak ikut .tachibk. |
| F03 | Pustaka → Lanjut dari riwayat, kategori, filter, grid, daftar dan lencana. Pintasan rak pintar. | Periksa urutan setelah baca ulang dan pustaka tanpa histori. |
| F04 | Mode pager dan webtoon, pengaturan per judul, simpan posisi ketika jeda dan setelah 250 ms. | Uji rotasi, proses dihentikan, dan pemisahan halaman. |
| F05 | Antrean asli, klasifikasi kegagalan, ulang per bab dan pindai ulang di Alat. Baca melalui ZIP sebelum finalisasi CBZ. | Estimasi 500 KiB per halaman. Uji penyedia dokumen, ruang kecil dan kegagalan rename. |
| F06 | Sumber → daftar hilang, informasi penerbit, cek indeks dan alur percayai ekstensi. Migrasi per judul atau kelompok. | Uji indeks lama dan modern, pergantian penerbit serta ekstensi 1.4 dan 1.6. |
| F07 | Jelajah → Populer, Terbaru, pencarian, tag, dan filter lipat. Hilangkan duplikat berdasarkan URL setelah pemetaan berhasil. | Tag cepat bergantung pada grup yang disediakan sumber. Halaman penuh duplikat menghentikan penelusuran. |
| F08 | Penjadwalan Mihon, waktu sukses per sumber, alasan gagal, tombol ulang khusus kegagalan. | Waktu menunjukkan sukses terakhir suatu judul pada sumber terkait. Uji jadwal, jaringan dan notifikasi. |
| F09 | Mode privat, kunci aplikasi, filter konten, penyamaran notifikasi, diagnostik terbatas, telemetri dimatikan. | Uji notifikasi layar terkunci dan mode privat per sumber. Baca [privasi](PRIVACY.md). |
| F10 | Pemulihan tautan, status login, pilihan server atau lokal ketika konflik pelacak terdeteksi. | OAuth milik Eriyomi belum didaftarkan sehingga login terkait dinonaktifkan. Pilihan server memperbarui catatan pelacak. |
| F11 | Identitas, ikon, Tentang, pembanding versi, pilih aset APK spesifik, periksa paket, versi dan penanda tangan sebelum instalasi. | Target awal `stenlysayd/eriyomi` dan `Eriyomi-v1.0.0.apk`. Uji dua rilis bertanda tangan pada tahap distribusi. |
| F12 | Tema sistem, terang, gelap, AMOLED, ukuran teks, grid, pengurangan transisi navigasi. | Beberapa label tema lama masih bahasa Inggris. Buka ulang layar setelah mengubah skala. |
| F23 | Dialog kemungkinan duplikat lintas sumber menampilkan sampul, penulis, sumber dan bahasa. | Uji judul serupa berbeda pengarang. Tetap bisa menambah tanpa menggabungkan. |
| F24 | Detail → Versi bab. Pilih grup terjemahan, prioritas edisi, semua versi dan bab khusus. | Nomor, volume dan penanda ekstra adalah petunjuk. Semua versi tetap tersedia. |
| F26 | Pustaka → Pratinjau pembaruan. Aturan seleksi dipakai bersama worker. Pengecualian satu kali sampai 1.000 judul. | Pratinjau untuk seluruh pustaka. Tarik untuk menyegarkan kategori tetap menggunakan alur langsung. |

### Berikutnya

| ID | Implementasi dan lokasi | Pemeriksaan atau batas |
|---|---|---|
| F13 | Kontrol pembaca → Gulir otomatis 0,5–5× dan durasi pager terpisah. Jeda pada sentuhan, menu, hilang fokus, pergantian bab. | Uji panggilan, kunci layar dan akhir bab panjang. |
| F14 | Tampilan → Theme Studio. 11 gaya, 44 preset, pratinjau, impor dan ekspor JSON, undo serta reset bentuk dan warna terpisah. | Undo satu langkah. Uji kontras pada layar nyata. |
| F15 | Rak dan alat → Sesi. Kalender 12 minggu, durasi, rentetan, kunjungan ulang, hapus periode. Histori lama berlabel estimasi. | Kunjungan berulang dapat mencakup melanjutkan bab. Hapus sesi tidak menghapus histori pustaka. |
| F16 | Rak pintar → kueri dan filter tersimpan, belum tuntas, offline belum dibaca dan urutan prediksi rilis. | Prediksi berasal dari waktu pembaruan judul. Tampilan kalender berupa agenda. |
| F17 | Alat → pramuat mati, dua halaman atau Wi-Fi, volume gambar tersimpan, batas cache, konfirmasi pembersihan. | Penghitung mencakup ukuran berkas gambar yang masuk cache. Batas baru berlaku setelah aplikasi dimulai ulang. |
| F21 | Saran webtoon setelah tiga halaman memanjang di antara lima gambar HTTP awal. | Hanya gambar yang telah dimuat. Tidak menimpa pilihan manual. |
| F22 | Jelajah sumber → Simpan feed. Panel bisa dinaikkan, disegarkan, dihapus, dan mempertahankan hasil saat gagal. | Halaman pertama, penyegaran manual. Perubahan skema filter sumber dapat mengharuskan simpan ulang. |
| F25 | Kategori → daftar vertikal, lipat, semat, pencarian menampilkan judul terlipat. | Uji pemulihan gulir dan pustaka berkategori besar. |
| F28 | Detail → alias lokal di rak, catatan, pemulihan judul dan sampul. Sampul kustom melalui detail. | Nama asli tetap dipakai oleh sumber dan folder unduhan. |
| F29 | Pelacak → antrean per tautan, batalkan, kirim, tahan jika akun berbeda atau konflik. | Uji login ulang dan baca ulang dengan akun percobaan. |
| F32 | Menu pembaca → Tandai halaman. Panel Penanda → buka, hapus, urungkan, ekspor dan impor JSON Eriyomi skema 1. | Pencocokan memakai ID sumber serta URL judul dan bab. Arsip penanda terpisah dari .tachibk. |

### Opsional yang disetujui

| ID | Implementasi dan lokasi | Pemeriksaan atau batas |
|---|---|---|
| F18 | Sumber → Pindah sumber. Cari kandidat massal, pilih manual, konfirmasi, catat pemulihan rak. | Pembatalan mengembalikan keanggotaan pustaka. Progres salinan tetap ada. Unduhan dan tautan asal dipertahankan. |
| F19 | Alat → enkripsi .tachibk dengan sandi lokal, PBKDF2 dan AES-GCM, buka ulang serta validasi. | Maksimal 16 MiB. Jika sandi hilang, arsip tidak bisa dipulihkan. Hasil dekripsi dan salinan awal tidak terenkripsi. |
| F27 | Aksen sampul dari cache pada detail dan kontrol pembaca. Periksa kontras terhadap permukaan dan teks. | Bila tidak memadai, warna tema dipertahankan. Gambar komik tidak diproses. |
| F30 | Edisi → gabungkan, pilih urutan, pisahkan. Rak menampilkan satu kartu pada tampilan tanpa kueri. | Tampilan pustaka utama dan hasil pencarian mempertahankan semua judul. Berkas tetap terpisah. |
| F31 | Detail → Terkait dari judul pustaka pada sumber aktif yang sama, berdasarkan penulis atau genre, bisa disembunyikan. | Pencocokan lokal, cakupan terbatas isi pustaka. |

## Asal kode dan pemeliharaan

Mihon dan kontributor Tachiyomi tetap memegang atribusi atas kode dasar. Komponen visual dan gulir otomatis diadaptasi dari worktree MyMihon lokal `260e31c`. Repositori komik dan anime dalam analisis tahap 2 menjadi bahan perbandingan. Berkas acuan distribusi upstream disimpan di `docs/upstream`. Workflow aktif tidak menerbitkan rilis. Pertahankan lisensi dan pemberitahuan yang menyertai sumber.

Perubahan terhadap tag asal dapat diperiksa melalui `git diff feadad5e1e2bf638be6e2ca317d11657b09d4596` dan `git status --short`. File baru juga dicantumkan pada inventaris perubahan.
