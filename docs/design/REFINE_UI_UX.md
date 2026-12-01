# Rancangan Refine UI/UX — YTRust Android

Dokumen ini menjembatani **kondisi kode saat ini** dengan target di `AGENTS.md`,
`DESIGN_SYSTEM.md`, `UI_SPEC.md`, dan mockup `Mockup-UI-YTRust-NewPipe-style.html`.
Audit gap dilakukan langsung terhadap source di `mobile/android/src/` pada
rev saat dokumen ini ditulis. Semua nilai final mengikuti `DESIGN_SYSTEM.md`;
dokumen ini tidak menambah token baru.

---

## 1. Peta gap: kode sekarang vs target

### 1.1 `app/theme.slint` — palet & tipografi belum sesuai target

| Aspek | Sekarang | Target (DESIGN_SYSTEM) | Aksi |
|---|---|---|---|
| Aksen | `#f36b82` (pink) + `accent-strong` `#c8203c` | `#ff5252` tunggal, `accent-dim` `#992722` | Ganti, hapus `accent-strong*` dan `danger` |
| Latar | `bg #151619`, `surface #1f2026` | `bg #222222`, `card #313131`, `dialog #424242`, `card-contrast #474747` | Ganti nama token: `surface`→`card`, tambah `dialog`, `card-contrast` |
| Radius | 6/10/14/18px (bulat) | `radius` 2dp, `radius-sheet` 12dp | Hapus 4 radius, sisakan 2 |
| Font | 12/13/15/17/21px | 11/12/14/15/16/20sp (`f-badge`…`f-display`) | Ganti keenam token; bobot 400/700 |
| Font scale | `font-scale` sudah ada ✅ | wajib ikut `FONT_SCALE` sistem | Pertahankan; pastikan semua token font dikali scale |
| Token warna lain | `switch-track-off`, `badge-bg`, `white`, `border` | `separator`, `selected`, `ripple`, `border`, `overlay`, `duration-bg/text`, `live-bg`, `sponsor`, `intro`, `selfpromo` | Sesuaikan daftar token 1:1 dengan tabel DESIGN_SYSTEM §1 |

**Catatan:** `Theme.java` di `features/player/ui/` sudah ada — pastikan nilainya
identik dengan `theme.slint` baru (saat ini belum dicek cocok; wajib setelah task 1).

### 1.2 `app/ui.slint` — komponen & layar

| Temuan (baris) | Masalah vs aturan keras | Refine |
|---|---|---|
| `VideoCard` (524) | Komponen lama, geometri bukan 96dp/124×70 | Ganti `StreamItem` 96dp, hapus `VideoCard` + semua pemakainya (task 3) |
| `notice` banner (681, 1359–1391) | Pesan menggeser layout; teks berwarna | Ganti `Snackbar` 48dp overlay di atas bottom nav, auto-hide 3s (task 7) |
| `PrimaryButton`/`SecondaryButton` dipakai sebagai toggle: Subscribe (915–920), Captions (1101), Watch Shorts (1218) | Melanggar aturan 4 (tombol teks berwarna sebagai toggle) | Subscribe → teks 13sp bold `accent`; Captions → `ControlButton`; Watch Shorts → dihapus, tab Shorts langsung `open-shorts()` (task 8, 12) |
| `Chip` (176) | Varian paralel dari Tab | Hapus; filter = `Tab` + indikator 2dp (task 4) |
| Belum ada `Tab`/`TabBar` | — | Buat `app/components/Tab.slint`, 48dp, scrollable, animasi indikator 150ms (task 4) |
| `SkeletonCard` (497) sudah ada ✅ | Bentuk belum pasti match StreamItem | Sesuaikan ke skeleton StreamItem (thumbnail + 2 batang), shimmer 1200ms (task 9) |
| `IconButton` (216) sudah ada ✅ | Pastikan 44×44, ikon 24, pressed `selected` | Audit & perbaiki nilai |
| `SettingRow` (258) sudah ada ✅ | Switch belum tentu 36×20/track accent 50% | Sesuaikan + `accessible-role: checkbox` (task 6) |
| Toolbar menampilkan ikon search+settings di semua layar (801–809) | Target: Home = judul + search + overflow; layar lain punya back | Pisahkan perilaku per `screen` (task 5) |
| Bottom nav & NavigationItem (393) | Pastikan 5 item, 56dp, aktif `accent` tanpa background | Audit (task 5) |
| Label `"Captions ✓"`-style | Melanggar aturan 4 & 3 | Hapus semua label status ber-glyph (task 2, 6) |

