# Round 2 feature audit

Baseline at 63ec072. Astra registers enabled foreground controls and bounds listening. Submission is touch-only, dictated answers require platform support. Science has a separate dialog and optional callbacks. STEM has its own routes and command map. Worksheet review, notes and persistence already exist. Audit against the integrated build follows.

## Integrated state

A test on a model or synthetic sample covers the named computation only. Phone behavior is assessed separately. See ROUND2_INTEGRATION.md for actual release results.

| Requirement | Status | Reachable implementation and evidence boundary |
|---|---|---|
| Foreground voice and context directory | Partially implemented | Hands-free and What can I say? use VoicePanel and enabled control registrations. Session, playback and foreground checks. No hands-free Android dialogs, arbitrary text editing or barge-in. |
| Exam practice | Implemented but device verification pending | ExamLab, ExamHub, ExamAttempt and SubmissionGate. Timed and untimed, subject and level filters, activity route, saved drafts, choices, question readback, supported dictation, skip, revisit, timer, review, confirmed submission and revision. Actual end-to-end voice pending. |
| Offline language models | Implemented but device verification pending | English and optional Hindi command assets. Android handles free answers when supported. No unrestricted Vosk dictation. |
| Hindi coverage and speech | Partially implemented | Paired resources, bilingual curriculum, locale-aware quantities, language switch and local TTS selection. Some reports, glossary, errors and custom controls remain English. No human language sign-off. |
| Shared feedback | Partially implemented | Feedback owns speech and audio focus, LocalCue provides optional rehearsal and patterns. Voice cancels on playback. Some direct system haptics remain. TalkBack and phone interruptions unverified. |
| Printed sheet and worksheet graph | Implemented but device verification pending | Lab sheet checklist, checked text, heading and steps, original bounded lines, observed notes, reopen and export. Keyboard-free table, correction, missing rows, graph playback and CSV. OCR, local file provider and long-page limits need physical checks. |
| Science challenge | Implemented but device verification pending | Home, Evidence and Faulty launch one dialog with scoped controls. Paired claims, prediction, immutable source, evidence judgement, uncertainty, controlled repeats, graph, reflection, transfer, private recovery, replay and selective export. Science text entry still needs input. |
| Live data provenance | Partially implemented | Light imports one saved reading. Pendulum imports group exact lengths and source. Other quantities use manual entry. No automatic notebook rewrite or fabricated samples. |
| Virtual STEM | Implemented but device verification pending | Home-only studio, eight circuit challenges plus free build, seventeen diagrams, eight formula lessons plus explorer, six simulations, 41 lesson targets, teacher preview and bounded JSON, private copies and document export. |
| Low vision and focus | Partially implemented | Existing palette, headings, 48dp or larger shared controls, body spacing, bold and return focus. Narrow Hindi, landscape and large text need real assistive technology. |
| Classical camera hand switch | Implemented but device verification pending | Checklist-only rear camera occlusion timing, bright calibration and release, local controls and Duo G1. Frame and protocol fixtures do not validate a camera. |
| Anatomical gesture classification | Missing | No trained hand landmark or pose engine in the APK. Optical switch cannot identify hands. |
| Two-phone operations | Implemented but device verification pending | Confirmed Bluetooth Duo camera, light and worksheet switch. No physical pairing, stale socket or RF range result claimed. |
| Retrieval, citation and fallback | Implemented but device verification pending | Ask panel, restricted bilingual retrieval, deterministic calculations, refusal, guarded AICore generation if already available. |
| Separate generative runtime and accelerator evidence | Missing | No additional local weights or verified GPU or NPU execution. |
| Sensor, audio, peer and notebook regression | Implemented but device verification pending | Host pages preserved. Session and synthetic evidence only for physical inputs. |
| Physical validation | Blocked with evidence | No USB handset or paired classroom devices in the build machine. See PHYSICAL_DEVICE_CHECKLIST.md. |
| Android automated release checks | Complete and tested | 399 passed in 63 suites, no skips, lint 0 errors and 52 warnings, assembleDebug passed. |
| Curriculum validation and circuit oracle | Complete and tested | Both language validators, 37 Python tests and 6,959 comparisons across 1,000 circuits. |
