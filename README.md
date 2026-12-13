# Tools

Platform utilitas Android modular. Fitur pertama yang direncanakan adalah Save Editor.

- Application ID: `com.tools.app`
- Min SDK 31 (Android 12), Kotlin, Jetpack Compose, Material 3 Expressive
- Arsitektur: multi-module, Clean Architecture + MVVM, Hilt, Room, DataStore

## Status

| Phase | Isi | Status |
| --- | --- | --- |
| 1 | Foundation: modul, tema, navigasi (Home, Explore, History, Settings), CI | Dikerjakan |
| 2 | File infrastructure (SAF, Shizuku, backup) | Belum |
| 3 | Save Editor engine | Belum |
| 4 | Game template database | Belum |
| 5 | Module manager | Belum |
| 6 | Application updater | Belum |
| 7 | Testing dan release | Belum |

Tool Save Editor dan File Tools tampil di katalog dengan status "Dalam pengembangan" sampai
fiturnya benar-benar berfungsi.

## Struktur modul

```
app/                    entry point, navigasi level aplikasi
core/common             AppResult, dispatcher
core/design-system      tema M3 Expressive, komponen bersama
core/navigation         rute dan destinasi utama
core/database           Room (favorit, recents, riwayat)
domain/model            model murni Kotlin
domain/repository       kontrak repository
domain/usecase          use case
data/repository         implementasi repository, DataStore
features/*              home, explore (+ detail tool), history, settings
build-logic/            convention plugins Gradle
```

## Build

Wrapper Gradle belum disertakan. Gunakan Gradle 8.13 dan JDK 17:

```bash
gradle :app:assembleRelease
gradle test
gradle lintRelease
```

CI (`.github/workflows/android.yml`) menjalankan compile, unit test, lint, build release, signing, dan verifikasi.
Konfigurasi signing: [docs/SIGNING.md](docs/SIGNING.md).

## Rilis

```bash
git tag v0.1.0
git push origin v0.1.0
```

Tag `v*` memicu build, signing, dan publikasi APK beserta checksum SHA-256 ke GitHub Releases.
