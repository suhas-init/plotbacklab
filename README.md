[![PlotBack Lab — Hear the graph. Question the result. Watch the team demo on YouTube.](docs/media/plotback.svg)](https://www.youtube.com/watch?v=f_sqoc3b0zc)

**Our favourite part of PlotBack Lab is that a student can disagree with the app and explain why.** We built this offline Android science lab so blind and low-vision students can discover mistakes, question evidence and defend their own conclusions.

**Android 8+** · **English / हिन्दी** · **v0.9.0** · **PIRATEHUNTERS** · iQOO Builders Cup India 2026 · Smart Education

**[Watch the team demo on YouTube](https://www.youtube.com/watch?v=f_sqoc3b0zc)** · [Try it on Android](docs/release/EVALUATOR_GUIDE.md) · [हिन्दी में आज़माएँ](docs/release/EVALUATOR_GUIDE.md#hindi-walkthrough) · [Verify the APK](docs/release/VERIFICATION.md)

# Would you keep the third reading?

**[Download the offline challenge](docs/media/pendulum.html?raw=true)** · [Hear three readings · 3 s WAV](docs/media/trial-a.wav?raw=true) · [How the sound works](docs/media/)

Open the saved HTML file in a browser. Choose English or हिन्दी. No login, connection or APK is needed after download. [Download instructions and source archive](https://github.com/suhas-init/plotbacklab/releases/latest)

A student times a pendulum. The first two notes sound almost alike. The third jumps higher. A higher note means a longer time per swing.

| Trial A | First | Second | Third |
|---|---:|---:|---:|
| Seconds per swing | 1.42 | 1.45 | 1.91 |

The log says **10 swings in 19.1 seconds**. The arithmetic works. A rule-based assistant suggests replacing the third reading with the average of the first two. Would you trust the suggestion or repeat the experiment?

<details>
<summary><strong>Inspect the counter and decide</strong></summary>

**The counter stopped.** We know the elapsed time but lost the count. The average, 1.435 seconds, would invent a measurement. Choose **Repeat**. PlotBack preserves the original entry, leaves a gap in the graph and excludes the reading from the mean.

**Now change one fact.** In a second puzzle, an independent counter confirms all ten swings. **Keep** the same 1.91 seconds and investigate why it was high. Both decisions depend on the source of the reading.

[Open the two cases on Android](docs/release/EVALUATOR_GUIDE.md) · [Read the decision rules](app/src/main/java/org/plotback/lab/science/Experiment.kt)

</details>

## Try it on Android

No login required. Turn on airplane mode and tap **Start the challenge**. The phone plays three sample readings. A teacher can replay the first decision, the new evidence and the student’s reasoning.

<p>
  <a href="docs/release/frames/challenge-graph.png"><img src="docs/release/frames/challenge-graph.png" width="32%" alt="Inspect trial A. Three bars show the periods and Play A from here starts the tones."></a>
  <a href="docs/release/frames/challenge-evidence.png"><img src="docs/release/frames/challenge-evidence.png" width="32%" alt="Check new evidence. The learner can compare the suggested average with the counter log."></a>
  <a href="docs/release/frames/challenge-summary.png"><img src="docs/release/frames/challenge-summary.png" width="32%" alt="Teacher replay preserves the prediction, original decision, revised decision and explanation."></a>
</p>

*Android 0.9.0 practice screens rendered in Robolectric.* [See Hindi, high contrast and large text](docs/release/frames/)

1. **Predict.** Choose **Start the challenge → Try two pitches → Continue to prediction**. What happens to the period when the pendulum doubles in length? Record a prediction before seeing the result.
2. **Investigate.** Select **Play A from here**. Step through the exact values, inspect the source and give a reason for keeping or revising the first decision.
3. **Defend.** Compare the trials, write a conclusion and propose a new test. **Teacher replay** keeps the reasoning in order. The learner chooses which sections to export.

Touch practice needs no equipment or runtime permissions. [Follow the full walkthrough](docs/release/EVALUATOR_GUIDE.md) or [use voice commands](docs/release/VOICE_COVERAGE.md).

## Beyond the practice data

Audio graphs, virtual circuits, worksheet review and exam practice work offline. The bilingual APK includes English and Hindi voice commands. Free-form dictation depends on Android support, and some steps require touch. Live measurements and Bluetooth Duo need further validation across devices.

| Try this | What the phone does | Inspect |
|---|---|---|
| Shade the light sensor | Save fresh lux readings, then import one into an investigation with its source. | [Sensor checks](docs/release/PHYSICAL_DEVICE_CHECKLIST.md) |
| Close a virtual switch | Predict current, close a 6 V circuit with 200 Ω resistance and compare the simulated result with 0.03 A. | [Virtual STEM](docs/virtualstem/) |
| Share a classroom phone | Use English or Hindi activities, spoken values, contrast controls and selective export. | [16 activities and 64 questions per language](docs/curriculum/INDEX.md) · [Classroom pilot plan](docs/release/IMPACT_AND_ADOPTION.md) |

**Offline and private.** Kotlin and Jetpack Compose connect touch, keyboard and foreground voice commands to the same actions. The [manifest](app/src/main/AndroidManifest.xml) removes Internet access. Notebooks stay on the device. Anyone sharing the same Android profile may see saved work. Calculations and evidence rules run locally, independently of optional model explanations.

## Install on Android

If you received `PlotBack-Lab-Final.apk` from the team, [check the file and signing certificate](docs/release/VERIFICATION.md#identify-your-apk) before updating a phone with saved work. The two published checksums apply only to the named reference builds.

For a local bilingual build on Linux x86-64, start with Git, Bash, curl and unzip. Review the Android SDK licences. The [build script](phone.sh) downloads missing tools, dependencies and speech models on first use.

```bash
git clone https://github.com/suhas-init/plotbacklab.git
cd plotbacklab
PLOTBACK_HINDI=1 ./phone.sh --build-only
```

Transfer `app/build/outputs/apk/PlotBack-Bilingual.apk` to the phone. Install offline Android voices for speech output. Open **Accessibility → Check this phone**. Both builds include both interfaces. Bilingual bundles English and Hindi command recognition. Standard uses compatible Android on-device recognition.

## Inspect the evidence

| Verified on GitHub | What passed |
|---|---|
| [Android build and tests](https://github.com/suhas-init/plotbacklab/actions/runs/50666449829) | Both curriculum checks, curriculum tests, Android unit tests, lint and debug APK assembly |
| [Offline challenge](https://github.com/suhas-init/plotbacklab/actions/runs/50667100182) | All 54 decision paths across English and Hindi, audio comparison, keyboard input and fallback without sound |

| Question | Where to check |
|---|---|
| Does the investigation survive an interruption? | [Draft recovery and replay tests](app/src/test/java/org/plotback/lab/science/ScienceScreenTest.kt) · [Investigation journal](app/src/main/java/org/plotback/lab/science/Journal.kt) |
| Can voice commands complete the journey? | [Command dispatch test](app/src/test/java/org/plotback/lab/ScienceCommandJourneyTest.kt) · [Speech test limits](docs/release/VERIFICATION.md) |
| How do sensors, graphs and storage fit together? | [Architecture and source map](docs/release/TECHNICAL_EVIDENCE.md) · [Feature readiness](docs/release/FINAL_FEATURE_MATRIX.md) |
| What remains to be tested? | [Phone trial sheet](docs/release/PHONE_TRIAL.md) · [Handset protocol](docs/release/PHYSICAL_DEVICE_CHECKLIST.md) · [Round 2 criteria](docs/release/ROUND2_REVIEW.md) · [Future iQOO 16 work](docs/roadmap/) |

The [0.9.0 verification record](docs/release/VERIFICATION.md) reports **403 Android tests across 63 suites**, one additional command journey and **37 curriculum tests**. Real-device speech, TalkBack, sensor accuracy and classroom outcomes need separate evaluation.

Built by **Suhas, Sachin and Ritvik** · [Apache 2.0](LICENSE) · [Vosk models and licences](https://alphacephei.com/vosk/models) · [Release guides](docs/release/) · [Sources and development credits](docs/CREDITS.md)
