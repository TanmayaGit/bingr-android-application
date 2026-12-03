#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"

sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${sdk_root:?Set ANDROID_SDK_ROOT to your Android SDK directory}"
build_tools="${ANDROID_BUILD_TOOLS:-$sdk_root/build-tools/35.0.0}"
platform_jar="${ANDROID_PLATFORM_JAR:-$sdk_root/platforms/android-35/android.jar}"
output="${1:-$PWD/build/Bingr-Web.apk}"
if [[ ! -x "$build_tools/aapt2" || ! -f "$platform_jar" ]]; then
    printf '%s\n' 'Install Android SDK Platform 35 and Build Tools 35.0.0.' >&2
    exit 1
fi

mkdir -p build "$(dirname "$output")"
temp_dir=$(mktemp -d build/package.XXXXXX)
trap 'rm -rf "$temp_dir"' EXIT
mkdir -p "$temp_dir/classes" "$temp_dir/dex" "$temp_dir/generated"
"$build_tools/aapt2" compile --dir res -o "$temp_dir/resources.zip"
"$build_tools/aapt2" link -I "$platform_jar" --manifest AndroidManifest.xml \
    --java "$temp_dir/generated" -o "$temp_dir/unsigned.apk" "$temp_dir/resources.zip"
sources=(src/app/bingr/wrapper/*.java "$temp_dir/generated/app/bingr/wrapper/R.java")
if [[ -n "${ECJ_JAR:-}" ]]; then
    java -jar "$ECJ_JAR" -nowarn -source 8 -target 8 -proc:none -classpath "$platform_jar" \
        -d "$temp_dir/classes" "${sources[@]}"
else
    javac --release 8 -proc:none -classpath "$platform_jar" -d "$temp_dir/classes" "${sources[@]}"
fi
(cd "$temp_dir/classes" && zip -qr ../classes.jar .)
"$build_tools/d8" --release --min-api 24 --lib "$platform_jar" \
    --output "$temp_dir/dex" "$temp_dir/classes.jar"
zip -qj "$temp_dir/unsigned.apk" "$temp_dir/dex/classes.dex"
"$build_tools/zipalign" -f -p 4 "$temp_dir/unsigned.apk" "$temp_dir/aligned.apk"

if [[ -n "${BINGR_SIGNING_KEYSTORE:-}" ]]; then
    : "${BINGR_SIGNING_PASSWORD_FILE:?Set BINGR_SIGNING_PASSWORD_FILE for release signing}"
    signing_key="$BINGR_SIGNING_KEYSTORE"
    signing_password="$BINGR_SIGNING_PASSWORD_FILE"
    signing_alias="${BINGR_SIGNING_ALIAS:-wrapper}"
else
    signing_key=build/local-test.p12
    signing_password=build/keystore-password
    signing_alias=wrapper
    if [[ ! -f "$signing_key" ]]; then
        openssl rand -hex 24 > "$signing_password"
        keytool -genkeypair -alias "$signing_alias" -keyalg RSA -keysize 2048 -validity 3650 \
            -dname "CN=Bingr Web Local Test" -keystore "$signing_key" -storepass:file "$signing_password"
    fi
fi

"$build_tools/apksigner" sign --ks "$signing_key" --ks-key-alias "$signing_alias" \
    --ks-pass "file:$signing_password" --out "$output" "$temp_dir/aligned.apk"
"$build_tools/apksigner" verify "$output"
"$build_tools/zipalign" -c -p 4 "$output"
printf 'APK: %s\n' "$output"
