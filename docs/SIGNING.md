# Signing (AOSP testkey)

APK release ditandatangani dengan AOSP testkey yang diunduh langsung dari
`aosp-mirror/platform_build` saat build di GitHub Actions. Tidak ada secret yang perlu diisi
dan tidak ada private key di repo.

Hasil: `Tools-<versi>.apk` (v1+v2+v3, zipalign 4 KB, `apksigner verify` dijalankan), beserta
checksum SHA-256. Push tag `v*` menerbitkannya ke GitHub Releases.

## Catatan

AOSP testkey bersifat publik. Tanda tangan ini hanya menjaga kontinuitas update (sertifikat
sama antar versi), bukan membuktikan keaslian pembuat APK. Updater (Phase 6) tetap wajib
memverifikasi SHA-256 dan identitas paket sebelum memasang.
