# Android 0.9.0 · Release checkpoint

**20 December 2026 · Smart Education · PIRATEHUNTERS**

Use the [verified build record](VERIFICATION.md) to identify the build under test. The [decision log](FINAL_PROGRESS.md) records code revisions, evidence and device checks.

- **Application revision** [bb04953](https://github.com/suhas-init/plotbacklab/tree/bb049538d212e7100bfb86142d72efcfcb40711a). Home launches the practice directly. The journal records the prediction, source, original and revised decisions, learner reasoning and next test. The assistant uses explicit rules. The original observation survives even when excluded from a calculation.
- **Test revision** [f2f0fb1](https://github.com/suhas-init/plotbacklab/tree/f2f0fb14587f75da6b1c54e90806892c73e2d439). The full Android run passed 403 tests across 63 suites. The separate command journey passed one further test. Both results were checked in Gradle XML. [Verification](VERIFICATION.md) records exact builds, permissions, checksums, lint findings and reproduction commands.
- **Decision history.** Retain the existing command registry, explicit confirmations and privacy boundaries. Use the supplied practice path for a repeatable recording. Present sensor observations only with their actual sources. Preserve student data and check signing continuity before any phone update.
- **Reviewer materials.** The [team demo](https://www.youtube.com/watch?v=f_sqoc3b0zc) and [offline browser exercise](../media/) introduce the two counter cases. See the [presentation update](FINAL_PROGRESS.md#reviewer-materials) for scope and checks. The [checksums](SHA256SUMS) identify only the two reference builds. Use the [APK check](VERIFICATION.md#identify-your-apk) on a copy of the submitted file.
- **Hosted verification.** The [Android and browser checks](VERIFICATION.md#github-checks) passed on GitHub. The [exercise release](https://github.com/suhas-init/plotbacklab/releases/latest) distributes source and a standalone HTML exercise.
- **Documentation.** The [credits and sources](../CREDITS.md) link the retained design references and evaluation methods.
- **Phone tests completed.** The team reports all implemented Android workflows working on its phones. Repeat the [phone acceptance protocol](PHYSICAL_DEVICE_CHECKLIST.md) on iQOO 16 at the finale with disposable records. Prioritize TalkBack, Hindi and English speech in airplane mode, permission refusal, a sensor reference and interrupted work. Pair a second phone for Duo. Record the device, OS and APK hash. Human curriculum review and classroom evaluation remain separate.
- **Future work.** [Engineering priorities](REMAINING_ENGINEERING_TASKS.md) and the [iQOO 16 roadmap](../roadmap/) define the validation needed before extending the present claims.

## Repository companions after submission

[Evidence Lab](../media/evidence-lab.html) and [PlotProof](../../experiments/plotproof/README.md) run independently of the submitted APK. Start with the [guided review](EVALUATOR_GUIDE.md), then run `python3 -B tools/verify_evidence_lab.py`. The [current report](../research/VALIDATION_REPORT.md) covers the browser and scientific tests. The [hosted Android workflow](https://github.com/suhas-init/plotbacklab/actions/runs/50807648208) passed after a local Android 16 dependency block. Include offline file storage, switches and TalkBack in the iQOO 16 check.
