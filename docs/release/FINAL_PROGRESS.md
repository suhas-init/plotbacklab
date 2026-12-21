# Final readiness log

**20 December 2026 · Android 0.9.0**

The starting revision was `a275ac5bfca004aa6a19cfcca109a2e889903d10` on main. The integrated science, accessibility, curriculum and Virtual STEM work was already present.

| Milestone | Decision and evidence |
|---|---|
| Network recovery | Retried the official competition pages, Maven dependency mirror and Hindi model host after configuration changed. Verified the published [Round 2 weights](ROUND2_REVIEW.md), obtained the Robolectric native runtime and checked the pinned speech archives. |
| [414ab44](https://github.com/suhas-init/plotbacklab/commit/414ab44) | Grouped Home by task, restored real drafts, added language and voice controls, device capability checks, rehearsal preferences and science confirmations. Preserved the existing Android permissions and offline architecture. |
| [bb04953](https://github.com/suhas-init/plotbacklab/commit/bb04953) | Opened practice directly, added rule-based challenges, a verified high-value control, shared-scale comparisons, numerical alternatives, summary and selective replay. Focused tests passed before the full Android run. |
| [f2f0fb1](https://github.com/suhas-init/plotbacklab/commit/f2f0fb1) | Added a separate command dispatch journey through teacher replay. No change to application code or APK inputs. |
| Verification | Parsed 403 passing tests in the full Gradle XML and one passing journey in separate XML. Lint reported zero errors. Both curriculum validators, 37 curriculum tests, six separate design examples and the 1,000-circuit comparison passed. Both APK signatures, model packaging, manifests, archive integrity and hashes were checked. |
| Presentation | Inspected 41 test renders, selected [screens](frames/), updated the evaluation route, [adoption plan](IMPACT_AND_ADOPTION.md), [technical evidence](TECHNICAL_EVIDENCE.md) and [roadmap](../roadmap/). Earlier counts and branch instructions remain dated history. |

The packaged-model desktop check matched 14 synthetic English practice phrases. A separate Android 11 software emulator attempt stopped before installation because the system services were still starting. This earlier emulator entry predates the team’s [physical phone report](PHYSICAL_DEVICE_CHECKLIST.md). Use the [verified APK record](VERIFICATION.md) and [phone checklist](PHYSICAL_DEVICE_CHECKLIST.md) before recording.

## Reviewer materials

Documentation update based on [a96d979](https://github.com/suhas-init/plotbacklab/commit/a96d979f44357f3f74fa84719998916ef7416c18). The [three tones](../media/) let a reviewer hear the original practice readings before installing the app. Application code, build inputs and the original test results are unchanged.

The two curriculum validators, 37 curriculum tests and six roadmap tests passed again. The WAV was rendered with the Kotlin scale and tone functions. The [reference checksums](SHA256SUMS) transcribe the existing build record. Matching a separately signed submission still requires its own trusted fingerprint. The team later completed its [handset check](PHYSICAL_DEVICE_CHECKLIST.md).

## Team demo and package checks

The README links to the team’s YouTube submission. The [English and Hindi walkthroughs](EVALUATOR_GUIDE.md) match the Android action labels. The [local APK check](../../tools/verify-apk.sh) reports the signer, checks a supplied digest and inspects the package before installation. The submitted file needs its own trusted digest.

The standard debug APK rebuilt from source and passed the package checks. An altered archive, incorrect and malformed digests, a missing path and a non-APK file were rejected. These checks used a local build. The independent circuit comparison passed again across 1,000 networks and 6,959 currents. JUnitCore ran 202 tests outside Robolectric. Those tests overlap with the original suite. A blocked download of `nativeruntime-dist-compat:1.0.20` prevented a full Android rerun. The [original run](VERIFICATION.md#verification-results) remains the source of the full-suite results.

## Offline decision exercise

The [YouTube demonstration](https://www.youtube.com/watch?v=f_sqoc3b0zc) is the only video in the current walkthrough. The [standalone exercise](../media/) recreates two practice cases in English and Hindi. The browser tests exercise 54 combinations of choices and language, compare the generated audio with the app sample and check keyboard use, restart and text preservation. The [phone trial sheet](PHONE_TRIAL.md) is blank. Device observations and supervised learner trials remain separate from automated results.

The Android workflow uses the hosted SDK, checks both curricula and keeps on-demand jobs independent of push jobs. The [browser workflow](../../.github/workflows/challenge.yml) tests the standalone page separately. Neither changes the Android application.

The [hosted Android run](https://github.com/suhas-init/plotbacklab/actions/runs/50666449829) subsequently completed the full unit test task, lint and debug assembly. The [browser run](https://github.com/suhas-init/plotbacklab/actions/runs/50667100182) passed on the published [exercise version](https://github.com/suhas-init/plotbacklab/releases/latest). Use these runs to inspect the automated checks. The [phone report](PHYSICAL_DEVICE_CHECKLIST.md) covers subsequent device use.

## Documentation maintenance

The [source notes](../CREDITS.md) preserve project attribution, experimental references and measurement limits. The [Duo protocol](../review/DUO_TEST_SCRIPT.md), [tutor evaluation](../review/TUTOR.md) and [worksheet sample](../curriculum/rainfall.html) support reproducible review. Superseded planning notes, old slide and caption files, and personal setup instructions have been retired. Android code, build configuration and test inputs are unchanged.

## Offline Evidence Lab and validation

Integrated on top of [the PlotProof revision](https://github.com/suhas-init/plotbacklab/tree/88948c5bc2534a9cbc86d5a614fb75447cde981f). Retained its files, Android and the original exercise unchanged. The new [standalone lab](../media/evidence-lab.html) keeps acquisition, source inspection, proposal and teacher review distinct. The same three periods support four different source records. Compare the [external sensor analysis](../research/science/), the [synthetic rubric](../../benchmarks/evidence/) and the [Kotlin protocol replay](../../benchmarks/duo/). None measures student outcomes.

The [verification report](../research/VALIDATION_REPORT.md) separates the browser results and local Android dependency block from the earlier hosted Android run. The [hosted Android checks](https://github.com/suhas-init/plotbacklab/actions/runs/50807648208) passed on the same revision.

## Team handset confirmation

PIRATEHUNTERS reports that all implemented Android workflows worked on the team’s phones, including bilingual command recognition, TalkBack, sensors, camera capture and Bluetooth Duo. The [phone report](PHYSICAL_DEVICE_CHECKLIST.md) separates functional results from the automated checks and provides the iQOO 16 finale procedure. This update changes documentation only.
