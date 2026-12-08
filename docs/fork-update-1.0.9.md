# Update ke upstream 1.0.6 + Android 1.2.2 (versi fork 1.0.9-ytrust)

Status: merge `6a661cb` di `main`, diverifikasi lewat GitHub Actions, dirilis sebagai
`v1.0.9-ytrust`.

## Kenapa angkanya 1.0.9, bukan 1.0.7

Skema fork `<patch upstream + 1>-ytrust` akan menghasilkan `1.0.7-ytrust`, tetapi
tag itu sudah dipakai (rilis 2026-12-05). Versi fork tidak boleh mundur karena
updater membandingkan versi, jadi dipakai nomor berikutnya yang bebas.

| Upstream | Versi fork | Catatan |
| --- | --- | --- |
| 1.0.5 desktop / Android 1.1.0 | 1.0.7-ytrust | |
| Android 1.2.0 | 1.0.8-ytrust | desktop tidak berubah |
| **1.0.6 desktop / Android 1.2.2** | **1.0.9-ytrust** | `1.0.7` dan `1.0.8` sudah dipakai |
| 1.0.7 desktop (nanti) | 1.0.10-ytrust | |

Aturan praktisnya: ambil `<patch upstream + 1>`, kalau tag itu sudah ada pakai
nomor berikutnya yang lebih besar dari versi fork sekarang. Pemetaan lengkap ada
di `docs/fork-updates.md`.

## Apa yang masuk (24 commit, `aba7322`-an → `e1e634d`)

Desktop (11 berkas `src/` + `Cargo.*` + `installer` + metainfo Linux):

| Area | Perubahan |
| --- | --- |
| Mini player | progress strip bisa di-seek (#475); playback tetap jalan semenit setelah minimize (#427) |
| Stream | fallback dari HLS yang audio playlist-nya mati; preferensi AV1 dihormati di backend otomatis (#412) |
| Teks | label "auto-generated" tidak dobel di menu subtitle (#453) |
| Feed | blok pertama grid Home diisi per baris penuh (#480) |
| Akun | channel yang diikuti sebelum sign-in tidak hilang saat ganti akun (#465); sign-in browser tidak menggantung di Windows (#348) |

Android (22 berkas, `versionName = 1.2.2`):

| Area | Perubahan |
| --- | --- |
| Mini player | mini player mengambang, kontrol pemutar diperbarui (Android 1.2.1) |
| Layar | keluar fullscreen saat perangkat ditegakkan, termasuk kalau fullscreen dibuka menyamping (#488); rotasi tablet dipulihkan (#454) |
| System bar | ikon system bar mengikuti tema aplikasi (#467) |
| Live chat | live chat lewat sign-in browser lebih dulu (#481) |
| Teks/angka | magnitudo view-count & waktu terbit di feed non-Inggris (#454 area) |
| Tes baru | `LocaleParseTest`, `RotationExitTest` |

## Konflik merge (5 berkas)

| Berkas | Penyelesaian |
| --- | --- |
| `Cargo.toml` | `1.0.9-ytrust` (versi fork) |
| `Cargo.lock` | ambil upstream, lalu `cargo metadata` menulis ulang versi paket `streamtube` → `1.0.9-ytrust` |
| `README.md` | README fork utuh; bagian versi + contoh `attestation`/`ISCC` diganti ke 1.0.9 |
| `installer/streamtube.iss` | versi 1.0.9 (upstream hanya mengubah angka + nama upstream) |
| `.github/workflows/android.yml` | daftar tes: **tetap** mengecualikan `ScreensTest` (flaky, butuh YouTube), **plus** `LocaleParseTest` dan `RotationExitTest` dari upstream |

Tidak ada konflik di `src/updater.rs` (upstream tidak menyentuhnya kali ini), dan
`Android/.../MainActivity.kt` ikut upstream tapi urutan
`super.onCreate → setTheme → enableEdgeToEdge` tetap utuh.

## Patch fork yang diverifikasi masih menempel

Checklist `docs/runbook-update-upstream.md` dijalankan setelah merge:

| Cek | Hasil |
| --- | --- |
| teks "Stream Tube" di UI | hanya `res/xml/file_paths.xml` (path internal) |
| `splash_background` | `#FFFFFFFF` (terang) / `#FF0F0F0F` (gelap) |
| tema | `values/`, `values-v31/`, `values-night/`, `values-night-v31/` lengkap |
| manifest | `MainActivity` → `Theme.StreamTube.Splash` |
| `MainActivity.kt` | `super.onCreate` → `setTheme` → `enableEdgeToEdge` |
| `AppUpdater.kt` | `REPO = "zuher5/YTRust"`, `ALLOWED_REPOS = listOf(REPO)` |
| header `AppLogo` | tanpa `append("Stream ")`/`append("Tube")` |
| desktop vs upstream | `git diff --stat upstream/main -- src/` → 8 berkas (patch fork saja) |

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (branch `ci/check`) | 48097550443 | success — `cargo build`/`test --release --locked`, packaging, cek libmpv+Vulkan |
| `android.yml` (branch `ci/check`) | 48099126858 | success — unit test offline, `assembleRelease`, `apksigner verify` |
| `release.yml` (tag) | lihat bawah | `check` + `windows` + `android` + `publish` |

Artefak: `YTRust-1.0.9-ytrust-windows-x64.zip`, `YTRust-1.0.9-setup.exe`,
`YTRust-Android-1.2.2.apk`, `SHA256SUMS.txt` (keempatnya diverifikasi checksum
setelah unduh).
