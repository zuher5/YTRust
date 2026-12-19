# Rilis 1.0.12-ytrust — Auto-translate caption (cherry-pick PR upstream #604)

Bukan merge upstream baru: `upstream/main` masih di `0d2435f` (1.0.7 / Android 1.2.3).
Rilis ini membawa **PR upstream #604** (`5f61902`, masih terbuka di upstream,
lolos CI linux+windows) ke fork.

## Kenapa angkanya 1.0.12

Nomor berikutnya yang bebas setelah `1.0.11-ytrust`.

## Isi

| Area | Perubahan |
| --- | --- |
| Menu Subtitles/CC | Baris **Auto-translate** di atas "Off": 21 bahasa, bahasa antarmuka di urutan pertama. Pilihan disimpan (`caption_translate`, default mati) dan dipakai juga di video berikutnya |
| Perilaku | URL track caption (`vtt`/`json3`/`srv3`) diberi parameter `tlang=<kode>` (menggantikan `tlang` lama), sehingga YouTube sendiri yang menerjemahkan; caption bergaya/srv3 tetap jalan. Dilewati bila track sudah berbahasa itu. Memilih track asli mematikan auto-translate; memilih bahasa saat caption mati otomatis menyalakan track pilihan |
| Teks | String `Auto-translate` di 15 locale |
| Tes | Unit test `caption_translate_tests` untuk penambahan/penggantian `tlang` |

Berkas: `src/player/controller.rs` (+81), `src/player/view.rs` (+38/−1),
`src/store.rs` (+3), 15 `src/i18n/locales/*.json` (+1 masing-masing). Total
18 berkas, +136/−1.

## Konflik / patch fork

Cherry-pick bersih tanpa konflik (`git cherry-pick 5f61902`). PR hanya menyentuh
`src/player/*`, `src/store.rs`, dan locale — tidak bersinggungan dengan patch
fork (judul jendela, ikon YouTube, `updater.rs`, rebrand Android).

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`) | `50462694115` | success, 11m50s (`cargo build --release --locked` + `cargo test --release --locked`) |
| `release.yml` (`v1.0.12-ytrust`) | `50463871149` | success — windows + android + publish |

## Artefak rilis yang diharapkan

- `YTRust-1.0.12-ytrust-windows-x64.zip`
- `YTRust-1.0.12-setup.exe`
- `YTRust-Android-1.2.3.apk` (tidak berubah dari 1.0.11)
- `SHA256SUMS.txt`
