# UI Spec per layar — YTRust Android

Patuhi `DESIGN_SYSTEM.md` untuk semua nilai. Dokumen ini mengatur susunan tiap layar dan urutan pengerjaan.

## Prinsip

1. Kepadatan di atas dekorasi. Satu layar 820dp wajib menampilkan minimal 7 video.
2. Kontrol video hidup di atas video, bukan di bawahnya.
3. State ditunjukkan ikon, posisi, dan aksen tipis. Bukan blok warna.
4. Tidak ada layar perantara yang isinya hanya satu tombol.

## Layar 1 — Home

Susunan vertikal: toolbar 56dp → TabBar 48dp → separator → `ListView` StreamItem → (mini player 60dp jika ada) → bottom nav 56dp.

| Elemen | Spesifikasi |
|---|---|
| Toolbar | latar `bg` tanpa elevasi, judul "YTRust" 20sp kiri, IconButton search dan overflow di kanan. Hapus tombol teks "Search". |
| TabBar | Semua, Musik, Game, Teknologi, Live. Scrollable. Ganti tab = reload feed dengan skeleton. |
| Feed | `ListView` StreamItem. Infinite scroll saat 3 item terakhir terlihat. Indikator load-more: baris 48dp berisi spinner 24dp `accent`, di dalam list (bukan di bawahnya). |
| Pull-to-refresh | tarik > 64dp melepas = refresh, spinner 24dp `accent` di atas list. |
| Loading awal | 6 skeleton StreamItem: kotak `card` di posisi thumbnail + 2 batang teks, animasi shimmer 1200ms. |
| Error | teks 14sp `text-2` di tengah + IconButton refresh 44dp. Tanpa tombol merah. |
| Bottom nav | 5 item: Beranda, Shorts, Langganan, Pustaka, Pengaturan. Latar `card`, ikon 24dp, label 12sp, aktif `accent`, tanpa background terpilih. |

## Layar 2 — Shorts

Tap tab Shorts langsung memanggil `open-shorts()` pada video pertama. Layar Slint Shorts hanya tampil saat daftar kosong atau gagal, berisi pesan + refresh. Hapus tombol perantara "Watch Shorts".

Player Shorts: swipe vertikal dengan animasi slide 200ms, tahan untuk pause, indikator "n / total" 12sp di kanan atas, tanpa transport bar.

## Layar 3 — Halaman video

Susunan: stage 16:9 → baris judul → baris metadata → separator → panel ControlButton → separator → baris uploader → chapters (jika ada) → komentar.

| Elemen | Spesifikasi |
|---|---|
| Stage | 16:9, `min(w*9/16, h/2)`. Gradien 30dp di atas dan bawah. Tap = toggle overlay kontrol. |
| Baris judul | padding 12/16dp, judul 15sp 1 baris + chevron 20dp. Tap = expand jadi deskripsi penuh + tanggal + views + like. |
| Metadata | 12sp `text-3`: "142.318 x ditonton • 14 Nov 2026". |
| Panel aksi | ControlButton 80×55dp: Simpan, Bagikan, Audio, CC, PiP. Scroll horizontal. Status aktif pakai aksen pada ikon + label. |
| Baris uploader | tinggi 64dp, avatar 32dp (inisial di `card-contrast` bila gambar gagal), nama 14sp, subscriber 12sp `text-3`, tombol "BERLANGGANAN" sebagai teks 13sp bold `accent` di kanan (bukan kotak merah). |
| Chapters | baris 56dp: thumbnail 72×40dp, judul 14sp, timestamp 12sp `text-3`. |
| Komentar | 10 pertama, lalu baris "Tampilkan komentar lain" 48dp. Avatar 28dp, nama+waktu 11sp `text-2`, isi 13sp `text`. |

## Layar 4 — Overlay kontrol player

Menggantikan `Transport` yang sekarang di bawah video. Auto-hide 3 detik, fade in/out 250ms, peredup `overlay` saat tampil.

