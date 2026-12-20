# Virtual STEM • implementation log

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Only `sprint/virtual-stem` from `b184a4de9e73a0a1b78b5c6f316cc468432ee090`. No other sprint integrated. This log is the subsystem checkpoint so the shared work log stays untouched.

## Circuit milestone

The Home entry opens a self-contained Compose studio. It reuses the app palette, controls, touch preference and LabAudio. English and Hindi resources use the vstem prefix. Private version 1 drafts, independent snapshots and a working-copy reopen flow preserve inputs locally.

One ideal DC source, at most 12 parts and 18 links. Collapsed equipotential nodes, conductance equations, pivoting and ideal-branch cuts support series, parallel and mixed networks. The negative terminal is the reference. Ideal parallel paths can have indeterminate individual currents. Lamps have fixed resistance. No transient, thermal, nonlinear or real wiring model. Numbered schematic plus terminal controls and a first conducting path trace. Eight guided tasks and free build. Completion is a learner review, not certification of a correct explanation.

Toolchain in this workspace uses JDK 21, SDK 36, build tools 36 and the project wrapper. No app dependency or permission change. Physical TalkBack, actual Hindi voices, keyboard focus, haptics, process death and performance on a budget phone remain device checks.

Seven focused tests passed on the first milestone, including the API 35 Compose switch, record, save, edit and reopen journey. Inspected two native-rendered frames.

## Diagram milestone

Seventeen original illustrated schematics, stable numbered keys, direction cones, explicit structure and related links, ordered processes where meaningful, search, region bookmarks and independent questions. Diagrams simplify proportions. Functional relationships and labels are in the nonvisual key. Nine focused tests passed including the map path, boundary and circuit workflows. Human review of Hindi terminology and classroom diagrams is pending.

## Mathematics milestone

A bounded recursive-descent parser supports decimal arithmetic, powers, square roots, fractions, postfix percent, explicit multiplication, up to eight single-letter variables, pi and a top-level equality check (absolute or relative tolerance 1e-10). No code execution, symbolic solving or unit inference. Preorder traversal, grouped readback, editable workspace, history, substitution and eight guided formulas. Thirteen focused tests passed, including division by zero, invalid grammar, power precedence and a Compose navigation and undo sequence.

## Virtual practicals milestone

Lever moments, transverse waves, reflected rays, buoyancy, Hooke extension and constant acceleration use deterministic models, bounded controls, changing illustrations and a retained comparison. Each starts with a prediction. Observations are simulated and the learner explains the comparison before the reference principle is shown. Seventeen focused tests passed. The existing curriculum and Hindi validators and 37 Python tests passed. Native frames inspected for math, lever and dashboard. The lever drawing needs a shorter support stem to avoid crossing the mass labels.

## Audio and feedback milestone

Use the existing mono LabAudio path. Relative position, boundary, transition and magnitude cues require opt-in. Touch exploration suppresses automatic tones. Stop sound, quiet mode and a text-only preference are available. Manual rehearsal is distinct from automatic cues. Physical output level, headset routing and TalkBack timing remain unmeasured. Eighteen focused tests passed, including persisted text-only selection. Adjusted the lever label supports, map arrows and selected-component indicators after frame review.

## Classroom export milestone

Android CreateDocument exports a numbered monochrome worksheet with large print or an equivalent UTF-8 key, question and preparation instructions. Flat print needs manual adaptation. No tagged PDF or embossed Braille claim. Robolectric returned a closed document at PdfDocument.startPage, so the native probe exercises the shared page renderer on bitmap canvases. Inspected plant cell EN/HI and map guide output. Nineteen focused tests passed. Actual document provider and PDF writes remain on the device checklist.

## Teacher lesson milestone

Teacher lessons link a teacher-authored title, objective, instructions and reflection to one of 41 activities. New local versions preserve the original. Import parses a bounded flat schema, checks the target and shows a preview. Only the pack is exported. Draft keys include a per-lesson token so student work stays distinct from free practice. Responses remain private working copies. Not an authenticated teacher account or a graded exam. Twenty-one focused tests passed, including the create, preview, start, respond and reopen flow, malformed file rejection and cold draft reload.

## Final verification • 20 December 2026

- Tightened the eight DC challenge checks against the original parts and readings. Check specific switch and instrument currents before enabling a review. Separate copied observations from later edits. Reworked the three-component diagram return path, numbered selected terminals and moved labels off the battery and lamp symbols. Formatted only subsystem Kotlin sources with ktfmt.
- JDK 21, SDK and build tools 36. The wrapper completed compileDebugKotlin, testDebugUnitTest, lintDebug and assembleDebug with the host screenshot probe enabled. **350 Android tests passed, zero skipped, zero failures and zero errors**, including 27 Virtual STEM tests. Robolectric 35 and 36 both resolved. Host sweeps recorded 7,680 and 850 actions with zero missed. These are not real user task counts.
- Lint reported 0 errors and 59 warnings. No warning referenced the new package, prefixed resources or MainActivity. The remaining warnings are in untouched files. No global lint suppression or repository mirror added.
- Existing curriculum checks accepted 16 activities and 64 questions in each language. All 37 Python tests passed. The 506 new paired strings are separate from that curriculum bank. Human scientific and Hindi review is still needed.
- A separate deterministic stress check generated 1,000 series/parallel trees with 1–9 resistors and a 1–24 V source. Exact rational reductions versus the compiled Kotlin solver agreed on 6,959 signed currents, including the battery and total. Largest absolute difference was 7.03 × 10⁻¹⁵ A or less. This check does not cover every arbitrary mesh.
- Reviewed [native frames and sample lesson packs](../virtualstem/README.md). Frames include a 320 dp Hindi layout at the extra text setting, a 720 × 360 dp landscape connection, and an Android 16 wave lesson at 200% scale. The host probe separately captured 18 frames. Measured contrast for primary and secondary ink against the host white surface was 6.42 and 7.84 to one. On the dark surface it was 10.60 and 8.90 to one. These checks do not certify every state or a physical screen.
- Debug APK for org.plotback.lab, 0.9.0 (9), min API 26 and target 36. 60,791,581 bytes. apksigner verified v2 with one signer. No INTERNET or ACCESS_NETWORK_STATE. Existing camera, Bluetooth, microphone, AICore service and dynamic receiver permission entries remain. SHA-256 `738a42504f9ab5b3d93139497c8d9347c1f675d4fe4430ee40d8e7bdf571bf81`. The debug key stays outside Git.
- [Integration, demonstration and physical checks](VIRTUAL_STEM_INTEGRATION.md) and [research and limits](VIRTUAL_STEM_RESEARCH.md). No handset, classroom pilot, human translation review, physical keyboard, real TalkBack speech or actual PDF provider test is claimed.
