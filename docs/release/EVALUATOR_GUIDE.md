# Evaluate PlotBack Lab

**Android test status.** The team reports all implemented workflows working on real phones, including bilingual recognition and Bluetooth Duo. See the [phone test report](PHYSICAL_DEVICE_CHECKLIST.md) for the finale check on iQOO 16.

**[Watch the team demo on YouTube](https://www.youtube.com/watch?v=f_sqoc3b0zc)** · [Check the final APK](VERIFICATION.md#identify-your-apk)

A blind or low-vision learner predicts a result, hears a series of readings, challenges a suggestion and defends a conclusion. The phone keeps the source, first decision and revision together so a teacher can review the reasoning. Start with supplied data, then try a physical reading. The time windows below are presentation cues. Learners control the pace.

[Hear trial A](../media/trial-a.wav?raw=true) · [Download the offline exercise](../media/pendulum.html?raw=true) · [Instructions](../media/)

## 60 seconds · Hear the problem

Download [Evidence Lab](../media/evidence-lab.html?raw=true) and open the saved HTML file. Select **Start the investigation → Play all**. Enter a prediction, choose **Keep**, then **Reveal the source**. The counter stopped. Select **Repeat**, give a reason and choose **Check my decision**. The revised graph leaves a gap. The original 1.91 s remains available. An average cannot restore a missing count.

## Three minutes · Change one fact

Answer the viva and review the record. Check the confirmation box, save and choose **Same numbers, different source**. The independent count now supports **Keep**. Compare the original and revised traces under **Explore & compare**. Use **Experiments → Current · units** to distinguish 30 mA from 30 A. In **Teacher replay**, preview the sections you want to share before exporting. You can also open a [practice Passport](../classroom/example.json).

For the graph itself, download [PlotProof](../../experiments/plotproof/index.html?raw=true). Try the [misplaced-point challenge](../../experiments/plotproof/README.md), correct 2.4 m to 2.1 m and verify the exported PNG. The companions use separate file formats. [View browser screenshots](../media/lab/).

## Ten minutes · Inspect the engineering

1. Open **What changed?** and compare the model with the measurements. Inspect [45 original recordings and derived timings](../research/science/) and the [error table](../research/science/RESULTS.md). Mean absolute discrepancy changes from 39.50 ms to 12.68 ms with amplitude included.
2. Compare [decision baselines](../../benchmarks/evidence/) with and without witness data. Try **Access settings & typed commands** and **Duo fault replay**. Drop an acknowledgement and inspect the retained record.
3. Test **School costs** with your own assumptions. Review [Android checks](VERIFICATION.md), [PlotProof tests](../../experiments/plotproof/VALIDATION.md) and [browser test scope](../research/VALIDATION_REPORT.md). From the repository root with Node 24, Python 3.12, Playwright and system Chrome or Chromium installed, run `python3 -B tools/verify_evidence_lab.py`.

These browser companions are separate from the submitted APK. The following walkthrough covers Android.

## Prepare the phone

- **Android 8.0 or later.** [Check the APK and signature](VERIFICATION.md). Choose Bilingual for packaged English and Hindi commands, particularly on Android 8–11. Standard uses a compatible Android 12+ on-device recognition service. Both include both interfaces.
- Finish onboarding. For speech, install the required offline Android text-to-speech voices in advance, turn Quiet mode off and set media volume. **Accessibility → Check this phone** lists detected capabilities without activating them. Turn on airplane mode and disable Wi-Fi.
- No account, equipment or runtime permission is needed for touch practice. Allow the microphone for hands-free commands or pitch capture, camera for live tracking, worksheet scans or the optical switch, and nearby-device access for paired Bluetooth on Android 12+. The system file picker controls export.

## Try the first minute

| Cue | Action | Expected result |
|---|---|---|
| 0–15 s | Show **Start the challenge → Try two pitches → Continue to prediction**. Ask whether a high note proves a mistake. | **Practice examples only** appears. Rehearsal is ungraded. The length changes from 0.5 m to 1 m. |
| 15–30 s | Enter **2.1** seconds and select **Record my prediction → Play A from here**. Choose A3 and **Commit observations**. | The three periods are 1.42, 1.45 and 1.91 seconds. The third pitch rises. The observation remains open to investigation. |
| 30–45 s | Choose **Keep → Commit and inspect source → Read evidence**. | The stated calculation, 19.1 ÷ 10, is correct. A rule suggests averaging the first two periods. The source reveals that the swing counter stopped. |
| 45–60 s | Choose **Repeat → The count is uncertain → Commit reasoning**. | The elapsed time alone cannot establish the period. A3 is preserved, marked as a gap and excluded from the mean. A replacement of 1.435 s would invent a measurement. |

## Hindi walkthrough

**क्या आप तीसरा माप रखेंगे?** पहले दो सुर लगभग एक जैसे हैं। तीसरा सुर ऊँचा है। इसका मतलब है कि एक दोलन में ज़्यादा समय लगा। माप पर निर्णय लेने से पहले गिनती जाँचें।

1. **हिन्दी → चुनौती शुरू करें → दो सुर सुनें → पूर्वानुमान पर जाएँ** चुनें।
2. बी के लिए अपना अनुमान सेकंड में लिखें। **मेरा अनुमान दर्ज करें → यहाँ से ए सुनें** चुनें। फिर **A3 → अवलोकन दर्ज करें** चुनें।
3. **रखें → निर्णय दें और स्रोत देखें → प्रमाण सुनें** चुनें। घड़ी में 19.1 सेकंड दर्ज हैं, लेकिन दोलन गिनने वाला यंत्र रुक गया था।
4. **दोहराएँ → गिनती अनिश्चित है → तर्क दर्ज करें** चुनें। मूल माप रिकॉर्ड में रहता है। ग्राफ़ में उसकी जगह खाली रहती है।

[Hindi screen with larger text](frames/home-hindi-large.png) · [Hindi voice commands](VOICE_COVERAGE.md)

## Finish the investigation in the extended demonstration

1. **Compare.** For this example choose **Controls held → Compare trials**. B contains 2.00, 2.03 and 2.01 s. Use **Hear prediction**, **Hear observation**, **Compare both**, **Locate the difference** and **Explain the difference**. The prediction and B mean share a scale. Expect about 2.0133 s and an absolute difference of about 0.0867 s. The small-angle theoretical period at 1 m is about 2.006 s. It is a separate estimate.
2. **Inspect.** Try **Jump to gap at point 3**. The missing A partner prevents a numerical pair comparison there. **Explain my findings** leads to a verdict and conclusion. Choose **Supports** and write “B took longer in these runs. I would time A again with an independent counter.” A different conclusion can also be saved. Add uncertainty, viva or next-experiment notes as desired.
3. **Transfer.** Choose **Save conclusion**. In the new case the swing count is verified and the elapsed seconds are twice that count. Choose **Keep → Save report and review**. The period is 2 s. The count varies across records.
4. **Teacher review.** In **Teacher replay**, use **Hear summary**, **Jump to evidence or reasoning**, **Read section** and **Next section**. Check the original Keep, the revision to Repeat, the learner’s reason, conclusion and next test. **Export selected (0)** starts disabled. Include one section, preview the selection and cancel the file picker if no copy is needed. Reopen via **Science investigations and replay**. The saved report remains, with no sections preselected.

## Reproduce a recovery or counterexample

| Try | Expect |
|---|---|
| Type **1.87** at prediction. Choose **Back to investigations → Close challenge → Resume investigation**. | The same unfinished prediction reopens. Starting another practical creates a separate record. |
| Under **Science investigations and replay → More evidence puzzles**, choose the case with A3 at 1.91 s and a matching copy. | An independent count verifies ten swings. Keep the unusual reading and investigate conditions. Reject the suggestion to replace it. |
| Choose the 120 lux source and 102 lux copy. | A fresh, valid source supports **Correct** to 120 lux. The original copy is still evidence. |
| Deny the microphone prompt. | The touch path remains available. Use visible options, system accessibility controls and **Where am I?** for orientation. |

## Other short checks

- **Real input.** Check for a light sensor. Open **Measure light → Start measuring**. Wait for a fresh lux reading and use **Save reading**. Shade the sensor with a card, wait for a new reading and save again. Expect a lower value under effective shading. Record actual values and lighting conditions. A stale signal needs a new sample. If the sensor is absent, use **Measure an angle** on a steady surface and then a tilted support. Neither path requires camera access.
- **Circuit.** **Virtual STEM → Build a circuit → Predict the current**. Enter “0.03 A because 6 / 200”, then **Lock prediction and explore**. The open path reads 0 A. Select **Switch 3 · Open → Close switch**. Expect 0.03 A. **Record this result**, add an explanation and review it. Reopen **Studio → Saved work** to check the captured result. This is a simulation.
- **Hindi and accessibility.** Choose **हिन्दी → चुनौती शुरू करें**. Check the practice label, headings and localized actions with TalkBack. Try high contrast, larger text, speech, tones and vibration. Verify the same three numbers by point navigation. A missing offline voice should leave text and controls available. Printed worksheet content retains its source language.
- **Foreground voice.** Tap **Hands-free**, grant access, wait for Listening and say “Start practice”. Ask “What can I say?” and “Where am I?”. Expect contextual options and orientation. Follow the [command sequence](VOICE_COVERAGE.md) for the rest of the investigation. Speak only after playback ends.

When demonstrating the app, let the learner explain why the answer changed. Keep practice data clearly labelled and show live measurements separately with their units. The [evidence index](TECHNICAL_EVIDENCE.md) links [the screen test](../../app/src/test/java/org/plotback/lab/science/ScienceScreenTest.kt), [science rules](../../app/src/main/java/org/plotback/lab/science/Journal.kt) and other checks. [Phone validation](PHYSICAL_DEVICE_CHECKLIST.md) covers live timing, speech, pairing and accessibility.