| Zona | Isi | Ukuran |
|---|---|---|
| Kiri atas | close (halaman video) atau arrow_back (fullscreen) | 22dp ikon, area 44dp |
| Tengah atas | judul 15sp bold 1 baris + channel 12sp | lebar sisa |
| Kanan atas | teks kualitas ("720p") dan kecepatan ("1x") 13sp bold putih, lalu overflow | tinggi 35dp, min-width 40dp |
| Tengah | replay_10, play/pause, forward_10 | 56 / 72 / 56dp, jarak 36dp |
| Bawah | waktu 12sp, seekbar, durasi 12sp, fullscreen | padding 16dp, seekbar 4dp (5dp di fullscreen) |

Interaksi tambahan:

- Double tap sepertiga kiri/kanan = seek 10 detik, indikator lingkaran semi-transparan dengan teks akumulatif ("10 dtk", "20 dtk"), hilang 500ms setelah tap terakhir.
- Swipe ke bawah pada stage = minimize ke mini player.
- Tap kualitas atau kecepatan = BottomSheet pilihan langsung. Hapus perilaku cycle `cycleQuality()` dan `cycleSpeed()`.
- Seekbar menggambar segmen SponsorBlock lewat `Drawable` kustom pada `progressDrawable`, warna sesuai token `sponsor` / `intro` / `selfpromo`, lebar proporsional durasi. Ini wajib untuk jalur Media3, bukan hanya WebView fallback.

## Layar 5 — Mini player

Tinggi 60dp, di atas bottom nav, latar `card`, separator 1dp di atas. Isi: thumbnail 92×52dp, judul 14sp 1 baris, channel 12sp, play/pause 26dp, close 22dp. Tap bar = kembali ke halaman video. Swipe kanan/kiri = tutup. Audio tetap jalan saat mini player aktif.

Konsekuensi teknis: stage player harus keluar dari `Dialog` dan di-attach ke content view Activity. Kerjakan ini paling akhir.

## Layar 6 — Pengaturan

`ScrollView` berisi GroupHeader + SettingRow, dipisah separator 1dp antar grup.

| Grup | Isi |
|---|---|
| Tampilan | Tampilkan thumbnail (switch), Tema black OLED (switch), Bahasa (baris chevron) |
| Pemutaran | Hanya audio (switch), Subtitle otomatis (switch), Putar di latar belakang (switch) |
| Privasi | SponsorBlock (switch), DeArrow (switch), Return YouTube Dislike (switch) |
| Akun | Status akun, Masuk/Keluar (baris chevron) |
| Tentang | Versi aplikasi (ambil dari `CARGO_PKG_VERSION` lewat `env!`, jangan hardcode), Lisensi, Kode sumber |

Hapus widget `AboutSlint`. Hapus semua label bergaya `"Captions  ✓"`.

## Layar 7 — Pencarian

Toolbar berubah jadi field pencarian: ikon back, `LineEdit` 16sp, ikon clear (×) saat ada teks. Fokus otomatis ke field saat layar dibuka. Field kosong menampilkan 10 query terakhir (disimpan lokal) sebagai baris 48dp dengan ikon history 20dp dan ikon hapus di kanan. Hasil memakai StreamItem yang sama.

## Layar 8 — Langganan, Pustaka, Channel

- Langganan: TabBar "Video / Channel". Daftar channel memakai baris 64dp: avatar 32dp, nama 14sp, jumlah subscriber 12sp, chevron. Bukan tombol.
- Pustaka: TabBar "Tersimpan / Riwayat", isi StreamItem.
- Channel: header avatar 70dp + nama 20sp + subscriber 12sp + tombol berlangganan sebagai teks `accent`, lalu StreamItem. Hapus lebar tetap 133dp pada tombol Subscribe.

## Urutan tugas

Kerjakan satu per satu, jangan melompat. Tiap tugas = satu commit.

