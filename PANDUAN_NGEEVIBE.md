# Panduan Instalasi, Signing & Update Aplikasi NGEEVIBE

**Informasi Aplikasi**
- Nama Aplikasi: `NGEEVIBE`
- Website Utama: `https://ngeevibe.web.id`
- Package Name (`applicationId`): `id.anjagroup.ngeevibe`
- Developer: `ANJAGROUP`
- Min SDK: `26` (Android 8.0)
- Target SDK: `37`
- Versi Saat Ini: `versionCode = 1`, `versionName = "1.0.0"`

## 1. File Output Release
Setelah proses build & signing dijalankan:
- Signed APK: `app/build/outputs/apk/release/app-release.apk` (salinan: `NGEEVIBE-release-signed.apk`)
- Signed AAB: `app/build/outputs/bundle/release/app-release.aab` (salinan: `NGEEVIBE-release.aab`)
- Keystore: `ngeevibe-release.jks` (format JKS, alias: `upload`)

> **Penting:** File `*.jks`, `*.apk`, `*.aab`, dan `signing.properties` sudah dimasukkan ke `.gitignore` agar kredensial signing tidak pernah terekspos ke repository publik. Simpan **backup offline** file `ngeevibe-release.jks` beserta password-nya di tempat aman.

## 2. Cara Instalasi APK di Perangkat Android
1. Salin `NGEEVIBE-release-signed.apk` ke perangkat Android Anda (Android 8.0 atau lebih baru).
2. Buka file APK melalui File Manager.
3. Jika diminta, izinkan **"Instal aplikasi dari sumber tidak dikenal"** untuk File Manager tersebut.
4. Tekan **Instal**, lalu buka aplikasi **NGEEVIBE**.

## 3. Cara Build Ulang / Update Aplikasi Berikutnya
**Jangan pernah mengganti file `ngeevibe-release.jks`** saat merilis pembaruan agar pengguna dapat langsung update tanpa menghapus aplikasi sebelumnya.

1. Naikkan versi di `app/build.gradle.kts`:
   ```kotlin
   versionCode = 2          // selalu naik +1 setiap rilis
   versionName = "1.0.1"    // versi yang tampil ke pengguna
   ```
2. Set environment variables (lihat `.env.signing.example`):
   ```bash
   export KEYSTORE_PATH="$(pwd)/ngeevibe-release.jks"
   export STORE_PASSWORD="PASSWORD_KEYSTORE_ANDA"
   export KEY_PASSWORD="PASSWORD_KEY_ANDA"
   ```
3. Jalankan build APK & AAB Release:
   ```bash
   ./gradlew :app:assembleRelease :app:bundleRelease
   ```
4. Verifikasi tanda tangan digital APK:
   ```bash
   $ANDROID_SDK_ROOT/build-tools/37.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
   ```
5. Cek package name & versi (opsional):
   ```bash
   $ANDROID_SDK_ROOT/build-tools/37.0.0/aapt2 dump badging app/build/outputs/apk/release/app-release.apk | grep -E "package:|sdkVersion:|targetSdkVersion:"
   ```

## 4. Fitur Keamanan yang Diterapkan
- HTTPS wajib (`usesCleartextTraffic="false"` & `network_security_config.xml`).
- Validasi SSL ketat (tidak pernah memanggil `handler.proceed()`).
- Isolasi domain utama `ngeevibe.web.id` (tautan eksternal seperti WhatsApp `wa.me` dibuka di aplikasi/browser luar).
- Pop-up autentikasi Firebase Google Sign-In dibatasi hanya untuk host resmi (`emart-9a88d.firebaseapp.com`, `accounts.google.com`, dll.).
- Skema berbahaya (`javascript:`, `file:`, `content:`, `data:`, `intent:`) diblokir.
- JavaScript Bridge (`NgeeVibeNative`) minimal dan memverifikasi origin halaman aktif sebelum bertindak.
- Upload foto/galeri/file menggunakan Photo Picker & Storage Access Framework tanpa izin penyimpanan luas.
- Cookies session disimpan aman & di-flush saat aplikasi berpindah ke background; `allowBackup="false"`.
- Remote debugging WebView nonaktif otomatis di build Release.
