# PlotBack Lab · Astra advanced

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Branch `sprint/astra-advanced` began at `b184a4de9e73a0a1b78b5c6f316cc468432ee090` in a separate worktree. At inspection this matched remote `sprint/experience`. No `sprint/claude-advanced` ref was present. The earlier attached handoffs describe older commits. The Android checkout, current assignment and test outputs govern this record.

## Feature and verification matrix

Paths below start under `app/src/main/java/org/plotback/lab` unless specified. **Partially implemented** means there is code to try, with the remaining work listed. **Blocked** means evidence requires an unavailable resource. **Pending** indicates work that has not shipped.

| Assignment | State | Implementation and evidence | Limits |
|---|---|---|---|
| 1 • establish baseline | Partially implemented | Archived the specified commit separately. Built the base debug APK. 140 JVM tests passed and lint found 0 errors and 51 warnings using the dependency workaround below. | Could not independently reproduce the historical 323-test run. |
| 2, 13 • isolation and checkpoints | Completed | Only Astra was pushed. Code checkpoints include 479f2de, 7a463e5, 33c8db9 and 496987a. Each milestone produced a signed debug APK. No changes to EvidenceSession or the separate reasoning work. | No merge performed. |
| 3 • navigation | Partially implemented | VoiceActions, VoicePanel, Visuals, Library, ExamLab, Feedback and MainActivity. Enabled controls register the same action for touch and speech. Session IDs, background cancellation, silence bounds, ambiguity rejection, permission checks, playback pauses and sensitive-action prompts. Exam submission and modal controls are outside the registry. VoiceActionsTest and VoicePlaybackTest passed. | VoiceJourneyTest compiled but could not run. Custom controls, typing and dialogs can require touch. Destructive prompts use label matching plus existing dialogs. No speech interruption while the microphone is gated by playback. |
| 4 • older devices | Partially implemented | Platform on-device recognition on API 31+ when available. Optional English Vosk APK, pinned assets, four Vosk ABIs. 12/12 synthetic phrases matched on Linux with the shipped grammar. | No phone connected. No Hindi fallback, spoken-answer fallback or Android latency, memory or accent results. |
| 5 • camera | Partially implemented | domain/Tracking, CameraLab. Adaptive luminance threshold, compact connected components, area and alignment margins, evidence dwell, announcement throttling, interruption cues. CoachTest, TrackingFixtureTest and InstrumentsTest passed, including rotations, varied exposure, partial loss, multiple targets, stationary and synthetic periodic signals. | A steady image cannot distinguish camera motion from bob motion. No arbitrary scene tracking, optical flow or validated motion-blur correction. Timed attempts break on unreliable data. Practice keeps only confirmed periods between segments. |
| 6 • Duo | Partially implemented | DuoHub forwards actual counts and ignores callbacks from replaced sockets. DuoLightPanel and duo/PairedLight use fresh local samples, two phases, per-invitation IDs, bounded replies, duplicate rejection and explicit station sharing. PairedLightTest covers offset clocks, stale or missing data, duplicates, zero and timeout. | Two physical phones and existing Robolectric protocol suite untested. No automatic reconnect or gesture recognition. A new light comparison needs fresh consent. |
| 7 • scanned or typed worksheet | Partially implemented | SheetLab, SheetGraph and GraphPanel. Review original and corrected lines separately. Choose a named table and distinct axes, hear the rows and explicitly confirm. Three SheetGraphTest cases and a JSON/CSV round-trip passed. | Uses the checklist's trimmed source lines, up to 60 lines of 200 characters. No raw image storage. Requires a named header, 2–8 columns and at least two rows. Conflicting unit suffixes require manual edits. No automatic decimal repair, arbitrary layout inference or full unit conversion. |
| 8 • reconstruction | Partially implemented | TableBuilder, NumericEntry and GraphPanel. Focusable coordinate controls, source comparison, edit and single undo, proportional scatter or row-order lines, gaps, ties, extrema, pinned comparison, haptic boundaries, readback, tones, CSV and saved graphs. | The comparison uses the confirmed table. Original OCR is separately available for human checking. Missing Y breaks lines and disables whole-graph tones. No missing X inference. Graph-only edits need explicit save before close. |
| 9 • retrieval and AI | Partially implemented | tutor/Bilingual, Engine, Facts and TutorPanel. Hindi and mixed queries, Devanagari digits, current lab filter, clarification, refusal, sourced glossary and two bounded same-level/topic follow-ups. BilingualTest and historical retrieval tests passed. | One school-level corpus of 45 English passages. Eleven terms have Hindi summaries. Domain-specific glossary and follow-up links only. No new generative model or hardware acceleration claim. |
| 10 • feedback | Partially implemented | Feedback cancels foreground command capture before playback. Existing focus, tone and TTS handling retained. Cues adds seven optional patterns using system touch feedback, with accessible rehearsal. | System TalkBack scheduling, actual vibrations, call interruptions and recognition audio focus need hardware. Some existing cues still use direct platform feedback. |
| 11 • UI and accessibility | Partially implemented | MainActivity, Library, Visuals, NumericEntry. Persistent bold body text and wider line spacing, headings, Hindi labels and dynamic resource access. Both language resources kept together. | These preferences cover shared body text. Some custom screens, messages and scientific readbacks remain English. Large text, focus, clipping, keyboard, Switch Access, TalkBack and landscape need visual and device checks. |
| 12 • educational extensions | Partially implemented | Chose independent graph creation and an offline, cited glossary for students who know a Hindi term but need the matching experiment. Available inside existing help gates. | Pending separate diagram navigation, expression authoring, instrument reading, revision scheduling and teacher lesson packs. |
| 14 • automated release checks | Partially implemented | Final selected Gradle XML, 27 suites, 153 tests, 0 skipped, 0 failed, 0 errors. Lint 0 errors, 42 warnings, comprising 35 plural candidates, 5 unused strings, 2 newer dependency notices. Curriculum validators passed for 16 activities and 64 questions per language, and 37 Python tests passed. | Same native dependency workaround for baseline and final selected runs. No test assertions changed. Lint assessed the standard variant. |
| 14 • full suite and screenshots | Blocked | Tried the requested full command and separate API 35 ScreenshotProbe and VoiceJourneyTest with the documented classpath override. | Maven Central redirected nativeruntime-dist-compat 1.0.20 to gcp.mirrors.maven.org, which returned HTTP 403 before execution. No screenshots rendered or inspected. |
| 15 • delivery | Completed | Two signed debug builds, checksums, permissions, integration notes and procedures below. The final remote SHA is reported separately to avoid a self-referential commit. | Debug builds only. Preserve local key and local records when updating. |

