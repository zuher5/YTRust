# Updater dari repo fork (1.0.5) & mobile kembali ke upstream (1.0.6)

Status: keduanya sudah di `main` dan dirilis (`v1.0.5-ytrust` 2026-12-02,
`v1.0.6-ytrust` 2026-12-03). Dua rilis ini adalah "lini pendek" di antara merge
upstream 1.0.3 (1.0.4) dan upstream 1.0.5 (1.0.7): isinya keputusan fork, bukan
perubahan upstream.

## 1.0.5-ytrust — updater berhenti menunjuk repo upstream

Kode desktop tidak berubah sama sekali (diambil dari 1.0.4); yang berubah hanya
`src/updater.rs` + nomor versi.

| Sebelum | Sesudah |
| --- | --- |
| `REPO = "Avaneesh-Inamdar/Stream-Tube-Desktop"` | `REPO = "zuher5/YTRust"` |
| `RELEASE_REPOS = [REPO, "StreamTubeProject/Stream-Tube-Desktop"]` | `RELEASE_REPOS = [REPO]` (satu saja) |
| `RELEASES_PAGE` → halaman upstream | `https://github.com/zuher5/YTRust/releases` |

Alasannya: kalau updater masih menerima aset dari repo upstream, aplikasi YTRust
bisa "meng-update" dirinya menjadi Stream Tube upstream — branding fork hilang
dan datanya bisa tertimpa. Karena itu:

- Daftar repo yang dipercaya hanya satu (`[REPO]`).
- `pick_asset()` menolak URL yang bukan dari repo fork, **walaupun GitHub
  benar-benar mencantumkannya** di daftar rilis. Ada tes unit untuk itu
  (`updater::tests`), jadi penjagaan ini tidak bisa hilang tanpa CI merah.
- Tes memakai tag rilis fork (`v1.0.4-ytrust`) sebagai contoh URL yang sah, agar
  format nama berkas fork ikut teruji.

Nomor versi naik ke `1.0.5-ytrust` justru supaya build baru ini terdeteksi sebagai
lebih baru oleh updater di mesin pengguna 1.0.4 — tanpa perubahan kode fitur.

Artefak `v1.0.5-ytrust`: ZIP portable, `setup.exe`, `SHA256SUMS.txt`, plus
`YTRust-Android-1.0.5-ytrust.apk` (65,9 MB) yang masih berasal dari `mobile/` fork
sendiri.

## 1.0.6-ytrust — APK fork dihentikan, mobile kembali ke upstream

`mobile/` adalah aplikasi Android buatan fork sendiri (Rust + ferry). Ukurannya
besar (APK 65,9 MB), perawatannya berat (58 berkas, ±9.000 baris berubah di
rentang ini saja), dan tidak sebanding dengan aplikasi Android upstream yang jauh
lebih lengkap.

| Langkah | Isi |
| --- | --- |
| `f32b5d8` | `mobile/` dikembalikan ke upstream apa adanya; build APK fork dihentikan |
| `release.yml` | job `android` dihapus → `publish.needs = [check, windows]` |
| `.github/workflows/android.yml` | dihapus (waktu itu belum ada Android upstream) |
| Arsip | pekerjaan fork disimpan di branch `archive/android-1.0.5` (di-push, tidak di-merge) |
| Versi | `1.0.6-ytrust` |

Artefak `v1.0.6-ytrust` kembali dua berkas (ZIP + `setup.exe` + checksum). Ini
keputusan "sementara" yang berumur satu hari: upstream lalu merilis Android 1.1.0
yang ditulis ulang, dan di 1.0.7 fork mengadopsinya utuh — lihat
[`fork-update-1.0.7.md`](fork-update-1.0.7.md).

Satu catatan operasional: rilis 1.0.6 sempat merah di job attestation
(`rekor.sigstore.dev` timeout). Rerun tanpa mengubah kode langsung hijau; ini
gangguan layanan Sigstore, bukan masalah build.

## Pelajaran yang dipakai di rilis berikutnya

- Patch updater harus **diperiksa ulang setiap merge upstream**: `src/updater.rs`
  hampir selalu berkonflik, dan cara amannya adalah ambil versi upstream dulu,
  baru tempel ulang `zuher5/YTRust` (jangan sebaliknya).
- Jangan merilis APK dari kode fork sendiri; lebih murah memakai aplikasi upstream
  dan hanya mengganti tanda tangan.
- Kenaikan nomor versi saja (tanpa perubahan fitur) tetap perlu rilis penuh,
  karena updater membandingkan versi, bukan isi commit.
