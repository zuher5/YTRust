# Runbook: "update upstream"

Dokumen ini adalah **satu-satunya sumber perintah** untuk permintaan seperti
"siap update upstream", "update dari upstream", atau "cek upstream baru". Kalau
pengguna mengatakannya, jalankan runbook ini dari awal sampai rilis terbit, tanpa
perlu bertanya lagi — kecuali pada titik "Tanya pengguna" di bawah.

Konteks tetap: `AGENTS.md` (aturan fork, larangan build lokal), `docs/fork-updates.md`
(riwayat + skema versi), `docs/fork-mobile.md` (Android), `docs/fork-ytrust.md`
(branding).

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
git diff --name-only HEAD upstream/main | awk -F/ '{print ($1=="Android")?"Android":(($1=="src"||$1=="Cargo.toml"||$1=="Cargo.lock"||$1=="build.rs"||$1=="assets")?"desktop":$1)}' | sort | uniq -c | sort -rn
```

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
| `Android/**` | ambil upstream apa adanya; patch fork hanya di `res/` (ikon, splash, tema), `AndroidManifest.xml`, `MainActivity.kt`, `strings.xml`, `AppUpdater.kt`, teks UI |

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
4. `docs/fork-updates.md` → tambah satu baris rilis baru di tabel.
5. Buat `docs/fork-update-<versi>.md` mengikuti pola `docs/fork-update-1.0.7.md`:
   rentang commit upstream, berkas per area, konflik + penyelesaian, bukti
   verifikasi, artefak, catatan khusus rilis itu.
6. `AGENTS.md`: perbarui hanya bagian yang jadi tidak benar (mis. jumlah job rilis,
   nama berkas APK). Jangan menulis ulang seluruh berkas.
7. `Android/`: `versionName` **tidak** diubah — biarkan milik upstream. Kalau ada
   teks baru dari upstream yang menyebut "Stream Tube" di UI, ganti ke YTRust
   (cek `grep -rn "Stream Tube" Android/StreamTube-Android/app/src/main/res
   Android/StreamTube-Android/app/src/main/java | grep -v streamtube`).

Commit:

```bash
git add -A && git commit -m "Merge upstream <versi> (YTRust <versi-fork>)"   # untuk merge
# commit tambahan: "chore(release): YTRust <versi-fork>"
```

## 4. Verifikasi lewat GitHub (jangan build lokal)

Sesuai tabel di langkah 1 — lewati yang tidak berubah.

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