## Reproduce and inspect

Use JDK 21, SDK 36, build-tools 36.0.0 and the checked-in Gradle 8.13 wrapper. The environment did not contain plotback-env.sh. Use an independent worktree when the experience checkout has local edits.

```bash
git fetch origin sprint/astra-advanced
git worktree add --detach ../plotback-astra FETCH_HEAD
cd ../plotback-astra
./phone.sh --build-only
```

Use the same JDK and SDK selected by phone.sh for the following commands. The optional build replaces the APK in the debug output directory, so keep a copy of the first one when comparing.

```bash
export PLOTBACK_SCREENSHOTS="$PWD/build/frames"
./gradlew :app:compileDebugKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
python3 tools/curriculum/validate.py
python3 tools/curriculum/check_hi.py
python3 -B -m unittest discover -s tools/curriculum
git diff --check
git diff --cached --check
./tools/offline-english.sh
```

The full test command needs network access during setup. For the selected run only, a temporary Gradle init script excluded the unavailable native Robolectric runtime from unit-test configurations. Explicit Gradle test filters selected all plain JUnit suites, including both classes in PeerStudyTest. The test-only org.json dependency provides real JSON on the JVM. No production dependencies were replaced. Selected-run XML is separate from attempted full-run logs. Re-run without the temporary script when the mirror is available. See [the recovery procedure](../review/PROGRESS.md) for API 35.

Both APKs keep package org.plotback.lab, version 0.9.0 (9), minimum API 26 and target API 36. Both passed apksigner v2 verification. The merged manifests request camera, microphone, Bluetooth through API 30, Bluetooth Connect, AICore binding and the package's receiver permission. Neither requests INTERNET. Model downloads happen on the build computer. Device airplane-mode testing remains open.

| APK | Bytes | SHA-256 |
|---|---:|---|
| PlotBack-Astra.apk | 59,289,353 | `3c086624825ae238e39f5ef6cc1e3a50009301bd23d46ebff380de26e0dbe8fd` |
| PlotBack-Astra-English.apk | 142,685,602 | `9ac369e766513ce09187723af437a2b347ffb49f618b02ba925cd806b12c2fdb` |

## Integration contract

- Keep the experience engineer's uncertainty, calibration, assessment, teacher replay, controlled repeat and explanation models independent. Integrate from the specific Astra tip after review. Compare MainActivity, LabModel, Library, Visuals, SensorLab, SheetLab, CameraLab and DuoHub manually for shared changes.
- Consume immutable `duo.LightComparison` from `hub.light?.result` only on DONE. Units are lux. A is the room reference and B the experimental condition. Percentages are per device and nullable for a zero baseline. L1 messages are separate from unchanged v1 camera JSON. No raw frames or microphone recordings travel between phones.
- Keep SQLite schema 1. Existing documents omit optional graphData. Graph rows retain null Y, explicit origin, both line lists and a separate confirmed reference. Saved Duo documents store baseline as X, changed condition as Y and a row per phone. Do not transform these into assessment answers.
- Continue to gate help with helpAllowed and facts.locked. Voice registrations are limited to enabled controls. Keep assessment submission, destructive dialog acceptance and permission grants touch-only.
- [Command reference and physical testing](../review/ASTRA_GUIDE.md) and [engineering evaluation](../review/ASTRA_EVALUATION.md) cover the remaining work.
