# Tools

Platform utilitas Android modular. Fitur pertama yang dikembangkan adalah Save Editor.

- Application ID: `com.tools.app`
- Min SDK 31 (Android 12), Kotlin, Jetpack Compose, Material 3 Expressive
- Arsitektur: multi-module, Clean Architecture + MVVM, Hilt, Room, DataStore

## Status pengembangan

| Phase | Isi | Status |
| --- | --- | --- |
| 1 | Foundation: modul, tema, navigasi, katalog, CI | Selesai |
| 2 | File infrastructure: SAF, Shizuku, file browser, backup/restore | Implementasi tersedia; validasi perangkat masih berjalan |
| 3 | Save Editor engine: model dokumen, codec JSON, immutable path editing | Fondasi dimulai |
| 4 | Game template database | Berikutnya |
| 5 | Module manager | Direncanakan |
| 6 | Application updater | Direncanakan |
| 7 | Hardening, pengujian perangkat, dan release | Direncanakan |

Save Editor dibangun dengan struktur data terstruktur, bukan hex sebagai pengalaman utama.
Codec hanya akan mengklaim format yang benar-benar sudah diimplementasikan dan diuji.
Saat ini fondasi Phase 3 mendukung JSON; XML, SQLite, dan format binary/custom belum dinyatakan didukung.

## Struktur modul

```
app/                    entry point, navigasi level aplikasi
core/common             AppResult, dispatcher
core/design-system      tema M3 Expressive, komponen bersama
core/navigation         rute dan destinasi utama
core/database           Room (favorit, recents, riwayat)
core/file-access        akses file SAF dan Shizuku
 domain/model           model aplikasi umum
 domain/repository      kontrak repository
 domain/usecase          use case lintas fitur
 domain/save-editor     model dokumen dan operasi edit terstruktur
data/repository         implementasi repository dan DataStore
data/save-editor        codec format dokumen
features/*              UI fitur aplikasi
build-logic/            convention plugins Gradle
```

## Build

Wrapper Gradle belum disertakan. Gunakan toolchain yang ditetapkan di version catalog dan JDK 17:

```bash
gradle :app:assembleRelease
gradle test
gradle lintRelease
```

CI (`.github/workflows/android.yml`) menjalankan compile, unit test, lint, build release, signing, dan verifikasi.
Konfigurasi signing: [docs/SIGNING.md](docs/SIGNING.md).

## Rilis

Setiap push ke `main` memicu satu workflow GitHub Actions. Jika compile, unit test, lint, build, dan signing berhasil, workflow otomatis membuat tag versi patch berikutnya serta GitHub Release berisi APK dan checksum SHA-256. Push tag tidak memicu build kedua.
