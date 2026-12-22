# Rilis 1.0.13-ytrust — perbaikan Auto-translate caption

Bukan merge upstream baru: `upstream/main` masih di `0d2435f` (1.0.7 / Android 1.2.3).
Rilis ini memperbaiki alur **Auto-translate** yang di-cherry-pick dari PR upstream
#604 di 1.0.12.

## Masalah di 1.0.12

Laporan pengguna: memilih bahasa di Subtitles/CC → Auto-translate sebagian besar
tidak memunculkan subtitle sama sekali; kadang caption muncul dalam bahasa asli dan
setting Auto-translate kembali Off. Workaround-nya: pilih bahasa lalu klik track
caption dari daftar bawaan.

Penyebab di kode 1.0.12:

| # | Masalah | Lokasi |
| --- | --- | --- |
| 1 | Saat captions off, pilihan track sumber hanya `pick_caption(captions_lang)` dengan fallback index 0 dan bila kosong memanggil `set_caption(None)` yang justru mematikan captions. Tidak ada fallback ke track original/default. | `view.rs` handler bahasa |
| 2 | Handler bahasa tidak memanggil `cx.notify()` pada view (hanya `t.menu = None`). | `view.rs` |
| 3 | Klik track caption menghapus `caption_translate` — jadi mengklik track sesudah memilih bahasa membuat caption tampil dalam bahasa asli dan setting Auto-translate kembali Off. | `view.rs` baris track |
| 4 | Centang baris track hilang saat translate aktif (`cur == Some(i) && translate.is_empty()`), tidak ada tanda state apa pun di menu. | `view.rs` |
| 5 | `apply_settings()` tidak me-reapply caption bila track sama tetapi `caption_translate` berubah. | `controller.rs` |

## Perbaikan

- `Player::set_translate_lang(code, cx)` baru di `src/player/controller.rs`:
  - `code == ""` (Off): clear `caption_translate`, re-apply caption yang sedang aktif,
    tidak menyentuh `captions_enabled`.
  - `code != ""`: pilih track sumber lewat `translate_source_index()` (track aktif →
    bahasa preferensi → bahasa original → `default_caption_index` → track 0),
    tulis setting sekali (`caption_translate`, `captions_enabled = true`,
    `captions_lang`), langsung `apply_caption()` (URL `tlang`), lalu toast
    konfirmasi `Auto-translate: <bahasa>`; bila video tidak punya track caption,
    caption tidak dimatikan dan muncul toast "Subtitles/closed captions unavailable".
- `apply_caption()` mencatat `applied_translate` di `Player`; `apply_settings()`
  ikut me-reapply bila nilai translate berubah meski track sama.
- `view.rs`: handler bahasa memanggil `set_translate_lang` + `cx.notify()`.
- `view.rs`: klik track caption **tidak lagi** menghapus `caption_translate`; track
  yang dipilih menjadi sumber terjemahan saat Auto-translate aktif (mematikan
  terjemahan lewat opsi **Off** di submenu Auto-translate). Centang baris track
  kembali memakai `cur == Some(i)`.
- Unit test baru: `translated_track_adds_tlang_to_every_url`,
  `same_language_or_off_is_not_translated`,
  `source_track_prefers_current_then_preferred_then_original`.

## Berkas

`src/player/controller.rs`, `src/player/view.rs`, `Cargo.toml`, `Cargo.lock`,
`installer/streamtube.iss`, `README.md`, `AGENTS.md`, `docs/fork-updates.md`,
`docs/fork-update-1.0.13.md`.

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`) | — | — |
| `release.yml` (`v1.0.13-ytrust`) | — | — |

## Artefak rilis yang diharapkan

- `YTRust-1.0.13-ytrust-windows-x64.zip`
- `YTRust-1.0.13-setup.exe`
- `YTRust-Android-1.2.3.apk` (tidak berubah dari 1.0.11/1.0.12)
- `SHA256SUMS.txt`
