# PlotBack offline science tutor · checkpoint

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

**Branch** `claude/offline-tutor` (based on `b9532b7`) · **Date** 20 December 2026 · **Owner** Claude Code (Sonnet 5.5)
**Scope** LabHelp, LocalExplanation, `tutor` package, corpus asset, tests, this file. GLM's branch and `main` were not touched.

## Status

| Area | State | Evidence |
|---|---|---|
| M1 retrieval | Done on JVM | 45-passage corpus, deterministic BM25F, three labelled sets, measured below |
| M2 my-experiment answers | Done on JVM and Robolectric | Kotlin answerer, read-only facts adapter, 15 panel tests, 2 end-to-end tests |
| M3 grounded generation | Real ML Kit client written, **never run on hardware** | Fake-model tests for success, failure, delay, cancel, validator |
| M3 Llama-family backend | **Not implemented**, blocker recorded | See "Optional Llama-family backend" |
| M4 delivery | Gates run, device checks not run | See "Verification" |

Passed: 109 unit and Robolectric tests, 0 failures (63 inherited, 46 added). `lintDebug` reports 0 issues. `./phone.sh --build-only` signs and verifies the APK.
Untested: any physical phone, TalkBack, AICore or Gemini Nano inference, airplane mode, large text on hardware, battery, latency, memory.
Next action: install the APK on the target phone, run the 60-second demo below with TalkBack on, then tap **Explain with on-device model** once and record the result honestly.

## Baseline (Build 2, before replacement)

Build 2 had eight literal-token notes. Its retrieval is still in the tree (`retrieve`, `notesFor`) and is what "old" means below. Baseline APK built before any change: 57,877,349 bytes, SHA-256 prefix `5404317192fd5c2b`, 63 tests passing.

Typical failures reproduced by the sets: paraphrases ("my hand covered the sensor and the number went down why") returned nothing, any question with an unknown extra word returned nothing, and nothing could be asked about the other labs.

## Corpus (`app/src/main/assets/tutor/plotback_corpus_v1.txt`, version 1)

45 passages. Provenance: 30 curricular reference, 5 PlotBack behaviour, 10 original teaching examples. Topics: pendulum 9, tilt 8, sound 6, light 5, uncertainty 4, graphs 3, dissolving 3, gravity 2, errors 2, controls 2, measurement 1. Fields: id, topic, labs, level, kind, units, aliases, question, text, source, url, locator, provenance, checked. The loader reports duplicate IDs, missing fields, missing citation URLs for reference passages, malformed IDs and unknown labs, drops bad passages and falls back to Build 2's eight notes if nothing valid remains. Text is original; external pages were read as data only. No reference was invented to reach a count.

| Source | Opened 20 Dec 2026 | Used for |
|---|---|---|
| OpenStax University Physics Vol. 1, 15.4 Pendulums (Moebs, Ling, Sanny, 2016) | yes | period formula, small angle, mass independence, measuring g, pivot to centre |
| OpenStax University Physics Vol. 1, 1.6 Significant Figures | yes | accuracy, precision, uncertainty, significant figures |
| OpenStax University Physics Vol. 1, 17.1, 17.2, 17.3 | yes | sound wave, medium, speed, pitch, intensity |
| OpenStax Chemistry 2e, 11.1 The Dissolution Process (2019) | yes | solute, solvent, stirring. It says nothing on temperature or surface area, so the fair-test passage is labelled original |
| Android Developers, Environment sensors | yes | lx units, sensor presence |
| Android Developers, Motion sensors | yes | accelerometer 9.81 at rest, gravity sensor note |
| OpenStax University Physics Vol. 1, 3.5 Free Fall | **search summary only** | free fall, g range. `checked` says so |
| NCERT Class 6 *Light, Shadows and Reflections*; OpenStax Algebra and Trigonometry 2e 7.2 | **carried from Build 2, not reopened** | Build 2 labels preserved. `checked: carried` |

Not found or not attempted: NCERT lab manual pages, a verified NCERT dissolving section, edition and page numbers for NCERT. The 14 passages with `checked: none` are app behaviour or original examples with no external claim. OpenStax University Physics has no 15.4 equivalent for ramps, so ramp passages cite Algebra and Trigonometry (carried) or are original.

## Retrieval design

Pure Kotlin, no vectors. NFKC normalisation, diacritic stripping, `m/s²` to `m/s2`, `°` to degree, decimals and signs kept, negation recorded rather than dropped. About 20 synonym groups including Indian English forms (torch, slant, plank, weight for mass, kindly, sir). Light stemming. Spelling repair only for words of six or more letters, only against words the corpus uses, only for a unique nearest match within edit distance 1 (2 for nine or more letters). Field-weighted BM25 (question 3.0, aliases 2.2, topic and units 1.5, text 1.0, k1 1.2, b 0.6), bigram boosts, a bonus when the query is a subset of a passage's own question, hard filter to the current lab, ties broken by passage ID. Per-corpus-version engine cached in `TutorRuntime`, prewarmed on a background dispatcher. Responses: answer, one clarifying question between two passages, or abstain (empty, unsafe instruction, forced claim, off topic, wrong unit, belongs to another lab, low confidence).

