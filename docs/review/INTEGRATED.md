# PlotBack Lab 0.8.0 integrated checkpoint

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

The two uploaded mail patches applied on top of ab50c5f as 34a98a7 and 259bc8f. Replaying mail patches changes the Git identities of the commits. The uploaded Build 3 report and demo matched the recovered files exactly. The second patch removed the temporary init script but left a repository override in settings.gradle.kts. Commit 020934a restores the original settings. The integration merges the offline tutor at 1149087.

The Ask panel uses the 45-passage tutor. Study questions use the pendulum corpus and dissolving questions use the dissolving corpus. Period squared comes from completed timings only. Manual, mixed and simulated timings carry their origin. Entering a new length alone cannot contribute a zero to the graph or inference. Opening a saved review hides live tutor data. A fresh study clears trials, timing and draft state. The notebook keeps earlier rows after rejected writes and returns the renamed title on reopen.

## Reproduce

With JDK 21, Android SDK 36 and a populated local Gradle cache, run the following from the repository root.

```sh
./gradlew --offline :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose app/build/outputs/apk/debug/app-debug.apk
"$ANDROID_HOME/build-tools/36.0.0/aapt" dump permissions app/build/outputs/apk/debug/app-debug.apk
```

The separate builds passed 102 and 109 tests respectively. The combined suite passed 154 with zero skipped, including six new tests. Debug lint reported no issues. The assembled debug APK was 58,235,326 bytes, signed with APK Signature Scheme v2 and had no INTERNET permission. SHA-256 for this artifact is `d388d114387efa43afcb14b644b9fad0ffe9b20426646e3146e45ffafc1fcbaf`. Different debug keys can prevent an in-place update. Export important notebooks before changing installations. CSV export is a record, not a full backup.

The historical Build 2 comparison now uses its frozen eight-note matcher in test sources. The second evaluation set still has 36 of 47 top answers correct and one false answer in 15 unanswerable questions. It was written during development and is not an independent student evaluation.

## Device check before the demo

1. With offline speech installed, enable TalkBack and airplane mode. Save live readings, play the graph, complete a viva, then save and reopen after force-stop. Check the peer handoff for speech or answer leakage.
2. Add a pendulum length without timing it. Only completed observations should appear in the graph. Compare a simulated run to manual timing, then start fresh. Confirm dissolving trials and old answers never carry over. Check real camera tracking and haptic cues separately.
3. Ask a sourced question offline. Try the optional on-device explanation, record the actual result or fallback and confirm that leaving the screen cancels speech. Device compatibility, real inference, hardware acceleration and independent student use remain unverified.

The future spoken examination and two-phone extension are proposals. This build has guided practice assessments.
