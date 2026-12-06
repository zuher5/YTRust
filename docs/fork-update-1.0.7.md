# Update ke upstream 1.0.5 + adopsi APK Android (versi fork 1.0.7-ytrust)

Status: sudah di-merge ke `main`, dibangun & dirilis lewat GitHub Actions
(run 47544167303, tag `v1.0.7-ytrust`, rilis Latest pada 2026-12-05).

Ini rilis besar: untuk pertama kalinya berkas rilis fork memuat **APK**, dan
untuk pertama kalinya kode desktop upstream 1.0.5 masuk setelah sempat tertinggal
di 1.0.4.

## Dari mana ke mana

| | Sebelum (1.0.6-ytrust) | Sesudah (1.0.7-ytrust) |
| --- | --- | --- |
| Basis desktop | upstream 1.0.3 | upstream **1.0.5** (`292882c` dst.) |
| Android | tidak ada di fork (`mobile/` dikembalikan ke upstream) | **`Android/StreamTube-Android/`** milik upstream 1.1.0, APK ditandatangani keystore fork |
| Berkas rilis | ZIP + `setup.exe` | ZIP + `setup.exe` + **APK** + `SHA256SUMS.txt` |
| Updater | sudah membaca `zuher5/YTRust` (sejak 1.0.5) | tidak berubah |

Merge `eec60f0`: upstream `aba7322` ("Android 1.1.0: live chat, YouTube-style
fullscreen, Shorts fixes"), 348 berkas berubah.

| Area | Berkas |
| --- | --- |
| `Android/` | 113 (aplikasi upstream, masuk apa adanya) |
| `src/` | 47 (desktop 1.0.5: versi + opsi hapus installer setelah update, dll.) |
| `mobile/` | 32 (**dihapus** — digantikan `Android/`) |
| `vendor/` | 142 (`gpui-pre-windows`, patch `gpui-pre` ikut upstream) |
| sisanya | `Cargo.toml`/`Cargo.lock`, `README.md`, `installer/`, `.github/workflows/*` |

## Konflik & cara menyelesaikannya

Tujuh konflik, semuanya rutin:

| Berkas | Penyelesaian |
| --- | --- |
| `Cargo.toml`, `Cargo.lock` | versi fork `1.0.7-ytrust` dipertahankan; lock divalidasi `cargo metadata` |
| `README.md` | README fork utuh (Windows-only, YTRust, credits NewPipe) |
| `src/updater.rs` | ambil versi upstream, lalu tempel ulang patch fork (`zuher5/YTRust`) |
| `src/ui/app.rs` | logika upstream, judul jendela tetap "- YTRust", logo/wordmark tetap dibuang |
| `installer/streamtube.iss` | versi 1.0.7 |
| `.github/workflows/release.yml` | `publish.needs` ditambah `android` |
| `mobile/` vs `Android/` | `mobile/` dihapus bersih; `Android/` identik dengan upstream |

## APK: sekarang milik fork, bukan lagi build yatim

Sampai 1.0.6 fork tidak merilis APK sama sekali. Di 1.0.5 sempat ada
`YTRust-Android-1.0.5-ytrust.apk` (65,9 MB) dari `mobile/` fork sendiri, tapi
jalur itu dihentikan karena terlalu berat dirawat.

Keputusan 1.0.7: **pakai aplikasi Android upstream apa adanya**, fork hanya
mengurus tanda tangan. Alasannya:

- Kode fitur tetap 100% upstream → merge berikutnya tidak konflik di Android.
- Tanda tangan tetap milik fork → populer di rilis fork, tidak bergantung pada
  keystore pihak lain.
- Android upstream sudah matang (live chat, fullscreen ala YouTube, Shorts).

### Keystore rilis

- Dibuat sekali dengan `keytool`: RSA 4096, alias `ytrust`, masa berlaku 10000 hari.
- Disimpan **di luar repo**: `~/keys/ytrust-release.jks`, password di
  `~/keys/ytrust-release.txt` (chmod 600, tidak pernah dicetak ke log).
- Tidak bisa diunduh ulang dari GitHub. Kalau hilang, semua pengguna harus
  mencopot APK lama sebelum memasang yang baru (tanda tangan berbeda).

### Secret repo (Settings → Secrets → Actions)

| Nama | Isi |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `base64 -w0 ~/keys/ytrust-release.jks` |
| `ANDROID_STORE_PASSWORD` | password keystore |
| `ANDROID_KEY_ALIAS` | `ytrust` |
| `ANDROID_KEY_PASSWORD` | password key |

### Perubahan CI

- `.github/workflows/android.yml` (milik upstream, dipakai fork): decode keystore
  dari secret → `gradlew assembleRelease` → `apksigner verify` → unggah artefak.
- Action dinaikkan ke major Node 24: `checkout@v7`, `setup-java@v6`,
  `android-actions/setup-android@v4`, `gradle/actions/setup-gradle@v6`,
  `upload-artifact@v7`; di `android-release.yml`: `download-artifact@v8`.
- `release.yml`: job `publish` sekarang `needs: [check, windows, android]`,
  jadi rilis tidak akan terbit dengan APK hilang.

## Skema versi

- Desktop: `1.0.7-ytrust` (upstream 1.0.5 + 2), tag `v1.0.7-ytrust`.
- Android: `versionName` mengikuti upstream (`1.1.0`), dan nama berkasnya juga
  masih nama upstream: `StreamTube-Android-1.1.0.apk`. Penamaan fork
  (`YTRust-Android-<v>.apk`) baru berlaku di 1.0.8.

## Artefak rilis

| Berkas | Ukuran |
| --- | --- |
| `YTRust-1.0.7-ytrust-windows-x64.zip` | 64,9 MB |
| `YTRust-1.0.7-setup.exe` | 45,4 MB |
| `StreamTube-Android-1.1.0.apk` | 5,2 MB (signed + `apksigner verify`) |
| `SHA256SUMS.txt` | 286 B |

Run 47544167303: check 5s, **android 7m57s**, **windows 14m52s**, publish 14s —
semuanya hijau pada percobaan pertama.

## Catatan

- Rilis 1.0.6 sempat gagal di job attestation (timeout `rekor.sigstore.dev`);
  rerun tanpa perubahan kode langsung hijau. Bukan masalah build.
- `mobile/` fork yang lama tetap bisa dilihat di branch `archive/android-1.0.5`.
- Riwayat berikutnya: 1.0.8 = rebrand Android + perbaikan splash + updater APK ke
  repo fork (`docs/fork-update-1.0.8.md`).
