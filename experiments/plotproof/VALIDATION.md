# PlotProof validation

**Scope** — Standalone browser experiment, separate from the submitted Android application. The results below come from software tests. No classroom, physical phone, camera, microphone, printer or embosser trial was conducted.

## Reproduce the run

Open `index.html` directly to use PlotProof. For development, run the following from `experiments/plotproof/` in an environment with Python 3 and Playwright. Only the optional dependency installation needs a connection.

```sh
python3 -m pip install playwright
python3 -m playwright install chromium
python3 -B verify.py
```

The runner prefers a system Chromium or Google Chrome, then Playwright's installed Chromium. This run used Python 3.12, Playwright 1.62.0 and Chromium 156.0.8078.79 on Linux. It builds the HTML before loading its full contents into offline browser pages. Local file navigation was blocked in this managed environment, so the actual file-opening experience and persistence on a file origin remain unverified. Blob URLs carry images and downloads. The app has no runtime imports. The browser policy blocks network connections.

- `python3 -B verify.py --build` uses only the standard library to inline the CSS and eight JavaScript modules.
- `python3 -B verify.py --ui` rebuilds and runs just the browser journeys.
- The full command regenerates [raw image cases](results/evaluation.jsonl), [development cases](results/development.jsonl), [tones](results/acoustics.json), [summary](results/summary.json), [UI checks](results/ui.json) and [screenshots](screenshots/). Different rasterizers, fonts and audio resamplers can affect measurements, file sizes and screenshots.

## What the image establishes

1. [The renderer](src/graph.js) emits an 800 × 600 colour SVG. The horizontal and vertical spans are 624 and 360 pixels. The template has four black squares, two optical code rows, a grid, crimson point centres and a separate missing-value band. Neighbouring centres less than 18 pixels apart get enlarged marks to make ambiguity visible. Export rasterizes the SVG and encodes a PNG.
2. [The reader](src/scan.js) takes decoded image data and a photo-mode flag. It has no observation, seed, point list or answer parameter. Connected dark regions locate the squares. Contrast, geometry, grid edges and optical samples gate extraction. The code contains signed thousandths for both ranges and intervals, a version/type field, a short label/unit fingerprint and an error check. It contains **no point coordinates**.
3. Connected crimson regions are filtered by location, area and shape. Centroids are converted into values using the recovered scale. The separate comparison checks scale and one-to-one agreement within **±1.5 template pixels per axis** digitally or **±3** for photos. Multiply the range by that limit and divide by the axis span to obtain physical units. Comparison precedes display rounding. Ambiguous matches are refused. Remaining unmatched dots can suggest a direction by proximity. With several errors this pairing is only a hint.
4. A refusal means the method lacks enough evidence to issue a verdict. The check concerns the coded scale and marker positions. It does not read the printed characters, authenticate a file, verify connecting strokes or bar fills, or prove the original observations are true. Short codes can collide. Reordered points have the same position set. Tiny shifts, non-crimson additions and perfectly coincident marks in an externally edited image can escape detection.

## Deliberate image defects

[Fixture generation and transformations](tests/benchmark.js) use a fixed linear congruential sequence. Development uses seeds 3100–3131. Evaluation uses 71200–71711. Each of 16 conditions gets 2 development and 32 evaluation images. The 512 evaluation seeds cover 170 line, 171 bar and 171 scatter graphs with 4–7 observations, randomized heights, varied horizontal scale and negative values. These are separate seeded cases from the same generator. They are not a blind external dataset.

The harness changes the rendered data or scale independently of the observations, or transforms the raster itself. It then encodes, decodes and examines each PNG. All cases are included. The detector uses the controlled template geometry. The fixture generator shares the production SVG exporter, so a design error shared by generator and reader can go undetected. The simple baseline counts contiguous columns containing at least three red pixels and compares that count to the number of observations. It has no refusal mechanism.

| Expected outcome | Conditions | Images | Reader verified / disputed / refused | Baseline verified / disputed / refused |
|---|---|---:|---:|---:|
| Verify | Clean, negative, gap, noise, brightness, mild perspective | 192 | 192 / 0 / 0 | 192 / 0 / 0 |
| Dispute | Move Y, move X, remove, add, wrong scale | 160 | 0 / 160 / 0 | 96 / 64 / 0 |
| Refuse | Mirror, cropped corner, blur, overlap, low contrast | 160 | 0 / 0 / 160 | 128 / 32 / 0 |

All 32 pristine images verified. Across the full evaluation the reader had **0 misses, 0 false alarms, 160 appropriate refusals and 0 unnecessary refusals**. Development produced 12 verified, 10 disputed and 10 refused as expected. These figures apply only to the listed synthetic conditions and severities.

