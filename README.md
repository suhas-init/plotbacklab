# PlotBack Lab

An offline Android practice lesson for exploring pendulum motion. Version 0.1.0 uses simulated positions and timestamps. You can pause a run, plot and hear your points, lock a prediction and review the result.

## First install from Linux

Use a GitHub account with access to this private repository. On x86-64 Linux, have Git, curl, tar, gzip and unzip available. Enable USB debugging on one Android 8.0 or newer phone, connect it with a data cable and approve the computer when prompted.

```bash
git clone https://github.com/suhas-init/plotbacklab.git
cd plotbacklab
./phone.sh
```

The script uses JDK 21 and Android SDK 36. It downloads missing tools into your user cache and the Gradle wrapper fetches build dependencies. The first build requires Internet access. The script verifies the debug APK, installs it on the USB phone and launches PlotBack Lab. You can rerun it after authorizing the computer.

## Update from main

From the same checkout, run the following after a tested change lands on GitHub.

```bash
git pull --ff-only origin main && ./phone.sh
```

For a build without a phone, run `./phone.sh --build-only`. The signed debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Keep the local Android debug key for future updates.

With JDK 21 and the Android SDK configured, run `./gradlew :app:testDebugUnitTest :app:lintDebug` for the automated checks.
