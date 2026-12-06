# Instruksi proyek (YTRust)

Baca `AGENTS.md` di akar repo; itu satu-satunya sumber aturan.

- Fork Stream Tube dengan branding YTRust; updater hanya membaca `zuher5/YTRust`.
- Jangan pernah menjalankan `cargo build/check/test/clippy/run` di sandbox ini:
  semua build, tes, packaging, dan signing lewat GitHub Actions (`windows.yml`,
  `android.yml`, `release.yml`).
- Permintaan "update upstream" → ikuti `docs/runbook-update-upstream.md`.
- Riwayat rilis dan skema versi (`<patch upstream + 1>-ytrust`): `docs/fork-updates.md`.
