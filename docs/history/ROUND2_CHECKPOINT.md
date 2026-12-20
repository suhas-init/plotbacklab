> Historical snapshot · 2026-12-20. The [current checkpoint](../release/RESUME_CHECKPOINT.md) supersedes these branch, test and workspace details.

# Resume from the Round 2 candidate

Use the Git branch sprint/round2-rc. The app and tests are at 4533e80d6df2ed7c409f8109a7b891e7c6753f12. Later checkpoint commits record verification only. The branch contains all four pinned inputs. Do not reapply GLM. The last combined merge before integration-specific adapters is 265e003. No change to main, contributor branches or contest submission.

1. Check the repository status and upstream SHA. Read ROUND2_INTEGRATION.md, FINAL_FEATURE_MATRIX.md and VOICE_COVERAGE.md first. Historical assignments in handoffs do not override this checkpoint.
2. Use the delivered APK hashes and signer records to identify the candidate. Preserve local notebooks and signing continuity. Use the physical checklist on a spare Redmi and a second phone. Prioritize on-device speech, exam lock, live readings, private persistence and optical switch safety.
3. Record failures with exact device and reproduction evidence before further changes. REMAINING_ENGINEERING_TASKS.md maps code locations to open work. No new feature development is required to resume validation. Never infer physical success from fixture or desktop speech results.

The local cloud checkout is /workspace/rc. Standalone evidence and the three variant files are under /workspace/delivery. A separate preservation copy under checkpoint-64a5d69 holds the earlier APKs, tests and screenshots from before the wording update. Rebuild from Git if the workspace is unavailable. No process or running server is required.

Final gate passed on the synchronized source. The unfiltered Gradle run executed 399 tests across 63 suites with zero failed, errored or skipped. Lint reported 0 errors and 52 warnings. Debug packaging passed. The evidence archive includes the final XML, lint reports, 53 native renderings, model checks and APK inspection records. No new feature work is in progress.

## Repository presentation update

The Round 2 candidate supersedes the earlier main snapshot. Its app sources are unchanged. Current verification guides live in docs/release and prior sprint materials in docs/history. The Linux phone helper now supports PLOTBACK_HINDI=1 and checks both packaged acoustic models before installation. Use the README for current paths. Keep the pinned RC for comparison.

## Home and controls refresh

Home uses illustrated lab entry buttons, section markers and a wrapping voice toolbar. Offline command details are under “What can I say?”. Secondary actions, links and answer options have distinct surfaces. Navigation keys and command labels are unchanged.

Standard debug assembly, signature, Home rendering and contrast checks passed. The unfiltered rerun reported 323 passes, one skipped screenshot probe and six class initialization failures (Android 16 Robolectric download HTTP 403). In an isolated API 35 run, 65 tests from the five default-SDK classes and five Studio UI tests passed. The API 36 extra-large wave case remains pending. Recheck on a bilingual phone with TalkBack.

## Future scope review

The [roadmap](../roadmap/) records remaining work against e7ecb68. This documentation revision leaves the APK and validation results unchanged.

The follow-up roadmap adds 21 proposed classroom tasks and standalone Python design examples. Six example tests passed. No Android source changed.
