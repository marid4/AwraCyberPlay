# Mi TV 4A Manager — Project Android

Project Kotlin + Jetpack Compose untuk dibuka dan dibuild melalui Android Code Studio / AndroidIDE yang mendukung Gradle.

## Fitur dalam project
- ADB TCP ke TV pada port 5555.
- Wireless Debugging TLS Android 11+ dengan proses pairing kode 6 digit.
- Info TV dan pemindaian paket terpasang/nonaktif.
- Daftar paket debloat dari ZIP Python, pilihan rekomendasi.
- Perlindungan paket inti Android dan paket berisiko.
- Disable reversibel (`pm disable-user --user 0`) dan Restore.
- Pengaturan komponen launcher HOME.
- UI dasar pemilihan wallpaper (transfer wallpaper belum diaktifkan pada versi awal).

## Cara membuka di HP
1. Ekstrak `MiTV4AManager-AndroidProject.zip`.
2. Buka Android Code Studio / AndroidIDE.
3. Pilih Open Project, arahkan ke folder `MiTV4AManager`.
4. Pastikan JDK 17 dan Android SDK platform 35 tersedia.
5. Sync Gradle dan build APK (Build > Assemble Debug / tombol Build di IDE).

## Cara koneksi
- TV dan HP harus satu jaringan Wi-Fi.
- Untuk ADB TCP: aktifkan ADB/network debugging di TV, lalu masukkan IP TV dan port 5555.
- Untuk Android 11+ Wireless Debugging: pilih TLS, masukkan pairing port dan kode 6 digit dari layar TV, tekan Pair, lalu masukkan port koneksi Wireless debugging dan tekan Hubungkan.
- Setujui prompt otorisasi ADB di TV bila muncul.

## Catatan
- APK belum dibuild di lingkungan ini. File ini adalah source project Gradle yang siap dibuka dan dibuild di Android Code Studio.
- Dependency ADB memakai `adb-kt` dari Maven Central. Sinkronisasi Gradle membutuhkan internet.
- Wallpaper transfer dan restore launcher stok otomatis belum diselesaikan di versi awal.
- Selalu uji paket satu per satu. Varian dan firmware Mi TV 4A dapat berbeda.
