#!/usr/bin/env bash
# Inspect a PlotBack Lab 0.9.0 APK locally. Never installs it or contacts a device.
set -euo pipefail
export LC_ALL=C

fail() {
    printf 'Verification failed: %s\n' "$*" >&2
    exit 1
}

if (( $# < 1 || $# > 2 )); then
    echo "Usage: $0 APK [trusted-sha256]" >&2
    exit 2
fi
apk=$1
[[ -f "$apk" && -r "$apk" ]] || fail "Cannot read $apk"
[[ "$apk" == /* ]] || apk="$PWD/$apk"
if [[ -n ${ANDROID_HOME:-} ]]; then
    PATH="$ANDROID_HOME/build-tools/36.0.0:$PATH"
fi
for tool in sha256sum apksigner aapt unzip; do
    command -v "$tool" >/dev/null || fail "$tool is required"
done

digest=$(sha256sum < "$apk")
digest=${digest%% *}
printf 'APK SHA-256: %s\n' "$digest"
if (( $# == 2 )); then
    [[ $2 =~ ^[a-fA-F0-9]{64}$ ]] || fail "Expected a 64-digit SHA-256 hex value"
    [[ $digest == "${2,,}" ]] || fail "APK differs from the trusted fingerprint"
    echo "File matches the supplied fingerprint."
else
    echo "No trusted fingerprint supplied. File identity is unconfirmed."
fi

apksigner verify --verbose --print-certs "$apk"
unzip -tqq "$apk"
info=$(aapt dump badging "$apk")
permissions=$(aapt dump permissions "$apk")
printf '%s\n' "$info" | grep -E '^(package:|sdkVersion:|targetSdkVersion:|launchable-activity:|application-debuggable)'
printf '%s\n' "$permissions"
[[ "$info" == "package: name='org.plotback.lab' versionCode='9' versionName='0.9.0'"* ]] ||
    fail "Expected org.plotback.lab 0.9.0 (9)"
grep -Fxq "sdkVersion:'26'" <<< "$info" || fail "Unexpected minimum SDK"
grep -Fxq "targetSdkVersion:'36'" <<< "$info" || fail "Unexpected target SDK"
grep -q "^launchable-activity: name='org.plotback.lab.MainActivity'" <<< "$info" ||
    fail "Unexpected launcher"
if [[ "$permissions" == *android.permission.INTERNET* || "$permissions" == *android.permission.ACCESS_NETWORK_STATE* ]]; then
    fail "Unexpected Internet or network-state permission"
fi
assets=$(unzip -Z1 "$apk")
for lang in en-us hi; do
    if grep -Fxq "assets/model-$lang/am/final.mdl" <<< "$assets"; then
        echo "$lang acoustic model file present"
    else
        echo "$lang acoustic model file absent"
    fi
done
echo "Signature, archive and PlotBack 0.9.0 package checks passed."
