# PlotBack Lab • final recording guide

**Build 0.4.0 · iQOO Builders Cup · Smart Education**

[Two-page pitch and tech stack PDF](PlotBack-Lab-Pitch-v0.4.0.pdf)

**Pitch.** In a documented Vision Empower Grade 7 pendulum activity, the teacher makes a sound after each complete swing so the student can count 20 oscillations. CBSE's Class XI Physics practical list for visually impaired learners includes pendulum graphing. PlotBack Lab is designed to let the learner take, hear, correct and interpret their own readings. A teacher or partner may still help set up the apparatus. [Vision Empower, Activity 5](https://visionempowertrust.org/new/wp-content/uploads/learning-resources/Science-Grade7/TIK_SCI_G7_CH13_Motion%20and%20time.pdf#page=6) · [CBSE Physics 2026–27, p. 10](https://cbseacademic.nic.in/web_material/CurriculumMain27/SecPart2/Physics_SecP2_2026-27.pdf#page=10)

## Screen recording and voice-over

Aim for 85–90 seconds. Confirm the portal's limit. Record the 0.4.0 app on your Redmi. Turn on airplane mode and switch off Wi-Fi. Test media volume, your screen recorder's internal audio and the local voice in **Access → Test voice**. If you use TalkBack for the recording, caption its actual speech and leave space between it and your narration.

| Time | Show on your phone | Suggested voice-over |
|---|---|---|
| 0:00–0:12 | Start on PlotBack Lab home. Open **Experiments**. | “In one Grade 7 pendulum lesson, a teacher sounds a cue for every swing so a blind student can count twenty. PlotBack Lab puts reading and graphing controls in the student's hands.” |
| 0:12–0:34 | **Pendulum lab → It takes longer → Start simulation**. Pause after a few swings, resume and tap **Plot a point**. Keep the simulation label visible. | “This pendulum is simulated. A pause keeps the full practice swings and the student can resume. The app gives me the length and period. I enter my own graph point.” |
| 0:34–0:54 | **All labs → Light lab**. Save room light, select **Lower**, then shade the sensor and save the second reading. Use **Save in 3 seconds** if helpful. Tap **Hear comparison**. | “Here is a live measurement on this phone. I save a reading, predict lower light, then shade the sensor. I can hear the measured change in lux.” **Leave a gap for the actual reading.** |
| 0:54–1:18 | Cut to **Data Lab → Review graph** after entering the three fictional points. Tap **Play graph tones**. Edit July from 80 to 8, save, then **Review graph → Undo last save**. Caption the time cut. | “This fictional rainfall table teaches the same workflow. The higher tone means more rain. Suppose I drop a zero when I enter July. I can hear the value, fix it or undo the edit.” **Allow the three tones to play without narration.** |
| 1:18–1:29 | **Answer question → July → Lock answer → Reveal solution**. Show the worked result. | “I commit my answer before the explanation appears. Next we will measure whether real-camera recovery helps students finish the experiment with fewer cues.” |

If the Light Lab gives no usable reading, use Angle Lab with two stable angles or keep the simulated and fictional portions. Call a result live only after you see an actual sensor response. Keep the light comparison continuous and read the value the device produces.

## Submission copy

**Short description.** PlotBack Lab is an offline Android lab for blind and low-vision students. It combines spoken values, editable graphs and audio feedback so students can measure, correct their work and commit a prediction before seeing the explanation. The prototype demonstrates a simulated pendulum, live phone sensor tools and a rainfall lesson with fictional data. Camera timing is experimental.

**Phone advantage.** A rear camera and frame timestamps support motion timing. Light and gravity sensors supply live observations. Android speech, TalkBack and graph tones give students multiple ways to inspect the same value. Bundled ML Kit OCR reads printed lab sheets on the phone.

**Adoption hypothesis.** Keep the core student app free. Test sponsored setup kits and accessible teacher guides with inclusive schools. Explore Samagra Shiksha and CSR support after a pilot measures setup time, assistance, retries and completed experiments.

## After shortlisting

| Phase | Proposed work | How to judge it |
|---|---|---|
| Prototype | Keep confirmed full swings in a live practice run when the camera view is blocked. Exclude the interrupted swing and resume from a fresh, trusted crossing. Keep the uninterrupted timed challenge as a separate measurement. Log pause and recovery events. | Film a physical obstruction and recovery, then compare completed cycles and time with an independent reference. Verify a predicted hidden length with a ruler. |
| Prototype | Trial MediaPipe Hand Landmarker alongside CameraX. Flag a hand only when it interferes with the bob or its path. Keep geometric checks for objects such as cards. Compare CPU and GPU on the same workload. | Count missed obstructions and false pauses and measure time to warning. Compare against the current tracker under identical conditions. |
| Prototype | Bench-test offline Qwen2.5-0.5B-Instruct in Q4_K_M GGUF via llama.cpp. Use GBNF to select a permitted action and record ID. Kotlin validates the request and reads facts from the session. Unrevealed answers stay out of context. | Check response latency, peak memory, correct references and answer leaks against a menu baseline. Evaluate offline speech input separately. |
| Final | Evaluate a compatible model on the event phone through Qualcomm QNN or LiteRT where supported. Measure actual delegated operations, latency, heat and battery. | Report the device, runtime and execution backend. Check accuracy and reliability on the same trials before selecting a backend. |
| Final and after | Test the full flow with blind and low-vision learners and teachers. Add guided lab sheets, teacher packs and additional CBSE-aligned activities based on observed needs. | Track setup help, cues, errors, retries and completion with informed consent. Assess classroom fit before claiming impact or partnerships. |

The current prototype uses deterministic camera tracking and bundled printed-English OCR. It restarts interrupted live camera attempts. The earlier v0.3.0 rendered video is a rehearsal reference. The user-recorded v0.4.0 footage should report any observed phone or TalkBack results separately from automated test evidence.
