# PlotBack implementation checklist

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Development branch `sprint/experience`. The release record and commands live in [recovery checks](../review/PROGRESS.md). Completed means implemented with the cited evidence. Hardware observations are tracked separately. The private research remains outside the submission.

## Medium • Claude recovery

| Status | Requirement | Evidence and remaining checks |
|---|---|---|
| Completed | Compare local snapshot, preserve edits, verify base, reproduce compiler failure | RECOVERY_HEAD matched 6742333. The only source changes were ExamHub and HindiText. Both translated constants failed Kotlin compilation. |
| Completed | Stable exam identity, grading and language switching | ExamAttemptTest, ExamUiTest, HindiCurriculumTest. Selection uses the choice index, missing answers use confirmed state, and the stored kind stays Practice exam. |
| Completed | English and Hindi spoken options, scientific units, time and feedback | MathSpeech and ExamHub use presentation-time text. HindiTextTest checks keys and placeholders. ExamAttemptTest checks decimal precision, squared units, selections and unanswered rows. |
| Partial | Dynamic labels, errors, safety, plurals, readback and where-am-I across labs, settings, Explorer, camera, Duo, sheets and records | HindiRoutesTest, HindiCameraTest, HindiMoreScreensTest and PageContractTest. Human scientific and safety review and listening tests remain. Saved student text and earlier records retain original wording. |
| Partial | Tutor and local model | Tutor controls indicate English source coverage. Lexicon tokenizes Latin terms and numbers. RetrievalTest and FactsTest protect ranking, refusals and arithmetic. GenerationTest uses a fake model. Hindi retrieval and actual device inference remain open. |
| Partial | Accessible visual design, Resume, Practise, Start and Review | Visuals uses scalable typography, selected states, 48 dp minimum link and chip targets and responsive paired actions. ContrastTest, PageContractTest, RouteAuditTest and ScreenshotProbe. Physical focus order, keyboard, TalkBack overlap, 130–200% on hardware and all OEM layouts require inspection. |
| Partial | Every route and actionable control | See route matrix in recovery checks. Synthetic sweeps and targeted assertions cover major paths. Exhaustive action and hardware coverage remains open. |
| Partial | Replay, interruptions, undo, storage, double events, denial, corrupt input, exports and privacy | RecoveryTest, ExamAttemptTest, NotebookStoreTest, ExportTest, SheetChecklistTest, DuoProtocolTest, TrackingFixtureTest. Physical confirmation pending. |

## High • advanced features

| Status | Requirement | Next evidence |
|---|---|---|
| Partial | Opt-in foreground voice navigation | Existing exam dictation and English exam commands. Implement shared action registry for Home, help, experiments, graph points, records, settings and exams. Test English and Hindi aliases, numbers, list, select, directions, repeat, slower, location, home, back, pause, resume and stop. |
| Pending | Hands-free practice journey | Coordinate speech and listening, offline capability and language checks, bounded retries, revoke, timeout, noise, stale callbacks, Bluetooth and TalkBack. Confirm sharing and destructive actions. Keep dictation separate, no spoken exam submission or automatic answers. Test fake recognizer, TTS and clock. Preserve touch access and avoid raw recording. |
| Blocked | Redmi K20 Pro and physical speech compatibility | Requires handset OS, locale and installed speech services. If unsupported evaluate licensed small offline recognizer size, latency and coverage. |
| Pending | Access check independent of reasoning | Locate point two with selectable modalities, retain attempts privately, equal inference scoring across modalities and a fresh transfer problem. |
| Pending | Counterfactual evidence pair | A changed fact and unchanged control must distinguish automatic switching from reasoning. Preserve live sources and allow rejection of a misleading suggestion. |
| Partial | Teacher review and replay | Existing saved investigations and CSV. Add original and edited values with units, decisions and reasons, learner transfer and private-by-default sharing in one reopened record. |
| Partial | Hear capture failure | Tracker excludes interrupted timing. Add event replay, gap announcement, playback-speed invariance and screen-reader test. |
| Partial | Worksheet to graph | OCR, checklist and rainfall import exist. Add confirmed column mapping, swapped-column and missing-decimal recovery, preserved original and separate predictions. |
| Pending | Additional ideas and existing feature comparison | Privately group 236 reference rows by shared implementation with status, reason and test after core flows. Evaluate graph reconstruction, diagram regions, calibrated cues, teacher lesson packs, assisted Duo, controlled repeats, targeted spoken revision and bilingual grounded tutoring. |
| Pending | Model and input feasibility | Measure existing retrieval and generation first. Evaluate hand tracking with consent, calibration, manual fallback and benefit test. Keep mouth patterns and heavyweight models research-only pending privacy, accuracy and hardware evidence. |

## Medium • routine verification

- Partial — Rerun compile, full tests, lint, APK, screenshots, validators, staged diff, permissions, signature, version, size and checksum after advanced changes. Preserve baseline APK and compatible storage.
- Blocked — Physical [TalkBack](../review/TALKBACK_CHECKLIST.md), [two phones](../review/DUO_TEST_SCRIPT.md), Hindi voice present and absent, Switch Access, camera, sensors, offline operation and signed upgrade. Requires devices.
- Pending — Fix observed regressions and record before/after evidence. Preserve signing keys privately and protect local data.

## Extra High • final audit

- Pending — Review architecture, shared state, lifecycle, permissions, offline boundary, migrations, privacy, deterministic math, dependencies and performance. Check claims against actual routes and test results.
- Pending — Verify final GitHub SHA and package. Refresh change log, install and sync notes, pitch, stack, pilot and narrated 80-second script. Check current organizer requirements before submission. The team records and submits the demo.
