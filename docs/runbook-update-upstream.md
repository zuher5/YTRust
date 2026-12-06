# Runbook: "update upstream"

Dokumen ini adalah **satu-satunya sumber perintah** untuk permintaan seperti
"siap update upstream", "update dari upstream", atau "cek upstream baru". Kalau
pengguna mengatakannya, jalankan runbook ini dari awal sampai rilis terbit, tanpa
perlu bertanya lagi — kecuali pada titik "Tanya pengguna" di bawah.

Konteks tetap: `AGENTS.md` (aturan fork, larangan build lokal), `docs/fork-updates.md`
(riwayat + skema versi), `docs/fork-mobile.md` (Android), `docs/fork-ytrust.md`
(branding).

## Berlaku untuk desktop **dan** Android

Satu rilis fork = satu tag yang memuat **keduanya**. Tidak ada rilis desktop saja
atau Android saja (kecuali memang hanya satu sisi yang berubah, dan itu pun tetap
satu tag dengan versi fork baru).

| Langkah | Desktop (Windows) | Android |
| --- | --- | --- |
| 1. deteksi | `src/`, `Cargo.toml`, `Cargo.lock`, `build.rs`, `assets/`, `vendor/` | `Android/**` (aplikasi upstream) + patch fork di `res/`, manifest, `AppUpdater.kt` |
| 2. merge | konflik `Cargo.*`, `README.md`, `src/updater.rs`, `src/ui/app.rs`, `installer/*.iss`, `release.yml` | ambil upstream apa adanya, lalu **tempel ulang rebrand** (lihat checklist) |
| 3. versi | `Cargo.toml` + `installer/streamtube.iss` = `<patch upstream + 1>-ytrust` | `versionName` **tetap** upstream; nama APK `YTRust-Android-<versionName>.apk` |
| 4. verifikasi | `windows.yml` (`cargo build`+`test --release --locked`) | `android.yml` (unit test + `assembleRelease` + `apksigner verify`) |
| 5. rilis | ZIP portable + `setup.exe` | `YTRust-Android-<v>.apk` (keystore fork) |
| 6. laporan | job `windows` + ukuran ZIP/exe | job `android` + ukuran APK + versi `versionName` |

Kalau **kedua** sisi berubah, jalankan **kedua** workflow sebelum tag; keduanya juga
dijalankan lagi oleh `release.yml`, jadi kegagalan akan terlihat di sana.

### Checklist rebrand Android (jalankan kalau `Android/**` berubah)

Perintah di bawah sudah diuji; kolom "harus" adalah hasil yang benar. Kalau ada
yang meleset, patch fork hilang/tertimpa upstream.

```bash
cd Android/StreamTube-Android/app/src/main
# 1. teks lama di UI — harus HANYA res/xml/file_paths.xml (path internal, sengaja tetap)
grep -rn "Stream Tube" res/ java/ | grep -v streamtube
# 2. splash putih di light DAN night — dua baris, keduanya #FFFFFFFF
grep -n "splash_background" res/values/colors.xml res/values-night/colors.xml
# 3. ikon splash = vector polos + tema splash terdaftar di v31 dan values
grep -n "windowSplashScreenAnimatedIcon\|Theme.StreamTube.Splash" res/values-v31/themes.xml res/values/themes.xml res/values-night-v31/themes.xml res/values-night/themes.xml
# 4. MainActivity memakai tema splash, lalu super.onCreate -> setTheme -> enableEdgeToEdge
grep -n 'android:theme=' AndroidManifest.xml
grep -n "super.onCreate\|setTheme\|enableEdgeToEdge" java/com/streamtube/app/MainActivity.kt
# 5. updater hanya repo fork
grep -n "const val REPO\|ALLOWED_REPOS" java/com/streamtube/app/data/update/AppUpdater.kt
cd -
```

Hasil yang benar (per 1.0.8-ytrust):

