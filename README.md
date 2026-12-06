# Sonora

Client musik YouTube Music dengan **Jetpack Compose + Material 3 Expressive**, sistem **extension ala Echo**, dan login lewat WebView.

## Status: Fase 1 (fondasi)

- Tema Material 3 Expressive: dynamic color, Light/Dark/System, opsi AMOLED black
- Bahasa UI: Indonesia + English (bisa diganti di Pengaturan)
- Sistem extension: APK terpisah, ditemukan lewat PackageManager (`uses-feature com.sonora.extension`) dan di-load dengan `PathClassLoader`
- Extension pertama: **YouTube Music** (`extensions/ytmusic`)
- Login YouTube Music lewat WebView: cookie diambil otomatis dan disimpan di kolom **Cookie**. Kolom itu bisa diedit kapan saja dan tidak pernah dihapus otomatis
- Signing memakai **testkey AOSP** (`keystore/`, ikut di-commit)
- GitHub Actions membangun APK release tiap push dan meng-upload-nya sebagai artifact

## Fase berikutnya

1. Client InnerTube di extension: Home, Search, stream URL
2. Player Media3 + antrian + notifikasi
3. Library/Playlist, Download (Room)
4. Lirik, Equalizer

## Cara pakai

1. Ambil dua APK dari tab **Actions** → run terbaru → Artifacts: `Sonora-app` dan `Sonora-extension-ytmusic`
2. Pasang keduanya (keduanya ditandatangani testkey AOSP yang sama)
3. Buka Sonora → Pengaturan → Extension → YouTube Music → **Login lewat WebView**

## Membuat extension sendiri

Modul `extension-api` berisi kontraknya. Extension adalah aplikasi Android tanpa activity dengan:

```xml
<uses-feature android:name="com.sonora.extension" android:required="false" />
<application>
    <meta-data android:name="com.sonora.extension.class"
               android:value="com.contoh.MyExtension" />
</application>
```

`MyExtension` mengimplementasikan `MusicExtension`. Dependensi `extension-api` dipasang sebagai `compileOnly` karena class-nya disediakan oleh app utama saat runtime.

## Build lokal

Butuh JDK 17 dan Android SDK 36. Jalankan `bash scripts/ensure_testkey.sh` sekali bila folder `keystore/` belum ada, lalu `./gradlew assembleRelease`.

> testkey AOSP bersifat publik. Cocok untuk pengembangan dan sideload pribadi, jangan dipakai untuk rilis resmi.
