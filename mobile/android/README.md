# YTRust for Android

YTRust for Android brings the YTRust / Stream Tube browsing experience to phones. The interface is built in Slint and the Android runtime uses RustFerry. The desktop project was created by Avaneesh Inamdar.

Home opens to a video feed with music, games, tech, and live categories. Swipe through the feed to load more videos. The bottom bar switches between Home, Shorts, Subscriptions, and Library. Shorts opens a portrait player. Swipe up for the next video or down to go back.

For you mixes videos related to recent watches and searches with uploads from followed channels. Imported YouTube subscriptions are included after account connection.

Search opens from the header and accepts video titles and YouTube video or playlist links. Tap a video to watch it in a queue. The watch screen has a timeline, play and pause, ten-second jumps and fullscreen. You can save or share the video, open its channel and scroll through its description.

Settings offers 12 interface languages (including Bahasa Indonesia), the device language, and a thumbnail toggle. Subscriptions, saved videos, and viewing history work locally. Sign in from Subscriptions or Settings to read your YouTube subscriptions. Settings also lets you switch accounts, refresh subscriptions and disconnect.

SponsorBlock skips sponsor, self-promotion and interaction segments. It marks other supported segments below the player. Settings also offers DeArrow titles and thumbnails and Return YouTube Dislike counts.

## Build

Install Rust 1.92 or newer, JDK 17, Android SDK Platform 36, Build Tools 36, Android NDK 29, and Gradle 8.14.3. Set `ANDROID_HOME` and `ANDROID_NDK_HOME` to the SDK and NDK directories.

```powershell
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ferry --version 0.1.0 --locked
cargo ferry check
cargo test --locked --lib
./tools/build-account-apk.ps1
```

On Linux / CI, run `./tools/build-apk.sh` from `mobile/android`. The build scripts package the Rust libraries and Android bridge with RustFerry + Gradle and sign `target/google-play/YTRust-Android-<version>.apk`.

## Google authorization

Enable YouTube Data API v3 in Google Cloud. Create an Android OAuth client for `io.github.zuher5.ytrust` and enter the SHA-1 fingerprint printed by the build. During testing, add the Google account to the project's OAuth test audience.

Sign-in uses the Google Play services authorization dialog. YTRust requests `youtube.readonly` and fetches the account's channel name and subscriptions. See the [privacy notice](PRIVACY.md) for details.

## Attribution

The Android source is MIT licensed. Slint is used under the [Slint Royalty-free License](https://slint.dev/agreements/slint-royalty-free-license.pdf) and credited in Settings. The release includes dependency licenses.

[![Made with Slint](https://slint.dev/logo/MadeWithSlint-logo-light.svg)](https://slint.dev/)
