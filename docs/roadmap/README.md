# Next-Generation Capabilities — iQOO 16 and Beyond

PlotBack Lab runs on ordinary compatible Android phones. The [current build](../release/FINAL_FEATURE_MATRIX.md) connects prediction, measurements, audio graphs and saved reasoning in one offline investigation. The team reports that the [real-phone checks](../release/PHYSICAL_DEVICE_CHECKLIST.md) passed. The next handset evaluation is planned for iQOO 16 at the finale.

## Proposed iQOO 16 evaluation

If selected for the Grand Finale, the team could test the following enhancements after confirming event rules, hardware, Android runtime support and model licences. No iQOO 16 benchmark or accelerator result is claimed.

| Opportunity | Proposed engineering work | Evidence needed before release |
|---|---|---|
| Hardware-accelerated on-device AI | Evaluate a supported local backend for grounded explanations. Retain retrieval and calculation paths. | Verify actual execution backend, answer grounding, refusal rate, peak memory, energy and time to first output. |
| Advanced real-time computer vision | Improve tracking under variable lighting and detect uncertain instrument digits. | Compare frame timestamps and cycle counts with an independent reference. Measure false accepts, lost tracks and recovery. |
| Lower-latency speech recognition | Evaluate streaming commands and shorter transitions from speech output to listening. | Compare median and tail latency, false activations and missed commands across English, Hindi, accents and classroom noise. |
| Enhanced gesture interaction | Trial opt-in landmark gestures alongside the calibrated optical switch. | Test accidental advances and missed commands by lighting, distance, movement and skin tone. Preserve buttons and explicit confirmation. |
| Multi-sensor fusion | Align camera timestamps with motion data to flag camera shake during pendulum capture. | Use a stationary reference, controlled shake and missing-sensor cases. Check false rejections and retain raw observations. |
| Higher-performance scientific simulations | Explore larger circuits and finer time steps with responsive spoken navigation. | Compare currents, residuals, interaction delay and sustained thermal load against independent calculations. |
| Expanded multilingual accessibility | Add reviewed regional-language packs, unit pronunciation and contextual commands. | Match question intent and numerical meaning. Test offline voices, comprehension, screen-reader order and recovery with native speakers. |

Use the same task, build, settings and trial protocol on a baseline Android handset and the evaluation phone. Record OS version, runtime availability, thermal state, language, power mode and assistive technology. Report repeat trials, failures and ranges. Keep a tested offline path for every optional enhancement.

## 1. Finish a practical with fewer interruptions

| Area | Available now | Next change and acceptance check |
|---|---|---|
| Hands-free navigation | Foreground commands, contextual help and numbered choices | Page through long lists and extend structured Science responses to more cases. Reach the last item in English and Hindi, recover from silence and return to the original field after interruption. Keep Android consent prompts user-controlled. |
| Practice exams | Spoken choices, draft review, confirmation and platform-dependent dictation | Evaluate offline free dictation for descriptive answers. Read back and correct a phrase containing “submit” without triggering submission. Reject late results after timer expiry. |
| Hindi and regional languages | Bilingual activities, optional Vosk command packs and localized quantities | Review remaining English reports, tutor passages, error states, diagrams and units with Hindi-speaking educators. Require paired content, pronunciation checks and offline voice availability before adding a language. |
| Audio, haptics and low vision | Shared feedback, rehearsal, typography, focus and contrast controls | Route remaining vibration calls through learner preferences. Verify one announcement per action, no self-triggered commands and equivalent non-audio cues. Check keyboard, Switch Access and TalkBack at 130–200% text size in both orientations. |
| Worksheet recovery | OCR review, a bounded checklist, editable tables, graphs and export | Preserve the complete raw transcript separately before extending beyond 60 lines or 25 steps. Reopen after process death, disclose truncation and let the learner reconcile draft conflicts. |
| Live evidence | Saved light readings and pendulum groups can enter Science Challenge | Import more sensor series with units, timestamps and source type. Reject incompatible trials and keep practice records separate from measurements through replay and export. |
| Duo reliability | Confirmed Bluetooth sessions for camera, light and worksheet control | Add invitation expiry, version negotiation, acknowledgements and reconnect handling. Interrupt mid-step and demonstrate that a retry advances exactly once. |

## 2. Evaluate optional device capabilities

- [Local inference and accelerator evaluation](local-inference.md) covers the existing AICore path, a proposed independent model adapter and a reproducible comparison against retrieval alone.
- [Camera input and two-phone control](camera-input.md) separates the existing optical switch from proposed landmark gestures and equipment identification.

The Redmi K20 Pro is a proposed baseline for the same controlled tasks. Publish comparisons only after repeat measurements on both devices.

## 3. Extend classroom use

- **Curriculum.** Expand beyond the current 16 activities and 64 questions. For each new physics, chemistry, biology or maths practical, record edition and activity references, required equipment, supervision, a nonvisual procedure, observation units, a common error and a transfer question. Label original exercises separately from sourced material.
- **Accessible diagrams.** Extend the existing diagram explorer with teacher-authored relationships and a text outline. Check that a learner can trace the same circuit through speech and keyboard navigation.
- **Student-owned portfolios.** Connect teacher-authored lessons to selected investigation records. Preview each shared field, omit private drafts by default and verify offline re-import on a second device.
- **Broader access.** Evaluate refreshable Braille displays and additional Indian language packs with learners and teachers. Record barriers by task rather than assigning an overall accessibility score.

[Voice coverage](../release/VOICE_COVERAGE.md) · [Engineering priorities](../release/REMAINING_ENGINEERING_TASKS.md) · [Phone checklist](../release/PHYSICAL_DEVICE_CHECKLIST.md)

## 4. From an idea to a classroom trial

The [21 classroom extensions](classroom-extensions.md) link earlier design references to concrete learning tasks. The [experimental folder](../../experiments/future/) contains standalone Python examples for four decisions. No Android feature requires these files.

**Suggested first trial.** A learner checks a ramp against a level reference, hears the original and corrected readings, bookmarks a point and shares only the evidence they select. Start with synthetic values. Move to a real ramp only after the learner can tell which value was measured and which was calculated.

**Grand Finale preparation.** Confirm the permitted build window and code reuse rules. Record the starting commit, model licences and checksums. Port one validated example at a time with equivalent Kotlin tests. Rebuild, inspect permissions and rehearse in airplane mode before demonstrating.
