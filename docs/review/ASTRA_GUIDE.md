# Astra phone guide

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

## Choose the APK

The standard APK uses [Android on-device recognition](https://developer.android.com/reference/android/speech/SpeechRecognizer#createOnDeviceSpeechRecognizer(android.content.Context)) on supported Android 12+ phones. The larger English APK adds a limited offline English command recognizer for earlier versions and phones reporting no on-device engine. Hindi commands and dictating exam answers require Android's installed offline language support. Both builds keep touch controls.

For the Redmi K20 Pro, connect an authorized phone and run `adb -d shell getprop ro.build.version.release`. If an existing install uses a different signing key, keep it installed and rebuild from the branch with the original local debug key. Uninstalling can destroy private work. For MIUI copy installation, run `adb -d push PlotBack-Astra-English.apk /sdcard/Download/PlotBackLab.apk` and choose **Update** in File Manager. These are development builds.

## Hands-free controls

Finish onboarding, choose the language and check that an offline voice works in Accessibility. Turn Quiet mode off. On Home tap **Hands-free** and allow microphone access. Speak after the prompt finishes. Say one command per turn. Activation ends on app pause, two misses, permission loss or the 30-turn limit. Tap the activation control again to restart. Stop audio by touch during playback. Listening pauses during speech and graph audio, so a spoken interruption cannot cut off a long prompt.

The following examples depend on the active screen. Use **Help** to hear choices or the enabled action names. Exact labels are also usable with native speech. The optional recognizer uses the [English command vocabulary](../../app/src/vosk/assets/commands.txt), with numbers through twenty. It cannot dictate arbitrary notes.

| Task | English | हिन्दी |
|---|---|---|
| Orientation | Where am I? · Help · List options · Repeat · Read instructions | मैं कहाँ हूँ · मदद · विकल्प बताओ · दोहराएँ · निर्देश पढ़ें |
| Movement | Back · Home · Settings · Next · Previous | वापस · होम · सेटिंग खोलें · अगला · पिछला |
| Library | Open experiments · Open pendulum · Open pitch · Open light · Open angle | प्रयोग खोलें · लोलक खोलें · पिच खोलें · प्रकाश खोलें · कोण खोलें |
| Practice | Open examination · Start practice · Option one · Select the second option | परीक्षा खोलें · अभ्यास शुरू करें · विकल्प एक · दूसरा विकल्प चुनें |
| Draft | Read my answer · Change answer · Confirm · Review | मेरा उत्तर पढ़ें · उत्तर बदलें · पुष्टि करें · समीक्षा |
| Measurement | Read current value · Save reading · Repeat measurement · Pause · Resume | मान पढ़ें · माप सहेजें · माप दोहराएँ · रोकें · जारी रखें |
| Graph | Read graph · Next point · Previous point · Highest point · Lowest point | ग्राफ़ पढ़ें · अगला बिंदु · पिछला बिंदु · सबसे ऊँचा बिंदु · सबसे नीचा बिंदु |
| Other screens | Open activities · Open worksheet · Open Duo · Open evidence · Open saved | गतिविधि खोलें · कार्यपत्रक खोलें · डुओ खोलें · साक्ष्य खोलें · सहेजा काम खोलें |
| Playback | Speak slower · Stop speaking · Stop listening | धीरे बोलें · बोलना बंद करें · सुनना बंद करें |

Use the library first if a destination is absent on Home. Graph extrema in the existing explorer require expanding Graph tools. Repeat measurement starts a new measuring turn where that control exists. It never fabricates a sample. Open saved requires one unambiguous saved entry. Use the full title or numbered action with several entries. Some dialogs, typed edits and permissions require touch. When prompted for a sensitive operation, say Confirm or Cancel. Submission always requires the on-screen action and dialog.

## English and Hindi acceptance runs

1. In airplane mode, try the following pitch route after activation. **Open experiments → Open pitch → Start practice**. Listen for the 440 Hz reference followed by the test tone. Answer **Higher**, **Lower** or **The same**. Say **Review**, check the reported frequency and score, then **Home → Stop listening**. Verify the count increases once.
2. Switch language and repeat with **प्रयोग खोलें → पिच खोलें → अभ्यास शुरू करें → ऊँचा / नीचा / समान → समीक्षा → होम → सुनना बंद करें**. Try विकल्प २ on a choice screen. Check both a phone with the Hindi pack and one without. Record unsupported language behavior.
3. Start exam practice, select a choice, hear the draft, confirm and review. Dictate “home” or “next” as a spoken answer and check it stays a draft. Attempt spoken submission, including by option number. Verify the assessment remains unsubmitted and no help panel or answer key appears. Only submit disposable test answers by touch.
4. Deny or revoke permission, rotate, background during capture, leave two turns silent and interrupt playback with a call. Confirm that the microphone stops, obsolete actions do not run and touch remains accessible. Check Touch cues → Rehearse touch patterns and the new text settings. Follow [the full TalkBack checklist](TALKBACK_CHECKLIST.md) at 130%, 150% and 200% in both orientations.

## Paper and data

In Lab sheet checklist, scan or type the lines below. Alternatively build a table with the keyboard-free controls. Check each line against the paper before selecting a candidate table.

```text
Time(s),Height(cm)
0,0
2,-1.5
5,?
8,4
10,4
```

Select X time and Y height. Listen to the table before confirming. Check that 0 is voiced, the missing observation interrupts the line and the maximum lists two points. Pin and compare known observations. Edit 4 to 40, compare with the confirmed source and undo. Save, reopen under Saved work, export CSV and inspect both original and corrected lines. Try a bad OCR digit, two tables and swapping the axes. An unknown X must block the plot.

Try **Ask about this experiment** in Pendulum and search for “लोलक का आवर्तकाल का सूत्र क्या है”. Check the source and related questions. Try an unrelated topic and expect refusal. In Light, try “रीडिंग १ और २ में कितना अंतर है” after saving two real samples.

## Physical Duo checks

Use disposable records. Record both device models, OS versions, language, sensor availability, observations and failures. No physical steps in this guide have been certified.

1. Install the same build on both phones. Enable Bluetooth in airplane mode, pair through Android settings and grant Nearby Devices if prompted. Choose A as controller and B as measurement station. B waits for the learner. On A choose B, then verify and explicitly allow A on B. Verify the reported identity before sharing.
2. Run [the camera procedure](DUO_TEST_SCRIPT.md). Check left/right after rotation, change distance, add a second dark object, obscure the bob and check progress on A. Compare uninterrupted full periods with an independent stopwatch. Cancel mid-run and disconnect mid-run. Check the rejected run is never silently restored.
3. With the camera idle, keep A stationary in reference room light. On B select **Share light readings**. Keep both sensors uncovered. On A capture both baselines. After both screens advance, shade only B. Capture the changed condition on A. Check each percentage against its own baseline. Read the caveat, save on A and reopen from Saved work. A change is compatible with several explanations.
4. Repeat with no sensor, a stale event, unchanged light, a zero baseline or a disconnected phone. Expect unavailable, timeout or an inconclusive percentage as appropriate. End the comparison, reconnect and start a fresh invitation. A phone that lacks this extension cannot complete the comparison. No frames should cross the link.
