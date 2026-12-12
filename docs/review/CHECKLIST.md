# PlotBack Lab • submission checklist

Private preparation • 12 December 2026 • Smart Education • no submission or public link

**Suhas confirmed an app upload and demo video due 15 December.** **Use [FINAL_DEMO.md](FINAL_DEMO.md) for the 0.4.0 submission build and Redmi recording.** The earlier 0.3.0 private rehearsal package contains a signed Android debug APK and an 89-second captioned 1080p MP4. The [shot list](DEMO.md) and [captions](demo.vtt) match that video. [VIDEO.md](VIDEO.md) is an alternative script for a new phone recording, if needed. Use the APK actually tested on the phone. Check acceptance before upload.

## Idea text

**PlotBack Lab — Can you make ten swings take fourteen seconds?**

A student can understand a pendulum and still depend on someone else to call out each swing or read a graph. PlotBack Lab puts the measurement, the graph and the decision in the student's hands.

A teacher sets up a phone facing a simple pendulum. We propose using the rear camera to time ten complete swings. If the view is blocked, the learner should hear what went wrong and how to try again. A bad reading is excluded. A student's own prediction stays available for reflection.

The learner can explore exact coordinates through speech, compare graph points by pitch, edit a value and undo a change. They choose a string length, commit their prediction and compare it with a fresh run. A simulated lesson needs no apparatus. A geography example extends the same idea to a rainfall table.

The design uses a phone, existing classroom materials and offline processing. We will compare timing against an independent reference, track rejected attempts and count requests for assistance. We need feedback from blind and low-vision learners and educators before making claims about independence.

## Round and fields

