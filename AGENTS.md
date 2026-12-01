# AGENTS.md — YTRust

Repo: klien YouTube pihak ketiga. `core/` dan `shared/` Rust, `mobile/android/` Slint 1.17 + Java (RustFerry), `desktop/` Slint. minSDK 26.

## Konteks wajib sebelum menyentuh UI

Sebelum mengubah file apa pun di `mobile/android/src/app/` atau `mobile/android/src/features/player/ui/`, baca dua file ini dan patuhi 100%:

- `docs/design/DESIGN_SYSTEM.md` — token warna, tipografi, spasi, komponen
- `docs/design/UI_SPEC.md` — spesifikasi tiap layar, dp per elemen, urutan tugas

Jangan mulai menulis kode UI sebelum kedua file itu dibaca di sesi yang sama.

## Aturan keras (jangan dilanggar tanpa izin eksplisit)

1. **Nol literal warna di luar file tema.** Semua warna hanya boleh berasal dari `mobile/android/src/app/theme.slint` (Slint) atau `mobile/android/src/features/player/ui/Theme.java` (Java). Dilarang menulis `#1a2b3c` atau `0xFF1A2B3C` di file lain. Kalau butuh warna baru, tambahkan token dulu.
2. **Satu warna aksen: `#ff5252`.** Tidak ada pink/merah lain. Warna aksen hanya untuk: state aktif, fokus, progress, dan teks aksi tunggal. Bukan untuk background tombol penuh.
3. **Tidak ada glyph Unicode sebagai ikon.** `▶ Ⅱ ⛶ ⏭ ‹ ✓ ×` dilarang. Semua ikon = `Path` 24-viewbox di Slint atau `VectorDrawable` di Java, diambil dari Material Symbols (Apache 2.0).
4. **Tidak ada tombol teks berwarna sebagai toggle.** Toggle = `SettingRow` dengan `Switch`. Filter = `Tab` dengan indikator garis 2dp. Aksi di layar video = `ControlButton` 80×55dp ikon+label.
5. **Target sentuh minimal 44dp**, kontrol utama player 56dp, tombol play 72dp.
6. **Semua string lewat `UiText.tr`.** Jangan hardcode teks UI, termasuk teks baru. Tambahkan key ke `core/src/locales.json` untuk 12 bahasa (minimal en + id terisi, sisanya fallback en).
7. **Setiap elemen interaktif punya `accessible-role` dan `accessible-label`.** Toggle wajib `accessible-role: checkbox` + `accessible-checked`.
8. **Jangan menyalin kode, layout XML, atau drawable dari NewPipe.** NewPipe GPLv3; YTRust hanya meniru pola tata letak dan angka dp. Ikon ambil dari Material Symbols.
9. **Satu komponen untuk satu peran.** Dilarang membuat varian paralel (`VideoCard` lama + `StreamItem` baru hidup bersamaan). Saat mengganti komponen, hapus yang lama dan perbaiki semua pemakainya dalam commit yang sama.
10. **Jangan menambah dependency baru** (library Android, crate, atau paket npm) tanpa menanyakan dulu.

## Alur kerja yang diharapkan

- Kerjakan satu tugas dari `docs/design/UI_SPEC.md` bagian "Urutan tugas" per sesi, berurutan. Jangan melompat.
- Setelah tiap tugas: jalankan `cargo check` di `mobile/android/`, pastikan `ui.slint` terkompilasi, lalu laporkan file yang diubah.
- Sebelum commit, cek ulang terhadap "Checklist penerimaan" di akhir `UI_SPEC.md`. Tulis hasil checklist di pesan commit atau laporan akhir.
- Jika sebuah instruksi di spec bentrok dengan kode yang ada, ikuti spec dan sebutkan bentroknya di laporan. Jangan diam-diam memilih sendiri.

## Build dan verifikasi

```bash
# cek kompilasi Rust + Slint
cd mobile/android && cargo check

# build debug APK (butuh Android SDK/NDK terpasang)
cargo ferry build --debug

# format & lint
cargo fmt --all
cargo clippy --all-targets -- -D warnings
```

Uji manual minimal di emulator 360×640 dan 412×820, tema gelap, bahasa Indonesia dan Jerman (untuk cek label panjang).

## Gaya kode

- Slint: nama komponen `PascalCase`, properti `kebab-case`, satu komponen per peran, properti `in`/`out` dideklarasikan eksplisit.
- Java: tanpa library UI eksternal, pakai View klasik, konstanta dp lewat helper `dp(int)` yang sudah ada.
- Rust: `cargo fmt` default, tanpa `unwrap()` di jalur UI.
- Commit: `ui(scope): ringkasan singkat`, contoh `ui(feed): ganti VideoCard dengan StreamItem 96dp`.

## Yang TIDAK boleh diubah tanpa diminta

- Logika ekstraksi stream di `core/` dan `Media3StreamEngine.java`
- Struktur navigasi `tab`/`screen`/`auxiliary` (boleh ditata ulang tampilannya, bukan model datanya)
- Penanganan safe-area insets dan hardware back yang sudah ada
- Versi dependency di `Cargo.toml` dan `ferry.toml`
