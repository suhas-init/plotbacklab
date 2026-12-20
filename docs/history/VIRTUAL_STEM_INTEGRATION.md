# Virtual STEM integration

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

## Ownership and navigation

This branch is independent. Base commit `b184a4de9e73a0a1b78b5c6f316cc468432ee090` on the verified experience line. No other sprint was integrated. Keep the host branch’s newer work when wiring this in later.

- The only shared file touched is `app/src/main/java/org/plotback/lab/MainActivity.kt`. Its Home button opens `org.plotback.lab.virtualstem.VirtualStem(audio, model.touchCues) { virtualStem = false }`. The host wraps it in its existing theme, density, safe drawing and input padding. Do not embed the studio inside a scrolling parent. The studio owns its scroll and Android Back handler. Do not expose it during exams, onboarding or settings.
- Retain the host’s Home implementation when resolving conflicts. Add one button with `R.string.vstem_virtual_stem`, call `audio.stop()` and activate the saveable Boolean. Keep the route gated by Home. The studio closes through the exit lambda. No change to the global page enum, camera, peer work, exam, evidence sessions, database, tutor, activity assets or audio engine is needed.
- All new app code is under `app/src/main/java/org/plotback/lab/virtualstem/`. Tests mirror it under `app/src/test/java/`. Both `values/strings_vstem.xml` and `values-hi/strings_vstem.xml` are required. The three `VIRTUAL_STEM_*.md` files are the subsystem records.
- `Studio.kt` handles entry, snapshots and common review. `Circuit.kt`, `CircuitLab.kt` and `Artwork.kt` own the electrical model, UI and shared vector renderer. `Atlas.kt`, `Diagram.kt` and `Handout.kt` own the region graph and classroom output. `Expr.kt` and `MathLab.kt` own mathematical grammar and lessons. `Science.kt` and `PracticalLab.kt` own simulations. `Cues.kt` exposes optional feedback. `Teacher.kt` and `Lesson.kt` implement local lesson authoring and exchange.

The optional independent circuit oracle is in `tools/virtualstem/` and uses only JDK 21, the project Kotlin runtime and Python 3.10 or newer. Sample lesson files and rendered evidence are under [docs/virtualstem](../virtualstem/README.md). Neither directory ships inside the APK.

## Future command adapter

The host may register the current `studio.commands()` callbacks while the studio is visible. Refresh on state change, invoke on the UI thread and unregister on disposal. Only dispatch while foregrounded with no dialog or file picker open. Use the host’s language, consent and recognition controls. No speech recognizer was added here.

| IDs | Effect |
| --- | --- |
| `virtualstem.open.hub`, `virtualstem.open.circuit`, `virtualstem.open.diagram`, `virtualstem.open.lab`, `virtualstem.open.math` | Open a section |
| `virtualstem.open.teacher`, `virtualstem.open.saved`, `virtualstem.open.cues` | Open lessons, copies or sound preferences |
| `virtualstem.back`, `virtualstem.stop` | Navigate back or stop host audio |
| `virtualstem.previous`, `virtualstem.next`, `virtualstem.overview` | Move in a diagram when available |

## Storage and portability

Private SharedPreferences file `virtual_stem_v1` stores the last screen, cue mode, drafts and independent work copies. This is separate from the host notebook and does not participate in the host’s session reset. Copies can be removed from Saved work. A reset first saves a copy. Returning to an earlier copy preserves the draft. Responses stored on the phone can be viewed by anyone with access to the app. There are no student accounts, cloud sync or remote teacher access. Avoid personal data on shared devices. Designed for small local classes, without a multi-year retention or performance guarantee.

Lesson JSON has exactly six string fields. A sample for offline import follows.

```json
{
  "format": "plotback-lesson-1",
  "name": "The silent lamp",
  "target": "circuit:3",
  "goal": "Explain how a closed switch changes lamp power.",
  "steps": "Use the simulated lamp only. Predict, close the switch and inspect the lamp.",
  "question": "Which two readings show that the lamp now receives power?"
}
```

The import limit is 16,384 UTF-8 bytes. Titles have at most 80 UTF-16 code units and prompts at most 500 each. Allowed targets are circuit 0–8, diagram 0–16, lab 0–5 and math 0–8. IDs are stable zero-based positions. Keep these and the one-based region numbers append-only or migrate the store and the file format together. Imported teacher text is untrusted plain text. Preview only trusted lessons before use. A new copy gets an independent key. Lesson files never contain student answers. Device file providers may themselves use cloud storage, so choose local storage for an offline demonstration.

## Verification commands

Use the wrapper, JDK 21, Android 36 and build tools 36.0.0. The full build does not require a committed mirror, test override or extra app dependency.

```sh
mkdir -p /tmp/plotback-host /tmp/plotback-stem
PLOTBACK_SCREENSHOTS=/tmp/plotback-host ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue --max-workers=2
./gradlew :app:testDebugUnitTest --tests 'org.plotback.lab.virtualstem.*' -PdemoFrames=/tmp/plotback-stem
python3 tools/virtualstem/check_networks.py
python3 tools/curriculum/validate.py
python3 tools/curriculum/check_hi.py
python3 -B -m unittest discover -s tools/curriculum
```

The second command uses the existing opt-in frame source set. Run it separately from the full suite. Build outputs include a debug APK signed by the local Android debug key. A phone with an earlier build signed by another key cannot accept this as an update. Prefer a spare test device or rebuild with the original key. Uninstalling the app erases its local records.

## Demonstration in about 80 seconds

1. Open **Virtual STEM → Build a circuit → Predict the current**. Enter “6 divided by 200 gives 0.03 amperes” and lock it. Show zero current with the switch open.
2. Select switch 3, close it, inspect the 0.03 A current and trace the loop. Show how undo returns to zero. Redo, record, explain and save.
3. Open **Explore a diagram → Directional map**. Follow the route from school to park to library. Show the equivalent numbered text and teacher preparation guide.
4. Open a prepared **Teacher lesson** on the lever. Start balanced, change one mass, defend the result using the moments and reopen the response from Saved work. Use only features already checked on the recording phone.

## Hardware gates still open

- [ ] Airplane mode from cold launch on a low-cost Android phone. Measure load time, memory and input latency. Try switching apps, process death, rotation and restarting an unfinished lesson.
- [ ] TalkBack English and Hindi with local voices present and missing. Check labels, reading of units, control order, live messages, focus after adding and removing components, and silence during touch exploration.
- [ ] Physical keyboard and Switch Access through connection, correction, question and return. Try narrow portrait and landscape, large system text, high contrast and reduced motion. No gesture should be necessary.
- [ ] Low volume, wired or Bluetooth output, unplug, interruptions, stop, haptics and quiet mode. Compare pitch with a person who uses the assistive technology. No loudness safety guarantee.
- [ ] Export actual PDF and text to local storage, cancel and retry. Check Hindi shaping, page edges, printed numbering and tactile adaptation. Import a lesson on another phone and confirm no learner response transfers.
- [ ] Ask a science teacher to review Hindi and the schematics. Run consented learner sessions before making accessibility or outcome claims.
