# PlotBack Lab release plan

> Historical snapshot · 2026-12-13. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

**Smart Education · 13 December 2026 IST · ₹0 additional spend**

A learner owns their graph, edits and prediction. The phone checks whether the measurement is usable, reads values aloud and helps the learner recover when evidence is lost.

## Before shortlisting · Android 0.6.0

| Feature | What the APK does now |
|---|---|
| Camera practice | Counts 3 or 10 full swings. On a lost or unstable target, it drops the incomplete interval and keeps the count. Rest the bob and explicitly resume after calibration. Practice shows the count only. Recent automatic interruptions are available in session memory. |
| Timed camera run | Requires a continuous run of 3 or 10 complete swings. An interrupted attempt is excluded. A finished attempt shows per-swing timings and the mean. Both camera modes are experimental. |
| Simulated pendulum | Three lengths, editable points, audible graph, undo, locked prediction and reveal. The simulated lesson and live camera tool are separate. |
| Rainfall | Fictional source or explicitly confirmed offline OCR import of three English lines. Read, plot, edit, compare with source, undo, lock and reveal. Save and lock cues support speech. Optional first graph playback respects quiet mode and touch exploration. |
| Other phone tools | Live light and angle measurements, prediction and comparison, pitch exercises and offline printed English readback. |
| Access | High contrast for new installs, saved appearance choices, reduced motion, keyboard-free editor, screen-reader practice controls, speech speed and pitch, tone testing, touch cues and a confirmed session clear. App speech needs an installed offline English voice. |
| Privacy | No network permission. Camera images and session records stay in memory. Clear session data retains accessibility preferences. |
| Submission | Use sanitized evidence and a real-phone recording once verified. The rendered rehearsal shows test fixtures and synthetic speech. Verify portal fields and evaluator access before uploading. |

The real camera still requires a bright plain background, a dark bob and stable support. The silhouette and timing guards are deterministic. Offline OCR uses a bundled ML Kit model. A live pendulum graph, hand recognition and a local language model remain future work. Android automation does not establish accuracy, TalkBack usability or independent use by a learner.

## If shortlisted · 16–20 December

1. Build one supervised live pendulum task. Record the string length and continuous camera timings. Compare against an independent stopwatch, test clean and blocked takes, and show a fresh accepted measurement or a clear refusal. Plot from verified readings with provenance and expose recovery without correcting the learner’s entries.
2. Test a licensed, bundled hand-landmark model against the existing silhouette and frame checks. Include hands next to the path, hands through the path and obstructions without a hand. Compare misses, false pauses, p95 response and memory. Keep the deterministic guard for every backend. Add optional local navigation or explanation only if a small model improves the measured task over fixed controls. Validate its allowed actions in Kotlin and withhold unrevealed answers.
3. Test the exact APK offline on Android with TalkBack and large text. With consent, compare the task with the educator’s usual support. Record setup time, cue count, retries, corrected points and assistance. Seek an educator willing to repeat the supervised lesson and record what would make them adopt it. Report actual sample sizes and any access barriers.

## If selected for the top 15 · 26–27 December

1. Confirm the permitted starting revision and loaner terms. Install on the iQOO 16. Run the identical held-out trials with the existing runtime and any supported CPU, GPU or Qualcomm NPU delegate. Verify the actual backend before naming it.
2. Measure cold and warm latency, missed and false stops, frame gaps, memory, battery and thermal state under repeated legitimate use. Keep measured fallbacks. HackTracker is organizer-only and contributes 10 points. Preserve dated commits and freeze on time.
3. Run a judge-selected physical target. Measure, build the graph, lock the learner’s prediction, change the apparatus and verify the fresh result. Rehearse refusal and recovery. Bring a real recording only where rules permit and separate it clearly from the live outcome. Present actual educator evidence and a supervised rollout plan.

Round 1 closes 15 December at 23:59 IST. Prototype selection is due 22 December. Keep project artifacts and signed revisions traceable. Follow the event window, attribution, permissions and no-carry-in rules. [Organizer's programme](https://iqoobuilderscup.reskilll.com/) · [Terms](https://iqoobuilderscup.reskilll.com/terms/)

## Decisions

- The two Qwen proposals are byte-identical and end after the CI command. Their public-repo premise conflicts with GitHub, which reports a private repository. The third proposal provides the stage-by-stage feature direction.
- Added recoverable practice first. The timed camera path invalidates a broken reading. Practice accepts confirmed swings from several segments and shows no combined timing.
- Kept the graph and solution controls explicit. First playback is opt-in to leave room for TalkBack and speech. The app offers a readback and a practice panel for screen-reader use.
- Apache 2.0 covers original project code. Third-party dependencies, models and external materials retain their own terms. Future model imports require lineage and attribution.
- Hosted CI is opt-in to protect the private repository’s ₹0 budget. [GitHub Actions usage](https://docs.github.com/en/actions/concepts/billing-and-usage)
