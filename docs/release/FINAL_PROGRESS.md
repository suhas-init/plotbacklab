# Final readiness log

**20 December 2026 · Android 0.9.0**

The starting revision was `a275ac5bfca004aa6a19cfcca109a2e889903d10` on main. The integrated science, accessibility, curriculum and Virtual STEM work was already present. The delivery branch is `sprint/final-readiness`.

| Milestone | Decision and evidence |
|---|---|
| Network recovery | Retried the official competition pages, Maven dependency mirror and Hindi model host after configuration changed. Verified the published [Round 2 weights](ROUND2_REVIEW.md), obtained the Robolectric native runtime and checked the pinned speech archives. |
| [414ab44](https://github.com/suhas-init/plotbacklab/commit/414ab44) | Grouped Home by task, restored real drafts, added language and voice controls, device capability checks, rehearsal preferences and science confirmations. Preserved the existing Android permissions and offline architecture. |
| [bb04953](https://github.com/suhas-init/plotbacklab/commit/bb04953) | Opened practice directly, added rule-based challenges, a verified high-value control, shared-scale comparisons, numerical alternatives, summary and selective replay. Focused tests passed before the full Android run. |
| [f2f0fb1](https://github.com/suhas-init/plotbacklab/commit/f2f0fb1) | Added a separate command dispatch journey through teacher replay. No change to application code or APK inputs. |
| Verification | Parsed 403 passing tests in the full Gradle XML and one passing journey in separate XML. Lint reported zero errors. Both curriculum validators, 37 curriculum tests, six separate design examples and the 1,000-circuit comparison passed. Both APK signatures, model packaging, manifests, archive integrity and hashes were checked. |
| Presentation | Inspected 41 test renders, selected [screens](frames/), updated the evaluation route, [adoption plan](IMPACT_AND_ADOPTION.md), [technical evidence](TECHNICAL_EVIDENCE.md) and [roadmap](../roadmap/). Earlier counts and branch instructions remain dated history. |

The packaged-model desktop check matched 14 synthetic English practice phrases. A separate Android 11 software emulator attempt stopped before installation because the system services were still starting. No classroom or physical handset results, competition submission or public APK release are recorded here. Use the [verified APK record](VERIFICATION.md) and [phone checklist](PHYSICAL_DEVICE_CHECKLIST.md) before recording.

## Reviewer materials

Documentation update based on [a96d979](https://github.com/suhas-init/plotbacklab/commit/a96d979f44357f3f74fa84719998916ef7416c18). The [three tones and narrated example](../media/) let a reviewer try the decision before installing the app. The preview distinguishes the stopped counter from the independent count in a separate puzzle. It uses synthetic narration and existing UI renders. Application code, build inputs and the original test results are unchanged.

The two curriculum validators, 37 curriculum tests and six roadmap tests passed again. The WAV was rendered with the Kotlin scale and tone functions. Video, audio and English subtitles were checked separately. The [reference checksums](SHA256SUMS) transcribe the existing build record. Matching a separately signed submission still requires its own trusted fingerprint. The next engineering check remains the [handset protocol](PHYSICAL_DEVICE_CHECKLIST.md).
