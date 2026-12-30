# Riwayat update upstream di fork YTRust

Satu baris per rilis, dengan dokumen rinciannya.

**Kalau pengguna bilang "update upstream":** jangan mulai dari dokumen ini —
buka [`runbook-update-upstream.md`](runbook-update-upstream.md) dan kerjakan
langkah 0–6 di sana; dokumen ini dipakai sebagai riwayat dan skema versi. Skema versi fork:
`<versi upstream>-ytrust` (desktop); Android memakai `versionName` upstream.
Sejak rilis `1.2.0-ytrust`, semua release dan tag lama (`v0.8.0-ytrust` sampai
`v1.0.12-ytrust`) dihapus dan penomoran fork mengikuti upstream apa adanya
(`1.2.0` → `1.2.0-ytrust`). Versi fork tidak boleh mundur: kalau versi yang sama
sudah terpakai, pakai versi berikutnya yang lebih besar. Riwayat lama di bawah
tetap dicatat untuk referensi.

| Rilis | Basis upstream | Isi utama | Dokumen |
| --- | --- | --- | --- |
| `1.0.3-ytrust` | 1.0.2 | rilis pertama yang memakai `setup.exe` + catatan update | — |
| `1.0.4-ytrust` | 1.0.3 | 19 commit upstream: player, riwayat, jendela, RTL (`gpui-pre-wgpu`) | `fork-update-1.0.3.md` |
| `1.0.5-ytrust` | 1.0.4 (tanpa merge) | updater dipaku ke `zuher5/YTRust`; APK masih dari `mobile/` fork | `fork-update-1.0.5.md` |
| `1.0.6-ytrust` | 1.0.5 (tanpa merge) | `mobile/` dikembalikan ke upstream, job APK dihentikan, arsip `archive/android-1.0.5` | `fork-update-1.0.5.md` |
| `1.0.7-ytrust` | 1.0.5 (`eec60f0`) | desktop 1.0.5 + adopsi `Android/StreamTube-Android` upstream 1.1.0, APK ditandatangani keystore fork | `fork-update-1.0.7.md` |
| `1.0.8-ytrust` | Android 1.2.0 (`81c7122`) | rebrand Android (nama, ikon, splash), updater APK ke repo fork, nama `YTRust-Android-<v>.apk` | `fork-update-1.0.8.md` |
| `1.0.9-ytrust` | 1.0.6 desktop + Android 1.2.2 (`6a661cb`) | mini player (desktop+Android), HLS/AV1, sign-in browser, rotation exit, system bar ikut tema; nomor 1.0.7/1.0.8 sudah terpakai jadi dipakai 1.0.9 | `fork-update-1.0.9.md` |
| `1.0.10-ytrust` | 59 commit setelah 1.0.6 (`ba5f3e1`) | A-B repeat, ganti akun, skala antarmuka 50–150%, smooth scrolling, autoscroll klik-tengah, full-res rendering, unduhan MP4 lebih kecil, menu kartu channel, dedupe HLS, pembungkusan RTL, locale Polandia; Android: navigasi/settings Rusia + inline seekbar | `fork-update-1.0.10.md` |
| `1.0.11-ytrust` | 1.0.7 + Android 1.2.3 (`0d2435f`) | slider kecepatan 0.25–2×, slider ukuran + perataan caption, caption bergaya (subrandr), auto-PiP saat minimize, PiP ingat ukuran/posisi + tombol expand, layar tetap menyala, rotasi video 90/180/270°, sembunyikan Home feed, Hide vs Not interested + Undo, locale Portugis (Brasil); Android: Not interested, fullscreen swipe, mini player swipe-down, watch history ke akun, live chat emoji; `1.0.8`/`1.0.9`/`1.0.10` sudah terpakai jadi dipakai 1.0.11 | `fork-update-1.0.11.md` |
| `1.0.12-ytrust` | 1.0.7 + cherry-pick PR upstream #604 (`5f61902`) | subtitle **Auto-translate** seperti youtube.com: pilih salah satu 21 bahasa di Subtitles/CC, track caption diterjemahkan YouTube lewat `tlang`; hanya desktop | `fork-update-1.0.12.md` |
| `1.2.0-ytrust` | 1.2.0 + Android 1.2.4 (`09b6101`) | 164 commit upstream (31 PR): perbaikan caption Auto-translate + fallback saat YouTube menolak terjemahan (HTTP 429) + toast sekali per track, `taskbar_progress` baru, player scripts, segmen HLS tahan putus, media controls, audio track default, interface scaling, caption bounds/slider, locale Android (Rusia), dll; plus patch fork Auto-translate (pilih bahasa langsung terapkan, track jadi sumber terjemahan, centang menu, `apply_settings` re-apply); release & tag lama dihapus | `fork-update-1.2.0.md` |
| `1.2.5-ytrust` | 1.2.5 (`2468493`) | 40 commit / 34 PR upstream: Auto-translate sekarang **ikut upstream** (patch fork di `controller.rs`/`view.rs` dibuang), ikon ikut aksen dari upstream tetap dimatikan di Android oleh fork (satu ikon YouTube tetap), precise seek, caption alignment, installer cleanup, dll | `fork-update-1.2.5.md` |
| `1.2.6-ytrust` | 1.2.5 + patch fork | perkuat sesi browser "Connect": ambil `Set-Cookie` rotasi dari balasan YouTube, simpan/cek `expires_at` cookie sign-in, tandai expired pada 401/403/`loggedOut`; Android tetap 1.2.5 | `fork-update-1.2.6.md` |

Urutan kerja setiap merge upstream (tidak berubah sejak 1.0.3):

1. `git fetch upstream` → `git merge upstream/main` (merge, bukan rebase).
2. Selesaikan konflik rutin: `Cargo.toml`, `Cargo.lock`, `README.md`, kadang
   `src/updater.rs`, `src/ui/app.rs`, `installer/streamtube.iss`,
   `.github/workflows/release.yml`.
3. Naikkan versi desktop (`<versi upstream>-ytrust`) + `installer/streamtube.iss`,
   validasi `Cargo.lock` dengan `cargo metadata`.
4. Verifikasi lewat GitHub Actions di branch `ci/check` (`tools/ci-build.sh`),
   tidak pernah build lokal (`AGENTS.md`).
5. Tag `v<versi>` → tunggu `release.yml` hijau → publikasikan draft
   (`--draft=false` → `--prerelease=false` → `--latest`).

Dokumen pendukung: `fork-ytrust.md` (branding & fitur fork),
`fork-mobile.md` (Android: adopsi, rebrand, splash, keystore),
`fork-build-windows-zip.md` (isi ZIP portable).
