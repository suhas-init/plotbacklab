# PlotBack Lab

**Android 0.6.0 (6) · Smart Education · pre-shortlist**
Can you catch a dropped zero by ear? Plot three months of rain, change July from 80 to 8 mm, compare with the untouched source and undo. Only the middle tone should move. Decide which month leads in the source table, lock your answer and reveal the explanation.

[Phone recording guide](docs/review/FINAL_DEMO.md) · [Build evidence and phone checks](docs/review/CHECKLIST.md) · [Three-phase release plan](docs/review/RELEASE_PLAN.md) · [Editable practice sheet](docs/review/table.html)

## On the phone

- **Measure light** in lux or **Measure an angle** from face up. Angle requires five consistent samples. Save a reference, predict, change the light or tilt and save again. **Save in 3 seconds** leaves both hands free. Keep up to 12 readings per sensor. **Explore readings** selects an earlier point without changing it. **Continue** on Home resumes saved work with measurement paused.
- **Explore a data table** opens a fictional example. **Scan a table** is experimental. Use the bundled English text recognizer on three printed lines. Check two captures against the original before importing. A tie is a possible answer. **Adjust without keyboard** includes step size, add, subtract, zero and reset.
- **Read a lab sheet** steps through printed English by line. Check numbers and equations against an accessible original. **Use in Data Lab** appears for a supported table. A fresh second view is still required.
- **All experiments** also offers **Pendulum lab** for three simulated lengths, editable coordinates and a locked prediction. Practice keeps complete swings on pause. An interrupted timed run needs ten fresh cycles. **Pitch lab** plays absolute frequencies from 220 to 880 Hz. Start with low media volume. **Motion tracker** is experimental. Support the phone side-on to a dark bob against a bright wall. Use three or ten complete swings. Camera practice keeps confirmed swings after a break and waits for a fresh calibration. Timed runs restart from zero after a break. Check timing against an independent timer.

**Accessibility** offers System, Paper, Night, High contrast, Reduce motion, Quiet mode, touch cues, slower speech and tones, voice pitch, optional first graph playback, a TalkBack controls check and a confirmed clear of all session data. **Read this step** reports the current record or action. App speech needs an installed offline English voice. **Stop audio** controls app playback. At high zoom or on a short display, navigation scrolls and Stop stays available during playback.

Only preferences persist. Session work survives rotation and can be lost if Android terminates the process. Leaving the reader clears its captured text. A confirmed table keeps the three values in session memory. No photos are saved. The camera is optional. No account or network permission is needed for the lesson.

## Linux build and install

Use the tested commit from the handoff in a detached worktree. The feature branch is `codex/plotback-accessible-demo-0-5`. Check your revision with `git rev-parse HEAD`. Keep the original Linux account and Android debug key for updates.

For a first checkout only, with access to the private repository, use `git clone --branch codex/plotback-accessible-demo-0-5 git@github.com:suhas-init/plotbacklab.git` while the branch exists. On x86-64 Linux have Git, curl, tar, gzip, unzip and coreutils available. The first build can need Internet access for tools and dependencies. From the checkout run one of the following.

| Command | Result |
|---|---|
| `./phone.sh --build-only` | Verify the signed debug APK and print its SHA-256. Output is `app/build/outputs/apk/debug/app-debug.apk`. |
| `./phone.sh` | Build locally, verify, update with ADB and launch on one authorized USB phone running Android 8 or newer. |
| `./phone.sh --copy` | MIUI fallback. Open **File Manager → Downloads → PlotBackLab.apk → Update** on the phone. |

Enable USB debugging and authorize this computer on the phone. Copying cannot fix a signing mismatch. Keep the installed app and locate the original key locally. Never send a key. The local APK hash can differ from the cloud build.

## Verification

The installer looks for JDK 21 and Android SDK 36, then uses the user cache for missing tools. For a separate shell, use the actual JDK and SDK selected by the installer. If it downloaded both, their locations are `${XDG_CACHE_HOME:-$HOME/.cache}/plotbacklab/temurin-21.0.13.1` and `${XDG_CACHE_HOME:-$HOME/.cache}/plotbacklab/android-sdk`. Set `JAVA_HOME` and `ANDROID_HOME` accordingly. JVM output targets 17. The checked-in wrapper pins Gradle 8.13.

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:testDebugUnitTest -PdemoFrames="$PWD/build/review" --tests org.plotback.lab.ReviewScreens
```

The second command runs opt-in screenshot and layout checks with test fixtures. Save standard test reports first because the second run replaces them. These are Robolectric checks. See the [phone protocol](docs/review/CHECKLIST.md#phone-protocol) for physical validation.

GitHub Actions uses the same checks. Automatic hosted runs use the `PLOTBACK_CI_ENABLED` repository variable. Check your included minutes and budget before enabling it.

## Private rehearsal

`./phone.sh --video` generates `build/demo/PlotBack-Lab-0.6.0.mp4`, `DEMO.md` and `demo.vtt`. The optional renderer needs Python 3, Inkscape, Open Sans and FFmpeg with flite and libx264. It uses Android API 35 Robolectric renders, synthetic narration and three PCM sequences from the app. The animation is sampled and retimed. Record real measurements separately. Keep builds, videos, keys and private inputs out of Git.

## License

Original project code is licensed under [Apache 2.0](LICENSE). Dependencies and third-party materials retain their respective terms.
