# AGENTS.md — YTRust

Fork dari [Stream Tube](https://github.com/Avaneesh-Inamdar/Stream-Tube-Desktop)
(Rust + GPUI). Fokus fork: branding YTRust, UI bergaya NewPipe, dan updater yang
membaca repo ini. Desktop ada di `src/`, `installer/`, `packaging/`.

## Pemicu: "update upstream"

Kalau pengguna menulis "update upstream" (atau "siap update upstream", "cek
upstream baru", "merge upstream"), itu **bukan** permintaan diskusi: langsung
buka **[`docs/runbook-update-upstream.md`](docs/runbook-update-upstream.md)** dan
kerjakan langkah 0–6 di sana sampai rilis terbit. Runbook itu memuat perintah
lengkap (preflight, merge, konflik rutin, bump versi, verifikasi CI, tag, publikasi,
laporan) plus kapan boleh/haram bertanya. Jangan mengarang urutan sendiri.

Ringkas isi runbook: preflight → tentukan sisi yang berubah (desktop / Android /
dokumen saja) → `git merge upstream/main` → naikkan versi `<patch upstream + 1>-ytrust`
→ verifikasi lewat GitHub Actions di branch `ci/check` → tag → publikasikan draft.


## Build hanya di GitHub — jangan build di mesin ini

Sandbox ini 4 vCPU / 7,8 GB RAM / `/data` 20 GB. Satu `cargo check` +
`cargo test` desktop saja menghasilkan `target/` **9,4 GB** dan pemakaian RAM
penuh; build `--release` lebih berat dan bisa OOM. Karena itu:

**Dilarang menjalankan di mesin ini:**

```
cargo build | cargo check | cargo test | cargo clippy | cargo fmt | cargo run
```

Kompilasi, tes, `clippy`, packaging, dan signing semuanya dikerjakan runner
GitHub (`windows-latest`), lalu hasilnya dibaca dari sini. Kalau disk perlu
dibersihkan lagi: `rm -rf target ~/.cargo/registry ~/.cargo/git`.

## Perintah build/verifikasi (remote)

Semua perintah memakai `-R zuher5/YTRust` supaya tidak salah repo (di checkout ini
ada remote `upstream` juga).

```bash
# 1. cek kompilasi sebuah branch tanpa menyentuh main
git push origin HEAD:ci/check
gh workflow run windows.yml --ref ci/check -R zuher5/YTRust
gh run watch $(gh run list -w windows.yml -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust

# 2. lihat hasil / log gagal
gh run list --limit 5 -R zuher5/YTRust
gh run view <run-id> -R zuher5/YTRust
gh run view <run-id> -R zuher5/YTRust --log-failed

# 3. unduh artefak build Windows (ZIP + setup.exe, hanya kalau package=true)
gh workflow run windows.yml --ref ci/check -f package=true -R zuher5/YTRust
gh run download <run-id> -n windows-x64 -D ~/dist -R zuher5/YTRust

# 4. batalkan run yang tidak perlu
gh run cancel <run-id> -R zuher5/YTRust
```

Build Android juga hanya di GitHub (tidak ada Android SDK/NDK di sandbox):

```bash
tools/ci-build.sh --workflow android.yml          # bungkus: push, dispatch, tunggu, unduh APK

# atau manual:
gh workflow run android.yml --ref ci/check -R zuher5/YTRust
gh run watch $(gh run list -w Android -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust
```

`windows.yml` berisi `cargo build --release --locked` + `cargo test --release --locked`.
Push ke `main` memicunya otomatis, tetapi hanya kalau yang berubah salah satu dari:
`src/**`, `Cargo.toml`, `Cargo.lock`, `build.rs`, `assets/**`, atau workflow itu
sendiri. Perubahan `docs/**` atau `AGENTS.md` tidak memicu apa pun — pakai
`workflow_dispatch` di atas kalau tetap ingin bukti kompilasi.

`tools/ci-build.sh` membungkus langkah 1–3 (push `ci/check`, dispatch, tunggu,
unduh artefak) supaya tidak salah urutan.

Setelah bump versi action (`actions/checkout`, `upload-artifact`,
`download-artifact`, `attest-build-provenance`), verifikasi tanpa memotong rilis:

```bash
gh workflow run ci-actions.yml -R zuher5/YTRust
gh run watch $(gh run list -w "Actions self-test" -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust
```

Workflow itu hanya membuat file kecil, mengunggah/mengunduh artefak, dan menandatanganinya
— di bawah satu menit, tanpa toolchain dan tanpa `target/`.

Semua action yang dipakai:

| Action | Versi | Catatan |
| --- | --- | --- |
| `actions/checkout` | `v7` | butuh runner ≥ 2.327.1 (GitHub-hosted aman) |
| `actions/upload-artifact` | `v7` | nama artefak wajib unik per job |
| `actions/download-artifact` | `v8` | unduh *by name* + `merge-multiple`, bukan *by ID* |
| `actions/attest-build-provenance` | `v4` | butuh `id-token: write` + `attestations: write` |
| `actions/setup-java` | `v6` | `distribution: temurin`, `java-version: 21` |
| `android-actions/setup-android` | `v4` | input `packages` (paket SDK dipisah spasi) |
| `gradle/actions/setup-gradle` | `v6` | |
| `Swatinem/rust-cache` | `v2` | |

Jangan kembali ke `@v4` untuk checkout/upload/download: itu runtime Node 20 yang
sudah dihapus dari runner (23 Sep 2026) dan memunculkan annotation deprecation.

## Rilis

Rilis berisi desktop Windows (ZIP portable + installer Inno) dan APK Android,
dibuat `.github/workflows/release.yml` (jobs: `check`, `windows`, `android`,
`publish`, dengan `publish.needs: [check, windows, android]`). Tidak ada job
Linux/macOS.

```bash
# 1. naikkan versi di Cargo.toml dan installer/streamtube.iss (bagian numerik);
#    APK memakai versionName upstream di Android/StreamTube-Android/app/build.gradle.kts
# 2. commit, lalu tag harus sama dengan "v" + versi Cargo.toml
git tag -a v1.0.10-ytrust -m "YTRust 1.0.10-ytrust"
git push origin main && git push origin v1.0.10-ytrust
# 3. pantau, lalu publikasikan draft (urutan ini penting)
gh run watch $(gh run list -w release.yml -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust
gh release edit v1.0.10-ytrust -R zuher5/YTRust --draft=false
gh release edit v1.0.10-ytrust -R zuher5/YTRust --prerelease=false
gh release edit v1.0.10-ytrust -R zuher5/YTRust --latest
```

`--latest` **menolak** rilis yang masih draft/prerelease (HTTP 422), jadi dua
perintah sebelumnya harus jalan dulu. Workflow `check` gagal kalau tag tidak sama
dengan `v` + versi di `Cargo.toml`. Langkah `Attest build provenance` sesekali
gagal karena timeout `rekor.sigstore.dev` — itu gangguan sementara, ulangi dengan
`gh run rerun <run-id> --failed -R zuher5/YTRust`.

## Tanda tangan APK

APK ditandatangani keystore fork lewat 4 secret repo: `ANDROID_KEYSTORE_BASE64`,
`ANDROID_STORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Keystore
asli disimpan di luar repo (`~/keys/ytrust-release.jks`) dan tidak bisa diunduh
lagi dari GitHub. Detail + cara membuat ulang: `docs/fork-mobile.md`.

## Keadaan repo

- **`Android/StreamTube-Android/` = kode upstream + patch branding fork** (Kotlin/Gradle).
  Jangan menambah fitur di sana: setiap merge upstream harus tetap bersih, jadi
  patch fork dibatasi pada `res/` (ikon, splash, tema, `strings.xml`),
  `AndroidManifest.xml`, `MainActivity.kt`, `AppUpdater.kt`, dan teks UI.
  `mobile/` sudah dihapus upstream; kerja Android lama fork ada di branch
  `archive/android-1.0.5` (`docs/fork-mobile.md`).
  Rincian pembagian update desktop vs Android per rilis ada di
  `docs/fork-update-1.0.8.md`; daftar lengkap riwayat: `docs/fork-updates.md`.

Rebrand Android (dari fork, bukan upstream): `app_name`/teks UI = YTRust, ikon
launcher = ikon YouTube resmi, header tab tanpa wordmark "Stream Tube" (hanya
`@drawable/ic_brand_mark`), splash memakai `@drawable/ic_splash_logo` (vector
polos, bukan adaptive icon) di atas `@color/splash_background` yang mengikuti tema
(terang `#FFFFFFFF`, gelap `#FF0F0F0F`), dan
`AppUpdater` membaca `zuher5/YTRust` saja. `applicationId`
(`com.streamtube.app`), path unduhan, dan nama internal lain sengaja tidak
diubah — sama seperti desktop yang mempertahankan `streamtube.db`.
- Rilis berisi tiga berkas: ZIP portable, `setup.exe`, dan
  `YTRust-Android-<versi>.apk` (versi = `versionName` upstream; berkasnya
  aplikasi upstream yang di-rebrand sesuai fork).

## Aturan fork

1. **Versi** `<patch upstream + 1>-ytrust` di `Cargo.toml` + `installer/streamtube.iss`
   (Inno hanya menerima bagian numerik).
2. **Updater hanya membaca `zuher5/YTRust`** (`src/updater.rs`: `REPO`,
   `RELEASE_REPOS`, `RELEASES_PAGE`). Jangan pernah menerima aset dari repo
   upstream — Stream Tube akan menimpa build fork. Ada tesnya.
3. **Branding**: judul jendela/tray/About = YTRust; string i18n tetap "Stream Tube"
   supaya kunci terjemahan di `src/i18n/locales/*.json` tidak pecah.
4. **Merge upstream** dengan `git merge upstream/main`, bukan rebase. Konflik rutin
   hanya `Cargo.toml`, `Cargo.lock`, `README.md`: pertahankan versi fork dan
   README fork, lalu validasi lock dengan `cargo metadata` (perintah ini tidak
   mengompilasi apa pun dan aman dijalankan lokal).
5. Commit message: `tipe(scope): ringkasan` (contoh `feat(updater): ...`).

## Dokumen

- **`docs/runbook-update-upstream.md`** — prosedur "update upstream" (baca ini dulu)
- `docs/fork-updates.md` — indeks riwayat update upstream (1.0.3 → sekarang)
- `docs/fork-mobile.md` — Android: adopsi upstream, rebrand, splash, keystore
- `docs/fork-update-1.0.5.md` — updater dipaku ke repo fork + mobile kembali ke upstream
- `docs/fork-update-1.0.7.md` — merge upstream 1.0.5 + adopsi APK Android
- `docs/fork-update-1.0.8.md` — merge Android 1.2.0 + rebrand & splash
- `docs/fork-update-1.0.4.md` — catatan merge upstream 1.0.3 (dan 1.0.3 di `-1.0.3.md`)
- `docs/fork-build-windows-zip.md` — isi ZIP/installer Windows
- `docs/fork-ytrust.md` — ringkasan rebrand

## Aturan kerja agen

1. Permintaan singkat pengguna ("update upstream", "rilis", "cek CI") dipetakan ke
   runbook di atas — jangan tanya ulang hal yang sudah tertulis di sana.
2. Jangan pernah bertanya untuk hal rutin (naik versi, konflik README/lock/updater,
   tes flaky); bertanya hanya untuk keputusan yang mengubah produk (lihat tabel
   "Tanya pengguna" di runbook).
3. Setiap rilis diakhiri dengan memperbarui `docs/fork-updates.md` + satu dokumen
   `docs/fork-update-<versi>.md`, supaya sesi berikutnya tidak perlu menebak.
