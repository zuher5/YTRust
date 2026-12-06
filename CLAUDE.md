# CLAUDE.md

Aturan proyek ini ada di satu tempat: baca `AGENTS.md` sepenuhnya.

@AGENTS.md

Permintaan singkat yang perlu dipetakan (jangan tanya ulang, langsung kerjakan):

| Pengguna menulis | Kerjakan |
| --- | --- |
| "update upstream", "siap update upstream", "cek upstream baru" | `docs/runbook-update-upstream.md` langkah 0–6 sampai rilis terbit — mencakup **Windows dan Android** dalam satu tag |
| "rilis", "rilis sekarang" | runbook langkah 3–5 (bump versi, tag, publikasikan draft) |
| "cek CI", "build-kan" | `tools/ci-build.sh` (atau `--workflow android.yml`) |
| "kenapa merah" | `gh run view <id> -R zuher5/YTRust --log-failed`, lalu tabel gagal-dikenal di runbook |

Larangan utama: **jangan build di mesin ini** (`cargo build/check/test/clippy/run`
dilarang; semuanya lewat GitHub Actions).
