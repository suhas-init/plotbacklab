# PlotBack Lab

**Can you find a faulty experimental reading by ear?**

PlotBack Lab is an offline Android science laboratory that enables blind and low-vision students to perform experiments, explore graphs through sound and touch, challenge scientific evidence and independently defend their conclusions.

**Android 8+ · English / हिन्दी · PIRATEHUNTERS · iQOO Builders Cup India 2026 · Smart Education**

[Try the challenge](docs/release/EVALUATOR_GUIDE.md) · [Install and verify an APK](docs/release/VERIFICATION.md) · [Technical evidence](docs/release/TECHNICAL_EVIDENCE.md) · [Classroom adoption](docs/release/IMPACT_AND_ADOPTION.md)

<p align="center">
  <img src="docs/release/home.png" width="31%" alt="Home with the pendulum science challenge and hands-free controls">
  <img src="docs/release/frames/challenge-graph.png" width="31%" alt="Three trial periods with the first selected and exact values printed above the audio graph">
  <img src="docs/release/frames/challenge-evidence.png" width="31%" alt="The rule suggests averaging. The source reveals a stopped counter.">
</p>

*Android UI rendered in Robolectric with supplied practice data.* [Hindi, dark theme, replay and more screens](docs/release/frames/)

## The first minute

When someone else reads an instrument or interprets a chart, a student can miss the chance to spot an error and decide what to do about it. PlotBack puts that decision in the student’s hands.

1. Choose **Start the challenge**. Try two pitches, continue and predict what happens when a pendulum doubles in length. No account, equipment, connection or runtime permission is needed for this practice.
2. Play **1.42, 1.45 and 1.91 seconds**. Inspect A3. Ten swings in 19.1 seconds would give 1.91 seconds per swing. Choose **Keep** and inspect the source.
3. A rule suggests replacing the high value with an average. The counter stopped. Choose **Repeat** and explain why. The original stays in the report and the graph marks a gap.
4. Compare the trials, give a conclusion and replay the reasoning. A separate case verifies the same high reading with an independent counter. There, **Keep** is justified.

[Step-by-step walkthrough and video sequence](docs/release/EVALUATOR_GUIDE.md) · [Voice guide](docs/release/VOICE_COVERAGE.md)

## One phone, from measurement to review

| Classroom task | Working software | What to check on the phone |
|---|---|---|
| Collect a reading | Manual entry, light and angle measurements, pitch, CameraX motion tracking and paired Bluetooth Duo | Sensor freshness, timing, mounting, noise, camera framing and pairing |
| Explore without sight | Exact values, pitch mapping, optional touch cues, headings, contrast and larger text | TalkBack focus, unit pronunciation, vibration and cue separation |
| Question a result | Locked predictions, source checks, controlled repeats, uncertainty and student-authored explanations | Try the same investigation with measured data and a known control |
| Explore a model | Interactive DC circuits, diagrams, mathematical expressions and virtual practicals | Compare simulated values with theory and label their origin |
| Learn and review | 16 activities and 64 practice questions per language, worksheet OCR, checklist, local tutor and selective investigation export | Verify printed text, Hindi terminology, private handover and destination files |

**Offline by design.** Kotlin and Jetpack Compose connect touch, accessibility semantics and foreground voice commands to the same actions. Calculations run locally. Drafts and notebooks stay on the device. The APK requests no Internet permission. The tutor retrieves local passages and can use an available Android on-device model for explanations. Rules and numerical calculations remain separate from generated text.

**Shared phones.** A school can rotate learners through an existing Android station. The [pilot plan](docs/release/IMPACT_AND_ADOPTION.md) covers consent, teacher training, cost assumptions and measuring independent completion. Educational outcomes await a supervised evaluation.

## Install on Android

Use the [verified build record](docs/release/VERIFICATION.md) to match the APK, SHA-256 and signing certificate. **Bilingual** bundles English and Hindi command recognition. **Standard** includes both interfaces and uses Android on-device recognition where available. Install local Android speech voices for spoken feedback. Open **Accessibility → Check this phone** to inspect support.

To build locally on Linux x86-64 with Git, Bash, curl and unzip, allow network access for the initial toolchain, dependencies and models. Review Android SDK licences.

```bash
git clone https://github.com/suhas-init/plotbacklab.git
cd plotbacklab
PLOTBACK_HINDI=1 ./phone.sh --build-only
```

Transfer `app/build/outputs/apk/PlotBack-Bilingual.apk` to Downloads. Updates must use the installed app’s signing key. Preserve existing work by rebuilding in the original signing environment if certificates differ.

## Engineering readiness

[Verification and checksums](docs/release/VERIFICATION.md) · [Coverage by feature](docs/release/FINAL_FEATURE_MATRIX.md) · [Physical acceptance checks](docs/release/PHYSICAL_DEVICE_CHECKLIST.md)

403 tests passed in the full Android run, plus one additional command journey. Both curriculum validators and 37 curriculum tests passed. Automated checks exercise the practice journey, recovery, numerical rules, navigation and representative layouts. Physical validation covers real speech, TalkBack, sensors, camera timing and two-phone sessions. Accessibility conformance, handset performance and classroom outcomes require separate evidence.

## Next-Generation Capabilities — iQOO 16 and Beyond

The [Grand Finale roadmap](docs/roadmap/) proposes hardware-accelerated on-device AI, real-time computer vision, lower-latency speech recognition, enhanced gestures, multi-sensor fusion, higher-performance simulations and more languages. Each proposal has a validation target. The core lab remains usable on ordinary compatible Android phones. iQOO 16 optimization and benchmarks are future work.

[Release guides](docs/release/) · [Curriculum and sources](docs/curriculum/INDEX.md) · [Virtual STEM](docs/virtualstem/) · [Design history](docs/history/)

Built by **Suhas, Sachin and Ritvik** · [Apache 2.0](LICENSE) · [Vosk speech models and licences](https://alphacephei.com/vosk/models)
