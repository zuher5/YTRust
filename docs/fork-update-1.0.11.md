# Update ke upstream 1.0.7 (versi fork 1.0.11-ytrust)

Status: merge `56a9db4` di `main`, diverifikasi lewat GitHub Actions, dirilis sebagai
`v1.0.11-ytrust`.

## Kenapa angkanya 1.0.11

Upstream menandai **v1.0.7** (desktop) dan **android-v1.2.3** pada commit yang
sama (`0d2435f`, "Release 1.0.7 (Android 1.2.3)", 2026-12-13). Skema fork
`<patch upstream + 1>-ytrust` = `1.0.8-ytrust`, tetapi `1.0.8`, `1.0.9`, dan
`1.0.10` sudah terpakai, jadi dipakai nomor bebas berikutnya.

| Upstream | Versi fork | Catatan |
| --- | --- | --- |
| 1.0.6 + 59 commit (`ba5f3e1`) | 1.0.10-ytrust | rilis sebelumnya |
| **1.0.7 / Android 1.2.3 (`0d2435f`)** | **1.0.11-ytrust** | `1.0.8`/`1.0.9`/`1.0.10` sudah dipakai |
| 1.0.8 desktop (nanti) | ikuti aturan yang sama | |

## Apa yang masuk (84 commit, `ba5f3e1` → `0d2435f`)

84 commit (57 non-merge), 75 berkas, +6232/−2343. Desktop 42 berkas
(+3551/−378), Android 22 berkas (+685/−66), sisanya `vendor/`, `Cargo.*`,
`README.md`, `packaging/`, `installer/`, `.github/`.

Desktop (`src/`, `Cargo.*`, `vendor/`):

| Area | Perubahan |
| --- | --- |
| Kecepatan & caption | Daftar kecepatan diganti **slider 0.25×–2×** (chip cepat + tombol −/+); **slider ukuran caption** dan opsi **perataan caption** (3 posisi) di menu caption dan Settings › Player; **caption YouTube bergaya** (lirik, karaoke, warna, posisi) digambar native lewat `subrandr` mpv; lirik manual muncul lagi dan baris ganda dari cue yang bertumpuk hanya tampil sekali |
| Picture-in-picture | **Auto-PiP saat jendela di-minimize**; jendela PiP **ingat ukuran dan posisi**; tombol expand di PiP; kontrol volume di mini player dan PiP; kedipan tepi PiP diperbaiki; frame terakhir tetap tampil saat jendela minimized berhenti decode |
| Pemutar | **Rotasi video** 90°/180°/270° per video (menu gear + Settings); **layar tetap menyala** saat memutar (Windows lewat `Win32_System_Power`, Linux X11/XWayland/Wayland lewat `x11rb` screensaver — `src/idle_inhibit.rs`); tombol download menampilkan **progres** dan "Downloaded"; HLS panjang tidak lagi kehilangan segmen di tabel proxy (resume bersuara); slider kecepatan menggantikan daftar |
| Feed & UI | Opsi **sembunyikan Home feed**; Subscriptions **mengingat filter terakhir**; scroll-wheel volume di atas video bisa dimatikan (opt-in); **Hide vs Not interested** dipisah dengan Undo, "Not interested" mengirim sinyal ke YouTube, daftar video tersembunyi di Settings; komentar dibungkus kartu di jendela sempit sehingga Up Next tampil lebih dulu; hasil pencarian di tengah pada jendela lebar; panah di saran pencarian mengisi kotak pencarian; query/histori panjang tetap di dalam kotak; drag jendela dari top bar di Windows |
| Perbaikan | Cache gambar tetap dalam batas memori saat scroll panjang; DeArrow thumbnail (ranking submission, frame acak, fallback YouTube); sesi browser kedaluwarsa dilaporkan; membersihkan watch history dari dialog tidak lagi menutup aplikasi; mini player expand kembali ke tab yang memutar; kanji Jepang memakai glyph Jepang di Linux; `Ctrl+W`/tab lain tidak terpengaruh |
| Teks | **Portugis (Brasil)** `pt` ditambahkan; string Hide/Undo, rotasi, kartu komentar, dan sesi kedaluwarsa disinkronkan ke semua locale |

Android (`versionName` naik ke upstream `1.2.3`, 22 berkas):

