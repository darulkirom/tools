# Konfigurasi signing (AOSP testkey)

APK release ditandatangani dengan AOSP testkey di GitHub Actions. Private key tidak
boleh di-commit; `.gitignore` sudah memblokir `*.pk8`, `*.pem`, `*.jks`, dan `*.keystore`.

## Secrets yang dibutuhkan

Buka repo, lalu Settings, Secrets and variables, Actions, New repository secret.

| Secret | Isi |
| --- | --- |
| `TESTKEY_PK8_B64` | `testkey.pk8` dalam base64 satu baris |
| `TESTKEY_X509_B64` | `testkey.x509.pem` dalam base64 satu baris |

Membuat nilai base64 (Linux/Termux):

```bash
base64 -w0 testkey.pk8
base64 -w0 testkey.x509.pem
```

## Perilaku workflow

- Tanpa secret: build tetap jalan, APK diunggah sebagai `Tools-<versi>-UNSIGNED.apk` (tidak bisa diinstal), dan ada warning di log.
- Dengan secret: APK di-zipalign, ditandatangani, diverifikasi (`apksigner verify`), application ID dicek harus `com.tools.app`, dan SHA-256 dibuat.
- Push tag `v*` tanpa secret akan gagal, supaya rilis tidak pernah berisi APK tanpa tanda tangan.

## Catatan keamanan

AOSP testkey bersifat publik, jadi tanda tangan ini hanya menjaga kontinuitas update
(sertifikat yang sama antar versi), bukan membuktikan keaslian pembuat APK. Karena itu
updater (Phase 6) wajib memverifikasi SHA-256 dan identitas paket sebelum memasang.
