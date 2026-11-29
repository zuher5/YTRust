# Update ke upstream 1.0.2 (versi fork 1.0.3-ytrust)

Status: sudah di-merge ke `main`, build & rilis lewat GitHub Actions.

## Apa yang berubah di upstream

Rentang `ae25300` (0.7.6-alpha, basis fork) → `59fad98` (1.0.2): 19 commit, 46
berkas, +3130/−441 baris. Tonggak penting:

| Versi | Isi |
| --- | --- |
| 0.7.7-alpha | login watch history lewat jendela browser yang diterima Google |
| 1.0.0 | player & halaman disamakan dengan youtube.com, perbaikan live/kids/download |
| 1.0.1 | perbaikan regresi 1.0, player lebih mirip youtube.com |
| 1.0.2 | video mulai lebih cepat, playback lebih ringan, menu video youtube.com, langganan per akun |

Selain itu: dua lisensi pihak ketiga baru (ExoPlayer, SmartTube subtitles),
dependensi `unicode-linebreak` + `unicode-segmentation`, perubahan
`src/api/auth.rs` (108 baris), `innertube.rs`, `jsc.rs`, dan halaman UI.

## Rencana update (sudah dijalankan)

1. `git remote add upstream` + `git fetch upstream main`.
2. `git merge upstream/main` di `main` fork (bukan rebase, supaya commit upstream
   tetap utuh dan update berikutnya gampang).
3. Konflik yang muncul cuma 4, semuanya kecil:
   - `.github/workflows/linux.yml` — dihapus di fork, diubah upstream → tetap dihapus.
   - `Cargo.toml` — versi: diambil versi fork (`1.0.3-ytrust`), dependensi upstream.
   - `Cargo.lock` — diambil milik upstream, lalu versi paket `streamtube` disetel.
   - `src/ui/app.rs` — satu string i18n; diambil sisi upstream supaya kunci
     terjemahan cocok lagi dengan `src/i18n/locales/*.json`.
4. Perubahan frontend fork diverifikasi masih utuh setelah merge: header tanpa
   brand, `ui::youtube_icon` di hero, judul jendela/tray YTRust, ikon YouTube.
5. Build + rilis divalidasi lewat GitHub Actions (bukan lokal, hemat disk).

## Skema versi fork

`<patch upstream + 1>-ytrust`, sekarang `1.0.3-ytrust`.

- Tag: `v1.0.3-ytrust` (tidak bentrok dengan tag upstream `v1.0.2`, `v1.0.1`, …).
- `parse_version()` di updater memberi peringkat (1,0,3,0,0); rilis upstream
  1.0.2 dianggap lebih lama, jadi tidak ada tawaran "update" yang akan menimpa
  build frontend ini. Setiap update upstream berikutnya: naikkan patch-nya.

## Rilis sekarang berisi dua artefak

| Berkas | Isi |
| --- | --- |
| `YTRust-1.0.3-ytrust-windows-x64.zip` | portable: exe + libmpv + Vulkan loader + penanda `streamtube.portable` |
| `YTRust-1.0.3-setup.exe` | installer Inno Setup (nama file pakai versi numerik karena keterbatasan Inno) |

Installer tetap memakai `AppId` upstream, jadi memasang YTRust di atas instalasi
Stream Tube lama akan menjadi upgrade di tempat (data pengguna tetap).

## Catatan kecil

- Dua string i18n di `src/ui/app.rs` sempat berisi "YTRust" sementara berkas
  locale tetap "Stream Tube"; sudah dikembalikan supaya terjemahan tidak jatuh
  ke teks Inggris.
- Judul jendela tetap YTRust (bukan i18n), jadi aman.
