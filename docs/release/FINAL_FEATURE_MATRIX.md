# Feature readiness

[Verification record](VERIFICATION.md) · [Source files and tests](TECHNICAL_EVIDENCE.md) · [Phone checks](PHYSICAL_DEVICE_CHECKLIST.md)

## Working software

| Workflow | Available now | Evidence boundary |
|---|---|---|
| Start or continue | Home opens the labelled practice directly. Resume returns to an actual saved stage. The investigation library keeps separate records. | UI tests recover entered predictions and reopen teacher replay. Test OS process termination and storage pressure on the target phone. |
| Predict and investigate | Rehearsal, numeric or selected practice prediction, locked decisions, counterexamples, source checks and Keep, Correct or Repeat with reasons | Rule-based examples cover valid, copied and incomplete observations. The learner authors the conclusion. |
| Hear the difference | Shared scale for comparable values, point controls, gap navigation, exact numbers, comparison to the B mean and optional cues | Automated checks cover mapping and retained gaps. Assess pitch discrimination and speech clarity with learners. |
| Record and review | Private drafts, trial provenance, uncertainty, investigation summary, section replay and explicit selective export | Science export starts empty. Accessibility rehearsal preferences stay outside the report. Check external document handling on the device. |
| Bring real data | Manual trials and explicit imports of one saved light observation or pendulum groups by exact length and source | Imported records are copies. Enter other quantities manually. Preserve interruptions, units and original readings. |
| Explore Virtual STEM | Eight circuit challenges and free build, 17 diagrams, eight formula lessons and an explorer, six simulations, 41 lesson targets, lesson import and teacher preview | Numerical tests and UI fixtures cover model behavior. Model predictions are distinct from live measurements. |
| Practise and revise | 16 activities and 64 questions per language, timed or untimed attempts, draft review, explicit submission and revision | Practice only. Spoken exam submission requires a separate confirmation. Dictation uses a supported Android service. |
| Read and plan | Printed-text review, editable tables, accessible graphs, worksheet checklist, notes and local save | Review OCR before committing. Current checklist bounds are 60 lines of 200 characters and 25 steps. |
| Access content | English and Hindi interface, adjustable typography, contrast, quiet mode, cue rehearsal and screen-reader semantics | Some source material, tutor passages and reports retain English. Human language and accessibility review remain open. |

## Real-phone results and iQOO 16 checks

The [team report](PHYSICAL_DEVICE_CHECKLIST.md) confirms these workflows worked on the Android hardware tested. The checks below guide the iQOO 16 run. Optional services depend on the model and software installed.

| Path | Dependencies and iQOO 16 check | Alternative |
|---|---|---|
| Voice input | Bilingual includes finite English and Hindi commands. Standard uses Android 12+ on-device recognition. Check permission denial, noise, echo, Hindi, interruptions and stop behavior. | On-screen controls, keyboard and TalkBack. Use text entry for open responses. |
| Speech output and vibration | Installed offline voices and vibration hardware. Check decimal units, speed, cue timing and focus. | Exact text and selected-state indicators, tones or quiet mode. |
| Light, angle, pitch and motion | Actual sensors, microphone or CameraX. Compare fresh samples, cycle count and lost tracking against a reference. | Manual values, explicit gaps or supplied practice. |
| OCR and optical switch | Printed Latin text and camera. Check digit errors and short/long cover timing across lighting conditions. | Example sheet, manual review and next/previous buttons. Optical input is limited to checklist navigation. |
| Bluetooth Duo | Two paired Android phones. Test confirmed camera, light and checklist sessions, disconnect and reinvitation. | Single-phone practicals. Confirm a new session after a lost connection. |
| On-device explanation | Local retrieval works independently. Optional AICore generation needs an installed, eligible model. Check supported answers, refusals and fallback. | Cited local passages and deterministic calculations. |

## Proposed developments

[Next-Generation Capabilities — iQOO 16 and Beyond](../roadmap/) defines experiments and acceptance checks. Landmark gestures, sensor fusion, accelerator profiling and new language packs are outside the current APK.
