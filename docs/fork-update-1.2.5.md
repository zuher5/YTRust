# Rilis 1.2.5-ytrust — merge upstream 1.2.5

## Basis upstream

- Tag `v1.2.5`, upstream/main `2468493` (2026-12-27, merge PR #800).
- 40 commit (34 PR) di atas `09b6101` (1.2.0). Desktop dan Android kini satu nomor
  versi: **1.2.5**.

Perubahan upstream yang ikut masuk: Auto-translate caption (PR #604), precise seek
(filmstrip) dan caption alignment di Android, ikon mengikuti warna aksen (launcher
Android + shortcut Windows), pembersihan installer yang diunduh, tombol home /
start-with-Windows, hardware decoding dipilih, perbaikan Shift+N, komentar heart
menampilkan avatar kreator, README disclaimer (tidak berafiliasi Google/YouTube), dll.

## Perubahan fork

- **Auto-translate mengikuti upstream sepenuhnya**: patch fork sebelumnya
  (`set_translate_lang`, `translate_source_index`, `applied_translate`, klik track
  mempertahankan translate) di `src/player/controller.rs` dan `src/player/view.rs`
  dibuang; kedua file sama persis dengan upstream/main.
- **Ikon tetap satu (YouTube), tidak ikut aksen**: di Android
  `StreamTubeActivity.updateAppIcon()` dibuat no-op sehingga alias ikon per-aksen
  upstream tidak dipakai; launcher memakai `@mipmap/ic_launcher` fork dan splash
  memakai `Theme.StreamTube.Splash` fork (`ic_splash_logo`).
- Branding & patch fork lain dipertahankan: judul `YTRust`, ikon desktop tetap,
  updater hanya `zuher5/YTRust`, Android `AppUpdater.kt` repo fork, header
  `ic_brand_mark`, teks `YTRust`, splash & ikon fork, gate CI Android tanpa
  `ScreensTest` (plus test baru `DeArrowTest`).

## Konflik merge (6) dan resolusinya

| Berkas | Resolusi |
| --- | --- |
| `Cargo.toml`, `Cargo.lock` | versi `1.2.5-ytrust`; `cargo metadata --locked` OK |
| `README.md` | sisi fork, refs versi 1.2.5 |
| `.github/workflows/android.yml` | gate fork + `DeArrowTest` baru, tanpa `ScreensTest`/`-PliveScreens` |
| `Android/.../Scaffolds.kt` | header fork (`ic_brand_mark`), tanpa wordmark |
| `src/updater.rs` | ambil upstream (installer cleanup), tempel ulang patch fork (`zuher5/YTRust`, test tag `-ytrust`) |

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`, `ab667ee`) | [52315215674](https://github.com/zuher5/YTRust/actions/runs/52315215674) | sukses |
| `android.yml` (`ci/check`, `ab667ee`) | [52315220404](https://github.com/zuher5/YTRust/actions/runs/52315220404) | sukses |
| `release.yml` (`v1.2.5-ytrust`) | [52317553766](https://github.com/zuher5/YTRust/actions/runs/52317553766) | sukses (`check`, `windows`, `android`, `publish`) |

## Rilis

Dipublikasikan 2026-12-28T14:59:33Z sebagai Latest, seluruh sha256 terverifikasi
dengan `sha256sum -c`.

| Aset | Ukuran | SHA-256 |
| --- | --- | --- |
| `YTRust-1.2.5-setup.exe` | 45.731.730 B | `5fd96ca30d459f64572094516cf01958344f44300a528e78d6b9ae93460c3fc1` |
| `YTRust-1.2.5-ytrust-windows-x64.zip` | 65.559.934 B | `f05ee01ebbaa1c10b5d0099438c44d4505a1614a0d39571b5d4bcf12108aec3b` |
| `YTRust-Android-1.2.5.apk` | 5.383.077 B | `efc6da07fd4828878ffff0fb1c031d4914782e016493d91f23538e8f6d2db848` |
| `SHA256SUMS.txt` | 282 B | — |
