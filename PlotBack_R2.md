# PlotBack Lab · Round 2 working brief
**Suhas B Hiremath · Smart Education · iQOO Builders Cup India 2026 · ₹0 additional spend**

Suhas reports **Top 100, shortlisted for Round 2**. Goal is a Top 15 place. This supersedes “pre-shortlist” in the repo. Start from [private main](https://github.com/suhas-init/plotbacklab), verified at [1de1532](https://github.com/suhas-init/plotbacklab/commit/1de1532b310da860e5ba6a45874dd4d45788239c), Android **0.6.0 (6)** after [PR #1](https://github.com/suhas-init/plotbacklab/pull/1). Fetch current main before edits. The old cloud checkout at ded7db4 and earlier feature branch are behind.

**First check** whether the Redmi reliably time a real pendulum and refuse a blocked take. Then connect accepted live readings to the graph and prediction flow. Preserve the working rainfall and phone-sensor demo throughout.

## Product and origin

A blind or low-vision student should be able to change a physical input, measure what happens, hear and inspect each point, catch a mistake, commit a prediction and test it. The phone checks measurement quality. The student owns the graph and conclusion. A failed capture must never enter the dataset. A student's wrong entry must remain until they choose to change it.

- [Vision Empower, Grade 7, activity 5 p.6](https://visionempowertrust.org/new/wp-content/uploads/learning-resources/Science-Grade7/TIK_SCI_G7_CH13_Motion%20and%20time.pdf#page=6) describes a teacher giving sound cues over 20 oscillations. Our measurable question is how much counting help the learner still needs. [Their lab programme](https://visionempowertrust.org/what-does-it-take-to-make-science-hands-on-for-every-child/) illustrates the classroom setting. No affiliation or pilot is confirmed.
- [CBSE Physics 2026–27, pp.10–11](https://cbseacademic.nic.in/web_material/CurriculumMain27/SecPart2/Physics_SecP2_2026-27.pdf#page=10) includes practicals for visually impaired students. [NCERT experiment 6](https://ncert.nic.in/division/dek/pdf/Manual_Secondary_Stage_Physics_Laboratory_Kit-11%2612_EN.pdf#page=51) grounds the small-angle pendulum procedure. Start with a shared phone and supervised station in an inclusive Indian classroom.
- Original PDF v1 explored camera timing, a hidden length and mystery mass. The master v1.2 prioritised a target chosen by the learner or judge, where the apparatus gives the answer. Rainfall made the same principle demonstrable without equipment. Planning version 1.2 and Android version 0.6.0 are separate.
- As an adoption hypothesis, keep core lessons free. Test whether a second teacher can repeat setup from a one-page guide. Ask schools, inclusion programmes or CSR sponsors about funding training, lesson packs and maintenance. Report actual setup time, assistance and repeat interest. No sales or impact claims yet.

## Where the ideas came from

These are research comparisons. The repo does not establish that their source code was incorporated.

| Source | Relevance to PlotBack |
|---|---|
| [phyphox Android](https://github.com/phyphox/phyphox-android) · [experiment definitions](https://github.com/phyphox/phyphox-experiments) · [camera paper](https://doi.org/10.1088/1361-6552/ae6c86) | Smartphone as lab instrument, timing a crossing through a camera window. |
| SimuFísica [pendulum](https://simufisica.com/en/pendulum-tracker/) · [spring](https://simufisica.com/en/real-time-mass-spring-oscillator/) · [Souza data](https://doi.org/10.5281/zenodo.15569631) | Camera-based angle, period and displacement. Public angle traces let us test failure detection before owning apparatus. |
| [Talking LabQuest](https://www.vernier.com/video/talking-labquest-hardware-overview-independence-science/) | Spoken collection, menus and tables. Make every numerical point and unit available without needing the graphic. |
| [Concord DAVAI study](https://concord.org/blog/usability-studies-on-davai-making-data-inquiry-accessible/) · [audio/touch study](https://pmc.ncbi.nlm.nih.gov/articles/PMC13227614/) | Accessible graph navigation and errors. Tones communicate shape, explicit values support verification. |
| [LabLens](https://devpost.com/software/lablens-zyqxso) · [blind photography research](https://pmc.ncbi.nlm.nih.gov/articles/PMC7415326/) | Prediction and sonification, plus the need for meaningful framing feedback and reasons to distrust a capture. |

Avoid “first talking graph” claims. Show one learner recovering from a broken observation, choosing a correction and testing their prediction against independent evidence.

## What works in the code

| Milestone | Behaviour to preserve |
|---|---|
| 0.1 · e8dd51e | **Simulated pendulum** at 35/50/65 cm. Ten full swings, editable graph of length (cm) vs period² (s²), undo, choose length for 12/14/16 s, lock, take a fresh ten and reveal against ±0.30 s. |
| 0.2 · 2003b1c | **Light** in lux and **Angle** from face up in degrees. Angle needs five consistent samples. Save reference, predict, save again after 3 s, hear comparison, inspect up to 12 readings per tool. **Pitch** plays 220–880 Hz. **Reader** speaks printed English by line. Experimental rear camera tracker. |
| 0.3–0.4 · 1b186e6 → ded7db4 | **Data Lab** and recording flow. Separate source, authored points and locked answer. Keyboard-free editing, comparison and undo. Earlier pitch PDF and video are historical. |
| 0.5 · 4a7514d | Shared tone scale, point exploration, recoverable drafts, explicit playback, frozen answers, repeated undo safeguards, two-capture OCR review. |
| 0.6 · 6c97a67 then 9d0ddd5 | Recoverable camera practice, separate uninterrupted timed runs, access preferences, session clear, scientific UI redesign. Hosted CI opt-in. |

**Dropped-zero demo.** Home → Explore a data table → Use example table. Plot fictional June 45, July 80, August 65 mm. Review and play. Select July, enter 8, replay on the same scale. Only the middle note drops. Compare against source (72 mm lower), undo and replay. Choose July as the highest source month, lock, then reveal. Preserve ties for changed tables. In the archived rendered rehearsal the middle tone went approximately 594 → 356 → 594 Hz. This is synthetic fixture evidence.

**OCR limits.** Bundled Latin recognition. Use [editable sheet](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/docs/review/table.html) with exactly three separate lines such as `June 45 mm`, `July 80 mm`, `August 65 mm`. One of each month, one to four digits, no heading. Check geometry, require two matching captures and explicit acceptance before replacement. Both captures can share an error. Treat general equations and arbitrary tables as unsupported.

**Accessibility and privacy.** System, Paper, Night, High contrast, reduced motion, quiet mode, touch cues, slower speech/tones, voice pitch, optional first playback, TalkBack practice, Read this step and Stop audio. Keep large scrollable controls, meaningful focus order, spoken state and units, alternatives to colour/gestures and no competing speech. Higher Y gives higher pitch. Test with an installed local English voice. No network or microphone permission. No photo files. Rotation retains work, process death can lose it. Leaving Reader clears text. Confirmed session clear keeps preferences.

## Code map and engineering references

[Source](https://github.com/suhas-init/plotbacklab/tree/1de1532b310da860e5ba6a45874dd4d45788239c/app/src/main/java/org/plotback/lab) · [tests](https://github.com/suhas-init/plotbacklab/tree/1de1532b310da860e5ba6a45874dd4d45788239c/app/src/test/java/org/plotback/lab) · [dependencies](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/app/build.gradle.kts). Package `org.plotback.lab`. Kotlin 2.2.21, Compose Material 3, ViewModel/coroutines, API 26–36, Gradle 8.13, AGP 8.13.2, JDK 21 with JVM target 17, JUnit 4 and Robolectric.

- MainActivity, Library, LabModel handle screens and session state. Visuals, LabArt, NumericEntry, Explorer and Feedback handle controls, point review, TTS and PCM tones. See [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/principles), [local voice](https://developer.android.com/reference/kotlin/android/speech/tts/Voice), [haptics](https://developer.android.com/develop/ui/views/haptics/haptics-principles) and [TalkBack source](https://github.com/google/talkback).
- DataLab, domain/RainLesson, PrintedTable and Series cover source validation, editing and plots. CameraLab covers camera workflows. [ML Kit samples](https://github.com/googlesamples/mlkit) complement bundled text-recognition 16.0.1.
- Steps and domain/Lesson cover simulation. SensorLab and PitchLab handle phone tools. CameraLab, domain/Tracking and Measurement cover live motion. See [CameraX samples](https://github.com/android/camera-samples), [image analysis](https://developer.android.com/media/camera/camerax/analyze), [timestamps](https://developer.android.com/reference/android/hardware/camera2/CaptureResult.html) and [motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion). These are implementation references. Only use dependencies that the build requires.

**Camera contract.** CameraX 1.5.1 feeds a 96×72 luma analysis grid. Find a compact dark target, establish rest for 600 ms, require excursions on both sides and interpolate rising centre crossings from frame timestamps. Two consecutive same-direction crossings bound one period. Reject lost/ambiguous targets, non-increasing times, gaps over 100 ms, jumps, freezes and implausible periods. Current checks include 0.45–3.0 s and a period-change limit of max(0.12 s, 15% of previous). These are implementation thresholds awaiting hardware validation.

- Practice (3 or 10) retains confirmed counts, discards open intervals, resets the detector, waits for rest and explicit resume. Recent automatic breaks stay in memory. Never join timestamps across segments or report combined practice timing.
- Timed (3 or 10) requires one clean uninterrupted run. Show splits and mean only after success. A break excludes the attempt. **Live camera results still have no path into the pendulum graph.** Hand recognition, a local LLM and NPU acceleration are unimplemented.

## Evidence and open risks

**Merged main recheck, 1de1532.** Clean source export, cached offline Gradle build. 61/61 passed (52 standard, 8 screen checks, 1 rendered rehearsal), no skips. Lint reported no issues and apksigner verified the debug APK v2 signature. Create the render directory before running. A prior attempt failed writing home.png when the directory was absent. Hardware accuracy, actual TalkBack usability and independent student outcomes remain unverified. Suhas installed an early build. Confirm the current phone revision.

**Public replay, master §§15–16.** Adapted first 20 s of ten Marco Polo Moreno de Souza traces ([Zenodo v1](https://doi.org/10.5281/zenodo.15569631), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). Interpolated rising crossings. The recordings come from different setups. Lengths are file labels.

- Using 34.2 and 63.3 cm anchors, 7/8 other estimates were within 0.5 cm. The 44.2 cm trace gave 40.43 cm even though early and late mean periods differed by only 0.094%. Cause unknown. Retain this failure and require an independent intermediate check.
- For one illustrative 10-cycle target, 14.50 s → 51.7 cm → 14.461 s. At 12.00 s the closest predicted setting produced 12.319 s, outside ±0.30 s. Several targets reuse traces.
- Each fault condition had 1,000 overlapping simulations inserting a 0.8 s disruption. Oversized periods (>1.5× clean mean) affected 251 dropped-sample and 256 frozen-coordinate trials. Gap splitting alone left 256 freeze failures. Adding the replay freeze filter reduced both counts to zero, retaining 139/139 clean intervals at native precision but only 112 at whole-degree precision. Replay thresholds differ from Android. Never claim live accuracy from these numbers.

## Round 2 priorities

[Event](https://iqoobuilderscup.reskilll.com/) · [terms](https://iqoobuilderscup.reskilll.com/terms/). December 2026 IST snapshot from project notes. Check current portal for the precise deadline, permitted prior work, attribution, submission files, team video length and evaluator access. Suhas controls submission. Prototype 16–20 Dec on any Android, evaluation 21–22, Top 15 confirmation 22–23. Recorded scoring is 35 technical feasibility, 20 innovation, 20 business viability, 15 phone readiness and 10 team video.

1. **Build a supervised DIY station.** Secure a soft, dark eraser to non-stretch thread on a fixed pivot. Stable phone support outside the swing path, bright plain wall, rear camera perpendicular to motion, both extremes visible. Use a borrowed ruler from pivot to bob centre. Mark repeatable settings by touch. Release 5–10° without pushing. Document any helper. Without a ruler demonstrate timing only.
2. **Validate refusal and recovery.** Start three-cycle practice. Block after a confirmed swing, observe pause, clear and rest, resume and finish from the saved count. Repeat in timed mode and verify no result until a fresh clean run. Independently time matching cycles on video or stopwatch. Add phone-motion checks only with a verified sensor/camera timebase. Separate real obstructions from injected faults.
3. **Join the live task.** Store source (live/simulation/replay), length, attempt and segment IDs, quality, elapsed times and interruption reason separately from editable graph points. Plot only accepted measurements. Offer exact spoken point navigation, undo and an accessible teacher review of rejected attempts, original entries, corrections and locked predictions. Never silently substitute a simulated reading.
4. **Target Challenge.** Ask whether longer means slower. Repeat short and long anchors, hold out a middle length for verification. For each accepted total D over 10 cycles use T=D/10, graph x=L in cm, y=T² in s². Between anchors A and B use `L = La + (Lb−La)(T²−Ta²)/(Tb²−Ta²)`. Require distinct lengths, positive slope and a passing check. Never extrapolate. For a goal G use T=G/10. Offer only measured settings whose expected range fits the locked tolerance. Allow keeping the current length or refusing an infeasible goal. Withhold the solution, lock choice, change apparatus and measure a fresh ten. Reveal actual miss and allow retry. As a fallback, estimate a hidden in-range length, then check with the ruler.
5. **Capture evidence.** Log revision, condition, source, reference and observed value with units, accepted/rejected attempts, first fault, recovery time, assistance, locked choice and outcome. Report denominators, median, p95 and worst errors. Keep data anonymous. Predeclare evaluation trials. Master §14 proposes 95/100 clean successes, zero affected intervals silently accepted across 50 faults, median period error <2%, median hidden-length error ≤1 cm across 10 trials and a 30-minute stability run. These are goals. Publish any smaller sample honestly.
6. **Accessibility trial.** Cold-start in airplane mode with Wi-Fi off. Test actual TalkBack focus, 200% text, interruptions, permission denial and muted audio. With consent compare against the educator’s usual method. Track setup help, counting cues, retries, independent corrections and trust separately. A proposed 20-cycle comparison exceeds the current single-run limit of ten. Document any split or extend the protocol first. No blindfold substitute for learner research.
7. **Video.** Suhas records the real phone and voiceover. Keep one continuous physical change with app audio, then the dropped zero, correction and locked answer. If pendulum fails, use Light → Save reading → predict → Save in 3 seconds → shade sensor → Hear comparison. Tilt is the backup. Caption live, example and replay sources, show actual values and check audio before filming. The prior 89 s plan is an internal rehearsal. The rendered video uses synthetic speech and fixtures.

## Optional work and finals

- **On-device vision.** Compare [MediaPipe](https://github.com/google-ai-edge/mediapipe) [samples](https://github.com/google-ai-edge/mediapipe-samples) and [Hand Landmarker](https://developers.google.com/edge/mediapipe/solutions/vision/hand_landmarker/android) against the existing guard. Test a hand beside the path, across it and a non-hand obstruction. Measure misses, false stops, p95 delay and memory. Preserve deterministic checks even with AI.
- **Offline help.** Only after a run, trial [Qwen2.5-0.5B-Instruct GGUF](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/tree/main) Q4_K_M (~491 MB file) via [llama.cpp Android](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md) and [GBNF](https://github.com/ggml-org/llama.cpp/blob/master/grammars/README.md). Return only an allowed intent and event ID. Kotlin validates, retrieves measured facts and protects locked answers. Compare with fixed controls. Retain the lightweight fallback. Check licensing, device RAM and upload limits first.
- **If selected for the Top 15**, plan for Bengaluru, 26–27 Dec, 30 hours on supplied iQOO 16 per snapshot. Confirm starting revision, HackTracker, loaner and freeze rules. Compare CPU/GPU and supported [LiteRT Qualcomm NPU](https://developers.google.com/edge/litert/next/qualcomm) or [AI Hub models](https://github.com/qualcomm/ai-hub-models/blob/main/src/qai_hub_models/models/mediapipe_hand/README.md) on identical held-out inputs. Verify delegated operations before claiming acceleration. Use [tracing](https://developer.android.com/topic/performance/tracing) for latency, frame gaps, memory, heat and battery. Preserve dated commits.
- **Later lessons.** [Damping](https://ncert.nic.in/division/dek/pdf/Manual_Secondary_Stage_Physics_Laboratory_Kit-11%2612_EN.pdf#page=108) via peak amplitude after five cycles with/without a paper strip. [Spring mystery mass](https://www.ncert.nic.in/pdf/publication/sciencelaboratorymanuals/classXI/physics/kelm111.pdf#page=1) via separate static extension and period² calibrations with borrowed known loads. Sonometer or resonance needs reference equipment, validated pitch detection and explicit microphone handling.

## How to continue

Connect the new account to the private repo. Follow [AGENTS.md](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/AGENTS.md) and [CODEX_HANDOFF.md](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/CODEX_HANDOFF.md). Read the [master](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/PlotBack_v1.2_MASTER.md) fully at first cloud setup. Later use §00 checkpoint, §§5–11 physics and architecture, §12 models, §§13–16 tests and replay, §§17–20 schedule, pitch and sources. Update §00 and §21 after milestones. Check [release plan](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/docs/review/RELEASE_PLAN.md), [test log](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/docs/review/CHECKLIST.md) and [filming guide](https://github.com/suhas-init/plotbacklab/blob/1de1532b310da860e5ba6a45874dd4d45788239c/docs/review/FINAL_DEMO.md). Trust current code over stale status labels.

Suhas prefers proactive technical work and 2–3 Kali terminal steps at a time. Keep the repo private, use tested commits, preserve Apache 2.0 and third-party notices, avoid paid hosted runs. Never share signing keys, participant data or raw recordings. Ask before publication or submission.

**Existing Kali clone, after changes reach main** (check branch and local edits before pulling). First clone elsewhere with `git clone git@github.com:suhas-init/plotbacklab.git`.

```bash
cd ~/plotbacklab && git status -sb
git pull --ff-only origin main && ./phone.sh --copy
```

Redmi K20 Pro, no SIM, normal USB debugging authorised. MIUI blocks direct installation with INSTALL_FAILED_USER_RESTRICTED. Copy mode builds, verifies and pushes the APK to `/sdcard/Download/PlotBackLab.apk`. Open File Manager → Downloads → PlotBackLab.apk → Update. Keep the original local Linux debug signer. Manual fallback after `./phone.sh --build-only` is `adb -d push app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/PlotBackLab.apk`.

**Verification** from repo root with JDK 21 and Android SDK 36 configured. First dependency download needs network. In a fresh cloud workspace check tool paths instead of assuming inherited caches.

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
mkdir -p build/review
./gradlew :app:testDebugUnitTest -PdemoFrames="$PWD/build/review"
```

Create the output folder first to avoid a missing home.png path. Save standard reports before the second run overwrites them. Optional `./phone.sh --video` builds a private rehearsal. Keep APKs and generated video out of Git.