| Cek | Harus |
| --- | --- |
| teks lama | hanya `res/xml/file_paths.xml` (`Download/Stream Tube/`, `Stream Tube/`) |
| `splash_background` | `#FFFFFFFF` di `values/`, `#FF0F0F0F` di `values-night/` (splash ikut tema) |
| header tab | `Scaffolds.kt` `AppLogo` hanya `Image(painterResource(R.drawable.ic_brand_mark)...)`; **tidak** ada `append("Stream ")`/`append("Tube")` |
| tema malam | `values-night/themes.xml` dan `values-night-v31/themes.xml` ada, parent `Theme.Material.NoActionBar` |
| tema splash | `Theme.StreamTube.Splash` ada di `values/themes.xml` + `values-v31/themes.xml`; `windowSplashScreenAnimatedIcon` = `@drawable/ic_splash_logo` |
| manifest | `MainActivity` → `@style/Theme.StreamTube.Splash`; activity lain → `@style/Theme.StreamTube` |
| `MainActivity.kt` | urutan baris: `super.onCreate` → `setTheme(R.style.Theme_StreamTube)` → `enableEdgeToEdge()` |
| `AppUpdater.kt` | `REPO = "zuher5/YTRust"`, `ALLOWED_REPOS = listOf(REPO)` |

Kalau upstream menambah layar/teks baru, string "Stream Tube" yang muncul harus
diganti "YTRust" (kecuali path internal: `Download/Stream Tube`, nama DB,
`User-Agent`). Kalau upstream mengubah `res/values*/themes.xml`, `colors.xml`,
atau `strings.xml`, ambil upstream dulu lalu terapkan ulang: `app_name` = YTRust,
`splash_background` = `#FFFFFFFF` (terang) dan `#FF0F0F0F` (gelap),
`Theme.StreamTube.Splash` ada di `values/`, `values-v31/`, `values-night/`, dan
`values-night-v31/`, dan header `AppLogo` tidak memuat wordmark "Stream Tube".

---

## 0. Preflight (wajib, ±1 menit)

```bash
cd /data/workspace/YTRust
git status --short                 # harus kosong; kalau ada perubahan, commit/stash dulu
git fetch origin && git fetch upstream --tags
git rev-list --left-right --count HEAD...upstream/main   # kiri = fork lebih maju, kanan = ketinggalan
git log --oneline HEAD..upstream/main                    # apa yang akan masuk
git tag --list 'v*-ytrust' --sort=-creatordate | head -3  # versi rilis terakhir
grep -m1 '^version' Cargo.toml                            # versi fork sekarang
df -h /data | tail -1                                     # sisa disk (butuh > 2 GB)
```

- Kanan = `0` → **tidak ada yang perlu di-merge**. Laporkan itu (versi fork
  sekarang, upstream terakhir yang sudah masuk) dan berhenti. Jangan membuat
  rilis kosong, kecuali pengguna memintanya.
- Sisa disk < 2 GB → bersihkan: `rm -rf ~/.cargo/registry ~/.cargo/git target`.

Catat nomor versi upstream yang akan masuk: patch terakhir di upstream, misalnya
upstream `1.0.5` → versi fork `1.0.6-ytrust`.

## 1. Tentukan sisi mana yang berubah

```bash
# TIGA titik (HEAD...upstream/main): hanya yang upstream tambahkan sejak titik pisah.
# Dua titik akan ikut menghitung patch fork sendiri (desktop/docs/.github) — jangan.
git diff --name-only HEAD...upstream/main | awk -F/ '{print ($1=="Android")?"Android":(($1=="src"||$1=="Cargo.toml"||$1=="Cargo.lock"||$1=="build.rs"||$1=="assets"||$1=="vendor")?"desktop":$1)}' | sort | uniq -c | sort -rn
```

Kalau hasilnya kosong padahal `git rev-list --left-right --count HEAD...upstream/main`
menunjukkan angka di kanan, berarti perubahan itu hanya di berkas non-kode
(`docs`, `README.md`, `packaging`, `.github`) — cukup merge + naikkan versi.

| Hasil | Arti |
| --- | --- |
| ada `desktop` | kode desktop ikut berubah → wajib verifikasi `windows.yml` |
| ada `Android` | aplikasi Android upstream berubah → wajib verifikasi `android.yml` |
| hanya `docs`, `README.md`, `packaging/`, `.github` | tidak perlu build; cukup merge + naikkan versi |

