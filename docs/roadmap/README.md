# Future scope · PlotBack Lab

The next milestone is a practical that a learner can repeat independently, even after a missed voice command, a lost connection or a disputed measurement. This roadmap compares the Android source at [e7ecb68](https://github.com/suhas-init/plotbacklab/tree/e7ecb68) with proposed work. The priorities below are recommendations. The [feature matrix](../release/FINAL_FEATURE_MATRIX.md) records the integration baseline.

## 1. Finish a practical with fewer interruptions

| Area | Available in the candidate | Next change and acceptance check |
|---|---|---|
| Hands-free navigation | Foreground commands, contextual help and numbered choices | Page through long lists and provide structured Science responses. Reach the last item in English and Hindi, recover from silence and return to the original field after interruption. Keep Android consent prompts user-controlled. |
| Practice exams | Spoken choices, draft review, confirmation and platform-dependent dictation | Evaluate offline free dictation for descriptive answers. Read back and correct a phrase containing “submit” without triggering submission. Reject late results after timer expiry. |
| Hindi and regional languages | Bilingual activities, optional Vosk command packs and localized quantities | Review remaining English reports, tutor passages, error states, diagrams and units with Hindi-speaking educators. Require paired content, pronunciation checks and offline voice availability before adding a language. |
| Audio, haptics and low vision | Shared feedback, rehearsal, typography, focus and contrast controls | Route remaining vibration calls through learner preferences. Verify one announcement per action, no self-triggered commands and equivalent non-audio cues. Check keyboard, Switch Access and TalkBack at 130–200% text size in both orientations. |
| Worksheet recovery | OCR review, a bounded checklist, editable tables, graphs and export | Preserve the complete raw transcript separately before extending beyond 60 lines or 25 steps. Reopen after process death, disclose truncation and let the learner reconcile draft conflicts. |
| Live evidence | Saved light readings and pendulum groups can enter Science Challenge | Import more sensor series with units, timestamps and source type. Reject incompatible trials and keep practice records separate from measurements through replay and export. |
| Duo reliability | Confirmed Bluetooth sessions for camera, light and worksheet control | Add invitation expiry, version negotiation, acknowledgements and reconnect handling. Interrupt mid-step and demonstrate that a retry advances exactly once. |

## 2. Evaluate optional device capabilities

- [Local inference and accelerator evaluation](local-inference.md) covers the existing AICore path, a proposed independent model adapter and a reproducible comparison against retrieval alone.
- [Camera input and two-phone control](camera-input.md) separates the existing optical switch from proposed landmark gestures and equipment identification.

A Redmi K20 Pro and an iQOO 16 are candidate comparison devices. No comparative benchmark has established that either phone is the limiting factor. Runtime support, model rights, language coverage, implementation work and device performance are separate questions.

## 3. Extend classroom use

- **Curriculum.** Expand beyond the current 16 activities and 64 questions. For each new physics, chemistry, biology or maths practical, record edition and activity references, required equipment, supervision, a nonvisual procedure, observation units, a common error and a transfer question. Label original exercises separately from sourced material.
- **Accessible diagrams.** Extend the existing diagram explorer with teacher-authored relationships and a text outline. Check that a learner can trace the same circuit through speech and keyboard navigation.
- **Student-owned portfolios.** Connect teacher-authored lessons to selected investigation records. Preview each shared field, omit private drafts by default and verify offline re-import on a second device.
- **Broader access.** Evaluate refreshable Braille displays and additional Indian language packs with learners and teachers. Record barriers by task rather than assigning an overall accessibility score.

[Voice coverage](../release/VOICE_COVERAGE.md) · [Engineering handoff](../release/REMAINING_ENGINEERING_TASKS.md) · [Phone checklist](../release/PHYSICAL_DEVICE_CHECKLIST.md)

## 4. From an idea to a classroom trial

The [21 classroom extensions](classroom-extensions.md) link earlier design references to concrete learning tasks. The [experimental folder](../../experiments/future/) contains standalone Python examples for four decisions. No Android feature requires these files.

**Suggested first trial.** A learner checks a ramp against a level reference, hears the original and corrected readings, bookmarks a point and shares only the evidence they select. Start with synthetic values. Move to a real ramp only after the learner can tell which value was measured and which was calculated.

**Constraints.** The Round 2 deadline limited implementation and testing time. The team has yet to measure model availability, sustained performance, memory pressure and camera reliability across the proposed phones. Low-power operation remains a design goal. Hardware upgrades alone cannot complete the open software work.

**If selected for the offline event**, first confirm the permitted build window and rules for existing code. Record the starting commit, model licences and checksums. Run the examples, then port one decision at a time to Kotlin with equivalent tests. Rebuild, check permissions, and rehearse in airplane mode before demonstrating. A source archive alone cannot activate these proposals.
