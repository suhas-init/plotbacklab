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
