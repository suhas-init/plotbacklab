#!/usr/bin/env bash
# Build PlotBack locally, then install on one authorized USB device.
set -euo pipefail
cd "$(dirname "$0")"

if (( $# > 1 )) || [[ ${1:-} != "" && ${1:-} != --build-only && ${1:-} != --copy && ${1:-} != --video ]]; then
    echo "Usage: ./phone.sh [--build-only | --copy | --video]" >&2
    exit 2
fi

cache="${XDG_CACHE_HOME:-$HOME/.cache}/plotbacklab"
mkdir -p "$cache"
scratch=$(mktemp -d "$cache/setup.XXXXXXXX")
trap 'rm -rf "$scratch"' EXIT

download() {
    if [[ $(uname -sm) != "Linux x86_64" ]]; then
        echo "Automatic setup supports x86-64 Linux. Supply JDK 21 and Android SDK 36 on this system." >&2
        exit 1
    fi
    curl --fail --location --show-error --retry 2 --proto '=https' --proto-redir '=https' "$1" -o "$scratch/archive"
    printf '%s  %s\n' "$2" "$scratch/archive" | "$3" -c -
}

jdk="${JAVA_HOME:-}"
if [[ -z $jdk ]] && command -v javac >/dev/null; then
    compiler=$(readlink -f "$(command -v javac)")
    jdk=${compiler%/bin/javac}
fi
if [[ -z $jdk || ! -x $jdk/bin/javac ]] || ! "$jdk/bin/javac" -version 2>&1 | grep -Eq '^javac 21([. ]|$)'; then
    jdk="$cache/temurin-21.0.13.1"
    if [[ ! -x $jdk/bin/javac ]]; then
        echo "Downloading Temurin JDK 21 into $cache"
        download 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz' \
            bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e sha256sum
        mkdir "$scratch/jdk"
        tar -xzf "$scratch/archive" --strip-components=1 -C "$scratch/jdk"
        mv -T "$scratch/jdk" "$jdk"
    fi
fi
export JAVA_HOME="$jdk"
export PATH="$JAVA_HOME/bin:$PATH"

sdk_ready() {
    [[ -s $sdk/platforms/android-36/android.jar && -x $sdk/build-tools/36.0.0/aapt2 && -x $sdk/platform-tools/adb ]]
}

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if ! sdk_ready; then
    sdk="$cache/android-sdk"
fi
if ! sdk_ready; then
    cli="$sdk/cmdline-tools/24.0/bin/android"
    if [[ ! -x $cli ]]; then
        echo "Downloading Android command-line tools into $cache"
        # Google's repository2-3.xml provides this SHA-1 for command-line tools 24.0.
        download 'https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip' \
            004febf4fc1c08a429c3a8bb9811ce5b48c69652 sha1sum
        unzip -q "$scratch/archive" -d "$scratch"
        mkdir -p "$sdk/cmdline-tools"
        mv -T "$scratch/cmdline-tools" "$sdk/cmdline-tools/24.0"
    fi
    "$cli" --no-metrics --sdk="$sdk" sdk install --no-downgrade \
        'platforms;android-36' 'build-tools;36.0.0' 'platform-tools@37.0.3'
fi
export ANDROID_HOME="$sdk"
export ANDROID_SDK_ROOT="$sdk"
if [[ ${1:-} == --video ]]; then
    for tool in ffmpeg python3 inkscape; do
        if ! command -v "$tool" >/dev/null; then
            echo "Missing $tool. Video rendering needs Python 3, Inkscape, Open Sans and FFmpeg with flite and libx264." >&2
            exit 1
        fi
    done
    filters=$(ffmpeg -hide_banner -filters 2>&1)
    if [[ $filters != *" flite "* ]]; then
        echo "FFmpeg needs the flite speech filter for narration." >&2
        exit 1
    fi
    mkdir -p "$scratch/frames"
    ./gradlew :app:testDebugUnitTest -PdemoFrames="$(realpath "$scratch/frames")" --tests org.plotback.lab.RenderTest
    python3 tools/demo/render.py "$scratch"
    exit 0
fi

if [[ ${PLOTBACK_HINDI:-0} == 1 ]]; then
    ./tools/offline-english.sh
else
    ./gradlew :app:assembleDebug
fi
apk=app/build/outputs/apk/debug/app-debug.apk
"$sdk/build-tools/36.0.0/apksigner" verify "$apk"
if [[ ${PLOTBACK_HINDI:-0} == 1 ]]; then
    unzip -Z1 "$apk" > "$scratch/assets"
    for lang in en-us hi; do
        grep -qx "assets/model-$lang/am/final.mdl" "$scratch/assets" || {
            echo "Missing speech model $lang" >&2
            exit 1
        }
    done
    cp "$apk" app/build/outputs/apk/PlotBack-Bilingual.apk
    apk=app/build/outputs/apk/PlotBack-Bilingual.apk
fi
echo "Verified $apk"
sha256sum "$apk"
if [[ ${1:-} == --build-only ]]; then
    exit 0
fi

adb="$sdk/platform-tools/adb"
if ! "$adb" -d get-state | grep -qx device; then
    echo "Connect one phone by USB, enable USB debugging, approve this computer on the phone and rerun ./phone.sh." >&2
    exit 1
fi
if [[ ${1:-} == --copy ]]; then
    "$adb" -d push "$apk" /sdcard/Download/PlotBackLab.apk
    echo "On your phone open Downloads → PlotBackLab.apk and choose Update or Install."
    exit 0
fi
"$adb" -d install -r "$apk"
"$adb" -d shell am start -n org.plotback.lab/.MainActivity