The [organiser page](https://iqoobuilderscup.reskilll.com/) and [terms](https://iqoobuilderscup.reskilll.com/terms/) were unavailable through the cloud network (HTTP 403). Dates below are the project handoff's 12 December snapshot in IST. Team, registration, selection and portal fields are unverified. Replace this map with the actual fields from one redacted portal screenshot. Suhas’s update takes priority over the earlier phase assumptions for the two uploads. Exact specifications, time of day and any further fields remain unconfirmed.

| Candidate field | What belongs there | Format and visibility to verify | Deadline from snapshot |
|---|---|---|---|
| Registration, team, track | Confirm team in portal. Choose Smart Education if available. | Portal entries. Keep personal data out of media. | Idea, 15 Dec 2026 at 23:59 IST |
| Title and idea | Title and copy above. Match field limits. | Confirm text versus file, length and visibility. | Idea, 15 Dec at 23:59 IST |
| Deck or supporting document | Only if requested. Problem, phone workflow, feasibility, validation. | Type, size, slide count, viewer access unknown. | Field and deadline unknown |
| Android app | App upload confirmed by Suhas. Locally signed and tested PlotBack Lab 0.4.0 APK. | Confirm APK, AAB or link, signing rules, size, minimum OS and reviewer access. | 15 Dec per Suhas. Check exact cutoff. |
| Team demo | Demo upload confirmed by Suhas. Use the Redmi recording of 0.4.0. | Confirm duration, rendered UI versus live recording, team appearance, size and visibility. | 15 Dec per Suhas. Check exact cutoff. |
| Source URL | Keep repository private. Supply only if required and approved. | Confirm whether judges need private access and to which revision. | Unknown |

- [ ] Verify round, originality window and permission for each pre-window artifact, including practice source, existing screenshots, recordings, model redistribution and third-party libraries. Record the organiser's answer. Exclude anything unconfirmed. Keep dated history intact.
- [ ] Check any subsequent prototype window if shortlisted. The snapshot lists evaluation on 21–22 Dec, attendance confirmation 22–23 Dec and a 30-hour Bengaluru final 26–27 Dec.
- [ ] Reserve device-specific camera cadence, thermal and battery profiling, accelerator comparisons and any local language model for the supplied iQOO 16 under final rules. Defer hand detection unless a labelled comparison improves recovery. No CSV, new apparatus or worksheet interpretation needed.
- [ ] Confirm the accepted variant. For a file field attach only the verified eligible file. For a link field use the required access scope, test from a separate reviewer-equivalent session, check the downloaded SHA-256 and launch it offline. Do not share the repo or a signing key. No link has been published or tested.
- [ ] Complete the phone record, review the narration against the evidence and approve before sharing. Never count a retry as a single successful attempt.

## Earlier rehearsal artifact record

| File | Build or format | SHA-256 in the private cloud package |
|---|---|---|
| PlotBack-Lab-0.3.0.apk | Debug, version code 3, API 26+, signature scheme v2 | `0793ea1f888d4a05e953358b814bbbba268bd900821c285a7e1e6456078f411c` |
| PlotBack-Lab-0.3.0.mp4 | 1920 × 1080, 24 fps, 89 seconds, captioned | `bb62f7021e2cc11941353b74fadbcb882c03ff8e44f5aeaa2329a14a96c330f9` |

The private package includes the revision in BUILD.txt. 23 automated tests passed. Lint reported no issues. A simulated USB transfer matched the APK byte for byte. The Linux debug key can differ from the cloud key. Use the local build to update the existing installation.

## Phone record

Use the same build for testing and filming. Linux debug builds use the local signing key and can have different hashes. Record the actual file tested. The cloud machine has no attached phone.

1. With the existing checkout and USB debugging, run the commands below. On MIUI open File Manager → Downloads → PlotBackLab.apk → Update. Keep the existing installation.
2. Enable airplane mode, turn off Wi-Fi, enable TalkBack and force-stop the app. Open it from the launcher. Use forward and backward swipes and double-tap. Follow the first lesson below without relying on colour. Repeat at 200% text with optional sounds off.
3. Report the revision, APK hash, model and Android version, cold launch, last completed step, what was spoken, any lost focus, clipping or assistance and the result. Omit serial numbers, names and private images.

```bash
cd ~/plotbacklab
git pull --ff-only origin main && ./phone.sh --copy
git rev-parse HEAD
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## Reviewer route

After an approved download, verify the filename and hash. Open the APK in Downloads on Android 8 or newer. If prompted, allow this file manager to install the verified app, then revoke that permission after installation. An installed offline English voice supports app speech. TalkBack can read the controls without the app voice. Camera permission is optional for practice.


**First lesson** • Choose **Data Lab → Start plotting**. Enter 45 mm for June, 80 for July and 65 for August. Save each point and open the next month. Tap **Review graph**, then play the graph, then edit July to 8 and save. Read the point, undo and confirm 80. Choose **Answer question → July → Lock answer**. Verify the explanation stays hidden until **Reveal solution**. The table is fictional. This should take about two minutes.

**Second route** • Choose **Experiments → Pendulum lab**. Pick a prediction, start the simulation, pause and resume, then read the period and enter your own point. No real apparatus is involved. For a camera test use the alternative recording plan in VIDEO.md.

## Evidence and limits

| Claim | Evidence in this build | Still needed |
|---|---|---|
| Plot, edit and undo rainfall values, then commit before reveal | Automated UI path checks an intentional wrong edit, restoration, changed answer and lock across navigation. Video demonstrates the correct July choice. | On-phone usability and TalkBack focus |
| Recover from a pause and finish practice | Simulated ten-swing path, UI tests and video. The simulated 35 cm mean displays 1.19 seconds. | Airplane-mode cold launch and sound on hardware |
| Hear values and graph shape | Exact point labels, speech controls, pitch ordering and generated audio samples tested. The video uses these graph samples and separate synthetic narration. | Local English voice, touch cues and audible performance on a Redmi |
| Live tracker excludes an interruption | Synthetic positions interrupted after four full swings. A separate synthetic ten-swing run totalled 14.00 seconds. No physical attempts here. | Physical obstruction, retry focus, support movement, accuracy and independent stopwatch verification |
| Light, tilt, pitch and print tools retained | Injected sensor readings, pitch UI, reader controls with supplied text and optional camera permission tested. | Phone hardware and live OCR accuracy |
| Offline and accessible design | No Internet permission in APK. Tests cover unavailable voice and 200% font scaling. No blind-user study. | TalkBack, voice overlap, cold launch and completion with consenting learners |

The video is a rendered app demonstration. Its narration does not demonstrate Android speech or TalkBack. Check if the portal requires a team introduction or physical recording before using it. Do not claim physical measurement accuracy, independent completion by students, AI hand detection or device-specific tuning.

**Phone test result** • Pending. Log version, APK SHA-256, phone and Android version, airplane-mode launch, attempts completed / tried, assistance, first failure and recovery. Keep a rejected attempt separate from its retry.
