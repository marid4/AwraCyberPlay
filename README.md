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
