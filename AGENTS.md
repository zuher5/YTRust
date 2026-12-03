# AGENTS.md — YTRust

Fork dari [Stream Tube](https://github.com/Avaneesh-Inamdar/Stream-Tube-Desktop)
(Rust + GPUI). Fokus fork: branding YTRust, UI bergaya NewPipe, dan updater yang
membaca repo ini. Desktop ada di `src/`, `installer/`, `packaging/`.

## Keadaan repo (penting)

- **`mobile/android/` sengaja dibiarkan sama persis dengan upstream.** Fork tidak
  lagi mengembangkan app Android; APK tidak dibangun dan tidak dirilis. Jangan
  menambahkan fitur, tema, atau perbaikan Slint/Java di sana tanpa diminta —
  merge upstream berikutnya harus bersih di direktori itu.
- Kerja Android lama milik fork disimpan di branch `archive/android-1.0.5`
  (spec UI-nya masih ada di `docs/design/`). Kalau perlu dilanjutkan:
  `git checkout archive/android-1.0.5 -- mobile/`.
- Rilis hanya untuk Windows (ZIP portable + installer Inno) lewat
  `.github/workflows/release.yml`; tidak ada job Linux/macOS/Android.

## Aturan fork

1. **Versi** `<patch upstream + 1>-ytrust` di `Cargo.toml` + `installer/streamtube.iss`
   (bagian numerik saja untuk Inno). Rilis: tag `v<versi>`, misal `v1.0.6-ytrust`.
   Workflow menolak jalan kalau tag tidak sama dengan `v` + versi di `Cargo.toml`.
2. **Updater hanya membaca `zuher5/YTRust`** (`src/updater.rs`: `REPO`,
   `RELEASE_REPOS`, `RELEASES_PAGE`). Jangan pernah menerima aset dari repo
   upstream: Stream Tube akan menimpa build fork. Ada tesnya.
3. **Branding**: judul jendela/tray/About = YTRust; string i18n tetap "Stream Tube"
   supaya kunci terjemahan di `src/i18n/locales/*.json` tidak pecah.
4. **Merge upstream** dengan `git merge upstream/main`, bukan rebase. Konflik yang
   rutin muncul hanya `Cargo.toml`, `Cargo.lock`, `README.md`; pertahankan versi
   fork dan README fork.
5. Commit message: `tipe(scope): ringkasan` (contoh `feat(updater): ...`).

## Build dan verifikasi

```bash
cargo check                     # desktop
cargo test --bin streamtube     # unit test (updater, downloads, store, ...)
cargo fmt --all && cargo clippy --all-targets -- -D warnings
```

Linux butuh `libxcb1-dev libxkbcommon-dev libxkbcommon-x11-dev` untuk menautkan
test; build Windows/rilis dilakukan di CI, bukan lokal.

## Dokumen

- `docs/fork-mobile.md` — kenapa mobile kembali ke upstream dan cara membaliknya
- `docs/fork-update-1.0.4.md` — catatan merge upstream 1.0.3 + updater fork
- `docs/fork-build-windows-zip.md` — cara build ZIP/installer Windows
- `docs/fork-ytrust.md` — ringkasan rebrand
