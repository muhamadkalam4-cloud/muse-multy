# MUSE MULTY

**Bersama, kita lebih kuat.**

## ⬇️ Unduh APK

https://github.com/muhamadkalam4-cloud/muse-multy/releases/download/v2.6/MUSE-MULTY-v2.6.apk

Versi terbaru selalu ada di halaman Releases.

MUSE MULTY adalah aplikasi Android untuk menampung banyak akun AI sebagai
**Staff Tim** dalam satu tempat. Setiap staff memiliki **sesi login terpisah**
yang tetap tersimpan di perangkat, sehingga pengguna cukup mengetuk kartu staff
untuk langsung masuk ke akun tersebut tanpa login bolak-balik.

## Fitur

- Hingga 12 staff dengan sesi WebView terpisah per staff
  (proses Android terpisah + `WebView.setDataDirectorySuffix`).
- Tambah staff Muse, AGY, GPT, atau layanan lain dengan URL sendiri.
- Ubah nama, logo/foto, tugas, URL, dan warna avatar tiap staff.
- Pencarian staff, favorit, status sesi, dan info terakhir dibuka.
- Grup Chat Tim dengan @mention, mode diskusi, dan bagi tugas.
- Kunci PIN opsional.
- Ekspor/impor cadangan konfigurasi staff (tanpa password dan tanpa sesi login).
- Tombol pintas ke pengaturan VPN Android.
- Antarmuka Bahasa Indonesia, tema biru-ungu-cyan.

## Keamanan & privasi

- Aplikasi **tidak menyimpan password**. Login dilakukan langsung di situs
  resmi di dalam WebView staff yang bersangkutan.
- Cookie dan storage tiap staff terpisah per proses Android.
- Data staff tersimpan lokal di perangkat. File cadangan hanya berisi
  konfigurasi staff, bukan sesi login.
- Sebagian penyedia layanan dapat membatasi login di WebView; aplikasi
  menyediakan tombol **Browser** sebagai cadangan.

## Membangun APK

Prasyarat: JDK 17 dan Android SDK (build-tools 34, platform android-34).

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

APK hasil build berada di `dist/muse-multy.apk` dan ditandatangani dengan
debug keystore lokal (`debug.keystore`, dibuat otomatis bila belum ada).
Jangan pernah membagikan keystore rilis atau kata sandinya.

Minimum Android 7.0 (API 24), target Android 14 (API 34).
Aplikasi ditulis dalam Java native tanpa dependensi eksternal.

## Hak cipta

Copyright © 2026 Mila (muhamadkalam4-cloud). All rights reserved.
Lihat berkas [COPYRIGHT](COPYRIGHT). Repositori ini diterbitkan untuk
dilihat dan dipelajari; penggunaan ulang, penyalinan, modifikasi, atau
distribusi ulang memerlukan izin tertulis dari pemilik hak cipta.

Nama dan merek layanan pihak ketiga yang disebut di aplikasi/README adalah
milik pemiliknya masing-masing. Proyek ini tidak berafiliasi dengan Meta,
OpenAI, atau Google.
