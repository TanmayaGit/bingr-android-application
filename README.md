# FrameTV Android Application

[Download FrameTV v1.14 · Website only](builds/FrameTV-v1.14-Website.apk?raw=true)

Opens [framextv.app](https://framextv.app/) directly in Android WebView. The website controls the interface, sign-in, advertising and playback. There are no extra menus, filters, domain settings or player overlays.

Android 7.0 or newer. Build 16 uses the same package and signing certificate as build 15. Both display version 1.14. [Check the SHA-256 checksum](builds/SHA256SUMS).

## Archive

The existing [v1.14 release](../../releases/tag/v1.14) and package contain the earlier build 15. Use the download above for the website-only build. [Release history](CHANGELOG.md).

## Build

Use Bash, a JDK, Android SDK Platform 35, Android SDK Build Tools 35.0.0, `zip`, and OpenSSL. Set `ANDROID_SDK_ROOT` or `ANDROID_HOME` to your Android SDK directory.

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.0"
./build-apk.sh
```

This produces `build/Bingr-Web.apk` with a local test key. In-place upgrades of the distributed app require its original signing key. For release builds, supply `BINGR_SIGNING_KEYSTORE` and `BINGR_SIGNING_PASSWORD_FILE` as local file paths. Store signing material outside the repository.
