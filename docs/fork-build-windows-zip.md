# Build rilis: ZIP + setup.exe (Windows saja)

Status: **diterapkan dan sudah dipakai rilis** (`v1.0.3-ytrust`); mudah dibalik dengan `git revert`.
Tujuan: Windows saja, dua artefak — ZIP portable dan installer `setup.exe`.
Linux dan macOS tidak dibangun.

## Hasil akhir

| Workflow | Sebelum | Sesudah |
| --- | --- | --- |
| `.github/workflows/windows.yml` | build + test, lalu installer (Inno) **dan** ZIP | build + test, lalu **setup.exe + ZIP** (`YTRust-*`) |
| `.github/workflows/release.yml` | job `linux` + `windows`, unggah setup.exe, tar.gz, ZIP | job `windows` saja, unggah setup.exe + ZIP |
| `.github/workflows/linux.yml` | ada | **dihapus** |

## Isi ZIP

`YTRust-<versi>-windows-x64.zip` dan `YTRust-<versi-numerik>-setup.exe`

```
streamtube.exe          # biner (nama internal tetap)
libmpv-2.dll            # dipin + SHA-256 di workflow
streamtube.portable     # penanda mode portable
vulkan/vulkan-1.dll     # loader Vulkan bundled, untuk PC tanpa driver Vulkan
vulkan/LICENSE.txt
README.md
LICENSE.txt
```

Langkah yang tetap dipertahankan dari upstream: build `--locked`, `cargo test`,
unduh libmpv dari rilis shinchiro yang dipin, build Vulkan loader dari tag
terpin, dan cek bahwa libmpv bisa dimuat hanya dengan loader bundled.

## Alur rilis

1. `git tag v0.7.6-alpha && git push origin v0.7.6-alpha` (tag harus sama dengan
   `version` di `Cargo.toml`).
2. Job `check` memvalidasi tag, job `windows` membangun ZIP.
3. Job `publish` membuat **draft release** berisi ZIP + `SHA256SUMS.txt` +
   attestation provenance; publikasi manual dari halaman Releases.

Judul draft sekarang `YTRust <versi>`; nama file ZIP memakai `YTRust-`.

## Konsekuensi yang perlu diketahui

- **Update dalam aplikasi tetap dari upstream.** `src/updater.rs` tidak diubah:
  ia mencari aset `*-setup.exe` dari repo `Avaneesh-Inamdar/Stream-Tube-Desktop`,
  jadi pembaruan otomatis masih berjalan seperti Stream Tube. ZIP milik fork
  tidak dipakai updater (memang disengaja: backend ikut upstream).
- Kalau nanti updater diarahkan ke repo fork, `pick_asset()` harus diajari
  menerima `.zip`; saat ini ia hanya menerima `*setup.exe` (Windows) dan
  `*.tar.gz`/`*.AppImage` (Linux). Itu perubahan backend, bukan frontend.
- Sisa hal "platform lain" yang belum dihapus dan tidak dipakai build:
  `installer/` (Inno), `packaging/linux/`, `mobile/android/`, dan bagian
  Linux/macOS di README. Semuanya tidak ikut terbangun, jadi sengaja dibiarkan
  supaya diff dengan upstream tetap kecil.

## Verifikasi

- Kedua workflow lolos parse YAML (jobs: `check`, `windows`, `publish`).
- Langkah packaging dicek ulang terhadap berkas yang disalin; `pwsh` tidak ada
  di sandbox Linux ini, jadi skrip PowerShell-nya belum dieksekusi lokal.
- Build & test Rust tidak terpengaruh perubahan ini (110 test tetap lulus).

## Kebijakan ukuran

Build penuh hanya dijalankan di GitHub Actions; artefak (ZIP, `dist/`,
`target/`, `third_party/vulkan/`) tidak disimpan di mesin kerja. `target/` saja
sekitar 12 GB, jadi setelah verifikasi lokal semuanya dihapus dan `.gitignore`
sudah mengabaikan semuanya. Hasil build ada di artifact run
(`Windows build` → `windows-x64`) atau di release `v0.8.0-ytrust`.
