# Android: app upstream, APK ditandatangani fork (1.0.7-ytrust)

Status: diterapkan. `Android/StreamTube-Android/` adalah app Android **upstream apa
adanya**; fork hanya membangun dan menandatanganinya, lalu ikut merilis APK itu.

## Riwayat singkat

1. Upstream dulu punya app Android di `mobile/android` (versi 0.1.0). Fork sempat
   mengembangkannya sendiri (+6.760 / −2.092 baris), tapi hasilnya belum layak →
   pada 1.0.6 `mobile/` dikembalikan persis ke upstream dan job APK dihapus.
2. Upstream 1.0.4/1.0.5 lalu **menulis ulang app Android** di
   `Android/StreamTube-Android` (Kotlin/Gradle, updater sendiri, live chat,
   fullscreen ala YouTube, perbaikan Shorts) dan merilis APK sendiri
   (`android-v1.0.1`, `android-v1.1.0`), sekaligus menghapus `mobile/`.
3. Sejak 1.0.7 fork mengadopsi app itu: `mobile/` hilang lewat merge,
   `Android/StreamTube-Android/` dipakai tanpa perubahan, dan APK ditandatangani
   keystore milik fork supaya bisa dipasang dan di-update di HP.

## Apa yang fork ubah dari upstream

Hanya hal-hal yang menyangkut tanda tangan dan branding rilis:

| Berkas | Perubahan fork |
| --- | --- |
| `Android/StreamTube-Android/**` | rebrand fork, lihat di bawah (kode fitur tetap upstream) |
| `.github/workflows/android.yml` | action dibump ke major Node 24 (checkout@v7, setup-java@v6, setup-android@v4, setup-gradle@v6, upload-artifact@v7); logika sama |
| `.github/workflows/android-release.yml` | idem untuk checkout/download-artifact |
| `.github/workflows/release.yml` | job `android` upstream dipakai, `publish.needs = [check, windows, android]` |

Nama APK: `YTRust-Android-<versionName>.apk` (`versionName` tetap milik
upstream, mis. `1.2.0`, dan tidak ikut skema `-ytrust` supaya perbandingan versi
di updater HP tetap sederhana).

Riwayat lengkap merge upstream Android 1.2.0 ada di
[`fork-update-1.0.8.md`](fork-update-1.0.8.md); adopsi Android upstream di
[`fork-update-1.0.7.md`](fork-update-1.0.7.md); indeks semua rilis di
[`fork-updates.md`](fork-updates.md).

### Rebrand fork (1.0.8-ytrust)

| Bagian | Sebelum | Sesudah |
| --- | --- | --- |
| `app_name` + teks UI | Stream Tube | YTRust |
| Ikon launcher | gradien ungu/merah upstream | ikon YouTube resmi (merah + segitiga putih), monochrome sama |
| Splash | adaptive icon di atas `window_background` gelap | `@drawable/ic_splash_logo` (vector polos) di atas `@color/splash_background` yang mengikuti tema: `#FFFFFFFF` (terang) / `#FF0F0F0F` (gelap), dengan `values-night` + `values-night-v31` |
| Header tab | wordmark "Stream Tube" + kotak gradien ungu | ikon YouTube saja (`@drawable/ic_brand_mark`), tanpa teks |
| `AppUpdater.REPO` | `Avaneesh-Inamdar/Stream-Tube-Desktop` | `zuher5/YTRust` (satu-satunya repo yang diterima) |

Tidak diubah: `applicationId` (`com.streamtube.app`), folder unduhan
`Download/Stream Tube`, nama DB, dan `User-Agent` — sama seperti desktop yang
mempertahankan `streamtube.db`/`STREAMTUBE_*`. Mengganti `applicationId` berarti
aplikasi berbeda: data pengguna hilang dan update tidak bisa menimpa.

Splash: `MainActivity` memakai `Theme.StreamTube.Splash` di manifest, memanggil
`super.onCreate()`, baru `setTheme(R.style.Theme_StreamTube)` lalu
`enableEdgeToEdge()`. Urutan itu yang menghapus frame hitam (sebelumnya
`enableEdgeToEdge()` jalan sebelum `super.onCreate()`, dan latar mode gelapnya
`#0F0F0F`).

## Keystore rilis

Signing lewat `signingConfigs.release` di `app/build.gradle.kts`, yang membaca
`ANDROID_KEYSTORE_PATH` + tiga nilai lain dari environment. Workflow mengisi itu
dari secret repo:

| Secret | Isi |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `base64 -w0` dari berkas `.jks` |
| `ANDROID_STORE_PASSWORD` | password keystore |
| `ANDROID_KEY_ALIAS` | alias kunci (`ytrust`) |
| `ANDROID_KEY_PASSWORD` | password kunci |

Membuat keystore baru (lakukan di mesin yang dipercaya, jangan simpan di repo):

```bash
mkdir -p ~/keys && chmod 700 ~/keys
keytool -genkeypair -v -keystore ~/keys/ytrust-release.jks -alias ytrust \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=YTRust, O=zuher5, C=ID"
base64 -w0 ~/keys/ytrust-release.jks | gh secret set ANDROID_KEYSTORE_BASE64 -R zuher5/YTRust
gh secret set ANDROID_STORE_PASSWORD -R zuher5/YTRust --body "<password keystore>"
gh secret set ANDROID_KEY_ALIAS -R zuher5/YTRust --body ytrust
gh secret set ANDROID_KEY_PASSWORD -R zuher5/YTRust --body "<password kunci>"
```

Keystore hanya bisa diunduh **sekali** dari mesin pembuatnya: GitHub secrets tidak
bisa dibaca ulang. Ganti keystore = pengguna harus mencopot APK lama sebelum
memasang yang baru (Android menolak update dengan tanda tangan berbeda), kecuali
memakai Play App Signing.

## Build dan verifikasi

Jangan build di sandbox (tidak ada Android SDK/NDK di sana dan `gradlew` butuh
Gradle + JDK). Semua lewat GitHub:

```bash
gh workflow run android.yml --ref ci/check -R zuher5/YTRust
gh run watch $(gh run list -w Android -L 1 --json databaseId -q '.[0].databaseId') -R zuher5/YTRust
```

Workflow menjalankan unit test (`testDebugUnitTest`), membangun
`assembleRelease`, lalu memverifikasi tanda tangan dengan `apksigner`. Rilis
membawa APK itu bersama ZIP/installer Windows.

`android-release.yml` (warisan upstream) hanya jalan untuk tag `android-v*`.
Fork tidak memakai jalur itu; ia dibiarkan apa adanya supaya merge berikutnya
tidak berkonflik.