Thresholds (`Thresholds`): minimum score 1.0, minimum idf coverage 0.55, runner-up margin 0.88, more than half of the query's terms must match the answer. They were set on `dev.tsv`, adjusted once after `heldout.tsv` was exposed, and fixed before `heldout2.tsv`. One later change (the strict "more than half" rule) was forced by the existing `RecoveryTest` and shifted `heldout2` from 38/47 to 36/47, so the final number is not a clean blind result.

## Measured results (JVM, `build/tutor-eval/*.txt`)

Queries never appear in the index. `heldout.tsv` and `heldout2.tsv` share no query with each other or with dev. The author wrote all sets, so they share one author's phrasing. Shared coverage means rows an eight-note index can possibly answer, plus all unanswerable rows.

| Set | Metric | Old (Build 2) | New |
|---|---|---|---|
| dev, shared (19 rows) | top-1 on answerable | 8/11 | 11/11 |
| dev, all (52 rows) | top-1 on answerable | n/a | 43/44 |
| held-out 1, shared (32) | top-1 | 1/16 | 10/16 |
| held-out 1, all (67) | top-1 / false answers on unanswerable / abstentions | n/a | 36/51 / 0/16 / 15/15 |
| held-out 2, shared (26) | top-1 | 0/11 | 9/11 |
| held-out 2, all (62) | top-1 / false answers / correct abstentions / correct clarify | n/a | 36/47 / 1/15 / 13/14 / 1/1 |
| held-out 2 | wrong passage on answerable | 0/11 old | 1/47 |

Old false answers on unanswerable: 0/8, 0/16, 1/15. New: 0/8, 0/16, 1/15. The new false answer is "How many percent is a reading in seconds?", which returns the uncertainty passage because no passage lists a unit; I did not check which row the old one was. Known weaknesses: long natural questions with several unmatched words abstain, "does sound need air to travel" returns the speed passage, and a mixed unit question is not caught when the passage has no units.

## Answers about the student's experiment

`ExperimentAnswerer` routes personal numeric questions to Kotlin and never to a model. `SensorNotebook.toFacts()` copies readings into an immutable `ExperimentFacts`; nothing can write back. Behaviour covered by tests: highest and lowest with ties, a 120 to 12 lux fall as 108.00 lux and 90 percent, zero baseline gives undefined percentage, angle zero is a real reading and percentage is not used for angles, three or more readings ask which two (buttons, not typing), chosen IDs are honoured, missing reading numbers, wrong unit for the lab, a single reading, no readings, flagged or stale readings (reuses `LightCapture.warning`), cause questions answer with the observation and a controlled repeat and never claim a cause, notebook copy versus source at two decimals (pure function, see gate below). The panel computes its answer from the current facts, so undo, edit, clearing or a change of lab replaces or removes the answer. `key(page)` resets all help state per lab.