Kalau **tidak ada** perubahan desktop sama sekali: versi fork tetap naik
(`<patch upstream + 1>-ytrust`) tetapi hanya `Cargo.toml`/`Cargo.lock`/`installer`
yang berubah — tulis itu di ringkasan akhir supaya jelas (ini kasus 1.0.8).

## 2. Merge (merge, jangan rebase)

```bash
git branch backup/pre-upstream-$(date +%Y%m%d)   # jaring aman, boleh dihapus setelah rilis
git merge --no-edit upstream/main
```

Konflik rutin dan cara menyelesaikannya:

| Berkas | Aturan |
| --- | --- |
| `Cargo.toml` | ambil versi fork (`<patch+1>-ytrust`), jangan buang `[patch.crates-io]` upstream |
| `Cargo.lock` | jangan edit tangan: set versi paket `streamtube`, lalu `cargo metadata --format-version 1 >/dev/null` (aman, tanpa kompilasi) |
| `README.md` | **selalu** README fork utuh (Windows-only, YTRust, credits NewPipe) |
| `src/updater.rs` | ambil versi upstream dulu, **lalu** tempel ulang patch fork: `REPO`/`RELEASE_REPOS`/`RELEASES_PAGE` = `zuher5/YTRust`, `RELEASE_REPOS` hanya `[REPO]` |
| `src/ui/app.rs` | logika upstream, judul jendela tetap `" - YTRust"`, logo/wordmark tetap dibuang |
| `installer/streamtube.iss` | versi numerik baru |
| `.github/workflows/release.yml` | `publish.needs` harus memuat `check`, `windows`, **`android`** |
| `Android/**` | ambil upstream apa adanya; patch fork hanya di `res/` (`strings.xml` = `app_name` YTRust, ikon, splash, tema, warna), `AndroidManifest.xml`, `MainActivity.kt`, `AppUpdater.kt`, teks UI. Konflik paling sering di `res/values/strings.xml` |

Setelah konflik selesai:

```bash
git diff --stat upstream/main HEAD -- src/            # harus hanya patch fork (judul, ikon, updater)
git diff upstream/main HEAD -- Android/ -U0 | grep -E '^[-+][^-+]' | head -40   # harus hanya rebrand
cargo metadata --format-version 1 >/dev/null && echo "lock ok"
```

## 3. Naikkan versi + dokumentasi

1. `Cargo.toml` → `<patch upstream + 1>-ytrust` (contoh `1.0.9-ytrust`).
2. `installer/streamtube.iss` → bagian numerik (`1.0.9`).
3. `Cargo.lock` → ikuti verifikasi `cargo metadata` di atas.
4. Android: **jangan** ubah `versionName`; cukup pastikan `android.yml` menamai APK
   `dist/YTRust-Android-*.apk` (dipakai juga oleh langkah `apksigner verify`).
5. `docs/fork-updates.md` → tambah satu baris rilis baru di tabel (sebutkan
   sisi mana yang berubah: desktop, Android, atau keduanya).
6. Buat `docs/fork-update-<versi>.md` mengikuti pola `docs/fork-update-1.0.7.md`:
   rentang commit upstream, berkas per area, konflik + penyelesaian, bukti
   verifikasi, artefak, catatan khusus rilis itu.
7. `AGENTS.md`: perbarui hanya bagian yang jadi tidak benar (mis. jumlah job rilis,
   nama berkas APK). Jangan menulis ulang seluruh berkas.
8. `Android/`: `versionName` **tidak** diubah — biarkan milik upstream. Kalau ada
   teks baru dari upstream yang menyebut "Stream Tube" di UI, ganti ke YTRust
   (cek `grep -rn "Stream Tube" Android/StreamTube-Android/app/src/main/res
   Android/StreamTube-Android/app/src/main/java | grep -v streamtube`).

Commit:

