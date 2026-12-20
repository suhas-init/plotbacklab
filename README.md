# PlotBack Lab

**An offline science lab for blind and low-vision students**<br>
Android 8+ · English / हिन्दी · iQOO Builders Cup India · Smart Education

Can you catch a recording error by ear? In PlotBack, a student can listen to a graph, isolate a suspicious point, check the original reading and explain whether to keep, correct or repeat the trial. Their first prediction stays in the record, even if they change their mind.

[Try the science challenge](#on-the-phone) · [Install on Android](#install-on-android) · [Voice commands](docs/release/VOICE_COVERAGE.md) · [Verification](docs/release/ROUND2_INTEGRATION.md)

<p align="center">
  <img src="docs/virtualstem/frames/vstem-circuit.png" width="30%" alt="Virtual STEM circuit construction workspace">
  <img src="docs/release/home.png" width="30%" alt="Home with voice controls, Science challenge, Virtual STEM and practicals">
  <img src="docs/virtualstem/frames/vstem-math.png" width="30%" alt="Mathematics workspace for exploring expressions">
</p>

*Virtual STEM and Home test renders* · [More layouts and Hindi examples](docs/virtualstem/frames/)

## On the phone

1. Open **Home → Science challenge → Practice · pendulum mystery**. No apparatus or sensor permissions are needed for this example.
2. Predict what happens when the pendulum length doubles. Listen to three points and inspect the one that sounds unusual.
3. Check the swing count, defend your decision, then compare the trials by ear. Save and replay the investigation to hear how your reasoning changed.

[Full walkthrough](docs/release/SCIENCE_DEMO.md) · [Physical phone checks](docs/release/PHYSICAL_DEVICE_CHECKLIST.md)

## Explore the lab

| Student goal | Tools |
|---|---|
| Collect observations | Light, angle and pitch labs, camera-guided pendulum tracking and two-phone Bluetooth Duo |
| Read a worksheet | On-device text recognition, editable tables, checklists and audio graphs |
| Check a conclusion | Original readings, controlled repeats, uncertainty, predictions and teacher replay |
| Explore a model | Circuit challenges, interactive diagrams, formula lessons and virtual practicals |
| Practise an exam | Timed or untimed questions, answer review and explicit submission with tutor help locked |
| Navigate independently | TalkBack labels, typography controls, haptic rehearsal and foreground voice commands |

**Speech setup.** Install the Android offline text-to-speech voices you need. Finish onboarding, turn Quiet mode off and select **Hands-free**. Grant microphone access and wait for Listening. Try “Help” or “मदद”. Bundled recognition covers a fixed command vocabulary. Free dictation depends on Android. Some controls and system prompts require touch.

## Install on Android

For Linux x86-64 with Git, Bash, curl and unzip, connect one unlocked phone, enable USB debugging and approve the computer. The first build requires network access for tools, dependencies and both speech models. Review any Android SDK licence prompts.

```bash
git clone https://github.com/suhas-init/plotbacklab.git
cd plotbacklab
PLOTBACK_HINDI=1 ./phone.sh
```

This builds one debug APK with English and Hindi command models, checks its signature and both model assets, then installs it over USB. The APK is saved at `app/build/outputs/apk/PlotBack-Bilingual.apk`. For a build without installation use `PLOTBACK_HINDI=1 ./phone.sh --build-only`. For the smaller platform-recognition build use `./phone.sh` without the variable.

Android updates require the same signing key. If installation reports a signature mismatch, preserve student work and use the original signing environment or a spare device. Uninstalling erases local data.

## Future scope

[Development roadmap](docs/roadmap/) · [On-device AI](docs/roadmap/local-inference.md) · [Camera and Duo proposals](docs/roadmap/camera-input.md)

The roadmap separates working features, device-dependent behavior and proposed experiments.
[21 proposed classroom extensions](docs/roadmap/classroom-extensions.md) · [Standalone design experiments outside the APK](experiments/future/)

## Engineering and evidence

The Kotlin and Jetpack Compose app uses local storage and requests no Internet permission. The [integration report](docs/release/ROUND2_INTEGRATION.md) records 399 passing tests across 63 suites on the integrated candidate. Real microphones, TalkBack, camera timing and Bluetooth still need handset checks.

| Guide | Contents |
|---|---|
| [Release record](docs/release/) | Feature coverage, limitations, test results and device scripts |
| [Curriculum](docs/curriculum/INDEX.md) | Activities, question design and sources |
| [Virtual STEM](docs/virtualstem/) | Interactive lessons and rendered examples |
| [Development history](docs/history/) | Earlier decisions, implementation reports and handoffs |

Built by **Suhas, Sachin and Ritvik** · [Apache 2.0](LICENSE) · [Vosk speech models](https://alphacephei.com/vosk/models)
