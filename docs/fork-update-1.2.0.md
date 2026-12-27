# Rilis 1.2.0-ytrust — merge upstream 1.2.0 (Android 1.2.4)

Mulai rilis ini penomoran fork mengikuti upstream apa adanya (`<versi upstream>-ytrust`).
Semua release dan tag lama di `zuher5/YTRust` (`v0.8.0-ytrust` … `v1.0.12-ytrust`) sudah
dihapus; riwayat git tetap utuh.

## Basis upstream

- Tag `v1.2.0` (Stream Tube 1.2.0, rilis 2026-12-23) dan `android-v1.2.4`.
- `upstream/main` = `09b6101` (2026-12-27, merge PR #778).
- 164 commit (31 PR) di atas merge terakhir `0d2435f`: 119 file, +7583/−963.

Perubahan besar upstream yang ikut masuk:

- **Caption Auto-translate** (PR #604, `4922f73`) + perbaikan `f97c0b1` dan `2d573e9`:
  saat YouTube menolak/membatasi terjemahan (HTTP 429), proxy menyajikan caption asli
  dan memberi toast sekali per track ("YouTube isn't translating captions right now,
  so these are the original ones"). Ini menutup kegagalan "subtitle tidak muncul" saat
  `tlang` ditolak.
- `src/taskbar_progress.rs` baru, media controls, perbaikan player scripts &
  segmen HLS yang terputus, default Audio track kembali otomatis, interface size
  scaling, batas caption di dalam frame video, slider caption, perbaikan rotasi,
  relative date, dll.
- Android 1.2.4: lokalisasi UI (Rusia), bahasa perangkat untuk metadata NewPipe,
  perbaikan crash fullscreen landscape, dll.

## Patch fork yang dipertahankan

- Branding: judul jendela/tray/About `YTRust` (5 titik judul di `app.rs`), ikon
  YouTube tetap, README fork, `[patch.crates-io]`.
- `src/updater.rs` tetap hanya membaca release `zuher5/YTRust`
  (`REPO`/`RELEASE_REPOS`/`RELEASES_PAGE`, `pick_asset` menolak URL repo lain).
- Android: `AppUpdater.kt` `REPO = "zuher5/YTRust"` + `ALLOWED_REPOS = listOf(REPO)`,
  `app_name`/teks `YTRust`, ikon & splash fork, `versionName` tetap upstream (`1.2.4`),
  nama APK `YTRust-Android-1.2.4.apk`, `Download/Stream Tube` dan `applicationId`
  tidak diubah.
- Perbaikan Auto-translate fork (`1.0.13-ytrust`, belum sempat dirilis terpisah):
  - `Player::set_translate_lang(code, cx)` di `src/player/controller.rs`: pilih
    bahasa langsung menerapkan track sumber (aktif → preferensi → original →
    default → track 0), satu kali tulis setting (`caption_translate`,
    `captions_enabled`, `captions_lang`), toast `Auto-translate: <bahasa>`, dan
    tidak mematikan caption bila video tanpa track.
  - `applied_translate` di `Player` + `apply_settings()` me-reapply caption saat
    setting translate berubah meski track sama.
  - `view.rs`: handler bahasa memanggil `set_translate_lang` + `cx.notify()`; klik
    track tidak lagi menghapus `caption_translate` (track jadi sumber terjemahan);
    centang baris track memakai `cur == Some(i)`.
  - Unit test: `translated_track_adds_tlang_to_every_url`,
    `same_language_or_off_is_not_translated`,
    `source_track_prefers_current_then_preferred_then_original`.

## Konflik merge (25) dan resolusinya

| Berkas | Resolusi |
| --- | --- |
| `Cargo.toml`, `Cargo.lock` | versi `1.2.0-ytrust`; `cargo metadata --locked` OK |
| `installer/streamtube.iss` | `AppVersion "1.2.0"` + komentar build fork |
| `README.md` | sisi fork (Windows-only), Rust 1.92+, refs versi 1.2.0 |
| `.github/workflows/linux.yml` | modify/delete: tetap dihapus (fork tidak pakai) |
| `.github/workflows/android.yml` | gate fork (tanpa `ScreensTest`, `-PliveScreens`), plus `VideoMetadataLocaleTest` baru |
| `src/i18n/locales/*.json` (15) | ambil upstream (sudah memuat "Auto-translate") |
| `Android/.../SettingsScreen.kt` | ambil versi upstream yang terlokalisasi, branding `YTRust` dipertahankan; `values/settings_strings.xml` disesuaikan |
| `src/player/controller.rs` | gabung patch fork dengan kode upstream (toast refused translation, `finished_png`, test queue/screenshot, helper + test translate) |
| `src/player/view.rs` | pertahankan patch fork (`set_translate_lang`, track tidak clear translate, centang) |
| `src/ui/app.rs` | ambil `bg_opened = (0, 0)` upstream + judul `YTRust` |

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`, `146384f`) | [52043079104](https://github.com/zuher5/YTRust/actions/runs/52043079104) | sukses (build + unit test `--locked`) |
| `android.yml` (`ci/check`, `146384f`) | [52043082382](https://github.com/zuher5/YTRust/actions/runs/52043082382) | sukses (gate fork + `VideoMetadataLocaleTest`) |
| `release.yml` (`v1.2.0-ytrust`) | — | — |

## Artefak rilis yang diharapkan

- `YTRust-1.2.0-ytrust-windows-x64.zip`
- `YTRust-1.2.0-setup.exe`
- `YTRust-Android-1.2.4.apk`
- `SHA256SUMS.txt`
