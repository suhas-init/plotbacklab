# PlotBack Lab sprint status

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Branch `sprint/experience`, version 0.9.0 (code 9). Everything below is what the code and tests show. **No physical phone, TalkBack, Bluetooth pair, camera or speech engine was used in this sprint.** Those checks are listed as pending.

## Measured

| Item | Result |
|---|---|
| Unit and Robolectric tests | 308 run, 0 failures, 1 skipped (`ScreenshotProbe`, runs only with `PLOTBACK_SCREENSHOTS=<dir>`) (`./gradlew :app:testDebugUnitTest`) |
| Lint | `lintDebug` passes |
| Curriculum validator | 16 activities, 64 questions OK; 36 validator tests OK; `check_hi.py` OK (Hindi parity) |
| `git diff --check` | clean |
| APK | debug, v2-signed with the Android debug key, 59,604,966 bytes, min SDK 26, target 36 |
| APK SHA-256 | `c5e28b85f4d5338bf9b7e0a2f0838215b2cfdb49edad374cc7f25b5bb9058c6e` (code unchanged by documentation edits; `./phone.sh --build-only` prints the value for your build) |
| Permissions | CAMERA, BLUETOOTH (API 30 and below), BLUETOOTH_CONNECT, RECORD_AUDIO, AICore bind. **No INTERNET.** |
| Contrast | 4 themes × 15 text pairs ≥ 4.5:1, controls and focus ring ≥ 3:1, high contrast ≥ 7:1 for essential text (`ContrastTest`) |

## Evidence table

| Feature | Where | How a student opens it | Automated check | Physical check | Known limit |
|---|---|---|---|---|---|
| Find the faulty trial (3 cases, mistyped total, transfer, T² fit, saved review) | `FaultySession`, `FaultyLab`, `domain/FaultyTrial` | Home → Find the faulty trial | `FaultyTrialTest`, `FaultySessionTest`, `FaultyUiTest` | pending | Live timing uses the manual stopwatch route; camera route needs the tracker |
| Graph tools (extrema with ties, largest change, pin A / compare B, touch snapping) | `domain/GraphTools`, `Explorer` | Explore readings | `GraphToolsTest` | TalkBack touch exploration pending | Haptic strength not tuned on a phone |
| PlotBack Duo (two phones, Bluetooth Classic RFCOMM, same APK) | `duo/*`, `DuoLab`, `DuoHub` | Home → Start a practical → two-phone pendulum | `DuoProtocolTest`, `DuoUiTest` with a fake link | **pending, needs two phones** (`DUO_TEST_SCRIPT.md`) | Bonded devices only; camera frames never leave the station |
| Examination Corner | `examcorner/*`, `ExamHub`, `ExamLab` | Home → Practise an exam | `ExamAttemptTest` (18), `ExamUiTest` (11) | pending | See "Exam voice" below |
| Activity sheets (16 activities, search, subject and level filters, bookmarks, prediction, spoken steps, evidence, reflection, save, resume) | `ActivityBook`, `ActivitiesLab` | Home → Activity sheets | `ExamUiTest.activityJourney…`, `activityProgressSurvives…` | pending | Links to existing tools for 9 activities; the other 7 are supplied-data activities with no tool |
| Lab sheet checklist (printed sheet → checked text → numbered, speakable checklist → observation per step → save and reopen) | `SheetChecklist.kt` (parser + session), `SheetLab.kt`, `CameraLab` button | Home → Practise → Lab sheet checklist; or Read a lab sheet → Make a checklist from this sheet | `SheetChecklistTest` (12: parser, wrapped lines, warnings, corrections, restore, corrupt draft, full route with original kept, scan route, typed fallback, resume) | **camera OCR on a real printed sheet pending** | OCR is the existing ML Kit Latin recogniser; text is untrusted until the student confirms it; printed warnings are shown from the sheet's own words, PlotBack does not judge safety |
| Page contract (every page has a title, description and readback; every Home and All-experiments entry opens and Back returns) | `PageContractTest` | n/a | 4 tests; found and fixed: Exam and Activity sheets were missing from All experiments | n/a | |
| Button sweep (seeded random presses and synthetic typed values on every page, English and Hindi) | `ButtonSweepTest` | n/a | 7,680+ presses on 16 pages and 60 distinct screen states, 0 crashes; every pressable control has a spoken name and is at least 47dp (dialog buttons were 40dp, fixed); also run in Hindi and at 200% text | n/a | Camera start skipped (no camera under Robolectric); random, so it finds crashes and dead ends, not wrong wording |
| Curriculum (GLM) | `assets/curriculum/v1`, `curriculum/Curriculum.kt` | Both of the above | validator, `CurriculumReaderTest`, `ExamUiTest.shippedCurriculum…` | n/a | Merged from `origin/sprint/curriculum` @ 678fa3e |
| English and Hindi | `res/values*`, `AppLanguage`, `Labels`, `assets/curriculum/v1/hi` | First launch, Home language link, Accessibility → Language | `LocalizationTest` (keys, placeholders, numbers, Devanagari), `HindiCurriculumTest`, `IntroUiTest` | Hindi TTS voice and TalkBack pending | See "Hindi coverage" |
| First-launch introduction | `Onboarding` | First launch; Accessibility → Run the introduction again | `IntroUiTest` | pending | Does not ask for any permission |
| Accessibility starting points, text size, undo, restore defaults | `Preferences.kt`, Settings | Accessibility | `IntroUiTest.textSizeAndProfiles…` | pending | Bold text and custom line spacing not added |
| Palette | `Visuals.kt palette()` | everywhere | `ContrastTest` | outdoor glare pending | |

