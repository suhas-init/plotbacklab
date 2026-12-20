# PlotBack Duo: two-phone test (not yet run on hardware)

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

You need two Android phones with the same APK, Bluetooth on, about 1 m apart, a pendulum (string, small bob) and a table. Phone A is the **controller** (you hold it). Phone B is the **station** (propped still, camera facing the swing).

1. **Pair first.** In Android Settings → Bluetooth, pair the two phones. PlotBack lists bonded phones only and never scans. Android may ask to allow "Nearby devices" the first time. Expect: a permission prompt on Android 12 and newer, none on 11 and older.
2. On B open Home → two-phone pendulum → **Measurement station**. On A choose **Controller** and pick B from the list. Expect: both phones say connected within 10 s. Both screens show their own role and the other phone's name.
3. On B follow camera guidance: place the bob at rest in view. Expect: B shows "ready". A shows "station ready".
4. On A start a 3-swing run. Release the bob. Expect: A shows measuring, then the result; A and B show the same period within 0.05 s of an independent stopwatch.
5. **Duplicate start.** Tap Start twice quickly on A. Expect: one run, one saved result.
6. **Cancel.** Start, then Cancel on A before the third swing. Expect: B stops; no result saved.
7. **Interrupt.** Start a run and switch Bluetooth off on A. Expect: A says the run was interrupted and is not used; reconnect and the earlier run is still refused; a new run works.
8. **Station lost.** Cover B's camera mid-run. Expect: B reports the target lost; no result.
9. **Restart.** Force-stop PlotBack on A mid-run, reopen, reconnect. Expect: no half result is saved.
10. **Saved evidence.** Save the run. Expect: it appears in Home → Saved work labelled as a two-phone run.
11. **Privacy.** Confirm A never shows camera frames and the phones need no internet (airplane mode with Bluetooth on still works).

Record for each step: pass/fail, phone models, Android versions. Mark anything not observed as "not tested". Protocol facts: version 1, one JSON line per frame up to 600 bytes, session ids, per-connection sequence numbers; results are valid for 3 or 10 cycles at 0.3–10 s per cycle.
