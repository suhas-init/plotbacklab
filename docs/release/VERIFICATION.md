# Android 0.9.0 verification

**20 December 2026 · Round 2 · PIRATEHUNTERS**

The two reference debug APKs were built from [bb049538d212e7100bfb86142d72efcfcb40711a](https://github.com/suhas-init/plotbacklab/tree/bb049538d212e7100bfb86142d72efcfcb40711a). [f2f0fb1](https://github.com/suhas-init/plotbacklab/commit/f2f0fb14587f75da6b1c54e90806892c73e2d439) adds a test only. Both builds use package `org.plotback.lab`, version code **9**, minimum API **26** (Android 8.0), target and compile API **36**. They support arm64-v8a, armeabi-v7a, x86 and x86_64.

## Identify your APK

**Team submission · `PlotBack-Lab-Final.apk`**

The team recorded SHA-256 `ffcac5edd60b6ef7f365ef25d9879cad3c56130c9f70fb41b9f09493c57b2b7c` for its locally built bilingual submission copy. The team's ADB transcript reports a successful installation and launch request. The [team’s phone test report](PHYSICAL_DEVICE_CHECKLIST.md) records successful use of the bilingual app on real hardware. Compare any downloaded copy with the fingerprint above. Neither reference checksum below establishes the identity of the final file.

From the repository root on Linux, use Bash, JDK 21, unzip, sha256sum and Android Build Tools 36.0.0. Set `ANDROID_HOME` or put `aapt` and `apksigner` on PATH. Pass the path to your copy.

```bash
./tools/verify-apk.sh ~/Downloads/PlotBack-Lab-Final.apk
```

The [local checker](../../tools/verify-apk.sh) prints the file fingerprint and signer certificate, verifies the Android signature and ZIP integrity, checks the package, version, SDK levels and launcher, rejects Internet or network-state permissions and reports which acoustic model files are present. It never installs the APK.

Pass the trusted 64-character SHA-256 as a second argument to require an exact match. Without that argument, the script checks the package but leaves file identity unconfirmed. Compare the signer with the installed app before updating. A valid signature alone cannot identify the publisher or demonstrate handset compatibility.

**Building from source?** Use the [Linux build instructions](../../README.md#install-on-android) or [reproduce the checks](#reproduce). A local signing key changes the certificate and APK hash. The reference APKs below are separate build records. This repository does not host those binaries.

## Reference builds

| File | Bytes | SHA-256 |
|---|---:|---|
| `PlotBack-0.9.0-Bilingual.apk` | 189,453,079 | `d8d15e4a193ede6acb9e5a26637583ca39dc93ba36c2c39edef20703fc9d9477` |
| `PlotBack-0.9.0-Standard.apk` | 60,857,061 | `5d03ff8b137e690cca67650099f2b4deac985dae17e094a5b7221c590798b120` |

Both include the English and Hindi interfaces. **Bilingual** includes both offline command models. Check command recognition and speech playback in airplane mode. **Standard** is the smaller fallback for touch, keyboard, accessibility services and compatible Android 12+ on-device recognition. Both use installed Android voices for speech output.

**Signature and packaging.** Android Build Tools 36.0.0 verified APK Signature Scheme v2 for both archives. Signer `C=US, O=Android, CN=Android Debug`, RSA 2048. Certificate SHA-256 is `79f1cad01a3182b1c858aedade9d83459aa8e1f17b29f73f545c59e470be385e`. Both ZIP integrity checks passed. The bilingual package includes English and Hindi acoustic models, native Vosk libraries, licence text and both command files, byte-checked against the source. The standard APK omits both models.

**Merged permissions.** Both declare camera, record audio, legacy Bluetooth through API 30, Bluetooth connect, AICore service binding and the app’s non-exported dynamic receiver permission. Neither declares Internet or network-state access. Camera, microphone and paired-device access belong to optional workflows. The practice challenge requires none of those permissions. Android backup is disabled. Exports use the system document picker.

## Redmi K20 Pro on Linux

Use a trusted computer with USB debugging authorized. Check the installed app’s certificate before updating any device containing student work. On a machine with Android Build Tools on PATH, compare the following output with the certificate of the candidate APK. Skip this check only on a fresh device with no installed copy.

```bash
installed=$(adb -d shell pm path org.plotback.lab | tr -d '\r' | sed -n '1s/^package://p')
if [ -n "$installed" ]; then
  existing=$(mktemp --suffix=.apk)
  adb -d pull "$installed" "$existing" && apksigner verify --print-certs "$existing"
fi
```

For a different signing certificate, rebuild using the original signing environment or use a spare phone. Keep the installed app and its data intact. For one of the two reference APKs, save it and [SHA256SUMS](SHA256SUMS) in the same directory under the exact names shown. Verify the selected file and copy it to Downloads.

```bash
apk=PlotBack-0.9.0-Bilingual.apk
grep -F "  $apk" SHA256SUMS | sha256sum -c - &&
adb -d push "$apk" /sdcard/Download/PlotBackLab.apk
```

Open **Downloads → PlotBackLab.apk → Install** or **Update** on the phone. MIUI handles the prompt. For the fallback, substitute `PlotBack-0.9.0-Standard.apk` in the first line. Both variants occupy the same app slot. For an original-key rebuild, run `PLOTBACK_HINDI=1 ./phone.sh --build-only` and transfer `app/build/outputs/apk/PlotBack-Bilingual.apk`. Record the rebuilt hash before testing.

## Installation readiness

**Physical Android phones.** The team reports successful installation and use, including English and Hindi command recognition, TalkBack, live readings and Bluetooth Duo. The next handset run is on the iQOO 16 at the finale.

**Earlier emulator attempt.** In the cloud Android 11 emulator, the Android settings, storage and package services were unavailable during successive installation attempts. The emulator ran in software without hardware virtualization. That run did not verify installation or launch. To repeat the checks on iQOO 16, install the chosen build, cold-start in airplane mode and follow the [acceptance checklist](PHYSICAL_DEVICE_CHECKLIST.md). A successful signature check alone cannot establish handset compatibility.

## GitHub checks

The [Android build, test and lint workflow](https://github.com/suhas-init/plotbacklab/actions/runs/50807648208), [Evidence Lab verification](https://github.com/suhas-init/plotbacklab/actions/runs/50807591208) and [original challenge regression](https://github.com/suhas-init/plotbacklab/actions/runs/50807591117) passed at `96465a4`.

- [Android workflow on e1be787](https://github.com/suhas-init/plotbacklab/actions/runs/50666449829) passed both curriculum validators, the Python curriculum suite, `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug`. This run used the standard build. The Android sources and Gradle inputs match the [exercise release](https://github.com/suhas-init/plotbacklab/releases/latest).
- [Offline challenge on 26ebdec](https://github.com/suhas-init/plotbacklab/actions/runs/50667100182) passed all 54 combinations of language and decisions in Chrome. The [test](../../tools/demo/check_pendulum.py) compared 72,000 PCM samples with the Kotlin-generated WAV, allowing one quantization step. It also checked keyboard navigation, language switching, restart, text preservation and the fallback without audio.

These runs are independent of the earlier measurements below. They do not establish the identity of a locally signed competition APK or physical-device performance.

## Verification results

| Check | Result | Scope |
|---|---|---|
| Kotlin and Gradle | Standard and bilingual debug assembly passed | Pinned speech archives passed checksum checks. Bilingual used an isolated Gradle output directory. |
| Full Android test run | 403 passed in 63 suites, zero failures, errors or skips | Actual Gradle XML for the full build. Includes domain, Robolectric, UI, recovery and accessibility checks. |
| Additional practice command test | 1 passed | [Home to teacher replay](../../app/src/test/java/org/plotback/lab/ScienceCommandJourneyTest.kt) through the actual action registry. This separate test checks which actions require confirmation. |
| Navigation sweeps | 7,680 actions across 101 locations and 850 English actions across 41 locations, zero missed actions in those sweeps | Seeded interactions, including separate Hindi and 200% text checks. They do not establish complete accessibility coverage. |
| Android lint | 0 errors, 56 warnings | 35 plural candidates, 10 unused strings, 9 dependency updates and 2 Kotlin extension suggestions. No diagnostic suppression added. |
| Curriculum | Both validators passed, 37 Python tests passed | 16 activities and 64 questions per language, including structural and numeric parity. [Educator review](../curriculum/HINDI_REVIEW.md) remains open. |
| Independent circuit comparison | 1,000 generated networks, 6,959 signed-current comparisons, maximum absolute difference 7.022160630754115 × 10⁻¹⁵ A | Numerical solver comparison against a separate implementation. |
| Offline commands | Both Vosk grammars loaded. The standard desktop check matched 12/12 synthetic English phrases. A separate check of the packaged models matched 14/14 synthetic English practice phrases. Both decoders returned no text for silence. | The phrase sets overlap. The evidence archive includes the packaged-model script. The team also used live English and Hindi commands successfully. No accent-specific accuracy or latency measurements are included. |
| Screens | 41 native Robolectric renders inspected | [Selected gallery](frames/) includes Hindi, narrow and landscape layouts, large text, dark mode and teacher replay. |
| Roadmap examples | 6 Python tests passed separately | Standalone exercises outside the APK. |

Lint findings concern language inflection, unused resources, library versions and style. The build also flags the legacy Android speech error callback override. Review plural forms with educators and run dependency updates through the same gates. Packaging retained native libraries when symbol stripping was unavailable. Verify compatibility and install size on the target phone.

## Reproduce

Use Linux x86-64, JDK 21, Android SDK 36, Build Tools 36.0.0 and the Gradle 8.13 wrapper. Set JAVA_HOME and ANDROID_HOME. First-time dependency and model downloads need a connection. The two APK builds share an output path in a normal checkout, so preserve the first file before building the second.

```bash
mkdir -p build/frames
PLOTBACK_SCREENSHOTS="$PWD/build/frames" ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
cp app/build/outputs/apk/debug/app-debug.apk build/PlotBack-Standard.apk
python3 tools/curriculum/validate.py
python3 tools/curriculum/check_hi.py
python3 -B -m unittest discover -s tools/curriculum
python3 tools/virtualstem/check_networks.py
python3 -B -m unittest discover -s experiments/future
PLOTBACK_HINDI=1 ./tools/offline-english.sh
cp app/build/outputs/apk/debug/app-debug.apk build/PlotBack-Bilingual.apk
for apk in build/PlotBack-*.apk; do
  "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs "$apk"
  "$ANDROID_HOME/build-tools/36.0.0/aapt" dump permissions "$apk"
  sha256sum "$apk"
done
git diff --check a275ac5
```

For the desktop speech fixture, install Python Vosk and FFmpeg with flite, then run [the command check](../../tools/check_offline_commands.py) with the extracted English model directory. On the latest checkout the full command includes the additional journey test.

[Hardware acceptance](PHYSICAL_DEVICE_CHECKLIST.md) · [Evaluation route](EVALUATOR_GUIDE.md) · [Source and tests](TECHNICAL_EVIDENCE.md)