For 352 cases with a complete extraction, the largest Euclidean centre error per image averaged **0.15429 px**. The worst was **0.84677 px**. The harness pairs by X against the actual drawn coordinates, including intentional defects. Refusals have null error. Each raw row includes seed, condition, graph kind, source count, PNG byte count, expected and measured outcomes, refusal or scale reason where applicable, baseline and error.

## Consistency and acoustics

[Consistency checks](src/audio.js) read the displayed table cells and headers, compare the accessible transcript row by row, decode the latest PNG or a fresh export, examine a serialized record and measure generated stereo samples. Ordered values and units must match exactly where represented. At 24 kHz every row has 9,600 samples per channel. The channel energy ratio estimates pan within 0.001 and positive zero crossings estimate pitch within 0.15 Hz. A missing value requires silence. Tests inject order, unit, precision, count, transcript, record, channel and image errors.

The text, record and audio originate from the same editor. The audit can reveal inconsistent transformations but provides no independent evidence of measurement accuracy. It measures generated samples before any device processing. The pixel check alone does not establish order.

[Generated signal tests](tests/measure.js) use 12 frequencies from 98 to 1760 Hz, pure and harmonic-rich tones and uniform additive noise with peak amplitudes 0, 0.02, 0.08 and 0.16. For **96** two-second, 24 kHz signals, maximum absolute error was **0.02154 Hz or less** for the fundamental and **0.01524 Hz or less** for the dominant peak. A separate test resolves the 440/444 Hz pair. A Python-generated 330 Hz PCM WAV exercises the browser decoder.

The analyser uses a Hann window, radix-2 FFT and log-magnitude peak interpolation. It looks for a sufficiently strong lower peak explaining the dominant frequency as an integer multiple. It reports up to 12 peaks, harmonics and the nearest equal-tempered note relative to A4 = 440 Hz. Missing fundamentals, overlapping sounds, clipping, noise, transients and microphone processing can mislead it. WAV analysis uses the first channel of the decoded buffer. This is a teaching instrument without calibration.

## Browser and device boundaries

- [Browser tests](tests/ui.py) completed 62 checks and exercised 82 button IDs, with no observed HTTP requests or uncaught page errors. They cover both languages, a keyboard-only construction path, correction and history, two-person handover, PNG/SVG/JSON downloads, denied media permissions, missing audio, invalid files, custom input and generated audio. A damaged file is disputed with the correct graph in memory. A good file verifies after the editor is cleared.
- Layout checks open disclosures on seven views at 320 CSS pixels with 100% and 200% root text sizes in each language. They check document width and duplicate IDs. Reduced motion is enabled. This does not substitute for screen reader, browser zoom or usability trials. Print tests check CSS and invocation with a stubbed print dialog.
- **Experimental paper checks** rectify the image using a projective mapping through four square centres. A perspective fixture uses an independently generated inverse warp. The live gate compares three agreeing detections with distinct video timestamps and resets on disagreement or refusal. Synthetic tests exercise duplicates, interrupted sequences and changing marks. They do not validate a camera or guarantee three physically different views. A single photo never counts as three frames. Colour drift, skew, shadows and hand-drawn shapes remain open risks.
- **Next checks** — Open the saved file offline with TalkBack in both languages. Have a learner create a graph without visual help and review a displaced point. Compare varied phones, paper sizes and light against measured coordinates. Test tactile spacing and labels with readers and a production specialist before any embosser claim.

## Provenance and release boundary

PlotProof's code, interface graphics, illustrative datasets, synthesized signals and fixtures were created for this task with Codex assistance. Screenshots are Playwright captures of the running HTML. The [repository licence](../../LICENSE) is Apache-2.0. No third-party scripts, fonts, sample recordings or model weights are bundled. Development tools include [Python](https://docs.python.org/3/license.html) under the PSF licence, [Playwright](https://github.com/microsoft/playwright-python/blob/main/LICENSE) under Apache-2.0 and [Chromium](https://chromium.googlesource.com/chromium/src/+/main/LICENSE) under its BSD-style and component licences.

Technical references include the [Canvas API](https://developer.mozilla.org/en-US/docs/Web/API/Canvas_API), [Web Audio API](https://www.w3.org/TR/webaudio/), [Media Capture and Streams](https://www.w3.org/TR/mediacapture-streams/) and the standard [Cooley–Tukey FFT](https://doi.org/10.1090/S0025-5718-1965-0178586-1). The implementations are local.

The [official event terms](https://iqoobuilderscup.reskilll.com/terms/) returned HTTP 403 during this work. The repository's [20 December integration report](../../docs/release/ROUND2_INTEGRATION.md) records a 16–20 December prototype window plus original-work and attribution requirements. This is a separate post-submission experiment. Eligibility and organizer acceptance have not been established. No Android files, submission artifacts, release documentation or workflows are changed.
