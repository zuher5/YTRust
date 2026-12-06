# Riwayat update upstream di fork YTRust

Satu baris per rilis, dengan dokumen rinciannya.

**Kalau pengguna bilang "update upstream":** jangan mulai dari dokumen ini —
buka [`runbook-update-upstream.md`](runbook-update-upstream.md) dan kerjakan
langkah 0–6 di sana; dokumen ini dipakai sebagai riwayat dan skema versi. Skema versi fork:
`<patch upstream + 1>-ytrust` (desktop); Android memakai `versionName` upstream.

| Rilis | Basis upstream | Isi utama | Dokumen |
| --- | --- | --- | --- |
| `1.0.3-ytrust` | 1.0.2 | rilis pertama yang memakai `setup.exe` + catatan update | — |
| `1.0.4-ytrust` | 1.0.3 | 19 commit upstream: player, riwayat, jendela, RTL (`gpui-pre-wgpu`) | `fork-update-1.0.3.md` |
| `1.0.5-ytrust` | 1.0.4 (tanpa merge) | updater dipaku ke `zuher5/YTRust`; APK masih dari `mobile/` fork | `fork-update-1.0.5.md` |
| `1.0.6-ytrust` | 1.0.5 (tanpa merge) | `mobile/` dikembalikan ke upstream, job APK dihentikan, arsip `archive/android-1.0.5` | `fork-update-1.0.5.md` |
| `1.0.7-ytrust` | 1.0.5 (`eec60f0`) | desktop 1.0.5 + adopsi `Android/StreamTube-Android` upstream 1.1.0, APK ditandatangani keystore fork | `fork-update-1.0.7.md` |
| `1.0.8-ytrust` | Android 1.2.0 (`81c7122`) | rebrand Android (nama, ikon, splash), updater APK ke repo fork, nama `YTRust-Android-<v>.apk` | `fork-update-1.0.8.md` |

Urutan kerja setiap merge upstream (tidak berubah sejak 1.0.3):

1. `git fetch upstream` → `git merge upstream/main` (merge, bukan rebase).
2. Selesaikan konflik rutin: `Cargo.toml`, `Cargo.lock`, `README.md`, kadang
   `src/updater.rs`, `src/ui/app.rs`, `installer/streamtube.iss`,
   `.github/workflows/release.yml`.
3. Naikkan versi desktop (`<patch upstream + 1>-ytrust`) + `installer/streamtube.iss`,
   validasi `Cargo.lock` dengan `cargo metadata`.
4. Verifikasi lewat GitHub Actions di branch `ci/check` (`tools/ci-build.sh`),
   tidak pernah build lokal (`AGENTS.md`).
5. Tag `v<versi>` → tunggu `release.yml` hijau → publikasikan draft
   (`--draft=false` → `--prerelease=false` → `--latest`).

Dokumen pendukung: `fork-ytrust.md` (branding & fitur fork),
`fork-mobile.md` (Android: adopsi, rebrand, splash, keystore),
`fork-build-windows-zip.md` (isi ZIP portable).
