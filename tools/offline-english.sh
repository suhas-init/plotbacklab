#!/usr/bin/env bash
# Optional APK for phones lacking an Android on-device English recognizer.
set -euo pipefail
cd "$(dirname "$0")/.."
sha=a5e58ec399135f78325bd3e289849fc3fb57ce96
digest=bac8aca274e9117d4acd1d909da152ef0a7e2612f32359eaf6a43f470cc06630
cache="${XDG_CACHE_HOME:-$HOME/.cache}/plotbacklab"
mkdir -p "$cache"
archive="$cache/vosk-$sha.zip"
if [[ ! -f "$archive" ]]; then
    curl --fail --show-error --location --proto '=https' --proto-redir '=https' \
        "https://codeload.github.com/alphacep/vosk-android-demo/zip/$sha" -o "$archive.part"
    printf '%s  %s\n' "$digest" "$archive.part" | sha256sum -c -
    mv "$archive.part" "$archive"
fi
printf '%s  %s\n' "$digest" "$archive" | sha256sum -c -
folder=$(mktemp -d "$cache/model.XXXXXXXX")
trap 'rm -rf "$folder"' EXIT
unzip -q "$archive" "vosk-android-demo-$sha/models/src/main/assets/model-en-us/*" "vosk-android-demo-$sha/COPYING" -d "$folder"
root="$folder/vosk-android-demo-$sha"
assets="$root/models/src/main/assets"
cp "$root/COPYING" "$assets/Vosk-Apache-2.0.txt"
printf '%s\n' "$sha" > "$assets/model-en-us/uuid"
if [[ ${PLOTBACK_HINDI:-0} == 1 ]]; then
    hindi="$cache/hi.zip"
    digest_hi=7c50a10866889f0ac21d912c20537a055a597ed09fc1d3e5bcd798f9f0017e48
    if [[ ! -f "$hindi" ]]; then
        curl --fail --location --proto '=https' --proto-redir '=https' \
            https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip -o "$folder/hi.zip"
        echo "$digest_hi  $folder/hi.zip" | sha256sum -c -
        mv "$folder/hi.zip" "$hindi"
    fi
    echo "$digest_hi  $hindi" | sha256sum -c -
    unzip -q "$hindi" -d "$folder"
    mv "$folder/vosk-model-small-hi-0.22" "$assets/model-hi"
    echo "$digest_hi" > "$assets/model-hi/uuid"
    echo 'Vosk small Hindi model 0.22, Alpha Cephei, Apache 2.0. https://alphacephei.com/vosk/models' > "$assets/model-hi/NOTICE.txt"
fi
./gradlew -PenglishAssets="$assets" :app:assembleDebug
