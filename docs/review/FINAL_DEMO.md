# How to record PlotBack Lab 0.6.0

> Historical snapshot · 2026-12-13. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

**Smart Education · private rehearsal · 13 December 2026 IST**

The question is whether a learner can hear one changed point, locate it, verify the source and decide how to fix the plot. The second proof is a change a reviewer makes to a real phone measurement. Keep the featured graph, input and solution from the same run.

## Before filming

1. Verify version 0.6.0 (6) and the local APK hash on the device you will film. Force-stop, enable airplane mode, switch off Wi-Fi and relaunch. Check **Accessibility → Test voice** and **Test tones**. Record a short sample and listen back to confirm the actual app audio is captured. Avoid notifications, names and private material.
2. Run the [phone protocol](CHECKLIST.md#phone-protocol). Use the example route until the scan passes on the same phone. If Light fails, try Angle. If neither works, label the pendulum as simulated practice and report the live proof as pending.
3. Confirm the actual portal fields, duration, team appearance, file limits, link access and permitted format. The 89-second plan below is an internal target. Keep captions in sync, announce cuts, use normal playback speed and preserve a continuous shot of the live change. Obtain permission before filming another person.

## Recommended take until camera validation

| Seconds | Phone action and caption | Spoken or live sound |
|---|---|---|
| 0–7 | Show offline state. Open **Measure light** or **All experiments → Measure an angle**. Caption the actual tool and unit. | “Can a student collect a reading and catch a missing zero without someone else reading the graph?” |
| 7–23 | **Save reading**. Predict the next change. **Save in 3 seconds**. Shade the sensor or tilt the phone before expiry. **Hear comparison**. Keep the hand and phone visible where possible. | “You choose how to change the phone’s reading.” Let the actual response play. Caption the measured numbers, including a tie. |
| 23–36 | **Home → Explore a data table → Use example table → Start plotting**. Show June 45, July 80, August 65 mm. **Save June → Plot July → Save July → Plot August → Save August → Review graph**. Caption “Fictional rainfall · typing omitted” for any cut. | “I entered each point. The table stays separate so I can check it later.” |
| 36–50 | **Previous point** selects July. **Play graph**. **Edit value**, replace 80 with 8, **Save July → Review graph → Play graph**. Caption “July 80 → 8 mm · same scale”. | Leave both tone sequences clear. “Which note moved?” |
| 50–64 | **Compare with source → Undo last save → Play graph**. Caption the observed difference and restoration. | Let the phone say 80, 8 and 72 millimetres lower. “I choose whether to change it.” |
| 64–77 | **Answer question → July → Lock answer**. Hold on the locked screen. **Reveal solution**. | “I decide first. Now I can check my answer and whether I copied the data accurately.” |
| 77–89 | **Revisit graph**. Caption “Next test · cues, retries and corrections”. | “We’ll ask blind and low-vision learners and teachers to try the same practical and measure how much help it takes.” |

If the recording is too long, shorten narration and cuts around typing. Keep the two audio sequences, the learner’s decision and the real sensor change.

## Alternate take after real OCR passes

Open [table.html](table.html) offline on the existing laptop. Edit a number directly and click outside it. Frame only the three black rows. For this take reset the sheet to **June 90 mm, July 45 mm, August 65 mm**. No headings. Keep all text away from the image edges. Two matching views can still share an error.

| Seconds | Picture and caption | Sound |
|---|---|---|
| 0–8 | Phone offline and the teacher’s table. | “A missing zero can change the story of a graph. Can we hear where it happened?” |
| 8–25 | **Explore a data table → Scan a table → Allow camera** if needed. **Start camera → Capture first view**. Reposition slightly. **Start second view → Capture second view**. **Read these values → Show recognized lines → Use this table** only after checking. Caption cuts and actual scan time. | “The phone recognizes print offline. I check each row before I use it.” Pause for the readback. |
| 25–44 | Plot 90, 45, 65. Label omitted typing. **Review graph** and press **Previous point** twice. **Play graph → Edit value**. Replace June 90 with 9. **Save June → Review graph → Play graph**. | Play both sequences uninterrupted. Caption “Only June changes · 90 → 9 mm”. |
| 44–60 | **Compare with source → Undo last save**. Show 90 restored. | Let the phone say the two numbers and difference of 81 millimetres. “I can check my entry and undo it.” |
| 60–70 | **Answer question → June → Lock answer → Reveal solution**. | “August led on the mistaken plot. June leads in the teacher’s table.” Say this only after reveal. |
| 70–84 | **Home → Measure light**, or use Angle. Save, predict, change and use **Hear comparison** in one continuous shot. | Keep the live voice and actual units. Never substitute example data. |
| 84–89 | Hold the measurement. | “Next we’ll measure how many prompts each task takes.” |

If the views disagree, preserve the old work and retry or use **Start over**. If reliability remains uncertain, film the first route from the beginning and identify the example. For a reviewer’s different table, use its actual numbers and choose **Tie for highest** when appropriate. Never preselect a winner.

## Optional live camera practice after a verified run

With the phone supported and offline, open **Motion tracker → Camera practice**. Choose three swings. Start only after the resting bob is recognized. Block the view after a full confirmed swing. Keep the phone and apparatus in frame so the retained count is visible. Remove the obstruction, let the bob rest, then resume counting. Show the completed count and one interruption. A stopwatch comparison uses **Timed run** from a fresh, uninterrupted attempt. Keep this take separate from the simulated pendulum lesson and omit it if the setup is unreliable.

## Questions from judges

- **Why this app?** A student can collect a measurement, inspect any point with units and compare an edit against its source. Ask a reviewer to change the tilt, light or table and verify the new values.
- **What uses AI?** Bundled ML Kit recognizes printed Latin text on the phone. Parsing, two-view agreement, scoring, graph tones and swing timing are deterministic. Show an actual failure and recovery. The execution backend is unknown.
- **Who might adopt it?** Blind and low-vision learners and inclusive science teachers are the intended users. School inclusion budgets and sponsored teacher training are hypotheses. Measure setup time, cues, corrections, retries and willingness to repeat before making impact or adoption claims. No educator commitment is recorded.

[Rendered rehearsal](DEMO.md) and [captions](demo.vtt) describe synthetic narration and rendered screens. The [0.4.0 pitch](PlotBack-Lab-Pitch-v0.4.0.pdf) is historical. Recheck every claim against the [current evidence](CHECKLIST.md).