## Hindi coverage (honest)

- Translated and localised through Android resources: Home, all page titles and descriptions (including the screen-reader pane title, which now follows the language), Exam Corner (fixed messages, paused screen, filters, results), Activity sheets, Accessibility language/text size/starting points, introduction, voice status, and the on-screen chrome of Find the faulty trial.
- Hindi graph readback: point descriptions, comparisons and differences use Hindi unit words (`Spoken.hindi`). Checked in `HindiRoutesTest`. All Hindi is machine-drafted; scientific terms and safety instructions need a human reviewer.
- Hindi curriculum: all 16 activities and 64 questions (`assets/curriculum/v1/hi`). **Machine-drafted. Not reviewed by a Hindi speaker or teacher.** Review notes: `docs/curriculum/HINDI_REVIEW.md`.
- **Not yet translated:** sentences the faulty-trial session generates (read-backs, where-am-I, grading feedback, check rows), pendulum and dissolving studies, Evidence Challenge, Duo, Data Lab, sensor labs, tutor, Explorer announcements, error messages inside those screens. These still speak and show English.
- Hindi speech needs an installed offline Hindi voice. When it is missing, the app shows the Hindi text and tells the student how to install the voice. Hindi speech was not heard in this sprint. Switching language keeps faulty-trial and exam progress (tested).
- Spoken forms for units in Hindi graph readback exist; `MathSpeech` for exam dictation is English only.
- Adding Kannada or another language: add `values-xx/strings.xml`, an entry in `AppLanguage`, and `curriculum/v1/xx/`. `LocalizationTest` checks any new string file once pointed at it.

## Exam voice

- Done: on-device recogniser only (`createOnDeviceSpeechRecognizer`, API 31+), no cloud, no audio kept, one finite turn, stale and duplicate callbacks dropped, draft shown as "I heard…" until confirmed, permission/engine/language errors explained, typed answer always available, expiry never promotes a draft, no voice submit.
- Exam speech is never interpreted as navigation: dictated "next" or "submit the exam" stays a draft answer until confirmed (`RouteAuditTest`). When TalkBack is on, automatic speech is suppressed so the app does not talk over the screen reader.
- Not done: spoken navigation commands in the UI. `VoiceCommands` (English) exists and is tested at the state-machine level but is not wired to a listening loop. Hindi commands not implemented. Results list the activities whose closed questions were wrong or unanswered (a local rule using only the student's answers) and open their sheets.

## Curriculum finding

`seedling-total-vs-rate` had `correctIndex` 1 (Plant Q) although the explanation shows Plant P grows faster per day (4 against 3 cm/day). Fixed to 0 in English and Hindi here, with a regression test. The same fix was pushed (no force) to `sprint/curriculum` as `8854d5a` with `tools/curriculum/test_answer_keys.py`; `sprint/curriculum` is now merged into `sprint/experience` (merge commit after `c4da858`), so both branches agree.

## Not done in this sprint

Camera setup guidance (left/right/closer), hand-gesture control, tutor extensions (Hindi retrieval, independent fixtures, extra local model runtime, hierarchical retrieval comparison), additional Duo uses, central audio coordinator and haptic cue vocabulary beyond the existing touch cues, mathematics workspace, diagram explorer, hands-free assistant, teacher replay, glossary, bold text and line-spacing controls, full-screen audit at 200% font on all screens, screenshot review. Research with sources was not produced. Nothing in this list is claimed anywhere in the app or README.

## Pending physical checks

See `TALKBACK_CHECKLIST.md` and `DUO_TEST_SCRIPT.md`. In short: TalkBack through Home, an exam question, a faulty-trial record and an activity; Hindi voice installed and not installed; dictation with and without permission and language pack; two phones over Bluetooth including interruption; camera tracking; light sensor; rotation and font scale 130–200%.

## Branch history

`c3d141c` baseline → `7c5c120` faulty trial → `56242fd` Duo and graph tools → `23f8cd3`/`5fe0815` curriculum reader and exam core → `8dade50` Exam Corner, activities, GLM merge → `757b0af` Hindi, introduction, starting points, palette → this checkpoint (v0.9.0).
