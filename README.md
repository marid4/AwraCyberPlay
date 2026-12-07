# Mi TV 4A Manager (TvKu)

Aplikasi Android (Kotlin + Jetpack Compose) untuk mengelola **Xiaomi Mi TV 4A** (dan Android TV lainnya) secara nirkabel via **ADB Wi-Fi** maupun **Infrared (IR Blaster)**.

## Fitur Utama

1. **Konek TV (ADB Wi-Fi & TLS)**
   - Koneksi langsung ke port `5555` (Android TV 9) maupun **Wireless Debugging TLS** (Android 11+ dengan pairing kode 6 digit).
   - Menampilkan informasi model, versi Android, dan perangkat TV.
   - **Auto-Update GitHub:** Mengecek rilis terbaru dari `Marid4/TvKu` secara otomatis saat aplikasi dibuka, lengkap dengan pengunduhan dan pemasangan APK langsung di dalam aplikasi.

2. **Ubah Launcher & Layar TV Live**
   - Pasang launcher alternatif langsung dari berkas APK di HP atau unduh via URL Direct APK (otomatis mendeteksi activity HOME dan langsung menjadikannya launcher utama).
   - **Tampilan Layar TV:** Melihat tangkapan layar TV secara langsung di HP lengkap dengan kontrol D-Pad, **Share**, dan **Save JPG** ke galeri (`Pictures/MiTV4AManager`).

3. **Ubah Background**
   - Pilih gambar dari HP, lihat *preview* resolusi, kirim ke TV (`/sdcard/wallpaper.jpg`), berikan izin penyimpanan ke launcher secara otomatis, dan terapkan ke launcher (Projectivy, FLauncher, CleanYourTV).

4. **Debloat & Manajemen Paket**
   - Memindai **seluruh paket** di TV dan mengategorikannya otomatis menjadi:
     - **AMAN** (Telemetri, PatchWall promo, iklan, demo)
     - **OPSIONAL** (Aplikasi pengguna, layanan tambahan)
     - **INTI** (Sistem Android/TV yang dilindungi agar tidak bootloop)
   - Mendukung **Restore** paket yang pernah dinonaktifkan.

5. **Remote TV (ADB Wi-Fi & Infrared)**
   - **Mode ADB Wi-Fi:** Kontrol penuh D-Pad, Power, Input, Mute, Volume, Channel, Media, Pengaturan, tombol angka `0–9`, serta input teks langsung ke TV.
   - **Mode Infrared (IR):** Menggunakan `ConsumerIrManager` dengan protokol **Xiaomi IR (RC-MM 36 kHz)** untuk HP yang memiliki hardware IR Blaster.

## Cara Build & Rilis Otomatis di GitHub

- Push ke branch `main` atau `master` akan otomatis menjalankan workflow **Build Signed APK** di GitHub Actions dan menghasilkan `app-release.apk` (signed) + `app-debug.apk`.
- Push tag versi (contoh: `git tag v1.2 && git push origin v1.2`) akan otomatis membuat **GitHub Release** berisi `app-release.apk`, `app-debug.apk`, dan `README.md`.
- Untuk memakai keystore pribadi di GitHub Actions, tambahkan repository secrets berikut:
  - `KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
