# Panduan Build APK — Sinyal Jual beli saham ISSI

## Persyaratan
- Android Studio terbaru (Mendukung AGP 9.1.1 & Kotlin 2.4.x)
- JDK 11 atau lebih baru (disarankan JDK 17)
- Koneksi internet saat sinkronisasi Gradle pertama kali dan saat mengambil data saham dari Yahoo Finance

## Cara Build dari Terminal

1. **Build Debug APK** (siap dipasang di HP Android):
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Lokasi file APK:
   `app/build/outputs/apk/debug/app-debug.apk`

2. **Build Release APK**:
   ```bash
   ./gradlew :app:assembleRelease
   ```
   Lokasi file APK:
   `app/build/outputs/apk/release/app-release.apk`
   *(Pastikan environment variable `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD` sudah dikonfigurasi untuk signing release).*

3. **Menjalankan Pengujian Rumus Teknikal & Robolectric**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Cara Unduh & Pasang Langsung di HP (Tanpa Kabel USB)

1. **Langsung dari AI Studio (Paling Cepat):**
   - Buka menu **Pengaturan / Export** di AI Studio lalu pilih **Export APK / AAB**.
   - Simpan file APK ke HP Anda (atau kirim ke HP melalui Google Drive / WhatsApp / Telegram Web), lalu ketuk file untuk memasang.

2. **Link Unduh Langsung Otomatis via GitHub Releases:**
   - Hubungkan/push proyek ini ke **GitHub** (menggunakan tombol GitHub di AI Studio).
   - Workflow `.github/workflows/build-apk.yml` akan otomatis membangun `Sinyal-Saham-ISSI.apk` setiap kali ada pembaruan dan menerbitkannya di halaman **Releases → latest-apk**.
   - Buka halaman **Releases** repo GitHub tersebut langsung dari browser Chrome di HP Android, ketuk **`Sinyal-Saham-ISSI.apk`** untuk mengunduh tanpa kabel USB.

3. **Langkah Pemasangan di HP Android:**
   - Buka file APK dari folder **Download** / File Manager.
   - Jika diminta, aktifkan izin **"Instal aplikasi tidak dikenal"** untuk browser atau File Manager Anda.
   - Tekan **Instal** dan aplikasi **Sinyal Jual beli saham ISSI** siap digunakan.

## Sumber Data & Transparansi
- Aplikasi tidak menggunakan data simulasi atau harga saham fiktif.
- Universe awal berisi **342 saham ISSI** dan **70 saham JII70** dari CSV resmi yang dibundel di `app/src/main/assets/`.
- Daftar saham ISSI & JII70 dapat diperbarui kapan saja melalui menu **Setelan → Impor ISSI CSV / Impor JII70 CSV**.
- Harga & candle historis diambil langsung dari Yahoo Finance (`query1/query2.finance.yahoo.com`) dengan label jujur: **REAL-TIME**, **TERTUNDA**, **HISTORIS**, atau **N/A**.
- Tersedia kolom opsional **Endpoint Resmi BEI (HTTPS)** di menu **Setelan** bila Anda memiliki feed resmi berizin.
