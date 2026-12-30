# Rilis 1.2.6-ytrust — memperkuat sesi browser "Connect"

Upstream tetap 1.2.5; ini rilis patch fork. Nomor `1.2.6-ytrust` dipakai karena
`1.2.5-ytrust` sudah terbit.

## Masalah

Sesi **Connect** (Settings → YouTube watch history, juga Connect to post comments)
adalah cookie browser yang disimpan sekali dari profil sementara. Kode lama:

- Mengabaikan `Set-Cookie` dari balasan YouTube. Saat YouTube merotasi cookie
  sign-in (`SID`, `__Secure-3PSID`, `SAPISID`), cookie lama yang tersimpan
  langsung ditolak — sesi tampak "hilang" sebelum waktunya.
- Cookie disimpan tanpa waktu kedaluwarsa, dan status `expired` hanya terdeteksi
  setelah panggilan history/player berikutnya gagal.
- Balasan `401/403` atau `loggedOut` dari web call mengembalikan error tetapi
  tidak menandai sesi sebagai kedaluwarsa (tidak ada toast/banner "Connect again").

## Perbaikan

- `src/api/http.rs`: `post_session_json` kini mengembalikan header `Set-Cookie`.
- `src/api/web.rs`:
  - `absorb_set_cookies()` — `Set-Cookie` dari balasan YouTube (kecuali penghapusan
    `Max-Age=0`/nilai kosong) langsung menggantikan cookie tersimpan; sesi tetap
    hidup walau YouTube merotasi cookie.
  - `expires_at` disimpan dari `Storage.getCookies` (kedaluwarsa paling awal dari
    cookie sign-in) dan `expired()` menganggap sesi kedaluwarsa begitu lewat.
  - `web_call_with_session` memanggil `mark_expired()` saat HTTP 401/403 atau
    `loggedOut` sehingga toast "Connect" muncul.
  - Unit test baru: `reads_cookie_value_and_skips_deletions`,
    `warns_only_when_a_sign_in_cookie_expires`.
- Versi: `1.2.6-ytrust` (Cargo.toml/lock, `AppVersion 1.2.6`, README, AGENTS).

## Verifikasi CI

| Workflow | Run | Hasil |
| --- | --- | --- |
| `windows.yml` (`ci/check`, `2003c44`) | [52730195343](https://github.com/zuher5/YTRust/actions/runs/52730195343) | sukses |
| `release.yml` (`v1.2.6-ytrust`) | — | — |

## Artefak rilis yang diharapkan

- `YTRust-1.2.6-ytrust-windows-x64.zip`
- `YTRust-1.2.6-setup.exe`
- `YTRust-Android-1.2.5.apk`
- `SHA256SUMS.txt`