UI: existing label **Ask about this experiment**, suggested questions (Build 2's labels kept, plus up to three data questions), typed input (240 characters), Search notes, Read answer, Close help, evidence lines with origin and precision, spoken source, URL shown separately and never spoken, provenance label (Reference fact, How PlotBack works, Original teaching example). Auto-read skipped in quiet mode and when touch exploration is on. Audio is stopped on every ask, close and change. Focus moves to the answer after submit.

## Grounded generation

Inspected `com.google.mlkit:genai-prompt:1.0.0` (`GenerativeModel.checkStatus`, `countTokens`, `getTokenLimit`, `generateContent`, `GenerateContentRequest.Builder` with `SystemInstruction`, `maxOutputTokens`, `Candidate.FinishReason` STOP, MAX_TOKENS, OTHER). `MlKitLocalModel` opens a client per call and always closes it, and sets temperature 0 and a 120-token cap. `GroundedExplainer` checks status, counts tokens against a 700 budget, applies a 25 s timeout, and handles unavailable, downloading, truncated, empty, blocked, error, rejected and cancelled. The prompt carries the sanitised question, one or two passages with IDs, and at most three observation lines; it is capped at 1,800 characters. `OutputValidator` rejects new numbers, number words, units, unknown IDs, absolutes, dropped or added negation, links, brackets, chatter, more than three sentences and weak lexical support. Citations always come from the retrieval record. It is offered only for concept answers, never for calculations. Generation starts only on the explicit button, is cancelled on question, lab, lifecycle ON_STOP and disposal, and the label reads "Generated on device · Gemini Nano via Android AICore". **No real inference has run.** Latency, memory, acceptance rate of the validator on real output and the safety-filter error mapping are unmeasured.

## Optional Llama-family backend: not implemented

Checked 20 Dec 2026 from the project pages only. LiteRT-LM: Apache-2.0, Kotlin API listed as stable, single-file `.litertlm` models, Llama named among supported families, GPU and NPU backends. The page did not give a Maven coordinate or version, so dependency, ABI, size and memory were not verified. llama.cpp: Android build documented through an example app, Termux or NDK CMake, GGUF files, no published AAR in that document, licence not stated there. No specific weights, licence terms (for example Llama community licence), checksums, file-picker import or on-phone run were verified, so no dependency was added and the default APK is unchanged. Smallest next step: pick one `.litertlm` model with a published SHA-256, confirm the Maven artifact on the Kotlin guide, and prototype behind the existing `LocalModel` interface (it is the only seam needed) in a separate commit.

## Integration instructions

1. Merge `claude/offline-tutor`. Files owned here: `LabHelp.kt`, `LocalExplanation.kt`, `tutor/`, `assets/tutor/`, `test/.../tutor/`, `test/resources/tutor/`, this file.
2. The only shared-file change is one line in `MainActivity.kt`: `LabHelp(page, audio, model.quiet, facts = org.plotback.lab.tutor.tutorFacts(model, page))`. GLM's branch changed `MainActivity.kt` (7 lines) but not that line, `LabHelp.kt` or `LocalExplanation.kt`; I did not test the merge.
3. **Integration gate.** Help is shown only on `tutorPages` (light, evidence, tilt, pendulum, camera, sound). Evidence Challenge gets a locked snapshot, so data questions are refused there. This repository has no assessment or peer-answer state, so GLM's exam and peer pages must either stay off `tutorPages` or return a `locked = true` snapshot from `tutorFacts` before the Notebook, exam or peer screens are shown help. Concept answers contain no model answers, but confirm that against GLM's content.
4. Notebook copy check (`NotebookPair`, `ExperimentFacts.notebook`) is implemented and tested but not wired, because `EvidenceBook` belongs to the Evidence flow. Wire it only outside the viva step.
5. Dissolving passages use lab id `DISSOLVE`. They appear when a dissolving lab page passes that id.
6. The manifest is unchanged: no internet permission was added. AICore bind permission was already present.

## Verification

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=$HOME/.cache/plotbacklab/android-sdk
./gradlew -Dorg.gradle.workers.max=1 -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'org.plotback.lab.tutor.*'
./gradlew -Dorg.gradle.workers.max=1 -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue
./phone.sh --build-only
git diff --check
cat app/build/tutor-eval/*.txt
```

Results at the delivery commit: 109 tests, 0 failures; lint 0 issues; `git diff --check` clean; APK 57,987,174 bytes (baseline 57,877,349, +109,825); signature verified by `apksigner`; permissions unchanged, none added (CAMERA, AICore bind, internal dynamic receiver; no INTERNET). The debug APK SHA-256 is printed by `phone.sh`. Lint needed network access for its tool jars, so it was run without `--offline`.

## Device-only gaps

Not done: install on the iQOO or any phone, TalkBack reading order and focus after submit, large text and rotation on hardware, speech overlap with TalkBack, AICore availability and Gemini Nano output, thermal and battery, real latency. Compose tests cover quiet mode, touch-exploration silence, fallback, source disclosure, unknown input, stale async results and lab switch under Robolectric only.

## 60-second airplane-mode demo

1. Airplane mode on, Wi-Fi off, TalkBack on. Open **Measure an angle**, save a flat reference (about 0 degrees), predict, lift the board, save again. (10 s)
2. Open **Ask about this experiment**, choose **How much did it change?** Listen to the change in degrees and the origin. (10 s)
3. Type "why does the angle wobble when I move the phone". Hear the sourced answer and the source name. (10 s)
4. Type "what is the capital of France". Hear the refusal. (5 s)
5. Tap **Explain with on-device model**. Record whether it says Generated on device, or the fallback message. Do not claim inference unless the label appears. (15 s)
6. Switch to **Measure light** and confirm the earlier answer is gone. (10 s)

## Decisions

- Retrieval is vectorless and deterministic so results are reproducible and auditable on a low-end phone.
- Abstaining is preferred to a nearby wrong answer. Cost: 36/47 top-1 on the second held-out set.
- Calculations never reach a model. The model only restates one concept and must pass the validator.
- Evidence Challenge is treated as an assessment: data answers are off there.
- Build 2's eight notes, questions and sources are preserved with `B2-` IDs.
- No dependency changes, no network permission, no downloads.
