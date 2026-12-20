# PlotBack Lab release evidence

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

## Version 0.6.0

**13 December 2026 IST · Smart Education · idea stage · ₹0 additional spend**

Use the [release plan](RELEASE_PLAN.md) for the current scope and [recording guide](FINAL_DEMO.md) for the current phone workflow. Keep the results below under their original version.

| Check | Result |
|---|---|
| Gradle offline build | `./gradlew --offline :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -PdemoFrames="$PWD/build/final-review-0.6.0"` passed. |
| Automated checks | 61 passed with zero failures or skips. Includes 52 standard tests, eight opt-in render checks and one rendered rehearsal scenario. New regressions cover practice interruptions and fresh segments, stale camera callbacks and confirmed session clear. |
| Layout | Reviewed the home screen and 200% text renders of practice setup and the TalkBack controls. The screenshot checks exercise layouts and fixtures. Actual service focus and announcements remain pending. |
| Lint | Zero errors, eight dependency update notices. |
| Signed debug APK | Android v2 signature verified. Package `org.plotback.lab`, version 0.6.0 (6). SHA-256 `5413c7086314924d45eefbed51277c5531d0d7ec3a3ac8d71fc8ec12b8c3c17a`. A local build uses its own debug signer. |
| Permissions | Camera and the app-scoped receiver permission. No internet, network state or microphone permission. |
| Rehearsal | 87 seconds, 1920 × 1080, 24 fps. Decoded audio shows the middle tone drop from about 594 to 356 Hz and return on undo. The first and last tones stay at about 479 and 544 Hz. The clip shows rendered UI and fixtures. |
| Device and user trials | Pending. This environment has no authorized physical Android device. No physical timing, TalkBack, learner or educator result was measured. |

The repository was verified private. GitHub returned 403 for changes to the description and topics with this installation credential. The APK and rehearsal are local build outputs.

### Phone check for camera practice

1. On the existing Android phone, verify 0.6.0 and open **All experiments → Motion tracker**. With airplane mode on and Wi-Fi off, choose **Camera practice**, choose three swings and allow the rear camera. Support the phone, frame a dark bob on a light background, hold the bob at rest and start counting when ready.
2. Interrupt after a confirmed swing. Verify the retained count and the pause cue. Show the bob at rest again and resume. Verify that finishing practice displays the count. Enable TalkBack and large text for a separate pass. Record assistance, refusals, any false counts and all retries.
3. Switch to **Timed run** and check a clean run against an independent stopwatch or video. Repeat with an obstruction. The disrupted attempt must show no timed result. Record the setup, number of attempts and error of clean runs. Keep simulated and physical evidence labelled.

## Version 0.5.0 archive

**13 December 2026 IST · Smart Education · idea stage · ₹0 additional spend**

A learner checks an authored graph against a separate source, chooses a correction and locks an answer. A teacher can change a physical input or a supported table. The immediate question for a trial is how many prompts the learner needs to find the changed point and recover independently.

## Stage and submission

