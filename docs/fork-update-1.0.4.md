# Update ke upstream 1.0.3 (versi fork 1.0.4-ytrust)

Status: sudah di-merge ke `main`, build & rilis lewat GitHub Actions.

## Apa yang berubah di upstream

Rentang `59fad98` (1.0.2, basis rilis fork sebelumnya) → `b8d9075` (1.0.3):
19 commit, 39 berkas. Isinya hampir semuanya perbaikan player dan jaringan:

| Area | Perbaikan |
| --- | --- |
| Player | autoplay, SponsorBlock mute, mini player, beban playback lebih ringan |
| Riwayat | ping watch-history pakai versi client live (#346), echo watchtime lokal yang telat diabaikan |
| Jendela | posisi & ukuran dipulihkan setelah restart, `rem_size` ikut `ui_scale` (#337), mini player sembunyi saat video selesai |
| Jaringan | fallback 302 dengan idle timeout + retry cepat, retry bot-check lewat IP family lain |
| Teks | judul RTL (Arab/Hebrew) tidak terpotong lagi di Linux |

Berkas baru yang menonjol: `vendor/gpui-pre-wgpu/` (crate GPUI WGPU/cosmic-text
dengan satu tambalan urutan glyph kanan-ke-kiri, ±9k baris vendor) dan patch
`[patch.crates-io] gpui-pre-wgpu` di `Cargo.toml`. Crate ini wajib ikut
ter-commit; tanpa itu fix RTL hilang dan build Linux gagal.

## Rencana update (sudah dijalankan)

1. `git fetch upstream` (menarik juga branch & tag baru upstream).
2. `git branch backup/pre-upstream-1.0.3` di `b2618b6` sebagai jaring aman.
3. `git merge upstream/main` di `main` fork (bukan rebase).
4. Konflik yang muncul cuma 3, semuanya kecil:
   - `Cargo.toml` — versi: diambil versi fork, patch `gpui-pre-wgpu` dari upstream ikut masuk.
   - `Cargo.lock` — versi paket `streamtube` disetel ke versi fork, lalu divalidasi
     ulang dengan `cargo metadata` (bukan edit tangan).
   - `README.md` — README fork (Windows-only, YTRust, credits) dipertahankan utuh.
5. `src/` tidak ada konflik meski fork juga menyentuh `src/ui/app.rs`,
   `src/ui/mod.rs`, `src/main.rs`, `src/ui/pages/settings.rs`.
6. Build desktop divalidasi lokal dengan `cargo check` → exit 0
   (14 warning dead-code lama, tidak ada yang baru dari merge).
   Build Windows lewat GitHub Actions (job Android dihapus di 1.0.6, lihat
   `docs/fork-mobile.md`).

## Skema versi fork

`<patch upstream + 1>-ytrust`, sekarang `1.0.4-ytrust`.

- Tag: `v1.0.4-ytrust` (tag `v1.0.3-ytrust` sudah dipakai rilis sebelumnya).
- `parse_version()` membaca `1.0.4-ytrust` sebagai (1,0,4,0,0); rilis upstream
  1.0.3 menjadi (1,0,3,9,0), jadi build fork tetap dianggap lebih baru dan
  updater tidak menawarkan turun versi.
- `mobile/android/ferry.toml` ikut disetel: `version = "1.0.4"`,
  `display_version = "1.0.4-ytrust"` (sejak 1.0.6 `mobile/` kembali ke upstream,
  jadi angka versinya juga kembali ke `0.1.0` upstream).
- Installer Inno Setup memakai bagian numerik saja: `AppVersion 1.0.4`.

## Artefak rilis

| Berkas | Isi |
| --- | --- |
| `YTRust-1.0.4-ytrust-windows-x64.zip` | portable: exe + libmpv + Vulkan loader + penanda `streamtube.portable` |
| `YTRust-1.0.4-setup.exe` | installer Inno Setup (nama file pakai versi numerik) |

Workflow `release.yml` menolak jalan kalau tag tidak sama dengan `v` + versi di
`Cargo.toml`, jadi push tag harus setelah commit versi.

## Catatan kecil

- `vendor/gpui-pre-wgpu` menambah ukuran repo; itu disengaja upstream.
- Artifact build mobile (`mobile/android/target`, 3.1G) dihapus dari sandbox
  setelah merge; CI membangunnya ulang dari nol.

## Updater mengarah ke repo fork (1.0.5-ytrust)

`src/updater.rs` sebelumnya membaca `api.github.com/repos/Avaneesh-Inamdar/Stream-Tube-Desktop/releases`,
jadi popup update di build fork menawarkan rilis upstream — dan memasangnya akan
menimpa YTRust. Sekarang:

- `REPO` = `zuher5/YTRust`, `RELEASE_REPOS` hanya repo itu; aset dari upstream
  ditolak walaupun GitHub sempat mencantumkannya (`pick_asset`), ada tesnya.
- `RELEASES_PAGE` = `https://github.com/zuher5/YTRust/releases` (tombol "release page").
- Pemeriksaan versi: tag `v1.0.5-ytrust` > `1.0.5-ytrust`? tidak; `v1.0.4-ytrust`
  lebih lama; rilis upstream `v1.0.3` juga lebih lama, jadi tidak ada tawaran
  turun versi.
- Instal otomatis hanya Windows, dan hanya setelah SHA-256 unduhan sama dengan
  `digest` yang dilaporkan GitHub (aset rilis sudah punya digest).

Build 1.0.4 dan sebelumnya masih menunjuk upstream, jadi perlu pasang 1.0.5
sekali secara manual; setelah itu popup update datang dari repo fork.
