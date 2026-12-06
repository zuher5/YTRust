# Update ke upstream Android 1.2.0 (versi fork 1.0.8-ytrust)

Status: sudah di-merge ke `main`, dibangun & dirilis lewat GitHub Actions
(run 47648683405, tag `v1.0.8-ytrust`, rilis Latest).

Dokumen ini mencatat **pembagian** update upstream per sisi, karena desktop dan
Android di upstream bergerak dengan irama berbeda.

## Ringkas: sisi mana ikut kapan

| Sisi | Upstream terakhir yang masuk | Rilis fork |
| --- | --- | --- |
| Desktop (Windows) | `292882c` — "Bump desktop version to 1.0.5 + opsi hapus installer setelah update" (2026-12-05) | **1.0.7-ytrust** |
| Android | `cd470b7` — "Android 1.2.0: end screens, Up next countdown, More videos, player top bar" (2026-12-05) | **1.0.8-ytrust** |

Jadi update upstream 1.0.8 memang **Android-only**: commit `cd470b7` hanya
menyentuh 13 berkas `Android/**`, `README.md`, dan `.github/workflows/android.yml`
— tidak ada satu pun berkas desktop. Di 1.0.8 kode desktop tidak berubah, hanya
nomor versinya (`Cargo.toml`, `Cargo.lock`, `installer/streamtube.iss`).

## Apa yang berubah di upstream (`aba7322` → `cd470b7`)

| Area | Perubahan |
| --- | --- |
| End screen | `data/innertube/EndScreen.kt` baru: kartu video akhir diparse dari respons pemutar |
| Up next | `WatchViewModel.kt`, `PlayerOverlays.kt`: hitung mundur "Up next" + tombol putar sekarang |
| More videos | `PlayerSheet.kt`, `PlayerControls.kt`: daftar video lain di bawah pemutar |
| Top bar pemutar | `FullscreenActions.kt`, `PlayerOverlays.kt`: bar atas ala YouTube |
| Setelan | `Settings.kt`, `SettingsScreen.kt`: pref untuk fitur di atas |
| Tes | `EndScreenTest.kt` (baru) |
| Rilis | `Android/RELEASE_NOTES.md`, `app/build.gradle.kts` (`versionName = 1.2.0`) |

## Rencana update (sudah dijalankan)

1. `git fetch upstream` → 1 commit baru + tag `android-v1.2.0`.
2. `git merge upstream/main` (merge, bukan rebase). Konflik hanya `README.md`
   (21 blok): diambil versi fork utuh.
3. Versi fork dinaikkan: `Cargo.toml` → `1.0.8-ytrust`, `Cargo.lock` disetel lalu
   divalidasi `cargo metadata` (bukan edit tangan), `installer/streamtube.iss`
   1.0.7 → 1.0.8.
4. Rebrand fork di atas kode upstream (lihat bawah).
5. Verifikasi lewat CI saja (tidak ada build lokal, lihat `AGENTS.md`):
   `android.yml` + `windows.yml` di branch `ci/check`, baru tag.

## Rebrand Android (patch fork, 20 berkas)

| Bagian | Sebelum (upstream) | Sesudah (fork) |
| --- | --- | --- |
| `app_name` + teks UI | Stream Tube | YTRust (`strings.xml`, `SettingsScreen`, `AccountScreen`, dialog update, OPML) |
| Ikon launcher | gradien ungu/merah upstream | ikon YouTube resmi (`assets/youtube.svg` di desktop), termasuk `ic_launcher_monochrome` |
| Splash | adaptive icon di atas `window_background` (night `#0F0F0F`) | `@drawable/ic_splash_logo`: vector polos 288dp di atas `@color/splash_background` (lihat revisi di bawah) |
| Header tab | wordmark "Stream Tube" + kotak gradien | ikon YouTube saja, tanpa teks |
| Splash pra-Android 12 | tidak ada | `@drawable/launch_background` (layer-list) |
| Tema activity | `Theme.StreamTube` | `Theme.StreamTube.Splash`, lalu `setTheme(R.style.Theme_StreamTube)` |
| Updater | `Avaneesh-Inamdar/Stream-Tube-Desktop` | `zuher5/YTRust` (satu-satunya repo yang diterima) |
| Nama APK | `StreamTube-Android-<v>.apk` | `YTRust-Android-<v>.apk` |

Sengaja **tidak** diubah: `applicationId` (`com.streamtube.app`), folder unduhan
`Download/Stream Tube`, nama DB, `User-Agent` — sama seperti desktop yang
mempertahankan `streamtube.db`/`STREAMTUBE_*`. Mengganti `applicationId` berarti
aplikasi lain: data pengguna hilang dan update tidak bisa menimpa.

### Splash: dua penyebab, dua perbaikan

1. Latar hitam → `window_background` mode gelap `#0F0F0F` dipakai sebagai
   `windowSplashScreenBackground`. Sekarang `splash_background` = `#FFFFFFFF` di
   `values/` **dan** `values-night/`.
2. Ikon terlihat terbalik/ter-mask → ikon splash memakai adaptive icon
   (`@mipmap/ic_launcher`), yang di-mask & di-scale oleh sistem. Sekarang
   `windowSplashScreenAnimatedIcon` menunjuk `@drawable/ic_splash_logo`, vector
   polos tanpa `group` transform.
3. Tambahan: `enableEdgeToEdge()` dulu dipanggil **sebelum** `super.onCreate()`.
   Urutan sekarang `super.onCreate()` → `setTheme(...)` → `enableEdgeToEdge()`.

