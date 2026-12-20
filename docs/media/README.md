# A pendulum by ear

[Watch the team demo on YouTube](https://www.youtube.com/watch?v=f_sqoc3b0zc) · [Download the exercise](pendulum.html?raw=true) · [Hear the graph](trial-a.wav?raw=true) · [Android walkthrough](../release/EVALUATOR_GUIDE.md)

Open `pendulum.html` in a browser. If GitHub shows the source, choose **Download raw file**. The exercise is a standalone adaptation of two Android practice cases. It runs offline in English or Hindi and keeps answers in memory until you restart or reload. It does not use a microphone, camera or sensors.

1. Choose **Play all three**, or select a bar to hear just that point. Two similar tones are followed by a higher one. The values are 1.42, 1.45 and 1.91 seconds per swing.
2. Make a decision before the counter log is revealed. Write a reason if you like. Use **Tab** to move between controls and **Enter** or **Space** to activate a button.
3. Judge the same number with a different source. **Teacher replay** shows both decisions and your own explanation. Use **Start again** before handing the device to someone else.

**हिन्दी में अभ्यास** — फ़ाइल खोलें और **हिन्दी** चुनें। **तीनों सुर सुनें**, अपना निर्णय दें और गिनती का रिकॉर्ड जाँचें। दूसरे उदाहरण के बाद अपने दोनों निर्णयों की समीक्षा करें। किसी और को फ़ोन देने से पहले **फिर से शुरू करें** चुनें।

## Where the sound comes from

The [practice journal](../../app/src/main/java/org/plotback/lab/science/Journal.kt) supplies trial A. At **Play A from here**, [the investigation screen](../../app/src/main/java/org/plotback/lab/science/ScienceLab.kt) passes A alone to [Comparison](../../app/src/main/java/org/plotback/lab/science/Experiment.kt). The [scale](../../app/src/main/java/org/plotback/lab/domain/Series.kt) therefore spans 0 to 1.91 seconds. Pitch in hertz is `330 + 330 × period / 1.91`.

The WAV uses the app’s [toneSamples](../../app/src/main/java/org/plotback/lab/Feedback.kt) function with **Slow tones** enabled. It plays 575.34, 580.52 and 660.00 Hz in 24 kHz mono PCM. Each note sounds for 0.8 seconds followed by 0.2 seconds of silence. This is a mapping of recorded values to sound. A pendulum’s mechanical frequency is a different quantity.

## Check the exercise

From the repository root, run `python3 tools/demo/check_pendulum.py` with Python Playwright and Chromium installed. The [browser test](../../tools/demo/check_pendulum.py) loads the document in memory with networking disabled, compares the audio samples against the WAV and checks all 27 decision paths in both languages. It exercises keyboard input, text preservation, language switching and restarting at desktop and narrow widths. Use the [phone trial sheet](../release/PHONE_TRIAL.md) to record an actual Android session separately.
