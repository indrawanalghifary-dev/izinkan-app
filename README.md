# Izinkan (`com.izinkan.app`)

Manager GUI untuk **sroot** — izin root sementara per-UID yang otomatis hilang saat reboot,
tanpa `su` binary, tanpa daemon manager, dan tanpa `/data/adb`.

Dibuat oleh **Indrawan Alghifary**.

## Fitur
- Menanam helper `libsroot.so` (dari `tools/sroot-termux.c`, NDK r30 / Android 24 / ARM64).
- Tab **Aplikasi**: daftar semua UID beserta icon, label, package, dan tanda system/user;
  filter `Semua` / `System app` / `User app` + pencarian nama, package, atau UID.
- Tab **Diizinkan**: UID yang sedang diizinkan di kernel, tombol cabut per-UID dan cabut semua.
- Tab **Tentang**: kredit **Indrawan Alghifary** dan penjelasan cara kerja.
- Ikon adaptive vector original: perisai emerald + kunci emas.

## Cara kerja
Helper menaikkan dirinya via `prctl` gate kernel StealthRoot (`0x3F91A7C2`), lalu
mengelola allowlist UID kernel via admin-prctl `0x3F91A7C3` (`ADD=1`, `DEL=2`,
`CLEAR=3`, `COUNT=4`, maks. 16 UID, reset saat reboot). Izin berlaku per UID:
semua package yang berbagi UID itu ikut diizinkan.

## Persyaratan kernel
Gate kernel harus mengenali path native-lib `/data/app/.../com.izinkan.app-.../lib/`
dan menyediakan admin-prctl `LIST=5` (**Build G**). Pada kernel F2, aplikasi tetap
bisa membaca daftar app dan menampilkan status gate, tetapi tombol izin ditolak
`EPERM` sampai Build G dipasang.

## Build & signing
GitHub Actions (`.github/workflows/build.yml`) membangun APK release bertanda tangan
dari 4 GitHub Secrets:

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | keystore PKCS12 `.jks` (base64, 3072-bit RSA, SHA-256) |
| `KEYSTORE_PASSWORD` | password store |
| `KEY_ALIAS` | alias key (`izinkan`) |
| `KEY_PASSWORD` | password key |

Certificate DN: `C=ID, O=Izinkan, CN=Indrawan Alghifary`
(SHA-256 `adebc08dff2e92bb4ca778c00d26253760a441140974cdf4140386f0b611f87b`).
Keystore ini untuk sideload, bukan identitas Play Store.