## Skema versi

Desktop tetap `<patch upstream + 1>-ytrust` → `1.0.8-ytrust`, tag
`v1.0.8-ytrust` (sama dengan versi di `Cargo.toml`, dijaga `check` job).

Android memakai `versionName` upstream apa adanya (`1.2.0`), tidak diberi akhiran
`-ytrust`: `AppUpdater` membaca versi dari nama berkas
(`extractApkVersion`, regex `\d+\.\d+\.\d+(-\w+)?`) lalu membandingkannya dengan
`BuildConfig.VERSION_NAME`, jadi angka yang sama di kedua sisi paling aman.
Konsekuensinya APK 1.2.0 upstream dan 1.2.0 fork dianggap setara, dan itu tidak
masalah karena tanda tangannya berbeda (tidak bisa saling menimpa).

## Artefak rilis 1.0.8-ytrust

| Berkas | Ukuran | Isi |
| --- | --- | --- |
| `YTRust-1.0.8-ytrust-windows-x64.zip` | 64,9 MB | portable: exe + libmpv + Vulkan loader |
| `YTRust-1.0.8-setup.exe` | 45,4 MB | installer Inno Setup |
| `YTRust-Android-1.2.0.apk` | 5,2 MB | aplikasi upstream, rebrand fork, ditandatangani keystore fork |
| `SHA256SUMS.txt` | 282 B | checksum ketiganya |

## Verifikasi yang dilakukan

| Cek | Hasil |
| --- | --- |
| `android.yml` (branch `ci/check`) | run 47648118682 ✓ — unit test, build APK release, `apksigner verify`, upload artefak |
| `windows.yml` (job rilis) | ✓ 14m17s — `cargo build`+`test --release --locked` |
| Branding di APK | `resources.arsc`: ada `YTRust`, **0** sisa "Stream Tube" |
| Updater di APK | `classes*.dex`: hanya `zuher5/YTRust` (2 hit), tidak ada string repo upstream |
| Ikon & splash (render vektor → PNG, cek visual) | merah + segitiga putih menghadap **kanan**, tidak terbalik, tidak terpotong |
| Fork vs upstream | 0 commit tertinggal; `git diff upstream/main HEAD -- src/` hanya patch fork; `src/updater.rs` tidak kehilangan fungsi upstream |

Yang **tidak** bisa diverifikasi di sandbox: tampilan splash/ikon di perangkat
sungguhan (tidak ada emulator). Yang bisa dipastikan hanya resource valid,
terkompilasi `aapt` di CI, dan hasil render vektornya benar.

## Hal yang perlu diingat saat update berikutnya

- `android.yml` sekarang **tidak** menjalankan `ScreensTest`: tes itu memanggil
  YouTube sungguhan (`waitFor` 90 detik) dan timeout pada tiga run berturut di
  tes berbeda (`searchFiltersSheet`, `searchLive`). Tes offline lain tetap jalan
  plus `EndScreenTest`. Kalau mau dikembalikan, cukup tambahkan
  `--tests "com.streamtube.app.ScreensTest"` lagi.
- APK lama (ditandatangani upstream/`cargo-ferry`) harus **dicopot dulu** sekali;
  setelah itu popup update di HP menawarkan `YTRust-Android-<v>.apk` dari repo
  fork.
- Keystore rilis: `~/keys/ytrust-release.jks` (+ password di
  `~/keys/ytrust-release.txt`, tidak masuk repo). Keystore ini tidak bisa
  diunduh ulang dari GitHub — kalau hilang, pengguna harus mencopot APK lagi.
- Jangan menyentuh `.github/workflows/android-release.yml` milik upstream (dipicu
  tag `android-v*`, tidak dipakai fork); rilis fork lewat `release.yml`.

## Revisi 2026-12-06 — aset rilis ditimpa (versi tetap 1.2.0)

Permintaan: header "Stream Tube" di aplikasi masih terlihat dan splash harus ikut
tema terang/gelap. Versi tidak dinaikkan; aset `v1.0.8-ytrust` **ditimpa**.

| Perubahan | Berkas | Bukti di APK |
| --- | --- | --- |
| Wordmark header dihapus | `ui/components/Scaffolds.kt` (`AppLogo`), `drawable/ic_brand_mark.xml` baru, `ic_logo_mark.xml` dihapus | `classes*.dex` tidak lagi memuat literal `"Stream "` / `"Tube"` |
| Splash ikut tema | `values-night/colors.xml` (`#FF0F0F0F`), `values-night/themes.xml`, `values-night-v31/themes.xml` | `aapt dump resources`: `color/splash_background` punya dua konfigurasi `0xffffffff` dan `0xff0f0f0f`; `style/Theme.StreamTube.Splash` ada di `night-v31` |
| Build | CI run 47656050302 (Android, hijau) | APK baru 5.192.921 B |

Aset rilis: `YTRust-Android-1.2.0.apk` ditimpa (`gh release upload --clobber`) dan
`SHA256SUMS.txt` diperbarui; checksum ketiga berkas diverifikasi ulang setelah unduh
(`sha256sum -c`: 3/3 OK).

Konsekuensi: karena `versionName` tetap `1.2.0`, pengguna yang sudah memasang APK
lama **tidak** mendapat tawaran update dari dalam aplikasi; mereka perlu memasang
ulang manual (atau tunggu rilis fork berikutnya yang menaikkan `versionName`).