### 1.3 `features/player/ui/VideoPlayer.java` — player

| Temuan | Masalah | Refine |
|---|---|---|
| `Transport` (1609) di bawah video | Melanggar prinsip 2 UI_SPEC | Hapus; kontrol jadi overlay di atas stage, auto-hide 3s, fade 250ms, dim `overlay` (task 10) |
| Stage di dalam `Dialog` (308, 390) | Menghalangi mini player | Keluarkan stage ke content view Activity — **paling akhir** (task 15) |
| Chip "CC" (641) + `toggleCaptions` | Chip = tombol teks toggle | Masuk panel `ControlButton` 80×55dp (task 12) |
| Tidak ada double-tap seek | Target UX wajib | Zona kiri/kanan 33%, indikator lingkaran akumulatif "10/20 dtk", hilang 500ms (task 10) |
| Kualitas/kecepatan | Belum ada BottomSheet pilihan langsung (cycle bila ada) | BottomSheet `dialog`, item 48dp, terpilih `accent`; hapus `cycleQuality`/`cycleSpeed` bila ada (task 11) |
| SponsorBlock hanya di jalur WebView (`#segments` JS, warna hardcoded di string JS) | Melanggar aturan 1 untuk jalur Media3 | Gambar segmen via `Drawable` kustom pada `progressDrawable`, warna dari `Theme.SPONSOR/INTRO/SELFPROMO` (task 13) |
| Komentar & chapters | Belum paging / baris 56dp | 10 komentar + "Tampilkan komentar lain" 48dp; chapters 56dp thumbnail 72×40 (task 14) |

### 1.4 Infrastruktur desain

- **`docs/design/` belum ada di repo.** `AGENTS.md`, `DESIGN_SYSTEM.md`, `UI_SPEC.md`
  harus ditambahkan dulu (isi sudah final dari panduan) — tanpa itu agen sesi
  berikutnya tidak punya konteks wajib.
- `core/src/locales.json`: verifikasi semua key UI baru terdaftar untuk 12 bahasa.
- README: tambah kalimat "UI layout inspired by NewPipe (GPLv3), no code reused".

---

## 2. Keputusan refine per layar (dari mockup + spec)

Angka mengacu mockup (1 px = 1 dp). Yang sudah benar di kode tidak diubah.

### Home
- Susunan final: toolbar 56 → TabBar 48 → separator → feed → (mini 60) → nav 56.
- Feed wajib ≥ 7 StreamItem di 820dp (satu-satunya metrik kepadatan yang diukur).
- Load-more spinner **di dalam list** (baris 48dp), bukan di bawah feed.
- Pull-to-refresh > 64dp, spinner 24dp `accent` di atas list.
- Error state: teks `text-2` + IconButton refresh — tanpa tombol merah.

### Shorts
- Tab bottom nav langsung `open-shorts()`; layar Slint Shorts hanya fallback error.
- Hapus `PrimaryButton` "Watch Shorts" (ui.slint:1218).
- Player Shorts: swipe vertikal slide 200ms, tahan = pause, "n / total" 12sp kanan
  atas, tanpa transport bar.

### Halaman video
- Stage 16:9 `min(w*9/16, h/2)`, gradien 30dp atas/bawah, tap = toggle overlay.
- Judul 15sp 1 baris + chevron 20dp → expand = deskripsi + tanggal + views + like.
- Panel aksi: 5 `ControlButton` (Simpan, Bagikan, Audio, CC, PiP) scroll horizontal;
  "Buka di YouTube" hanya bila muat.