The [organizer’s programme](https://iqoobuilderscup.reskilll.com/) and [terms, sections 2–6](https://iqoobuilderscup.reskilll.com/terms/) were rechecked for this release. The published idea deadline is **15 December 2026 at 23:59 IST**. Innovation, mobile relevance, feasibility and impact each carry 25 points. Suhas also needs app and video workflows by then. The signed-in fields, limits, allowed package format, visibility, registration and selection remain unverified. Confirm them before upload. Keep evidence of original work within the event window. Suhas controls accounts, filming, publication and submission.

Use the [recording guide](FINAL_DEMO.md). The [0.4.0 pitch PDF](PlotBack-Lab-Pitch-v0.4.0.pdf) and [old rehearsal](VIDEO.md) are historical. The [new shot list](DEMO.md) and [captions](demo.vtt) describe the private render. No phone, student or live camera performance is inferred from it.

## Reproducible build

Base `ded7db4a7208fde5f8bb035b8a780b0cefd0e023` on main. App source checkpoint `ccb7614` on `codex/plotback-accessible-demo-0-5`. The final branch SHA is in the GitHub handoff. The planning document remains v1.2. The repository includes neither a signing key nor a binary.

| Cloud debug artifact | Verified result |
|---|---|
| File | `app/build/outputs/apk/debug/app-debug.apk`, 56,190,446 bytes |
| SHA-256 | `fe59f046f85557c93a4957d1ca0f4035100da6e0c1b6d372c2a0a27218dab114` |
| Identity | `org.plotback.lab` · 0.5.0 (5) · min 26 · compile and target 36 · launcher `org.plotback.lab.MainActivity` |
| Signing | Android v2 verified, one cloud debug signer. Certificate SHA-256 `1af357f0b7a88199fa318923ffbe69c1f2659e14213a89d64f941aa81110daa2`. Local debug signatures and hashes can differ. |
| Permissions | `android.permission.CAMERA` and app-scoped `org.plotback.lab.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Camera and autofocus optional. No Internet, network state, audio recording, contacts, broad storage or location permission. |
| Offline OCR | Latin recognition models and `libmlkit_google_ocr_pipeline.so` in four ABI folders. The device’s actual execution backend is unknown. |
| Stack | Temurin 21.0.13.1, JVM target 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, Build Tools 36.0.0, Compose BOM 2025.10.01, Material 3, CameraX 1.5.1, bundled ML Kit 16.0.1. Wrapper checksum unchanged. |

Use the [Linux setup](../../README.md#install-on-android) from the same signing account. A first build resolves dependencies. Run clean only in a disposable checkout because it removes generated build output. Save test XML before the opt-in checks replace it.

```bash
git status --short --branch
git log -1 --oneline
./gradlew --version
./gradlew --offline clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
./phone.sh --build-only
apk=app/build/outputs/apk/debug/app-debug.apk
tools_dir="$ANDROID_HOME/build-tools/36.0.0"
"$tools_dir/apksigner" verify --verbose --print-certs "$apk"
"$tools_dir/aapt2" dump badging "$apk"
unzip -Z1 "$apk" | grep -E 'mlkit-google-ocr-models|google_ocr_pipeline'
stat -c %s "$apk"
sha256sum "$apk"
git diff --check
./gradlew --offline :app:testDebugUnitTest -PdemoFrames="$PWD/build/review" --tests org.plotback.lab.ReviewScreens
./phone.sh --video
```

## Development log

| Date IST and phase | Problem and evidence | Change | Test, device and sample | Outcome and risk | Owner and next check |
|---|---|---|---|---|---|
| 13 Dec · A · `ded7db4` | 0.4.0 claimed clean. Original phone-width graph hid exact numbers. | Rebuilt a detached checkout. Captured the old screens and examined the pitch. | 23 JVM/Robolectric tests, separate renderer, lint and APK verification | Passed. Eight dependency update notices on the connected lint run. Baseline cloud APK SHA-256 `ee231509a9a693b9687f048969fcdc741b9686d41d4b03554e6b6cb2cff3afc9`. | Engineering · keep that revision for comparison. |
| 12 Dec · B · `ce5c600` | Restoring only point one and selecting three threw IndexOutOfBoundsException at Lesson.kt line 75. Old min/max audio retuned unchanged notes. | Guard gaps at selection and save. Keep raw observations and history. Use stable IDs, shared scales and frozen attempts. | Regression first failed on old code. JVM tests cover three simulated observations, tied X, undo, incorrect entries and extremes. | Passed. Software frequencies still need a listening check. | Suhas · replay both graphs on the same speaker. |
| 13 Dec · C · `8c623a7` | Previous resume led to the catalogue. Static prompts and a dark-only palette made comparison difficult. | Direct task rows, current readback, retained drafts, sensor timer tokens, explicit audio cancellation and one reusable explorer. | 38 standard tests at this checkpoint. Native Robolectric UI at API 35. | Passed after advancing the sensor and Compose clocks together, initializing the no-voice shadow and testing keyboard focus in keyboard mode. | Suhas · test actual assistive technology. |
| 13 Dec · D · `c8d4085` | One missing digit can reverse the winner. | Two matching views, conservative row and geometry checks, original text review, optional fallback and deliberate replacement. | 47 standard tests at this checkpoint. Simulated recognition outputs only. | Passed. Two reads can agree on a wrong number. Glare and missing digits are not reliably detectable from strings. | Suhas · try two real views and one rejection. |
| 13 Dec · E · 0.5.0 | A passive visit hid an unsaved task. The enlarged value scrolled out of view. Lint flagged a modifier position. | Preserve meaningful resume, bring the enlarged readout into view, adjust missing-sensor guidance, fix the component signature and rehearse three distinct graph states. | Clean build, 49 standard tests, opt-in renders, APK and media checks. | See results below. Real-world outcomes remain open. | Suhas · test the exact source revision using the local key. |

## Evidence by method

| Method | Result |
|---|---|
| JVM and Robolectric | 49 passed, 0 skipped, 0 failures, 0 errors from eight XML suites. Instruments 8, Interaction 5, Measurement 6, Series 4, Undo 1, PrintedTable 7, LessonUi 9 and Recovery 9. The last two suites include 18 Robolectric cases. |
| Build and lint | Clean offline run executed 57 tasks and lint reported no issues. The connected verification run of `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` passed again with 0 errors and the same 8 update warnings (one Gradle, seven dependencies) as the baseline. The APK matched byte for byte. Pins preserved. |
| Opt-in visual tests | Seven review tests produced 51 screenshots. One separate rehearsal test exercised the end-to-end scene sequence. Neither group is counted in 49. |
| Emulator and instrumentation | Pending. No connected device or usable accelerated emulator. [Compose accessibility checks](https://developer.android.com/develop/ui/compose/accessibility/testing) require a supported instrumented target. |
| Physical device | Pending for 0.5.0. ADB returned no device in Cloud. The previously identified Redmi K20 Pro is a test target. |
| Educator | Pending. Zero sessions recorded, no commitment. Measure setup time separately. |
| Blind and low-vision learners | Pending. Zero sessions recorded. No independent-use or certification claim. |

Inspected native screenshots of the old and new Home, catalogue, live sensor fixtures, unavailable sensor, continued work, point details, keyboard and button editors, restored point, choice, lock, reveal, access preferences, unavailable voice, camera denial, disagreement and scan review. Compared Paper, Night and high contrast at 390 × 844 dp. Checked 320 × 640 at 100% and 200%, 640 × 320 landscape and 350 × 720 at xxhdpi. Checked text line extents, ellipsis, reachability and a focused field and Save with a 360 dp viewport. That viewport models restricted space. A real IME, system bars, a physical rotation and TalkBack focus remain pending. Contrast tests cover text, axes and selection compositing. Screenshots alone cannot establish accessibility.

### Rehearsal verification

`./phone.sh --video` produced an 87-second local rehearsal under `build/demo/`. FFprobe reported 2,088 H.264 frames at 1920 × 1080 and 24 fps, plus 48 kHz AAC. There are 18 cues through 87 seconds. SHA-256 for this render is `803733b06a9876eb91c82c070eaeb71cc5dd832f4035ef8936514168d9e2db51` (2,798,336 bytes). Encoders and fonts can change this hash.

Reviewed extracted frames and decoded the audio at 23, 30 and 43 seconds. Spectral peaks in Hz were 478.5 / 594.0 / 544.5, then 478.5 / 356.4 / 544.5, then the original sequence. The clip uses the three independently rendered buffers and separate synthetic narration. The media tool used its default Inkscape settings in the restricted build environment. This is a rehearsal, with no recorded phone or learner.

## Thirteen acceptance cases

| Case | Automated observation | Remaining check |
|---|---|---|
| 01 Resume | Two synthetic Angle saves survive Home and Continue. No listeners run until restart. An older reading can be selected. | Repeat with real gravity events. |
| 02 Draft | July survives settings, activity recreation, Keep work and Home. Clear and source replacement reset drafts and history. | Rotate with the real keyboard open. |
| 03 Gaps | Undo three to zero, restore one, request three. Selection routes to two. All original observations remain available. The complete challenge is reachable. | Navigate the repair by touch exploration. |
| 04 Sound | 45/80/65 mm gives 478.50/594.00/544.50 Hz. Changing July to 8 gives 356.40 Hz there. The other PCM segments are byte-identical and undo restores the whole buffer. Equal, tiny, zero, signed, extreme and expanded ranges covered. | Listen on hardware at both speeds. |
| 05 Identity | Sorting an edited X, tie and undo keep the original IDs, labels and comparison. The plot, spoken point and editor consume the same record. | Inspect selection visually and by ear under magnification. |
| 06 Input | Empty, zero, pasted invalid syntax, decimal comma, exponent, long values, 9999/10000, clearing, step sizes, repeated saves and duplicate timer callbacks covered. | Physical Backspace and keyboard inset behavior. |
| 07 Answer | Wrong choice retained across other activity and recreation. Merged and unmerged text, descriptions, state and app readback checked before reveal. Source and transcription are explained separately. | Listen through the whole lock sequence. |
| 08 Sensors | Missing-sensor fixture, five-sample tilt, unchanged light, prediction, timer cancellation, stale callbacks, undo and 12-reading cap covered. | Real event timing and drift. |
| 09 Audio | No-voice shadow, late completion, Stop, repeated Play, quiet mode, speech chunking and sample envelope exercised. | Actual speech clarity, interruptions, accessibility audio coexistence, background and output route loss. |
| 10 Scan | Denial UI, bad layout, unsupported units, extra or missing rows, zero, tied high, alternate June winner, conflicting second view and late callback tested. Cancel leaves existing work intact. | Real offline OCR, overlarge print, rotation, glare, device compatibility and wrong acceptance rate. |
| 11 Timing | Synthetic stable motion, stationary target, lost view, timestamp gap, settings interruption and restart covered. Practice keeps complete swings. Timed interruption resets. | Real apparatus and independent reference. |
| 12 Offline | Merged APK permissions and bundled model checked. | Force-stop, airplane mode, Wi-Fi off, cold launch, sensor, speech, playback, OCR and example. |
| 13 Input parity | Keyboard focus returns from settings. Enlarged layout, editable values and no-keyboard path tested. | TalkBack focus after returning from a dialog, keyboard traversal, Switch Access and braille. |

## Phone protocol

Log only the build, local APK hash, model, Android and accessibility versions, offline voice, setting, observed outcome, elapsed time and help needed. Never commit photos of a classroom, captured text, serial numbers, credentials or participant identities.

1. **Cold start and sensor.** Use one authorized USB device. Verify the installed version and foreground activity with the installer’s ADB using `adb -d shell dumpsys package org.plotback.lab` and `adb -d shell dumpsys activity activities`. Force-stop, enable airplane mode, turn Wi-Fi off and launch. Try **Accessibility → Test voice** and **Test tones**. Take a reference, predict, save a second reading on the timer, change back and save a third. Check the selected saved value with **Explore readings → Previous point → Read point**. For unchanged light leave the sensor uncovered. For noisy Angle move the phone, then hold still. Cancel during countdown and check the count. Home and Continue must return paused.
2. **Independent correction.** Enter 45, 80, 65 using the example. Listen to the graph. Edit July to 8, replay, compare, undo and listen again. June and August should sound identical. Try a wrong choice, navigate away, then reopen before revealing. Compare results with and without app speech. Check volume, headphones disconnected, repeat Play, Stop and background during speech and tones.
3. **Next accessibility pass.** Enable TalkBack, use forward and backward swipes and double-tap. At 200% text with high contrast, find the unit, change one point without a keyboard, open settings, return, cancel a discard dialog and undo. Check the actual item announced and the visible focus after each step. Repeat using Tab, Shift+Tab and Enter, then Switch Access and a braille display if available. Test the real IME and system insets in portrait and landscape. Log missing or duplicate announcements, unreachable controls, assistance and any clipped text. A sighted eyes-away run is a usability check only.

### Experimental input gate

Use [the editable sheet](table.html) on an existing laptop. Scan the 90, 45, 65 table twice after a small reposition. Check **Show recognized lines** against each original. Change one printed value between views and verify refusal. Try oversized type touching a border, glare, a missing row, a steep angle, denial and Settings during acquisition. For each attempt log the known three numbers, elapsed time, mismatches, failures and wrong acceptances. Accept only after independent verification. Exercise **Read a lab sheet** with ordinary print and verify line controls, reading speed, Stop and clearing. Check offline again after force-stop. Exclude OCR from the filmed workflow until reliable on the same phone.

For the existing experimental tracker, use a stable phone and one dark bob against a plain bright wall. Record an uninterrupted attempt against a stopwatch. Block the view, stop the target and interrupt via settings in separate attempts. Expect exclusion and restart from zero in the chosen three- or ten-swing mode. Never combine a broken interval with a later attempt.

## Roadmap

**Planning only.** Check written carry-forward permissions, originality requirements, attribution, timestamps, stage boundaries and freeze instructions before either later phase. Never bring in a finished product or count earlier work as new. No dummy compute or artificial sensor activity. Keep the repository private and spending at ₹0.

### If shortlisted, 16–20 December

Technical merit and feasibility 35, innovation 20, business 20, phone readiness 15, team video 10. Technical merit breaks ties. Any Android phone is allowed for this stage.

| Day | Proposed work | Evidence before claiming success |
|---|---|---|
| 1 | Borrow a classroom pendulum. Add nonvisual alignment instructions. Distinguish practice, timed and experimental states. | Time to ready, help needed, at least two conditions and independent stopwatch or video reference. |
| 2 | Evaluate retaining completed practice swings across separate valid segments. Re-arm on fresh same-direction crossings. Timed work remains uninterrupted. | Compare continuous and interrupted attempts including real occlusion. No partial crossings or periods across gaps. |
| 3 | Compare [MediaPipe hand detection](https://developers.google.com/edge/mediapipe/solutions/vision/hand_landmarker/android) near the bob path with geometry. Include a non-hand obstruction. | Matched labelled attempts, missed interruptions, false pauses, restart time and throughput. Keep the simpler option if it performs better. |
| 4 | Try a supervised physical target challenge with locked prediction and ruler check. Extend physical tables only after stability. | Store the original prediction, measurement, reference, uncertainty, actual error and unsuitable conditions. |
| 5 | Accessible dry run, fix the most consequential failures, prepare dated builds and team video. | Task success, time, retries, false acceptance and interventions. Show a genuine failure and recovery. |

If capacity remains, test a validated local request to compare two stored readings. Benchmark a licensed small offline model such as the previously proposed Qwen only if it improves interpretation within the device budget. Keep unrevealed answers out of prompts. Allow no invented data or arbitrary mutations. Retain direct controls.

### If invited, 26–27 December

Loaned iQOO 16, 30 hours. Working product 30, AI and phone use 20, HackTracker 10, innovation and fit 15, business 15, pitch 10. Respect account restrictions, device confidentiality and the organizer’s freeze. No published per-sensor bonus or processor quota was found.

| Hours | Planned work and evidence |
|---|---|
| 0–4 | Check on-site rules, install on the loaner and verify sensors, voice, privacy, camera stream and timing reference. Record backend where allowed. |
| 4–11 | Profile capture and obstruction handling on CPU and GPU. Compare an NPU path only if supported and justified. Keep a measured fallback. |
| 11–17 | Integrate the strongest real lesson. Recheck magnification, screen-reader focus, repeated capture, low light and moving distractors. |
| 17–23 | Run matched, blinded physical changes. Separate cold and warm runs. Log p50 and p95 feedback time, misses, false alarms, dropped frames, peak memory, heat and battery conditions. |
| 23–27 | Refine presentation, focus return, evidence and commercial explanation. Log mentor feedback and resulting changes. |
| 27–30 | Freeze features, verify offline installation and clearing, rehearse with fresh input. Suhas handles submission under the actual deadline. |

Use [Android benchmarks](https://developer.android.com/topic/performance/benchmarking/benchmarking-overview), [system tracing](https://developer.android.com/topic/performance/tracing), [LiteRT measurements](https://developers.google.com/edge/litert/models/measurement) and the [Qualcomm NPU guide](https://developers.google.com/edge/litert/next/qualcomm). Verify supported operations, actual execution and fallback. A requested delegate or packaged model alone cannot establish acceleration. Report unknown where needed. Do not claim live HackTracker access.

### After the event

With consent, compare ordinary classroom support against the same task in PlotBack. Counterbalance order where practical. Use each participant’s preferred settings. Separate teacher setup from assistance during lookup, pair comparison, trend explanation, correction and recovery. Measure retries, effort, time and reasons for stopping without collecting identifying data in Git.

Priorities include Kannada and Hindi interface, voices and unit checks with native speakers, accessible electronic teacher tables, braille validation, additional graphs and lesson packs. A new real experiment needs apparatus, an independent reference, accessible setup and a learning objective. School inclusion programmes and sponsored teacher training remain business hypotheses. Check willingness to repeat and actual teacher commitments.

## Version 0.8.0 (Build 3)

Date and milestone: 20 Dec 2026 · Build 3.
Branch and revision: `glm/build-3-durable-investigations`.
User request: execute the Build 3 assignment autonomously — research, implement, test, fix, commit.
Changed behaviour: durable saved investigations (transactional SQLite, idempotent saves, corrupt-recovery), pass-the-phone peer challenge with answers hidden until submission, guided pendulum and dissolving studies with a rubric assessment, CSV export through the document picker with a formula-injection guard, ranked offline retrieval with a calibrated no-answer threshold, and deterministic computed answers about the student's own readings. Tracker detector verified on synthetic fixtures (period error < 2-3%, dropped frames interrupt, no false cycles without a return excursion).
Files: `InvestigationDoc.kt`, `NotebookStore.kt`, `Export.kt`, `PeerLab.kt`, `Study.kt`, `StudyLab.kt`, `SearchIndex.kt`, `LabHelp.kt`, `EvidenceLab.kt`, `LabModel.kt`, `Library.kt`, `MainActivity.kt`, `EvidenceSession.kt`, `domain/Series.kt`, tests `SearchIndexTest`, `TrackingFixtureTest`, `ExportTest`, `PeerStudyTest`, `NotebookStoreTest`.
Tests run: `:app:testDebugUnitTest` 102/102 passed; `:app:lintDebug` clean; `:app:assembleDebug` built (58 MB debug APK). Failures found and fixed during the run: 12 compile errors, 9 first-pass test failures, 2 RecoveryTest regressions from the new Home IA, 1 retrieval over-folding regression.
Phone, reference method, denominator: none — sandbox run, no physical device.
Known limitations: TalkBack, live sensors, live camera and Gemini Nano inference on device remain unverified; Hindi/Kannada not added (unverifiable offline TTS here); the Aliyun mirror block in `settings.gradle.kts` is a sandbox workaround that must be removed before merge.
Next concrete step: phone walkthrough in airplane mode with TalkBack — save, kill, reopen, export; peer review pass; pendulum study end to end. See the [Build 3 report](BUILD3_REPORT.md) and [demo shot list](BUILD3_DEMO.md).
