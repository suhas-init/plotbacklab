# Android phone test report

[Print a one-session observation sheet](PHONE_TRIAL.md) · [Review the consent and measurement plan](IMPACT_AND_ADOPTION.md)

## Team result

PIRATEHUNTERS tested PlotBack Lab on physical Android phones and reports that all implemented workflows worked as intended on the devices tested.

| Workflow | Team-reported result |
|---|---|
| Voice and access | English and Hindi voice commands, spoken feedback, TalkBack navigation and haptic cues worked. |
| Measurements | Live sensor readings, camera tracking and worksheet recognition worked on the test hardware. |
| Two-phone practicals | Bluetooth Duo worked between paired phones. |
| Learning and review | The team completed investigations, graph exploration, Virtual STEM activities, exam practice and saved-work review. |

This is the team's functional report. Device-specific accuracy, recognition error rates, Bluetooth latency and educational outcomes are separate measurements. See the [APK record](VERIFICATION.md) for build identity and [feature matrix](FINAL_FEATURE_MATRIX.md) for hardware and service dependencies.

## iQOO 16 finale check

Repeat the same workflows on the iQOO 16 at the finale. Use the [verified artifacts](VERIFICATION.md) and [walkthrough](EVALUATOR_GUIDE.md). Record date, APK SHA-256, device model, Android version and system build, language, local speech engines, headset and assistive technology. Use disposable work. Log observed versus expected behavior, assistance, recovery and exact failure steps.

1. Check the original app signing certificate before updating. Preserve private work and the original key. If certificates differ, rebuild the matching revision with the original local debug key or use a spare phone. Do not uninstall to resolve a signature mismatch.
2. Start cold in airplane mode with Wi-Fi off. Finish onboarding. Test TalkBack order, Switch Access, hardware keyboard, contrast, bold and line spacing at 130%, 150% and 200% in portrait and landscape. Reach every button and Back. Rotate during a Science prediction, circuit and worksheet observation.
3. Try English and Hindi, including missing Hindi voice and recognizer. Deny and revoke microphone access. Verify instructions, on-screen fallback, stop, idle timeout, call interruption, background silence, no TTS feedback loop, tone and vibration rehearsal. Try VOICE_COVERAGE.md with each relevant APK.
4. Begin timed and untimed practice. Confirm, change, skip, revisit, switch languages, lock the phone, restart and recover. Dictate a sentence containing submit exam. Verify the tutor and old answer keys are absent. Try generic confirm, ordinal, cancel and explicit two-turn submission separately. Check time-up, score and revision guidance.
5. Open Start the challenge on Home. Check the separate Evidence and Faulty routes. Preserve A3, hear the gap and compare the labelled practice data. Reopen and export one section. Verify the file excludes the others. Check live light and exact-length pendulum imports independently.
6. Build a free circuit and complete a challenge. Reopen a copy, inspect a diagram by direction, calculate a formula, compare two simulations, import a malformed lesson and a valid pack. Check preview and private response isolation. Write text and PDF locally. Inspect Hindi shaping and paper edges.
7. Print the [editable rainfall table](../curriculum/rainfall.html). Capture the sheet twice, reject a changed digit, edit a copy, verify original lines, read and mark steps, add an observation and restart. Graph a named table with zero, a gap and a tied maximum. Compare original, edited graph, CSV and reopened copy.
8. With the rear camera facing a plain bright wall, enable the hand switch in a confirmed checklist. Test short and long covers, partial shadows, delayed release, denial, app pause and restart. Verify only step navigation changes. Disable if lighting is unstable.
9. Check real light, angle, audio graph, pendulum alignment and lost tracking against external references. Log interrupted runs separately. Check Evidence Challenge, peer review, journal and prior saved studies.
10. In airplane mode explicitly re-enable Bluetooth on both phones. Pair in Android, verify peer names and grant Nearby Devices. Use the camera and two-phase light procedures in the [Duo test guide](../review/DUO_TEST_SCRIPT.md). For remote gestures, confirm a sheet on the learner phone before opening Duo. Request step control and explicitly start the station switch after permission. Verify only next and previous arrive. Exercise disconnect, role change, permission loss and a fresh invitation. No stale events should replay.