| # | Tugas | File utama | Selesai bila |
|---|---|---|---|
| 1 | Buat `theme.slint` dan `Theme.java`, ganti semua literal warna/ukuran | `app/theme.slint`, `player/ui/Theme.java`, `app/ui.slint`, `VideoPlayer.java` | `grep -nE "#[0-9a-fA-F]{6}" src/app/ui.slint` kosong; `grep -n "0xFF" VideoPlayer.java` hanya di Theme.java |
| 2 | Ekspor ikon Material Symbols ke Path/VectorDrawable, hapus semua glyph Unicode | `app/components/Icons.slint`, `res/drawable/` | tidak ada karakter ▶ Ⅱ ⛶ ⏭ ‹ ✓ di source |
| 3 | Buat `StreamItem`, ganti `VideoCard` di Home, Langganan, Pustaka, Search | `app/components/StreamItem.slint`, `ui.slint` | 7 item terlihat di layar 820dp; `VideoCard` terhapus |
| 4 | Buat `Tab`/`TabBar`, ganti baris filter dan semua pasangan tombol toggle layar | `app/components/Tab.slint` | label Jerman dan Indonesia utuh di 360dp |
| 5 | Toolbar + bottom nav baru | `ui.slint` | toolbar 56dp, nav 56dp, tanpa tombol teks |
| 6 | `SettingRow` + Switch + GroupHeader, rombak Settings | `app/components/SettingRow.slint` | tidak ada tombol merah di Settings; TalkBack menyebut "saklar" |
| 7 | Snackbar menggantikan `notice` | `app/components/Snackbar.slint` | layout tidak bergeser saat pesan muncul |
| 8 | Tab Shorts langsung memutar | `ui.slint` | satu tap dari bottom nav sampai video jalan |
| 9 | Skeleton loading + pull-to-refresh | `ui.slint` | tidak ada layar kosong saat load |
| 10 | Overlay kontrol player + auto-hide + double-tap seek | `VideoPlayer.java` | `Transport` lama terhapus |
| 11 | BottomSheet kualitas/kecepatan, hapus cycle | `VideoPlayer.java` | pilih 360p dari Auto = 2 tap |
| 12 | Panel ControlButton 5 kolom di halaman video | `VideoPlayer.java` | 6 tombol teks lama terhapus |
| 13 | Segmen SponsorBlock di seekbar native | `VideoPlayer.java` | segmen terlihat pada jalur Media3 |
| 14 | Komentar paging 10 + chapters baris 56dp | `VideoPlayer.java` | scroll halus pada video dengan 200 komentar |
| 15 | Mini player 60dp + keluarkan stage dari Dialog | `VideoPlayer.java`, `MainActivity` | audio lanjut saat kembali ke feed |
| 16 | Skala font sistem + fokus 2dp + versi dari Cargo | `theme.slint`, `shared/android.rs` | font "Terbesar" menaikkan teks ≥ 1,3× |

## Checklist penerimaan

Wajib dicek sebelum menyatakan sebuah tugas selesai.

- [ ] Tidak ada literal warna di luar `theme.slint` / `Theme.java`
- [ ] Hanya `#ff5252` sebagai aksen di seluruh aplikasi
- [ ] Tidak ada glyph Unicode dipakai sebagai ikon
- [ ] Layar 820dp menampilkan ≥ 7 StreamItem
- [ ] Semua target sentuh ≥ 44dp, play 72dp
- [ ] Setiap toggle: `accessible-role: checkbox` + `accessible-checked`
- [ ] Semua string baru lewat `UiText.tr` dan ada di `locales.json`
- [ ] Label tab dan tombol utuh di bahasa Indonesia dan Jerman pada 360dp
- [ ] Kontrol player auto-hide 3 detik dan muncul lagi saat tap
- [ ] Segmen SponsorBlock terlihat pada jalur Media3
- [ ] Tap tab Shorts langsung memutar video
- [ ] `cargo check` dan `cargo clippy -D warnings` bersih
- [ ] README menyebut "UI layout inspired by NewPipe (GPLv3), no code reused"

## Lampiran — prompt siap pakai untuk agen

Untuk memulai sesi, kirim ini ke Antigravity atau PI Coding:

```prompt
Baca AGENTS.md, docs/design/DESIGN_SYSTEM.md, dan docs/design/UI_SPEC.md.
Kerjakan tugas nomor <N> dari tabel "Urutan tugas" di UI_SPEC.md, hanya tugas itu.
Patuhi 10 aturan keras di AGENTS.md tanpa kecuali.
Sebelum menulis kode, tulis rencana singkat: file yang akan diubah dan komponen yang akan dibuat.
Setelah selesai: jalankan cargo check, lalu laporkan hasil "Checklist penerimaan" baris per baris untuk tugas ini.
Jangan menyentuh file di core/ atau Media3StreamEngine.java.
```