| Area | Perubahan |
| --- | --- |
| Feed | **Not interested** di menu setiap video (menyembunyikan dari feed, dengan Undo); daftar video tersembunyi di Settings › Feed & content |
| Pemutar | Fullscreen dibuka/ditutup mulus + swipe mengikuti jari (#500); floating mini player ditutup dengan swipe/fling ke bawah; video menu action selesai setelah menu tertutup |
| Live chat | Token kirim diambil saat dibutuhkan, pesan jelas saat stream hanya menerima chat dari sign-in Google; emoji channel tampil sebagai gambar |
| Akun | Tontonan dikirim ke **YouTube history** akun (TV code) lewat `WatchReporter.kt` (+ `WatchReporterTest.kt`); unduhan di-queue di scope aplikasi sehingga tidak nyangkut "Waiting to download…" |
| Update | Build debug tidak menawarkan update; baris update di Settings tidak lagi menggeser layout saat memeriksa |

## Konflik merge (4 berkas)

Pratinjau `git merge-tree` memperkirakan tepat 4 berkas, dan merge sebenarnya
cocok:

| Berkas | Penyelesaian |
| --- | --- |
| `Cargo.toml` | versi fork `1.0.11-ytrust`; `[patch.crates-io]` upstream dipertahankan; dependency baru upstream (`Win32_System_Power`, `Win32_System_Threading`, `x11rb`) ikut masuk |
| `Cargo.lock` | versi paket `streamtube` = `1.0.11-ytrust`, tanpa edit tangan; divalidasi `cargo metadata` (OK) |
| `README.md` | README fork utuh (Windows-only, YTRust, tautan upstream untuk Linux/macOS); versi di teks diperbarui ke `1.0.11-ytrust` / `YTRust-1.0.11-setup.exe` |
| `installer/streamtube.iss` | `AppVersion "1.0.11"`, `AppName "YTRust"`, `OutputBaseFilename=YTRust-{#AppVersion}-setup` |

Auto-merge bersih tapi tetap diperiksa karena fork mempatch file yang sama:
`src/ui/app.rs` (upstream +396/−12), `src/ui/mod.rs` (+14/−3),
`src/ui/pages/settings.rs` (+107/−7), `AppUpdater.kt` (+6/−0, guard
`BuildConfig.DEBUG`), `SettingsScreen.kt` (+42/−7), `.github/workflows/release.yml`.

## Patch fork yang diverifikasi masih menempel

| Cek | Hasil |
| --- | --- |
| Updater desktop | `REPO`/`RELEASES_PAGE` = `zuher5/YTRust`, `RELEASE_REPOS` hanya `[REPO]` |
| Judul jendela | 5 lokasi `"{} - YTRust"` di `src/ui/app.rs` (upstream menggeser nomor baris) |
| Judul awal + tray | `src/main.rs` `title: "YTRust"`, `src/tray.rs` tooltip `YTRust` |
| Ikon | `src/ui/app_icon.rs` ikon YouTube tetap (`update_menu_icon()` tanpa argumen); `crate::ui::youtube_icon` ada, `logo`/`wordmark` tidak |
| Hero update dialog | `crate::ui::youtube_icon(px(72.))`, judul `YTRust {version}` |
| `diff upstream/main..HEAD -- src/` | hanya 8 berkas patch fork (`assets.rs`, `main.rs`, `tray.rs`, `ui/app.rs`, `ui/app_icon.rs`, `ui/mod.rs`, `ui/pages/settings.rs`, `updater.rs`) |
| Android `app_name` | `YTRust` di `res/values/strings.xml` |
| Android updater | `REPO = "zuher5/YTRust"`, `ALLOWED_REPOS = listOf(REPO)` |
| Splash | `splash_background` = `#FFFFFFFF` (terang) / `#FF0F0F0F` (gelap); `Theme.StreamTube.Splash` ada di `values/`, `values-v31/`, `values-night/`, `values-night-v31/` |
| `MainActivity.kt` | urutan `super.onCreate` → `setTheme(R.style.Theme_StreamTube)` → `enableEdgeToEdge()` |
| Header Android | `Scaffolds.kt` `AppLogo` hanya `ic_brand_mark`, tanpa wordmark |
| Teks "Stream Tube" di UI Android | hanya path internal (`Download/Stream Tube`, `Stream Tube/`) dan komentar |
| Nama APK | `dist/YTRust-Android-${versionName}.apk` → `YTRust-Android-1.2.3.apk` |

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`) | `49498345321` | success, 8m50s (`cargo build --release --locked` + `cargo test --release --locked`) |
| `android.yml` (`ci/check`) | `49498370825` | success, 7m05s (unit test + `assembleRelease` + `apksigner verify`) |

## Artefak rilis yang diharapkan

- `YTRust-1.0.11-ytrust-windows-x64.zip`
- `YTRust-1.0.11-setup.exe`
- `YTRust-Android-1.2.3.apk` (ditandatangani keystore fork)
- `SHA256SUMS.txt`

## Catatan khusus

- `ScreensTest` tetap dikeluarkan dari gate CI fork (butuh YouTube langsung,
  flaky); upstream menambah `WatchReporterTest` yang offline dan belum masuk
  daftar `--tests` fork — boleh ditambahkan nanti.
- `gpui-pre-wgpu/src/cosmic_text_system.rs` berubah besar di upstream
  (kanji Jepang di Linux). Diff fork-vs-upstream di `vendor/` kosong, jadi patch
  RTL lama tidak lagi jadi pembeda.
- Android `versionName` **tidak** diberi sufiks `-ytrust` supaya perbandingan
  versi `AppUpdater` tetap jalan.
