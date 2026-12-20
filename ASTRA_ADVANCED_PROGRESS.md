# Astra advanced · sprint/astra-advanced

Base b184a4de9e73a0a1b78b5c6f316cc468432ee090, isolated checkout. No sprint/claude-advanced remote at inspection. Preserve the separate experience engineer's reasoning and assessment work.

| Assignment | State | Evidence |
|---|---|---|
| 1, 2, 13 • baseline, checkpoints and ownership | Partially implemented | Inspected checkout, references and CI. No changes to main or experience. |
| 3 • foreground commands | Partially implemented | VoiceActions, VoicePanel, Visuals and ExamLab. Native API 31+ only, touch fallback. Fake recognition and clock tested. Physical TTS pending. |
| 4 • older phones | Blocked | No phone in adb devices |
| 5 • camera | Partially implemented | CameraLab and Tracking. Size, alignment, exposure and interruption checks. |
| 6 • Duo | Pending | Physical Bluetooth pair unavailable |
| 7–8 • worksheet and graphs | Pending | Preserve source and corrections |
| 9 • tutor | Pending | Retain assessment gates |
| 10–11 • feedback and access | Partially implemented | No TalkBack device |
| 12 • extensions | Pending | Review after core changes |
| 14–15 • verification and delivery | Pending | Local build started |

Checkpoint 1. Compile, debug assembly and signature passed. 22 tests passed directly via JUnitCore (CoachTest, InstrumentsTest, TrackingFixtureTest, VoiceActionsTest). Both curriculum validators and all 37 Python tests passed. Full Gradle test runtime blocked by HTTP 403 for Maven Central's gcp.mirrors.maven.org redirect. VoiceJourneyTest compiled, pending Robolectric. Duo now forwards actual cycle count and ignores callbacks from an obsolete socket. Cues adds optional touch rehearsal.

Checkpoint 2 • 7–8 Partially implemented. Lab sheet checklist → type, scan or try a practice table → check lines → select table, X and Y → confirm → GraphPanel. SheetGraphTest passed all 3 JUnit tests. Debug APK signature verified. Requires named columns and explicit decimal dots. Missing Y stays missing. Confirmed table, originals and edits survive in an optional graphData field, without changing the database version. Numerical labels alone cannot establish unit consistency or OCR accuracy. Closing an unsaved graph drops graph-only edits.

Checkpoint 3 • 6 Partially implemented. DuoLightPanel, PairedLight, DuoHub. Controller A samples reference light and station B samples the experiment on a confirmed link. L1 is an optional extension alongside v1 camera frames. All 150 non-Robolectric JVM tests passed via JUnitCore, including paired phase, duplicate packet, stale event, timeout, zero baseline and graph JSON/CSV checks. APK signature passed. No physical link or sensor claim. Reconnect needs a fresh invitation.

Checkpoint 4 • 9 and 12 Partially implemented. Bilingual, TutorPanel, Engine. Offline glossary with source-linked Hindi explanations for 11 terms and at most two follow-ups in the same lab, level and topic. BilingualTest on 12 new prompts returned 9 correct passages, 1 clarification, 2 refusals, 0 wrong passages (4/12 matched before normalization). Mean response time 1,387 µs on this JVM run, excluding index construction. Deterministic 20 to 15 lux calculation, protected readings and extrema routing tested. 152 JVM tests passed including historical retrieval. Single school level corpus. Hindi coverage is bounded, English source remains visible. No change to ML Kit or answer gates. APK signature verified.
