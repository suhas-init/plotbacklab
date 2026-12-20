# Recovery progress checkpoint (Claude session, 2026-12-20)

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Branch `sprint/experience`. Updated after each step. Automated = Gradle/Robolectric. No physical device used.

- [x] Step 1: recovered Hindi work compiled; full unit suite 318 run, 0 failures, 1 skipped (automated). Needs JDK 21: `. /tmp/env.sh` equivalent = JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64, ANDROID_HOME=~/.cache/plotbacklab/android-sdk, `./gradlew --offline`.
- [x] Step 2: session-model Hindi recovered and completed. `domain/Say.kt` gives `tx()` (English key → `HindiText`, falls back to English so nothing is blank) and `en()` (marks constructor and enum text). `FaultySession`, `LabModel` continuation lines, and `Study` (stages, pendulum, dissolving, rubric lines) now translate; missing pieces `domain/HindiText.kt` and `HindiTextTest` (source-scan coverage, placeholder parity, Devanagari check) written. Suite 322 run, 0 failures, 1 skipped (automated). Machine-drafted Hindi — human review still pending (see SPRINT_STATUS "Hindi coverage").

## Recovery from 6742333

The uploaded local HEAD matched the fetched branch. Two changed files, ExamHub.kt and domain/HindiText.kt, were recovered. The first compile reproduced both invalid translated constants. The exam document kind now uses its historical identifier. Locale changes update the translated notice and answer presentation. Selection and submitted-answer status use typed state. The student’s own text never becomes a missing-answer marker.

The first 18 rendered screens exposed an English title and English demonstration warning in Hindi. The recovery adds the localized faulty-trial title, Hindi sheet example, spoken progress and warning detection, spoken mathematical operators and units, and translation of tutor controls and playback errors. Hindi translations are machine-drafted. Native review is still needed. The 45-passage tutor uses an English lexicon. The panel tells Hindi users how to use the English source material. See [project checklist](../history/PROGRESS.md).

### Route checks

| Screen and action | Expected result | Automated evidence | Physical follow-up |
|---|---|---|---|
| Home, library and settings, open each destination and go back | Named controls, predictable destination and return | PageContractTest, ButtonSweepTest, IntroUiTest | TalkBack traversal, keyboard and switch focus |
| Exam, change locale, dictate or type, cancel, confirm and review | Stable question, choice, score and storage kind. Stale callbacks ignored | ExamAttemptTest, ExamCommandTest, ExamUiTest, RouteAuditTest | Hindi speech packs present and absent, interruption and denial |
| Activities and records, filter, save and reopen | Authored work survives recreation | CurriculumReaderTest, HindiCurriculumTest, RouteAuditTest, NotebookStoreTest | Force-stop, reopen and review on shared phone |
| Sheet reader and data lab, check OCR and edit | Confirm input before use and preserve original lines | SheetChecklistTest, PrintedTableTest, UndoRegressionTest | Glare, framing, incorrect decimals and personal data |
| Light, angle, pitch, graph and Evidence Challenge | Gaps remain missing, selection has an alternative to gestures, original source survives undo | MeasurementTest, RecoveryTest, GraphToolsTest, EvidenceTest | Sensor accuracy, quiet mode, haptic distinction |
| Timing, simulation, faulty trial, dissolving and peer review | Completed trials, source separation and private review | PeerStudyTest, FaultyUiTest, FaultySessionTest, TrackingFixtureTest | Camera loss, safe setup, partner endpoint |
| Duo, start, drop and retry | No duplicate measurement | DuoProtocolTest, DuoUiTest use simulated transport | Two real paired phones |
| Help, export and history | Sourced answers, assessment locks, safe CSV and recoverable failures | RetrievalTest, FactsTest, GenerationTest, ExportTest, NotebookStoreTest | AICore availability, document picker and teacher review |
| Large text and navigation | Reachable controls, named actions and usable contrast | RouteAuditTest, ContrastTest, ScreenshotProbe, ButtonSweepTest | Landscape and large text on target hardware |

### Reproduction

Use JDK 21 and SDK 36. Run from the repository root.

```sh
PLOTBACK_SCREENSHOTS=/tmp/pbshots ./gradlew --offline :app:compileDebugKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
python3 tools/curriculum/validate.py
python3 tools/curriculum/check_hi.py
python3 -B -m unittest discover -s tools/curriculum
git diff --check
git diff --cached --check
```

The cloud Maven mirror rejected the Robolectric Android 16 runtime download. To reproduce the Android 15 fallback, add a temporary directory first on the test classpath containing a copy of app/src/test/resources/robolectric.properties with an additional line sdk=35. The application compiles and targets API 36. The Android 16 runtime check remains pending.

### Laptop sync and phone checks

From the existing checkout run `git status --short` and `git fetch origin`. Retain the laptop edits in that checkout. Run `git worktree add --detach ../plotback-recovery origin/sprint/experience` with a fresh destination and run `./phone.sh --build-only` inside it with the existing laptop debug key. Protect saved records before changing installs. If MIUI blocks streamed installation, use `adb -d push app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/PlotBackLab.apk`, then open Downloads on the phone. A signing mismatch requires the original key to update in place. Follow TALKBACK_CHECKLIST.md and DUO_TEST_SCRIPT.md.

### Recovery verification

- JDK 21, compile SDK 36, Android 15 Robolectric fallback. 323 tests passed, zero failures, errors or skips. The deep sweep performed 7,680 actions across 109 recorded locations. The English sweep performed 850 actions. Sweeps supplement explicit assertions.
- Debug lint completed with 0 errors and 51 warnings covering plurals, locale switching, resource reads and unused resources. Follow up during routine fixes.
- 37 Python tests passed. Both validators accepted 16 activities and 64 questions in each language. The automated checks verify structure and numerical agreement. Scientific and language review remains open.
- Inspected 18 Robolectric frames including light, night and large Hindi screens. Rechecked faulty trial, exam and sheet after the language fixes. An English example opened before the language switch preserves its English original. A new example uses the selected language. Physical speech, focus and camera behavior remain unverified.
- APK 0.9.0 (9), 60,009,037 bytes, v2 signature verified, SHA-256 c01fac4569bc2a640db53c2d7e325ea1d3945a6c37ed6461f1382c2917a30802. Manifest inspected with aapt. Camera, Bluetooth, microphone and AICore appear. INTERNET is absent.
