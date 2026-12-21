# Duo transfer replay

Open the [Evidence Lab](../../docs/media/evidence-lab.html) and choose **Duo fault replay**. Drop a result or its acknowledgement. Advance one event at a time, expand **Transfer timeline** or select **Final record**. Read both phone states alongside the retained timing. The same controls are available in Hindi.

## What ran

[The probe](kotlin/DuoTraceTest.kt) runs the Android app's [DuoController and DuoStation](../../app/src/main/java/org/plotback/lab/duo/DuoMachines.kt) and [Frame codec](../../app/src/main/java/org/plotback/lab/duo/DuoProtocol.kt) on the JVM. It substitutes two memory queues, a controlled monotonic clock and a camera fixture. The browser replays recorded state transitions from that test. No Bluetooth connection, radio timings, camera frames or personal data are involved.

One Gradle test passed, comprising five recorded transfers and 17 additional fault checks. This is deterministic coverage of specific paths. It cannot estimate the probability of successful transfers in a classroom.

| Scenario | Expected and observed result |
|---|---|
| Confirmed connection, no faults | A controller cannot start before approval. Run 1 is stored once. |
| Result dropped | The station sends it again after 2,000 simulated milliseconds. Run 1 is stored once. |
| Receipt dropped | The station resends. The controller acknowledges the duplicate and keeps only one run. |
| Disconnected during timing | The unfinished measurement is invalidated. Only a fresh run 2 survives. |
| Disconnected with result pending | After reconnect the old result is acknowledged but excluded. Only run 2 survives. |

The [recorded traces](replay.js) use one row per delivery, drop or disconnect. Columns give simulated milliseconds, direction and event, per-direction sequence number, controller run ID, controller link and phase, station link and phase, peer confirmation, outstanding receipt and last retained run ID. Zero means no run in that field. C sends from the controller and S from the station. Each complete result uses a supplied 10 × 1.91 s fixture. The fixture advances the clock directly and omits intermediate camera frames. Event spacing has no physical latency interpretation.

### Additional checks

The [manifest](results.json) contains the individual check names and SHA-256 fingerprints for source files and frozen replay data.

- Start retries recover a single lost request or a duplicate start without starting the camera twice. Three unanswered attempts terminate the run. Silence triggers a warning and then disconnects. An unanswered handshake times out.
- A new controller instance with a new session ID needs fresh approval. This models session replacement. In-memory timings do not survive a controller restart. Android lifecycle persistence is outside the probe.
- Cancellation blocks a late result. A delayed in-session result can be accepted. An older state packet cannot undo a newer one and a repeated sequence is rejected.
- Wrong version, invalid JSON, truncated line, wrong session, implausible timing and mismatched cycle count cannot create a timing. Truncation tests the parser after delivery, without testing socket buffering or partial reads. A stopped camera interrupts the run.

## Reproduce

From the repository root use Node 20+ for the recorded checks and Python Playwright with Chromium for the isolated keyboard panel. The latter exercises all five paths in both languages at 320 CSS pixels with 100% and 200% text and 1024 pixels with 100% text.

```bash
node benchmarks/duo/run.js
python3 benchmarks/duo/check_replay.py
```

For a fresh run, use the [Android toolchain](../../docs/release/VERIFICATION.md#reproduce). The optional [init script](probe.gradle) adds the probe to test sources for this invocation only. Run it separately from a full Android suite because Gradle replaces the test report directory.

```bash
./gradlew -I benchmarks/duo/probe.gradle :app:testDebugUnitTest --tests org.plotback.lab.duo.DuoTraceTest &&
node benchmarks/duo/run.js --fresh
```

The second command compares the new `app/build/duo-traces.json` with the frozen record. After an intentional protocol change, inspect the new outcomes before using `node benchmarks/duo/run.js --record` and rebuilding the companion. Test actual pairing, reconnects, permission handling and backgrounding separately on [two phones](../../docs/release/PHYSICAL_DEVICE_CHECKLIST.md).