- Uploader: baris 64dp, avatar 32dp (inisial di `card-contrast`), langganan =
  teks `accent` 13sp bold — **bukan** kotak/`PrimaryButton`.
- Metadata memakai format "142.318 x ditonton • 14 Nov 2026".

### Overlay player (pengganti Transport)
- Zona atas: close/back 22dp (area 44dp) · judul 15sp bold + channel 12sp ·
  "720p" & "1x" 13sp bold (min-width 40dp, h 35dp) · overflow.
- Tengah: replay_10 56 · play 72 · forward_10 56, jarak 36dp.
- Bawah: waktu 12sp · seekbar 4dp (5dp fullscreen) · fullscreen.
- Double-tap seek per sepertiga; swipe bawah = mini player.
- Semua interaksi di atas video; auto-hide 3s, fade 250ms.

### Mini player
- 60dp di atas bottom nav, `card`, separator atas, thumbnail 92×52, play 26dp,
  close 22dp; tap = kembali, swipe kiri/kanan = tutup; audio jalan terus.
- Prasyarat teknis: stage keluar dari `Dialog` (task 15, paling akhir).

### Pengaturan
- Grup: Tampilan / Pemutaran / Privasi / Akun / Tentang, separator 1dp antar grup,
  `GroupHeader` 12sp bold `accent` uppercase.
- Versi dari `env!("CARGO_PKG_VERSION")` — bukan hardcode.
- Hapus `AboutSlint` dan semua label "✓".

### Pencarian
- Toolbar berubah jadi field: back + `LineEdit` 16sp + clear; fokus otomatis.
- Kosong → 10 query terakhir (lokal), baris 48dp ikon history 20dp + hapus.
- Hasil = `StreamItem` yang sama (satu komponen, satu peran).

### Langganan / Pustaka / Channel
- Langganan: Tab "Video / Channel"; channel = baris 64dp (avatar 32, chevron), bukan tombol.
- Pustaka: Tab "Tersimpan / Riwayat", isi StreamItem.
- Channel: header avatar 70 + nama 20sp + subscriber 12sp + teks langganan `accent`;
  hapus lebar tetap 133dp pada tombol Subscribe.

---

## 3. Urutan tugas refine (disesuaikan dengan kode aktual)

Sama dengan tabel "Urutan tugas" UI_SPEC, dengan penjelasan file konkret.
Satu tugas = satu commit `ui(scope): ...`.

| # | Tugas | File konkret di repo ini | Selesai bila |
|---|---|---|---|
| 0 | Commit 3 dokumen desain (`AGENTS.md`, `DESIGN_SYSTEM.md`, `UI_SPEC.md`) + dokumen ini | root, `docs/design/` | file ada di repo |
| 1 | Rewrite `theme.slint` ke palet NewPipe; sinkron `Theme.java`; ganti semua pemakaian token lama (`surface`, `accent-strong`, `danger`, radius lama) | `app/theme.slint`, `player/ui/Theme.java`, `app/ui.slint` | `grep -nE "#[0-9a-fA-F]{6}" src/app/ui.slint` kosong |
| 2 | Ikon Material Symbols → `Path`/VectorDrawable; hapus glyph Unicode | `app/components/Icons.slint` (baru), `res/drawable/` | tidak ada ▶ Ⅱ ⛶ ⏭ ‹ ✓ × di source |
| 3 | `StreamItem` 96dp ganti `VideoCard` di Home/Langganan/Pustaka/Search | `app/components/StreamItem.slint`, `ui.slint:524,1234` | ≥7 item di 820dp; `VideoCard` terhapus |
| 4 | `Tab`/`TabBar` ganti `Chip` dan pasangan tombol toggle | `app/components/Tab.slint`, hapus `Chip` di `ui.slint:176` | label id/de utuh di 360dp |
| 5 | Toolbar per-layar + bottom nav 56dp | `ui.slint:766–812` | tanpa tombol teks di toolbar/nav |
| 6 | `SettingRow` + Switch 36×20 + `GroupHeader` | `ui.slint:258`, `app/components/SettingRow.slint` | TalkBack menyebut "saklar" |
| 7 | `Snackbar` ganti `notice` | `app/components/Snackbar.slint`, `ui.slint:1359–1391` | layout tidak bergeser |
| 8 | Tab Shorts langsung `open-shorts()` | `ui.slint:1218` | satu tap nav → video jalan |
| 9 | Skeleton StreamItem + pull-to-refresh | `ui.slint:497` | tidak ada layar kosong |
| 10 | Overlay kontrol + auto-hide + double-tap seek; hapus `Transport` | `VideoPlayer.java:1609` | `Transport` terhapus |
| 11 | BottomSheet kualitas/kecepatan | `VideoPlayer.java` (sheet Dialog:1274 jadi komponen BottomSheet) | 360p dari Auto = 2 tap |
| 12 | Panel `ControlButton` 5 kolom; hapus chip "CC" & tombol teks aksi | `VideoPlayer.java:641` | 6 tombol teks lama terhapus |
| 13 | SponsorBlock di seekbar native (Media3) | `VideoPlayer.java`, `Theme.java` | segmen terlihat di jalur Media3 |
| 14 | Komentar paging 10 + chapters 56dp | `VideoPlayer.java` | scroll halus @200 komentar |
| 15 | Mini player 60dp + stage keluar dari `Dialog` | `VideoPlayer.java:308,390`, `MainActivity` | audio lanjut saat kembali ke feed |
| 16 | Font scale sistem penuh + fokus 2dp + versi Cargo | `theme.slint`, `shared/android.rs` | font terbesar ≥1,3× |

