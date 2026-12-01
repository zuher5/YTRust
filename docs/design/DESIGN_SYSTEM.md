# Design System YTRust (NewPipe-style, dark first)

Satu sumber kebenaran untuk warna, teks, jarak, dan komponen. Setiap angka di sini final. Jika sebuah nilai tidak ada di dokumen ini, tanyakan, jangan karang.

Satuan: `dp` untuk ukuran, `sp` untuk teks. Di Slint Android, `px` = dp.

## 1. Warna

Diambil dari palet NewPipe dark/black agar kepadatan dan kontrasnya teruji.

| Token | Dark | Black (OLED) | Dipakai untuk |
|---|---|---|---|
| `bg` | `#222222` | `#000000` | Latar semua layar |
| `card` | `#313131` | `#0F0F0F` | Bottom nav, mini player, bottom sheet item |
| `card-contrast` | `#474747` | `#202020` | Avatar placeholder, chip non-aktif |
| `dialog` | `#424242` | `#202020` | Dialog dan bottom sheet |
| `separator` | `#0affffff` | `#1effffff` | Garis pemisah 1dp |
| `ripple` | `#48ffffff` | `#48ffffff` | Efek sentuh |
| `selected` | `#2affffff` | `#2affffff` | Background item saat pressed/terpilih |
| `border` | `#33ffffff` | `#25ffffff` | Border tipis |
| `overlay` | `#64000000` | `#64000000` | Peredup di belakang kontrol player |
| `accent` | `#ff5252` | `#ff5252` | Aksen tunggal |
| `accent-dim` | `#992722` | `#992722` | Varian tekan aksen, jarang dipakai |
| `text` | `#ffffff` | `#ffffff` | Judul, label utama |
| `text-2` | `#c9cacb` | `#c9cacb` | Uploader, label sekunder |
| `text-3` | `#9e9e9e` | `#9e9e9e` | Metadata, tab non-aktif, ikon non-aktif |
| `duration-bg` | `#aa000000` | sama | Badge durasi |
| `duration-text` | `#eeffffff` | sama | Teks badge durasi |
| `live-bg` | `#c8e53935` | sama | Badge LIVE |
| `sponsor` | `#e7a33e` | sama | Segmen sponsor di seekbar |
| `intro` | `#00d400` | sama | Segmen intro/outro |
| `selfpromo` | `#ffff00` | sama | Segmen self-promo |

Aturan pemakaian aksen: maksimal **satu** elemen beraksen per baris. Error memakai `text` + ikon peringatan, bukan warna merah lain.

## 2. Tipografi

Enam ukuran, dua bobot. Dilarang menambah ukuran baru.

| Token | Ukuran | Bobot | Dipakai untuk |
|---|---|---|---|
| `f-badge` | 11sp | 400 | Badge durasi, nama uploader di list |
| `f-meta` | 12sp | 400 | Tanggal, views, label bottom nav, label ControlButton |
| `f-body` | 14sp | 400 | Judul video di list, subtitle setting, label tab (700) |
| `f-title` | 15sp | 400/700 | Judul di halaman video (400), judul di player (700) |
| `f-head` | 16sp | 400 | Judul baris setting |
| `f-display` | 20sp | 400 | Judul toolbar |

Jumlah baris: judul list maksimal 2 baris lalu elide; judul halaman video 1 baris sampai di-expand; subtitle setting maksimal 2 baris.

## 3. Spasi dan bentuk

| Token | Nilai |
|---|---|
| `sp-nano` | 2dp |
| `sp-micro` | 4dp |
| `sp-small` | 8dp |
| `sp-mid` | 12dp |
| `sp-normal` | 16dp |
| `radius` | 2dp (hampir siku, gaya NewPipe) |
| `radius-sheet` | 12dp (hanya sudut atas bottom sheet) |
| `separator-h` | 1dp |

Padding horizontal standar layar: 16dp. Padding item list: 12dp.

## 4. File tema

Buat `mobile/android/src/app/theme.slint`:

```slint
export global Theme {
    out property <color> bg: #222222;
    out property <color> card: #313131;
    out property <color> card-contrast: #474747;
    out property <color> dialog: #424242;
    out property <color> separator: #0affffff;
    out property <color> selected: #2affffff;
    out property <color> border: #33ffffff;
    out property <color> overlay: #64000000;
    out property <color> accent: #ff5252;
    out property <color> accent-dim: #992722;
    out property <color> text: #ffffff;
    out property <color> text-2: #c9cacb;
    out property <color> text-3: #9e9e9e;
    out property <color> duration-bg: #aa000000;
    out property <color> duration-text: #eeffffff;
    out property <color> live-bg: #c8e53935;

    out property <length> sp-nano: 2px;
    out property <length> sp-micro: 4px;
    out property <length> sp-small: 8px;
    out property <length> sp-mid: 12px;
    out property <length> sp-normal: 16px;
    out property <length> radius: 2px;

    out property <length> f-badge: 11px;
    out property <length> f-meta: 12px;
    out property <length> f-body: 14px;
    out property <length> f-title: 15px;
    out property <length> f-head: 16px;
    out property <length> f-display: 20px;
    out property <int> w-regular: 400;
    out property <int> w-bold: 700;
}
```

Dan `mobile/android/src/features/player/ui/Theme.java` dengan nilai identik:

```java
public final class Theme {
    public static final int BG            = 0xFF222222;
    public static final int CARD          = 0xFF313131;
    public static final int CARD_CONTRAST = 0xFF474747;
    public static final int DIALOG        = 0xFF424242;
    public static final int SEPARATOR     = 0x0AFFFFFF;
    public static final int SELECTED      = 0x2AFFFFFF;
    public static final int OVERLAY       = 0x64000000;
    public static final int ACCENT        = 0xFFFF5252;
    public static final int TEXT          = 0xFFFFFFFF;
    public static final int TEXT_2        = 0xFFC9CACB;
    public static final int TEXT_3        = 0xFF9E9E9E;
    public static final int DURATION_BG   = 0xAA000000;
    public static final int DURATION_TEXT = 0xEEFFFFFF;
    public static final int SPONSOR       = 0xFFE7A33E;
    public static final int INTRO         = 0xFF00D400;
    public static final int SELFPROMO     = 0xFFFFFF00;
    private Theme() {}
}
```

## 5. Komponen

Setiap komponen di bawah dibuat sekali, dipakai di semua layar. Nama file: `mobile/android/src/app/components/<Nama>.slint`.

### StreamItem (baris video)

| Properti | Nilai |
|---|---|
| Tinggi baris | 96dp tetap |
| Padding | 12dp |
| Thumbnail | 124 × 70dp, `image-fit: cover`, latar `#000` |
| Jarak thumbnail ke teks | 6dp |
| Badge durasi | kanan-bawah thumbnail, margin 2dp, padding 5×1dp, 11sp, `duration-bg` |
| Badge LIVE | sama posisinya, `live-bg`, teks "LIVE" |
| Progress tonton | 4dp tepat di bawah thumbnail, lebar 124dp, isi `accent`, sisa `separator` |
| Judul | 14sp `text`, 2 baris, elide |
| Uploader | 11sp `text-2`, 1 baris |
| Metadata | 12sp `text-3`, format "2 minggu lalu • 142 rb x ditonton" |
| Pressed | background `selected` |
| Long press | buka menu: Simpan, Bagikan, Putar sebagai audio, Buka channel |
| A11y | `accessible-role: button`, label = judul + ", " + uploader |

Tidak ada tombol Save di dalam baris. Tidak ada avatar di baris feed.

### Tab (filter kategori)

Tinggi 48dp, padding horizontal 16dp, teks 14sp bold uppercase, aktif `text` + indikator 2dp `accent`, non-aktif `text-3`. Dibungkus `ScrollView` horizontal supaya label 12 bahasa tidak terpotong. Animasi indikator 150ms.

### IconButton

44 × 44dp, ikon 24dp, tint `text` (aktif `accent`), background transparan, pressed `selected`, wajib `accessible-label`.

### ControlButton (panel aksi halaman video)

80 × 55dp, padding 6dp, ikon 20dp di atas, label 12sp di bawah, gap 2dp. Aktif: ikon + label `accent`. Panel berisi 5 tombol dalam `ScrollView` horizontal: Simpan, Bagikan, Audio, CC, PiP (+ "Buka di YouTube" bila muat).

### SettingRow

Tinggi 56dp tanpa subtitle, 68dp dengan subtitle. Padding 16dp. Judul 16sp `text`, subtitle 14sp `text-3` maksimal 2 baris. Switch di kanan: track 36 × 20dp radius 10, thumb 20dp. Off: track `#6e6e6e`, thumb `#bdbdbd`. On: track `accent` alpha 50%, thumb `accent`. Animasi thumb 120ms ease-out. `accessible-role: checkbox` + `accessible-checked`.

Baris navigasi (Bahasa, Tentang) memakai layout sama tapi chevron 20dp `text-3` di kanan, tanpa switch.

### GroupHeader

Padding 14dp atas, 16dp kiri, teks 12sp bold `accent` uppercase. Dipakai untuk memisah grup di Settings, didahului separator 1dp.

### Snackbar

Tinggi 48dp, latar `dialog`, teks 14sp `text`, muncul sebagai overlay di atas bottom nav, auto-hide 3 detik, tidak mengubah tinggi layout. Menggantikan `notice` teks pink yang sekarang menggeser konten.

### BottomSheet

Sudut atas 12dp, latar `dialog`, item 48dp, teks 16sp, item terpilih `accent`. Dipakai untuk: pilih kualitas, pilih kecepatan, pilih track audio/subtitle, menu long-press.

## 6. Ikon

Ambil dari Material Symbols (Apache 2.0), outline, 24dp. Satu sumber SVG, dua keluaran: `Path` untuk Slint, `VectorDrawable` untuk Java.

Daftar wajib: `home`, `subscriptions`, `video_library`, `settings`, `search`, `more_vert`, `arrow_back`, `close`, `play_arrow`, `pause`, `skip_next`, `skip_previous`, `replay_10`, `forward_10`, `fullscreen`, `fullscreen_exit`, `expand_more`, `bookmark` + `bookmark_filled`, `share`, `headphones`, `closed_caption`, `picture_in_picture_alt`, `open_in_new`, `check`, `chevron_right`, `refresh`.

Ikon tab Shorts memakai bentuk shorts yang sudah ada di repo; ikon Langganan memakai `subscriptions` (bukan bentuk mirip Library).

## 7. Aksesibilitas

- Kontras minimal 4.5:1 untuk semua teks. `text-3` di atas `bg` = 5.9:1, lolos.
- Ukuran teks ikut skala font sistem: baca `Settings.System.FONT_SCALE` lewat JNI yang sudah ada di `shared/android.rs`, kalikan semua token font.
- Indikator fokus keyboard: border 2dp `accent`.
- Tiap toggle diumumkan sebagai switch, bukan tombol.