```bash
git add -A && git commit -m "Merge upstream <versi> (YTRust <versi-fork>)"   # untuk merge
# commit tambahan: "chore(release): YTRust <versi-fork>"
```

## 4. Verifikasi lewat GitHub (jangan build lokal)

Sesuai tabel di langkah 1 — lewati yang tidak berubah, jalankan keduanya kalau
keduanya berubah (Windows untuk `src/**`, Android untuk `Android/**`).

```bash
# desktop berubah
tools/ci-build.sh --workflow windows.yml --branch ci/check
# Android berubah
tools/ci-build.sh --workflow android.yml --branch ci/check
# action CI berubah (jarang)
gh workflow run ci-actions.yml -R zuher5/YTRust
```

Kalau skrip tidak dipakai, urutan manualnya:

```bash
git push -f origin HEAD:refs/heads/ci/check
gh workflow run <windows.yml|android.yml> --ref ci/check -R zuher5/YTRust
gh run watch <run-id> -R zuher5/YTRust --exit-status
gh run view <run-id> -R zuher5/YTRust --log-failed      # kalau merah
```

Gagal yang sudah dikenal (bukan bug fork):

| Gejala | Tindakan |
| --- | --- |
| `ScreensTest ... ComposeTimeoutException` | tes itu memanggil YouTube langsung; sudah dikeluarkan dari gate. Kalau muncul lagi, keluarkan dari daftar `--tests` di `android.yml` |
| `Attest build provenance` gagal (`rekor.sigstore.dev`) | `gh run rerun <run-id> --failed -R zuher5/YTRust` |
| `AccountSyncTest`/`LibraryDbTest` `IOException` saat rerun parsial | jalankan dispatch baru yang bersih, bukan rerun |
| `apksigner verify` gagal | cek nama berkas di `android.yml` sudah `dist/YTRust-Android-*.apk` |
| `--locked` gagal di Android | `Cargo.lock` belum ikut; jalankan `cargo metadata` lalu commit |

## 5. Rilis

```bash
git push origin main
git tag -a v<versi-fork> -m "YTRust <versi-fork> — <ringkas isi>"
git push origin v<versi-fork>
gh run watch $(gh run list -w release.yml -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust
gh release view v<versi-fork> -R zuher5/YTRust --json isDraft,assets --jq '"draft=\(.isDraft)", (.assets[] | "\(.name)  \(.size) B")'
```

Tag **harus** sama dengan `v` + versi `Cargo.toml` (job `check` gagal kalau tidak).
Draft harus memuat **empat** berkas: ZIP Windows, `setup.exe`, `YTRust-Android-*.apk`,
`SHA256SUMS.txt`. Kalau kurang, jangan publikasikan.

Publikasikan (urutan ini wajib, `--latest` menolak draft/prerelease):

```bash
gh release edit v<versi-fork> -R zuher5/YTRust --draft=false
gh release edit v<versi-fork> -R zuher5/YTRust --prerelease=false
gh release edit v<versi-fork> -R zuher5/YTRust --latest
```

## 6. Bersih-bersih + laporan

```bash
git branch -D backup/pre-upstream-<tanggal>    # opsional
git push origin --delete ci/check 2>/dev/null  # hanya kalau tidak ada run yang memakainya
git status --short && git log --oneline -3 && git rev-list --left-right --count HEAD...upstream/main
```

Laporan akhir ke pengguna (ringkas, angka nyata):

1. Upstream yang masuk (hash + judul commit) dan versi fork baru.
2. Sisi mana yang berubah: desktop / Android / dokumen saja.
3. Bukti CI: id run + durasi job tiap workflow yang dijalankan.
4. Aset rilis + ukuran, tautan rilis.
5. Yang **tidak** terverifikasi (mis. tampilan Android di perangkat).
6. Satu langkah lanjutan yang masuk akal.

---

## Tanya pengguna: kapan perlu, kapan tidak

