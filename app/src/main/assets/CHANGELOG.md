# Changelog

## [v1.5.2] - Build 152
### Ditambahkan
- **Full In-App Update (`GitHubUpdateManager` & `UpdateSheetDialog`)**: Dukungan pengecekan rilis GitHub secara manual dari menu Pengaturan, pemilihan aset APK otomatis, pengunduhan *streaming* dengan indikator lingkaran progres, kecepatan unduh *real-time*, estimasi sisa waktu (*ETA*), pembatalan unduhan, penanganan izin *Unknown Sources*, serta pemasangan langsung melalui `FileProvider`.
- **Sinkronisasi Versi (`1.5.2` / Build `152`)**: Penyelarasan nomor versi dan build aplikasi agar melampaui rilis `v1.5.1` dan mendukung pembaruan langsung tanpa kendala versi.
- **Penyempurnaan Auto-Release GitHub Actions**: Gerbang rilis otomatis hanya berjalan saat versi baru naik atau tag `v*` dibuat, serta otomatis mengisi `WHATSNEW.md`, `CHANGELOG.md`, salinan aset aplikasi, dan berkas changelog Fastlane (`<versionCode>.txt`).

---

## [v1.3.0] - Build 4
### Ditambahkan
- **Application ID Resmi (`com.smartkeyboardpro`)**: Pembaruan ID paket aplikasi menjadi `com.smartkeyboardpro`.
- **Kepatuhan Penuh Standar F-Droid (Bebas Anti-Features)**:
  - Penghapusan izin instalasi berlebih `REQUEST_INSTALL_PACKAGES`.
  - Notifikasi rilis baru disesuaikan dengan membuka halaman rilis resmi (F-Droid / GitHub) langsung via browser luar tanpa pengunduh paket APK mandiri di latar belakang.
  - 100% kode sumber terbuka, bebas library proprietary / pelacak, dan siap untuk integrasi F-Droid build bot.
- **Clipboard Manager (`ClipboardHistoryManager` & `ClipboardPanel`)**: Penyimpanan riwayat teks dan gambar/tangkapan layar di Room (`AppDatabase` v2 dengan migrasi aman), sematkan (*Pin*) item agar tidak ikut terhapus otomatis, filter item tersemat, serta tempel gambar/teks langsung dari keyboard.
- **Kontrol Kursor via Spasi (`CursorControlSpaceBar`)**: Geser jari ke kiri atau kanan di atas tombol spasi untuk menggeser kursor per karakter secara presisi.
- **Gesture Delete (`GestureBackspaceKeyButton`)**: Tahan lalu geser Backspace ke kiri untuk menyorot kata demi kata atau satu kalimat sekaligus sebelum dilepas untuk menghapus.
- **Panel Edit Teks (`TextEditingPanel`)**: Tombol navigasi panah arah 4 sisi, awal/akhir baris, lompat kata, mode seleksi (*Pilih*), *Select All*, *Cut*, *Copy*, dan *Paste*.
- **Ubah Kapitalisasi Instan**: Memblok teks lalu menekan tombol *Shift* akan mengganti format secara berurutan (`huruf kecil` → `Huruf Awal Kapital` → `HURUF KAPITAL SEMUA`).
- **Tata Letak Ergonomis (`One-Handed` & `Floating Keyboard`)**: Mode satu tangan kiri/kanan dengan pengaturan lebar & tombol pindah sisi cepat, serta mode mengambang (*Floating*) yang bebas digeser dan diubah ukurannya lengkap dengan *touch passthrough* (`onComputeInsets`).
- **Kustomisasi Tema, Gradien & Foto Latar**: Tema gradien bawaan (*Aurora*, *Sunset Ember*, *Midnight Indigo*, *Emerald Forest*), pembuat gradien kustom, foto latar pribadi via Android *Photo Picker* tanpa izin penyimpanan, pengaturan gelap latar & opasitas tombol, serta sakelar *Key Borders*.

---

## [v1.2.0] - Build 3
### Ditambahkan
- **GitHub Auto-Updater (`GitHubUpdateManager`)**: Pengecekan otomatis rilis terbaru di GitHub (`releases/latest`) saat aplikasi dibuka, perbandingan versi semantik, unduhan streaming, serta instalasi APK in-app via `FileProvider`.
- **UI Pembaruan Interaktif (`UpdateSheetDialog`)**: Animasi *Orbital Progress Ring* dengan efek cahaya, *animated liquid wave progress bar*, telemetri kecepatan unduh & sisa waktu real-time, serta tampilan *What's New* rilis GitHub.
- **Izin & Kontrol Instalasi**: Deklarasi `REQUEST_INSTALL_PACKAGES`, deteksi izin *Unknown Sources* dengan pemulihan otomatis saat kembali ke aplikasi, serta tombol cek pembaruan manual di tab Pengaturan.
- **Optimasi R8 & Kesiapan F-Droid**: Mengaktifkan `isMinifyEnabled` + `isShrinkResources`, membersihkan rule ProGuard & sisa file Firebase lama, serta menambahkan lisensi MIT.

---

## [v1.1.0] - Build 2
### Ditambahkan
- Konfigurasi signing release (`smartkeyboard-release.jks` + `keystore.properties` + dukungan GitHub Secrets).
- Workflow GitHub Actions auto-release (`release.yml`) dengan pembuatan APK release, changelog, dan What's New otomatis.
- Halaman/dialog **What's New & Changelog** langsung di dalam menu Pengaturan aplikasi.
- Pintasan masuk ke pengaturan aplikasi dengan menahan tombol `?123`.
- Prediksi simbol cepat (`?`, `!`, `:`, `&`, `,`, `.`) otomatis setelah menekan spasi.

### Diperbaiki
- Optimasi gesture sentuhan tombol (`awaitEachGesture`) agar pengetikan cepat lebih responsif tanpa delay.
- Penyelarasan namespace Gradle dengan paket aplikasi untuk mencegah error `ClassNotFoundException`.

---

## [v1.0.0] - Build 1
- Rilis awal **Smart Keyboard Pro** dengan Auto-Text kustom, prediksi kata Indonesia & Inggris, dukungan emoji lengkap, engine tema, serta fitur backup & restore.
