# Bingr Android Application

[![Latest stable build](https://img.shields.io/github/v/release/TanmayaGit/bingr-android-application?label=Stable%20build&color=2e8540)](https://github.com/TanmayaGit/bingr-android-application/releases/latest)

An Android application for Bingr with a custom launcher icon, automatic domain fallback, and a saved custom HTTPS address. Full-screen video switches to landscape and can fill the display around the camera cutout. The player lock blocks accidental touches while playback continues.

## Install

Download the signed APK from [Releases](../../releases). Use the latest signed release to update an earlier Bingr installation. Android 7.0 or later is required.

See the [changelog](CHANGELOG.md) for the release history. Releases v1.0 through v1.5 are preserved as original APKs.

## GitHub Packages

The same signed APKs are available from the existing private GitHub Packages archive. After authenticating ORAS to GHCR with package read access, pull the version you need.

```bash
oras pull ghcr.io/tanmayagit/bingr-web-android:latest
```

The [APK checksums](release-assets/SHA256SUMS) apply to both GitHub Releases and GitHub Packages.

## Automatic releases

A push to `main` containing a new signed APK in `release-assets/` automatically publishes it to GitHub Releases and the existing GitHub Packages archive. Commit `Bingr-Web-vX.Y.apk`, `vX.Y.md` release notes, and the new line in `release-assets/SHA256SUMS` together. The Android version name must match the filename, the version code must increase, and the APK must use the original release signing certificate. Patch versions such as `v1.7.1` are also supported.

## Sign in

Email and password sign-in runs inside the app. Google or GitHub sign-in uses Bingr’s browser approval page. Approve the device and then return to the app. If Bingr’s sign-in service is unavailable, the app shows an error. The v1.6 handoff was tested with simulated responses.

## Build

Use Bash, a JDK, Android SDK Platform 35, Android SDK Build Tools 35.0.0, `zip`, and OpenSSL. Set `ANDROID_SDK_ROOT` or `ANDROID_HOME` to your Android SDK directory.

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.0"
./build-apk.sh
```

This produces `build/Bingr-Web.apk` with a local test key. In-place upgrades of the distributed app require its original signing key. For release builds, supply `BINGR_SIGNING_KEYSTORE` and `BINGR_SIGNING_PASSWORD_FILE` as local file paths. Store signing material outside the repository.
