# A pendulum by ear

The [team demonstration on YouTube](https://www.youtube.com/watch?v=f_sqoc3b0zc) is a separate recording. This transcript covers the short practice example below.

[Watch the 35-second preview with English captions](pendulum.mp4?raw=true) · [Hear the three tones only](trial-a.wav?raw=true) · [Open the Android walkthrough](../release/EVALUATOR_GUIDE.md)

If GitHub downloads the media, open the file in a local player. The MP4 includes a selectable English subtitle track. This narrated example uses practice data and [Android UI test renders](../release/frames/). It illustrates two separate cases. The final case is under **Science investigations and replay → More evidence puzzles**.

## Descriptive transcript

| Time | Narration and sound | What changes on screen |
|---|---|---|
| 0:00 | In PlotBack Lab, you can hear a pendulum graph. A higher note means a longer swing. | Trial A contains periods of 1.42, 1.45 and 1.91 seconds per swing. |
| 0:06 | Two similar tones, then a higher one. | Each bar lights up in order for one second. |
| 0:09 | Which reading would you check? | The third bar stays highlighted. |
| 0:11 | The third. 19.1 seconds for ten swings gives 1.91 seconds per swing. | The calculation appears beside the graph. |
| 0:18 | But the counter stopped. How many swings actually happened? | The source check contradicts the recorded count. A rule suggests averaging the other two readings. |
| 0:22 | Repeat the trial. Leave a gap in the graph, and keep the original reading. | The third bar becomes an outline labelled Gap. Teacher replay preserves the original decision and the revision. |
| 0:28 | An independent counter confirms ten swings in the next case. Same high note. This time, keep it. | A separate puzzle restores the third bar. All three readings now have a valid count. |

## Where the sound comes from

The [practice journal](../../app/src/main/java/org/plotback/lab/science/Journal.kt) supplies trial A. At **Play A from here**, [the investigation screen](../../app/src/main/java/org/plotback/lab/science/ScienceLab.kt) passes A alone to [Comparison](../../app/src/main/java/org/plotback/lab/science/Experiment.kt). The [scale](../../app/src/main/java/org/plotback/lab/domain/Series.kt) therefore spans 0 to 1.91 seconds. Pitch in hertz is `330 + 330 × period / 1.91`.

The WAV uses the app’s [toneSamples](../../app/src/main/java/org/plotback/lab/Feedback.kt) function with **Slow tones** enabled. It plays 575.34, 580.52 and 660.00 Hz in 24 kHz mono PCM. Each note sounds for 0.8 seconds followed by 0.2 seconds of silence. This is a mapping of recorded values to sound. A pendulum’s mechanical frequency is a different quantity.

The preview combines the WAV, an explanatory chart, the [graph](../release/frames/challenge-graph.png), [source](../release/frames/challenge-evidence.png) and [teacher replay](../release/frames/challenge-summary.png) renders, and synthetic English narration from FFmpeg’s Flite voice `slt`. The voice is external to the Android app. The preview does not measure phone audio, accessibility or learner performance.
