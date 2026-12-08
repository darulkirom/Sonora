# Sonora

Client musik YouTube Music dengan **Jetpack Compose + Material 3 Expressive**, sistem **extension ala Echo**, dan login lewat WebView.

## Status: Fase 1 selesai, beranda musik dan update dalam aplikasi sudah ada

- Tema Material 3 Expressive: dynamic color, Light/Dark/System, opsi AMOLED black
- Bahasa UI: Indonesia + English (bisa diganti di Pengaturan)
- Sistem extension: APK terpisah, ditemukan lewat PackageManager (`uses-feature com.sonora.extension`) dan di-load dengan `PathClassLoader`
- Extension pertama: **YouTube Music** (`extensions/ytmusic`)
- **Beranda musik**: rak rekomendasi dari YouTube Music (Quick picks, Mixed for you, dan seterusnya) lewat klien InnerTube di extension. Tarik ke bawah untuk menyegarkan. Tanpa login, yang tampil adalah beranda umum. Dengan cookie, yang tampil rekomendasi pribadi. Mengetuk item membuka halamannya di YouTube Music sampai player Media3 selesai
- **Update dalam aplikasi**: Sonora memeriksa GitHub Release terbaru saat dibuka. Ada banner di Beranda dan kartu **Pembaruan** di Pengaturan. Tombol **Perbarui sekarang** mengunduh APK, lalu memasangnya lewat PackageInstaller. Extension yang sudah terpasang ikut diperbarui, dan aplikasi dipasang paling akhir
- Login YouTube Music lewat WebView: cookie diambil otomatis dan disimpan di kolom **Cookie**. Kolom itu bisa diedit kapan saja dan tidak pernah dihapus otomatis
- Signing memakai **testkey AOSP** (`keystore/`, ikut di-commit)
- GitHub Actions membangun APK release tiap push, meng-upload-nya sebagai artifact, dan untuk push ke `main` juga menerbitkan **GitHub Release** `build-<nomor run>`

## Fase berikutnya

1. Player Media3 + antrian + notifikasi, plus stream URL
2. Pencarian, Library/Playlist, Download (Room)
3. Lirik, Equalizer

## Cara pakai

1. Buka halaman **Releases**, ambil dua APK dari rilis terbaru: `Sonora-app.apk` dan `Sonora-extension-ytmusic.apk`
2. Pasang keduanya (keduanya ditandatangani testkey AOSP yang sama)
3. Buka Sonora → Pengaturan → Extension → YouTube Music → **Login lewat WebView**
4. Setelah itu pembaruan berikutnya cukup lewat tombol **Perbarui sekarang** di dalam aplikasi. Izinkan "pasang aplikasi tidak dikenal" untuk Sonora saat diminta

## Versi dan update

`versionCode` diisi dari nomor run CI (`-PbuildNumber`), jadi setiap build lebih baru dari sebelumnya. Aplikasi membandingkannya dengan tag rilis `build-N`. Nama aset rilis adalah bagian dari kontrak: `Sonora-app.apk` dan `Sonora-extension-<id>.apk` (package `com.sonora.ext.<id>`).

## Membuat extension sendiri

Modul `extension-api` berisi kontraknya. Extension adalah aplikasi Android tanpa activity dengan:

```xml
<uses-feature android:name="com.sonora.extension" android:required="false" />
<application>
    <meta-data android:name="com.sonora.extension.class"
               android:value="com.contoh.MyExtension" />
</application>
```

`MyExtension` mengimplementasikan `MusicExtension`. Untuk mengisi beranda, override `getHome()` dan kembalikan daftar `FeedSection` berisi `MediaItem`. Fungsi ini dipanggil di thread background, jadi boleh memblokir. Dependensi `extension-api` dipasang sebagai `compileOnly` karena class-nya disediakan oleh app utama saat runtime.

## Build lokal

Butuh JDK 17 dan Android SDK 36. Jalankan `bash scripts/ensure_testkey.sh` sekali bila folder `keystore/` belum ada, lalu `./gradlew assembleRelease`.

> testkey AOSP bersifat publik. Cocok untuk pengembangan dan sideload pribadi, jangan dipakai untuk rilis resmi.
