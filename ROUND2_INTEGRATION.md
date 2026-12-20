# PlotBack Lab • Round 2 integrated candidate

This is a development candidate. No physical device, user study, competition submission or publication to main. The official [event terms](https://iqoobuilderscup.reskilll.com/terms/) list the shortlisted prototype round for 16–20 December and require original work and attribution. Organizer acceptance and eligibility are outside this build.

## Inputs and decisions

| Branch under sprint/ | Verified origin commit |
|---|---|
| experience | b184a4de9e73a0a1b78b5c6f316cc468432ee090 |
| astra-advanced | 193f79c480ad0a8210ab41b2b91cd2c75937a512 |
| science-recovery | d139a10c0c21a3b714a9fea3ba80e17b29fd58c1 |
| virtual-stem | 93f78b0605b1518c1669629ad623a5e24b981eb1 |

The three tips descend from experience. No drift at fetch or recheck. A clean linked checkout was explicitly requested. Merges preserve history. GLM is already inside Science. Checkpoints with APK copies outside the build tree are 63ec072 (Astra), 8c85254 (exam foundation), e9ab7b4 (Science), 265e003 (combined). For rollback build 265e003 in an isolated checkout with the original debug key. Keep student files and avoid downgrading a populated phone without testing a copy.

The conflict in MainActivity was resolved by passing the existing audio owner and a studio launcher into StartScreen. Library groups both modules at Home. Science also remains on Evidence and Faulty welcome screens. The Science window owns a child action registry and delegates playback to the host. STEM replaces the host scrolling column, with its own Back handler, inset-aware layout and saveable gate. No change to schema 1, science-v1, science-access or virtual_stem_v1. Incoming readings are copied. No new application network permission or runtime cloud download.

See [feature matrix](FINAL_FEATURE_MATRIX.md), [voice guide](VOICE_COVERAGE.md), [advanced limits and attribution](ADVANCED_FEATURES_STATUS.md), [phone checks](PHYSICAL_DEVICE_CHECKLIST.md) and [engineering follow-up](REMAINING_ENGINEERING_TASKS.md).

## Reproduction

JDK 21, Android 36, build tools 36.0.0, Gradle wrapper 8.13, Linux x86-64. Keep the chosen JDK and SDK in JAVA_HOME and ANDROID_HOME. Maven Central redirects large test dependencies to gcp.mirrors.maven.org. The initial HTTP 403 cleared after the environment change propagated. No repository mirror, test exclusion, assertion change or disabled certificate check was required.

```bash
mkdir -p build/frames
PLOTBACK_SCREENSHOTS="$PWD/build/frames" ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
python3 tools/curriculum/validate.py
python3 tools/curriculum/check_hi.py
python3 -B -m unittest discover -s tools/curriculum
python3 tools/virtualstem/check_networks.py
git diff --check b184a4de9e73a0a1b78b5c6f316cc468432ee090
./phone.sh --build-only
cp app/build/outputs/apk/debug/app-debug.apk ../PlotBack-Standard.apk
./tools/offline-english.sh
cp app/build/outputs/apk/debug/app-debug.apk ../PlotBack-English.apk
PLOTBACK_HINDI=1 ./tools/offline-english.sh
cp app/build/outputs/apk/debug/app-debug.apk ../PlotBack-Bilingual.apk
```

All three debug variants share an application ID and version. Choose one. For the Redmi K20 Pro demo prefer English for offline English commands on pre-Android 12 phones. Use Bilingual if demonstrating Hindi commands and preflight memory and startup on that handset. Standard works without the command model and is the touch fallback. TTS voices must already be installed. If an existing app has a different signer, rebuild with the original key or use a spare device. Uninstalling can erase work.

## Ninety-second rehearsal

- 0–15 seconds. Start in airplane mode, show Home and select Science challenge, Practice · pendulum mystery. State that these are example timings. Play the two rehearsal pitches.
- 15–40 seconds. Continue, predict 2.1 seconds for B, record, hear the points and flag A3 for inspection. Commit an initial judgement, inspect the newly revealed count and choose Repeat with a short reason.
- 40–60 seconds. Check the controls and compare A and B. Step to the gap. Explain that the lost count prevents using A3 even though the original is preserved. Return to the shelf to show progress saved.
- 60–90 seconds. Close Science. Open Virtual STEM, Build a circuit, Predict the current. Enter 0.03, lock it and close switch 3. Compare the open circuit with 6 volts divided by 200 ohms. Return Home. Use the labelled simulation and the printed worksheet example if camera, Bluetooth or sensors fail. Use buttons and text if audio fails. This is a target script, not a measured time.