Ketergantungan: 0→1→2→3→4→5 berurutan ketat (token & komponen dasar).
6–9 bisa paralel setelah 5. 10–14 berurutan di Java. 15 paling akhir. 16 terakhir.

---

## 4. Checklist penerimaan (per commit)

- [ ] Tidak ada literal warna di luar `theme.slint` / `Theme.java`
- [ ] Hanya `#ff5252` sebagai aksen; maksimal satu elemen beraksen per baris
- [ ] Tidak ada glyph Unicode sebagai ikon
- [ ] Layar 820dp menampilkan ≥ 7 StreamItem
- [ ] Target sentuh ≥ 44dp; kontrol player 56dp; play 72dp
- [ ] Toggle: `accessible-role: checkbox` + `accessible-checked`
- [ ] String baru lewat `UiText.tr` + ada di `locales.json` (en + id minimal)
- [ ] Label utuh di id & de pada 360dp
- [ ] Kontrol player auto-hide 3s, muncul lagi saat tap
- [ ] SponsorBlock terlihat pada jalur Media3
- [ ] Tab Shorts langsung memutar
- [ ] `cargo check` + `cargo clippy -D warnings` bersih
- [ ] Uji manual emulator 360×640 dan 412×820, tema dark & black, bahasa id & de

---

## 5. Risiko & catatan

1. **Task 15 (Dialog → Activity view) berisiko** menyentuh lifecycle player dan
   hardware back. Kerjakan terpisah, siap rollback; jangan digabung dengan task lain.
2. **WebView fallback** tetap punya warna hardcoded di string JS — tidak bisa
   sepenuhnya mematuhi aturan 1; batasi hanya pada string JS fallback dan
   dokumentasikan pengecualian di commit, jangan biarkan menular ke jalur Media3.
3. **Rename token** (`surface`→`card` dll.) menyentuh banyak baris `ui.slint` —
   kerjakan dalam satu commit mekanis (task 1) tanpa perubahan layout, agar diff
   task berikutnya tetap terbaca.
4. **`font-scale` sudah ada** di `theme.slint` — task 16 tinggal memastikan JNI
   `FONT_SCALE` terbaca dan semua token font dikali; jangan membuat mekanisme kedua.
5. Setiap kali ragu antara mockup dan kode: **mockup menang** untuk geometri,
   `DESIGN_SYSTEM.md` menang untuk token. Jika keduanya diam, tanyakan — jangan karang.