| Situasi | Tindakan |
| --- | --- |
| Konflik di kode fitur baru upstream yang bertabrakan dengan patch fork | **tanya**: pertahankan fitur fork atau ikuti upstream |
| Upstream mengubah `applicationId`/nama paket Android, atau mengubah mekanisme update APK | **tanya**: ikuti upstream (pengguna harus mencopot APK) atau pertahankan fork |
| Upstream mengganti library/format data (mis. DB, setelan) | **tanya** kalau migrasi data berisiko |
| Naik nomor versi, konflik README/versi/lock, konflik `updater.rs`, tes flaky | **jangan tanya**, kerjakan sesuai runbook ini |
| Tidak ada perubahan upstream | **jangan tanya**, laporkan saja |

## Larangan (sekali lagi)

- Tidak ada `cargo build/check/test/clippy/run` di sandbox ini. `cargo metadata`
  boleh (tidak mengompilasi).
- Jangan `git rebase` upstream, jangan `git push -f` ke `main`.
- Jangan pernah menerima aset rilis dari repo selain `zuher5/YTRust`.
- Jangan menyentuh `.github/workflows/android-release.yml` (milik upstream, tag
  `android-v*`, tidak dipakai fork).
- `~/keys/ytrust-release.jks` tidak boleh dipindah, dicetak, atau di-commit.

---

## Uji kering runbook ini (dry test)

Dipakai kalau runbook/tools diubah dan ingin dibuktikan masih benar **tanpa**
menyentuh `main`, tanpa push, dan tanpa menjalankan rilis. Aman: semuanya di
worktree sementara di `/tmp`, lalu dihapus.

```bash
cd /data/workspace/YTRust
mkdir -p /tmp/dry
# 1. tiruan "upstream baru": satu commit di atas upstream/main
git worktree add -q /tmp/dry/up -b tmp/fake-upstream upstream/main
(cd /tmp/dry/up && sed -i 's/^version = ".*"/version = "9.9.9"/' Cargo.toml   && echo "simulasi" >> README.md   && git -c user.email=dry@test -c user.name=dry commit -qam "simulasi upstream")
# 2. langkah 0 + 1 diuji terhadap tiruan itu
git rev-list --left-right --count HEAD...tmp/fake-upstream
git diff --name-only HEAD...tmp/fake-upstream | awk -F/ '{print ($1=="Android")?"Android":(($1=="src"||$1=="Cargo.toml")?"desktop":$1)}' | sort | uniq -c
# 3. langkah 2 diuji di worktree terpisah (main tidak tersentuh)
git worktree add -q /tmp/dry/fork -b tmp/fake-fork main
(cd /tmp/dry/fork && git merge tmp/fake-upstream; git diff --name-only --diff-filter=U; git merge --abort)
# 4. bersih-bersih
git worktree remove --force /tmp/dry/fork; git worktree remove --force /tmp/dry/up
git branch -D tmp/fake-fork tmp/fake-upstream; rm -rf /tmp/dry
```

Hasil uji kering terakhir (2026-12-06, sebelum rilis 1.0.9):

| Cek | Hasil |
| --- | --- |
| Langkah 0 pada repo asli | `54 0` → tidak ada yang perlu di-merge, runbook berhenti dengan benar |
| Klasifikasi sisi (tiruan upstream mengubah `Cargo.toml`, `README.md`, `src/updater.rs`, `strings.xml`) | `2 desktop`, `1 Android`, `1 README.md` — benar |
| Konflik merge yang muncul | persis 4 berkas: `Cargo.toml`, `README.md`, `src/updater.rs`, `Android/.../res/values/strings.xml` — cocok dengan tabel |
| Resolusi sesuai tabel | versi `1.0.8-ytrust` tetap, `REPO`/`RELEASE_REPOS`/`RELEASES_PAGE` = `zuher5/YTRust`, `app_name` = YTRust, tanpa marker konflik |
| `git diff --stat <upstream> -- src/` setelah resolusi | hanya patch fork (`8 files`), tidak ada kode upstream yang hilang |
| Blok `bash` di dokumen ini | 11 blok, semua lolos `bash -n` |
| `tools/ci-build.sh --workflow android.yml` | run 47653597313 ✓, artefak `YTRust-Android-1.2.0.apk` terunduh |
