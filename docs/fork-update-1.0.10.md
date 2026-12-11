# Update ke upstream 1.0.6+ (versi fork 1.0.10-ytrust)

Status: merge `9f845eb` di `main`, diverifikasi lewat GitHub Actions, dirilis sebagai
`v1.0.10-ytrust`.

## Kenapa angkanya 1.0.10

Upstream belum menandai rilis baru setelah `v1.0.6`; yang masuk adalah **59 commit**
di `upstream/main` sesudah tag itu (`e1e634d` → `ba5f3e1`). Skema fork tetap
`<patch upstream + 1>-ytrust` = `1.0.7-ytrust`, tetapi `1.0.7`, `1.0.8`, dan
`1.0.9` sudah terpakai, jadi dipakai nomor bebas berikutnya.

| Upstream | Versi fork | Catatan |
| --- | --- | --- |
| 1.0.6 desktop / Android 1.2.2 | 1.0.9-ytrust | |
| **1.0.6 + 59 commit (`ba5f3e1`)** | **1.0.10-ytrust** | `1.0.7`/`1.0.8`/`1.0.9` sudah dipakai |
| 1.1.0 desktop (nanti) | ikuti aturan yang sama | |

## Apa yang masuk (59 commit, `e1e634d` → `ba5f3e1`)

Desktop (40 berkas: `src/`, `Cargo.*`, `installer`, `vendor/gpui-pre`):

| Area | Perubahan |
| --- | --- |
| Pemutar | A-B repeat (loop dua titik) dengan shortcut dan penanda di progress bar; tahan **Space** untuk 2x sementara; tombol **Fill the window**; opsi **full-resolution rendering**; label 8K dan 60fps; volume dengan roda mouse di kontrol volume |
| Antarmuka | Skala antarmuka 50–150% + `Ctrl + + / - / 0`; smooth scrolling (bisa dimatikan); middle-click autoscroll opsional (default mati) |
| Akun | Ganti akun langsung dari menu avatar, halaman "Switch account" seperti youtube.com, "Add account" di Settings |
| Feed & kartu | Kartu channel memakai menu channel dan menyembunyikan kartu channel yang diblokir; tombol sembunyikan video (x) di kartu; middle-click channel membuka tab baru |
| Unduhan | Kualitas MP4 lebih kecil dan menu unduhan dikelompokkan |
| Teks | Polandia (`pl`) ditambahkan (14 locale); perbaikan pembungkusan baris RTL di `gpui-pre` |
| Stream | Deduplikasi URL stream di proxy dan HLS playlist aktif tidak lagi terbuang dari cache |
| Lain-lain | Sign-in memakai browser default bila Chromium-based; macOS menahan tidur saat playback; opsi "stop video" alih-alih mini player; pembersihan warning compiler |

Android (`versionName` tetap `1.2.2`, 14 berkas):

| Area | Perubahan |
| --- | --- |
| Navigasi & Settings | Entri navigasi dan settings dilokalkan (Rusia), `locales_config.xml`, item pencarian settings di-cache |
| Pemutar | Inline seekbar tetap di dalam pemutar |
| Lain-lain | `ScreensTest` ikut upstream (tetap dikecualikan dari gate CI fork) |

## Konflik merge (6 berkas)

| Berkas | Penyelesaian |
| --- | --- |
| `.github/workflows/android.yml` | versi fork: `setup-gradle@v6`, daftar tes tetap mengecualikan `ScreensTest`, nama APK `dist/YTRust-Android-*.apk` |
| `.github/workflows/linux.yml` | dihapus — fork tidak punya job Linux |
| `README.md` | README fork dipertahankan (YTRust, `assets/youtube.svg`, "A Windows fork of Stream Tube") + bullet fitur baru upstream (middle-click autoscroll, slide-over sidebar), daftar bahasa digabung |
| `src/ui/app.rs` | logika upstream + judul jendela `"{} - YTRust"`, blok logo topbar dibuang, hero memakai `crate::ui::youtube_icon`, parsing versi menerima `YTRust` |
| `src/ui/app_icon.rs` | patch fork: ikon YouTube tunggal, tanpa perhitungan accent upstream (`update_menu_icon()` tanpa argumen) |
| `src/ui/mod.rs` | `youtube_icon` dipertahankan, `logo()`/`wordmark()` dibuang, field palette `overlay` yang tak terpakai dihapus, `rem_size_for_scale` dijepit ke `UI_SCALE_MIN/MAX` |

## Patch fork yang diverifikasi masih menempel

| Cek | Hasil |
| --- | --- |
| judul jendela | `"{} - YTRust"` (4 tempat) |
| hero/logo | `crate::ui::youtube_icon(px(72.))`, tidak ada pemanggil `ui::logo`/`ui::wordmark` |
| `src/updater.rs` | `REPO`/`RELEASE_REPOS`/`RELEASES_PAGE` = `zuher5/YTRust` |
| `README.md` | header fork utuh |
| `installer/streamtube.iss` | `AppVersion "1.0.10"` |
| `Cargo.toml` / `Cargo.lock` | `1.0.10-ytrust`, `[patch.crates-io]` utuh, `cargo metadata` OK |
| teks "Stream Tube" di Android | hanya `res/xml/file_paths.xml` (path internal) |
| `splash_background` | `#FFFFFFFF` (terang) / `#FF0F0F0F` (gelap) |
| `MainActivity.kt` | `super.onCreate` → `setTheme` → `enableEdgeToEdge` |
| `AppUpdater.kt` | `REPO = "zuher5/YTRust"`, `ALLOWED_REPOS = listOf(REPO)` |
| diff `src/` vs upstream | hanya 8 berkas patch fork |
| marker konflik | 0 |

## Verifikasi CI

| Workflow | Run | Commit | Hasil |
| --- | --- | --- | --- |
| `windows.yml` (branch `ci/check`) | 48823602139 | `9f845eb` | success — `cargo build`/`test --release --locked` |
| `android.yml` (branch `ci/check`) | 48826491692 | `9f845eb` | success — unit test offline, `assembleRelease`, `apksigner verify` |
| `release.yml` (tag `v1.0.10-ytrust`) | lihat bawah | — | `check` + `windows` + `android` + `publish` |

Artefak: `YTRust-1.0.10-ytrust-windows-x64.zip`, `YTRust-1.0.10-setup.exe`,
`YTRust-Android-1.2.2.apk`, `SHA256SUMS.txt`.
