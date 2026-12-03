# Mobile/Android kembali ke upstream (1.0.6-ytrust)

Status: diterapkan. `mobile/` di `main` sekarang **identik dengan `upstream/main`**.

## Kenapa

App Android di `mobile/android` memang berasal dari upstream (commit upstream
`e43f081` "feat(android): add Stream Tube mobile app" dan `3a9c760`), lalu fork
mengembangkannya sendiri: +6.760 / −2.092 baris di 48 berkas (crate `core/`,
`src/app/components/*.slint`, `theme.slint`, `Media3StreamEngine.java`,
`VideoPlayer.java` 1.536 baris, ikon vektor, `tools/build-apk.sh`).

Hasilnya belum layak dipakai, dan biayanya nyata:

- Upstream sendiri **tidak punya workflow Android dan tidak pernah merilis APK**
  (rilisnya Windows, Linux, macOS). Jadi "ikut upstream" untuk mobile berarti
  tidak ada APK — bukan APK versi upstream.
- Tidak ada secret signing di repo (`gh secret list` kosong), jadi APK selama ini
  ditandatangani identitas lokal `cargo-ferry`, bukan keystore rilis.
- Job `android` menambah ~5 menit ke setiap rilis dan menggandakan permukaan
  yang harus dirawat saat merge upstream.

## Apa yang berubah

| Sebelum | Sesudah |
| --- | --- |
| `mobile/` = fork (51 berkas, versi `1.0.5-ytrust`) | `mobile/` = upstream (33 berkas, versi `0.1.0`) |
| `.github/workflows/android.yml` membangun APK | berkas dihapus |
| `release.yml`: job `android`, `publish.needs: [check, windows, android]` | job dihapus, `needs: [check, windows]` |
| APK `YTRust-Android-<versi>.apk` di setiap rilis | tidak ada APK di rilis |

`mobile/` adalah workspace terpisah (punya `Cargo.lock` sendiri), jadi build
desktop tidak terpengaruh sama sekali. Versi `mobile/android` tidak ikut disetel
ke skema `-ytrust` lagi: itu angka versi upstream.

## Kerja fork tidak hilang

Branch `archive/android-1.0.5` (di-push ke origin) berisi keadaan terakhir kerja
Android fork, termasuk `docs/design/UI_SPEC.md` + `DESIGN_SYSTEM.md` yang dipakai
saat itu. Mengembalikannya:

```bash
git checkout archive/android-1.0.5 -- mobile/
# lalu pulihkan job android di release.yml + .github/workflows/android.yml dari branch itu
```

## Kalau nanti mau APK lagi

Ada dua jalan, dan keduanya butuh kerja baru (tidak bisa dites di sandbox tanpa
Android SDK/NDK):

1. **Ikut upstream apa adanya**: pakai `mobile/android/README.md` upstream
   (Rust 1.92, JDK 17, SDK 36, NDK 29, Gradle 8.14.3, `cargo-ferry 0.1.0`,
   `tools/build-account-apk.ps1`). Hasilnya app Stream Tube 0.1.0, bukan YTRust.
2. **Bangun di atas upstream**: tulis skrip build shell untuk CI di atas basis
   upstream, lalu tambahkan keystore rilis sebagai secret. Ini fork baru untuk
   mobile, jadi merge upstream berikutnya akan berkonflik di `mobile/` lagi.
