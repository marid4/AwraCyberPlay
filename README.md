<<<<<<< HEAD
# Mi TV 4A Manager (TvKu)

Aplikasi Android (Kotlin + Jetpack Compose) untuk mengelola **Xiaomi Mi TV 4A** (dan Android TV lainnya) secara nirkabel via **ADB Wi-Fi** maupun **Infrared (IR Blaster)**.

## Fitur Utama

1. **Konek TV (ADB Wi-Fi & TLS)**
   - Koneksi langsung ke port `5555` (Android TV 9) maupun **Wireless Debugging TLS** (Android 11+ dengan pairing kode 6 digit).
   - Menampilkan informasi model, versi Android, dan perangkat TV.
   - **Auto-Update GitHub:** Mengecek rilis terbaru dari `Marid4/TvKu` secara otomatis saat aplikasi dibuka, lengkap dengan pengunduhan dan pemasangan APK langsung di dalam aplikasi.

2. **Pasang Launcher & Layar TV Live**
   - Mengambil link APK rilis terbaru secara otomatis dari repositori [`marid4/MiTV4a-Launcher`](https://github.com/marid4/MiTV4a-Launcher/releases/latest) (kolom URL tetap dapat diedit manual) atau memilih berkas APK dari HP, lalu otomatis menjadikannya launcher utama (`HOME`).
   - **Tampilan Layar TV:** Melihat tangkapan layar TV secara langsung di HP lengkap dengan kontrol D-Pad, **Share**, dan **Save JPG** ke galeri (`Pictures/MiTV4AManager`).

3. **Debloat & Manajemen Paket**
   - Memindai **seluruh paket** di TV dan mengategorikannya otomatis menjadi:
     - **AMAN** (Telemetri, PatchWall promo, iklan, demo)
     - **OPSIONAL** (Aplikasi pengguna, layanan tambahan)
     - **INTI** (Sistem Android/TV yang dilindungi agar tidak bootloop)
   - Mendukung **Restore** paket yang pernah dinonaktifkan.

4. **Remote TV (ADB Wi-Fi & Infrared)**
   - **Mode ADB Wi-Fi:** Kontrol penuh D-Pad, Power, Input, Mute, Volume, Channel, Media, Pengaturan, tombol angka `0–9`, serta input teks langsung ke TV.
   - **Mode Infrared (IR):** Menggunakan `ConsumerIrManager` dengan protokol **Xiaomi IR (RC-MM 36 kHz)** untuk HP yang memiliki hardware IR Blaster.

## Cara Build & Rilis Otomatis di GitHub

- Push ke branch `main` atau `master` akan otomatis menjalankan workflow **Build Signed APK** di GitHub Actions, mengompilasi `app-release.apk` (signed) + `app-debug.apk`, dan menerbitkan **GitHub Release** beserta `README.md`.
- Untuk memakai keystore pribadi di GitHub Actions, tambahkan repository secrets berikut:
  - `KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
=======
# AwraCyberPlay

**Premium Audio & Video Player** untuk Android berbasis **Kotlin**, **Jetpack Compose + Material 3**, **Media3 ExoPlayer**, **Hilt**, dan **Room** dengan tema **Cyber Dark** (aksen neon ungu & cyan).

## Fitur Utama

1. **Dashboard Beranda (Modular YouTube Scraper)**
   - Feed kategori: **Trending**, **Musik**, dan **Video Populer**.
   - Pencarian konten YouTube dengan state lengkap (`Loading`, `Success`, `Empty`, `Error` + aksi `Retry`).
   - Arsitektur modular melalui interface `YouTubeDataSource` (`YouTubeScraperDataSource` berbasis OkHttp + Jsoup + Kotlinx Serialization), cache Room dengan waktu expiry yang dapat diatur, serta fallback mock data untuk mode demo offline.
2. **Pemutar Audio & Video Premium (Media3 ExoPlayer)**
   - Dukungan audio lokal: `MP3`, `AAC`, `WAV`, `FLAC`, `M4A`, `OGG`.
   - Dukungan video lokal: `MP4`, `MKV`, `WEBM`, `3GP` beserta subtitle sidecar (`.srt` / `.vtt`).
   - Kontrol lengkap: Play/Pause, Next/Previous, Seek, Shuffle, Repeat (`OFF`/`ONE`/`ALL`), Playback Speed (`0.5x`–`2.0x`), dan **Sleep Timer**.
   - **Background playback** menggunakan `MediaSessionService` + notifikasi media controls.
   - **Picture-in-Picture (PiP)** untuk pemutaran video lokal.
   - **Mini Player** persisten di atas bottom navigation dan **Full Player** dengan antrean putar.
3. **Library Lokal & Playlist**
   - Pemindaian otomatis via `MediaStore` (`Songs`, `Videos`, `Folders`).
   - Manajemen **Favorites**, **Recently Played**, dan **Playlist Lokal** (buat, rename, hapus, tambah/hapus item) tersimpan di Room.

## Arsitektur Proyek

- **Pattern**: MVVM + Clean Architecture (`data` / `domain` / `presentation`)
- **DI**: Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`)
- **Async**: Kotlin Coroutines + StateFlow / Flow
- **Minimum SDK**: 24 | **Target / Compile SDK**: 34

## Cara Build Lokal

1. Clone repository atau ekstrak arsip proyek `AwraCyberPlay`.
2. Buka folder `AwraCyberPlay` di **Android Studio** (Jellyfish / Koala atau lebih baru) dengan **JDK 17**.
3. Pastikan Gradle sync selesai, lalu jalankan:
   ```bash
   chmod +x gradlew
   ./gradlew assembleDebug
   ```
4. File APK debug akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Cara Build via GitHub Actions

1. Push proyek ke repository GitHub pada branch `main` atau `master`.
2. Workflow `.github/workflows/android-build.yml` akan otomatis berjalan (atau picu manual melalui tab **Actions -> workflow_dispatch**).
3. Unduh hasil APK dari bagian **Artifacts** (`AwraCyberPlay-debug-apk`).
4. Untuk membuat rilis otomatis dengan file APK terlampir, push tag versi seperti `v1.0.0`.

## Disclaimer Penggunaan Scraper YouTube

Modul `YouTubeScraperDataSource` mengambil metadata publik (judul, thumbnail, nama channel, durasi, view count, dan `videoId`) hanya untuk keperluan edukasi dan demonstrasi arsitektur modular. Pengguna dan pengembang bertanggung jawab penuh untuk memastikan bahwa setiap penggunaan, modifikasi, atau distribusi aplikasi mematuhi **Terms of Service YouTube** serta hukum hak cipta dan regulasi yang berlaku di wilayah masing-masing. Interface `YouTubeDataSource` dirancang terpisah dari UI dan Repository agar mudah diganti dengan API resmi (misalnya YouTube Data API v3) atau sumber media lain.
>>>>>>> branch 'main' of https://github.com/marid4/AwraCyberPlay.git
