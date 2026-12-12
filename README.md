# PlotBack Lab

PlotBack Lab 0.2.0 is an offline Android science lab with six activities.

- **Light lab** compares ambient light in lux. Save one reading, predict the next, shade the sensor and hear how the value changes.
- **Angle lab** measures tilt from screen face up. Hold still for five consistent samples. Both sensor labs offer a three-second timer, spoken comparisons, a point list, undo and graph tones. Higher tones mean larger values within the current graph. Each lab holds up to 12 readings in memory during this session.
- **Pitch lab** plays five frequencies from 220 to 880 Hz. Try the two-tone listening challenge at low media volume.
- **Print reader** recognizes printed English on this phone using a bundled model. Listen to the page or step through individual lines. Check numbers and equations against the original. Leaving the reader clears the scan.
- **Pendulum lab** uses simulated motion. Plot your own points, hear the graph, lock a prediction and review the result.
- **Motion tracker** is an experimental camera timer for three swings. Use a supported phone, one dark bob and a plain bright background. A lost target or interrupted signal ends the take. Compare timing with a stopwatch before relying on it.

Open **Access** for contrast, reduced motion, slower speech, touch cues, simulation counts and a voice test. These choices persist across launches. Speech needs an installed offline English voice. TalkBack can also read controls and values. Only the reader and tracker need camera permission. The app does not save photos or request Internet access.

## First install from Linux

Use a GitHub account with SSH access to this private repository. On x86-64 Linux, have Git, curl, tar, gzip and unzip available. Enable USB debugging on one Android 8.0 or newer phone, connect it with a data cable and approve the computer when prompted.

```bash
git clone git@github.com:suhas-init/plotbacklab.git
cd plotbacklab
./phone.sh
```

The script uses JDK 21 and Android SDK 36. It downloads missing tools into your user cache and the Gradle wrapper fetches build dependencies. The first build requires Internet access. The script verifies the debug APK, installs it on the USB phone and launches PlotBack Lab. You can rerun it after authorizing the computer.

## Update from main

From the same checkout, run the following after a tested change lands on GitHub.

```bash
git pull --ff-only origin main && ./phone.sh
```

On the Redmi K20 Pro, MIUI can block direct USB installation. Use this alternative in your checkout with USB debugging enabled.

```bash
git pull --ff-only origin main && ./phone.sh --copy
```

Open **File Manager → Downloads → PlotBackLab.apk** on the phone and tap **Update** or **Install**. The script copies the APK over USB. Android handles the installation on the phone. Keep using the same Linux account and debug signing key.

For a build without a phone, run `./phone.sh --build-only`. The signed debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Keep the local Android debug key for future updates.

With JDK 21 and the Android SDK configured, run `./gradlew :app:testDebugUnitTest :app:lintDebug` for the automated checks.
