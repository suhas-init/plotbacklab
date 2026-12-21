# PlotBack Duo · Two-phone test

**Bluetooth Duo worked on the team’s paired phones.** [Phone test report](../release/PHYSICAL_DEVICE_CHECKLIST.md). Repeat this procedure with the iQOO 16 at the finale. Record both phone models, Android versions, APK fingerprint, permissions, expected behaviour and actual observations on the [trial sheet](../release/PHONE_TRIAL.md). Use the same build on both phones. Keep Wi-Fi off and enable Bluetooth in airplane mode. Confirm the peer identity on both screens before sharing. The timings below are test targets.

## Pendulum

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

Repeat after rotation, with an extra dark object in view and with the bob obscured. Compare complete periods against an independent stopwatch and record rejected trials separately.

## Paired light readings

With the camera idle, keep A stationary in reference room light. On B select **Share light readings**. Keep both sensors uncovered. On A capture both baselines. After both screens advance, shade only B. Capture the changed condition on A. Check each percentage against its own baseline. Read the caveat, save on A and reopen from Saved work. A change is compatible with several explanations.

## Recovery and permissions

Check cancellation, disconnection and reconnection during each phase. A rejected reading must stay excluded. For shared checklist navigation, follow the [device checklist](../release/PHYSICAL_DEVICE_CHECKLIST.md).
