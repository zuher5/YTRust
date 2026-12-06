---
description: Merge upstream Stream Tube ke fork YTRust, verifikasi di CI, lalu rilis
argument-hint: "[versi-atau-catatan]"
---
Repo: `/data/workspace/YTRust` (masuk dulu kalau sesi dimulai di direktori lain).
Jalankan `docs/runbook-update-upstream.md` di repo itu dari langkah 0 sampai 6:
preflight (`git fetch upstream`, bandingkan `HEAD...upstream/main`), tentukan sisi
yang berubah (desktop / Android / dokumen saja), `git merge upstream/main` dan
selesaikan konflik rutin sesuai tabel di runbook, naikkan versi desktop
`<patch upstream + 1>-ytrust` + `installer/streamtube.iss`, perbarui
`docs/fork-updates.md` dan buat `docs/fork-update-<versi>.md`, verifikasi lewat
GitHub Actions di branch `ci/check` — **Windows dan Android** (`tools/ci-build.sh`
untuk desktop, `tools/ci-build.sh --workflow android.yml` untuk APK) — **jangan build lokal** — lalu tag `v<versi>` dan publikasikan draft
sesuai urutan `--draft=false` → `--prerelease=false` → `--latest`.

Catatan tambahan dari pengguna: ${@:-tidak ada}
