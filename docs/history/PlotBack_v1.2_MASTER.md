# PlotBack Lab v1.2 | Master handover for Codex Web

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

**Project owner** Suhas B Hiremath · **Track** Smart Education · **Event** iQOO Builders Cup, India 2026 · **Snapshot** 13 December 2026, IST · **New spending** ₹0

> Turn a phone into an accessible lab instrument. A learner chooses a physical change, measures its effect, builds a graph and defends a prediction. If the camera fails, help the learner recover. If the learner is wrong, let them discover why.

This file carries the project decisions, rationale, build sequence, numerical evidence and working preferences from the planning conversation. It is sufficient to start a new coding task without the original chat, PDF, screenshots or datasets. The Android lab library has passed automated checks. Physical measurements and user outcomes remain unverified. The latest explicit user change can revise any project decision here. Preserve competition requirements and be honest about evidence.

## 00. Start here on every task

**First time in Codex Web?** Read the [Codex Cloud handoff](CODEX_HANDOFF.md) and resume from the checkpoint below. Section 21 retains the general-purpose launch message.

### Current checkpoint | update this block as work progresses

| Field | Handover state |
|---|---|
| Stage | Claude recovery on sprint/experience. See [implementation checklist](PROGRESS.md). |
| Active version | Android 0.9.0 (9), compile SDK 36. |
| Priority | Next milestone is foreground hands-free navigation and scientific independence. |
| Implementation | Saved investigations live in a transactional SQLite store (reopen, rename, delete; practice copies session-only). Evidence and peer notebooks, pendulum and dissolving studies save and export CSV through the document picker with a formula guard. The Ask panel retrieves from 45 offline passages and calculates reading answers in Kotlin. Peer and viva screens hide it. |
| Evidence | 323 tests passed under Robolectric API 35. Lint 0 errors and 51 warnings. [Verification and device limits](../review/PROGRESS.md). |
| Camera | Offline Latin OCR needs two matching captures and explicit acceptance. The live pendulum detector is now verified on synthetic fixtures (error < 2-3%, dropped frames interrupt) but not on a physical camera. |
| Plan | [Features and validation for all three phases](../review/RELEASE_PLAN.md). |
| Outstanding | Physical Redmi and TalkBack walkthrough of the new screens, live sensor and camera accuracy, educator and learner observations, organizer portal requirements. Remove the sandbox-only Aliyun mirror block from `settings.gradle.kts` before merging. |
| Next step | Run the [phone walkthrough](../release/EVALUATOR_GUIDE.md) in airplane mode with TalkBack: save an investigation, kill the app, reopen it, export it as CSV; pass the phone for a peer review; run the pendulum study end to end. |

**If Suhas says “start”, “continue”, “next” or “go ahead”**, read the current request, applicable repository guidance, this checkpoint and the corresponding milestone. Inspect the real code and tests. Continue the first incomplete, relevant step. Avoid restarting the decision process or recreating working files. A specific bug, question or change request comes first. Do not infer that a question cancels ongoing work.

### First task for Codex

1. Check the repository root, branch, working tree, recent commits and any applicable `AGENTS.md`. Inspect existing Android modules, wrapper, tests and docs. If there is no checkout or the directory belongs to another project, say exactly what is missing. Do not touch an unrelated project.
2. Check the event stage against the current date and official updates. Do not assume the team is shortlisted. Preserve original work and the required build window. During idea preparation, prioritise the submission, environment, test design and allowable feasibility work. Once authorised implementation is in scope, build a thin, working path. A request to prepare this document alone does not start the implementation.
3. If editing the project is in scope, add the short continuity note below to the appropriate existing project instructions, preserving all other directions. If none exist, create a short root `AGENTS.md` in that change. Keep this master file as a normal tracked document. Do not put the whole handover into the automatically loaded instructions.
4. Complete M0, then the first verifiable part of M1 if the user has asked to build and the window permits. Prefer a deterministic physics test and a reachable accessible screen over a large empty project. Run all relevant checks that are available. Describe blockers accurately. Never report a working APK based on a successful pure-maths test.
5. Return a brief result, actual test status and next action. If a separate cloud task must be started later, changes must exist on its selected branch. Unmerged work in another branch or uncommitted state in a different environment may be unavailable.

**Suggested small repository note** (adapt the path if the file was moved)

```markdown
## PlotBack Lab continuity

Read PlotBack_v1.2_MASTER.md section 00 before working. Review the sections relevant
to the task, especially 05-12 for implementation and 13-16 for tests.
Continue from the checkpoint and verify against the current code. Current user
directions can change the plan. Keep the offline core, ₹0 budget, accessible controls,
student-owned answers, measured evidence and clear LIVE / REPLAY separation.
Run relevant tests. Update the checkpoint and decision log when state changes.
Reply briefly to Suhas with what changed, what passed or remains untested, and next step.
```

Codex discovers project instructions at startup with a configurable combined size limit. The documented default is 32 KiB. This longer reference is meant to be opened explicitly. If no bridge exists yet, paste the launch message in section 21. See [Codex project instructions](https://developers.openai.com/codex/guides/agents-md/).

### Keeping context alive when plans change

- New direction from Suhas → identify the requirements affected → inspect code and tests → implement the smallest consistent change → update tests, relevant sections, checkpoint and decision log. Keep unrelated work intact.
- A changed preference can be adopted without pretending it was the original plan. A factual challenge requires a check. Correct the record if the previous assumption was wrong.
- For a scope change, say which old behaviour it supersedes, what remains compatible and how to test it. Mark cancelled ideas as deferred or superseded. Keep historical measurements unchanged, dated and attributable.
- Work on the selected branch. Keep existing teammate changes. No force push, destructive reset, publishing, outreach, paid services, account changes or submission on Suhas’s behalf without authorisation. Follow repository review and merge practices.
- At a handoff, update the table above with tested commands, untested areas, the next milestone and any genuine user decision. If a separate status file is already authoritative, point to it here instead of maintaining divergent copies. Avoid rewriting the full master for trivial edits.
- In a fresh task, if files disagree, use the current request for intent, actual code and logs for implementation facts, and current official terms for event facts. Report material conflicts. Do not claim automatic access to earlier ChatGPT conversations.

### Navigation

| Start and plan | Build and verify |
|---|---|
| [00. Start here on every task](#00-start-here-on-every-task) | [11. Physics and decision mathematics](#11-physics-and-decision-mathematics) |
| [01. Working with Suhas](#01-working-with-suhas) | [12. On-device AI and performance](#12-on-device-ai-and-performance) |
| [02. Product and decisions](#02-product-and-decisions) | [13. Build order](#13-build-order) |
| [03. Competition requirements](#03-competition-requirements) | [14. Validation and release evidence](#14-validation-and-release-evidence) |
| [04. Scope and priorities](#04-scope-and-priorities) | [15. Evidence already available](#15-evidence-already-available) |
| [05. The zero-spend station](#05-the-zero-spend-station) | [16. Runnable reference check](#16-runnable-reference-check) |
| [06. Target Challenge and recovery](#06-target-challenge-and-recovery) | [17. Team and schedule](#17-team-and-schedule) |
| [07. Screens and accessibility](#07-screens-and-accessibility) | [18. Competitors, adoption and decision risks](#18-competitors-adoption-and-decision-risks) |
| [08. Engineering architecture](#08-engineering-architecture) | [19. Submission, live demo and questions](#19-submission-live-demo-and-questions) |
| [09. State, records and failure policy](#09-state-records-and-failure-policy) | [20. Research and technical references](#20-research-and-technical-references) |
| [10. Capture and tracking](#10-capture-and-tracking) | [21. Continuation prompts and log](#21-continuation-prompts-and-log) |

## 01. Working with Suhas

- Suhas is a first-year Information Science Engineering student at NMIT in Bengaluru, India. He leads the technical build and wants a serious shot at making the top 15, then winning. He values direct criticism, high engineering quality and real outcomes. Never promise selection or manufacture a 95+ score.
- Use **Codex Web**. He does not use the Codex terminal client. Do the work in the coding environment where possible. Do not make him install a CLI to communicate with Codex. Local commands for Android builds or physical device tests are a separate matter.
- Replies should be short, plain and practical. One milestone at a time. Give a maximum of two or three concrete actions together. Prefer one copyable block when he needs a command. Avoid a long lecture, repeated questions, unnecessary permission requests and vague encouragement. Provide deeper detail when asked.
- The lead has experience with Linux and applied computer vision. Verify the Android development setup. Prior work includes Khara, an offline counterfeit-IC inspection prototype, and HOLDFAST, a project focused on partial failures and verifiable receipts. Use the engineering habits of profiling, controlled failure and comparing baselines. No prior product or completed app code is assumed reusable here.
- Previous working environment was Linux/Kali. A OnePlus Nord 6 was mentioned as a personal phone. Confirm the actual test phone via settings or a device log before recording results. The CE4 Lite mentioned in a friend’s proposal belongs to that context. The test device for this project is unconfirmed.
- Proposed team is Suhas B Hiremath, B S Sachin and a third person to be confirmed. Past teams have used P4ck3tPir4t3s. Confirm official spelling, members and team name before forms. Avoid putting private personal information in the app, public repository or competition demo.
- Use a capable coding model with High reasoning for architecture, calibration and difficult failures if available. Medium is enough for most routine UI and small edits. If available, GPT-6.3 Astra for difficult work and GPT-6.2 Sol for routine work are optional suggestions. These names are for the coding assistant only. The app runs a different small local model. Use available settings and keep the work moving.
- Clarify only when the answer materially changes the next step. If a choice is reversible, use the defaults below and mention the decision in one line. Preserve user corrections without having to be reminded.

**Example of an appropriate progress reply**

> Added cycle timing and gap rejection. The JVM tests passed. Live camera accuracy is still untested. Next I’ll connect the same engine to CameraX.

Use actual outcomes. The example above is a format, not a test report.

## 02. Product and decisions

### What we chose

**PlotBack Lab** is an offline, mobile-first Android physics laboratory for blind and low-vision learners. A teacher may prepare a reusable station once. The learner should then be able to inspect readings, collect valid observations, repeat a failed segment, construct and edit a graph, commit a prediction and use real-world feedback to revise their reasoning.

A sighted classmate can use the same apparatus and data. Design around the blind learner first. Avoid describing one experience as universal. A teacher or partner may still be needed to tie or measure an object. Record that assistance separately.

**Primary question** — Can a learner use their own graph to make ten full swings take a judge-selected time, then verify the result with the phone?

**Key distinction** — A camera failure invalidates a measurement. An incorrect prediction belongs to the student. Never silently fix the latter. A student should be able to make a scientific mistake, identify why it happened and try again.

### Why this problem is worth solving

- Vision Empower’s Grade 7 Motion and Time guide, Activity 5, asks the teacher to make a sound for each complete oscillation while the student counts 20. That is one documented workflow, not a claim about every school. [03]
- CBSE’s 2026-27 Class XI Physics practical list for visually impaired learners includes pendulum graphs, helical spring load versus extension, sonometer work and resonance positions. Experiential work is permitted. Do not claim a mandatory digital record, official endorsement or curriculum certification. [04]
- Existing camera trackers already measure pendulums and springs. Existing accessible instruments already speak measurements. Assess the complete sequence of independent action, recovery, graph construction and prediction. [11-18]
- The early teaching hypothesis is that the app can reduce a repeated cueing task and let learners repeat and explain experiments without constant intervention. Measure setup labour, cues, retries, accuracy and assistance. A reduction from 20 to at most 2 human counting cues is a target for that task alone. It does not establish 10× learning or total time savings.

### Decision history and inspiration

| Version or alternative | What survives | What changed |
|---|---|---|
| Original PlotBack | Student-authored coordinates, accessible exploration, mistakes and edits visible to the teacher | The original printed triangle reflection reader and synthetic grid classifier are a separate feasibility exercise. Geometry is deferred. |
| PlotBack Lab v1 | Camera timing, same-direction crossings, graph creation, hidden length, spring calculations, local guidance and teacher review | Hidden length led the ₹0 pitch. Mystery mass became conditional on borrowed apparatus. |
| v1.1 after EkAur | Judge chooses a goal, learner changes something physical, verify outcome, allow “already good” and “unachievable” | Target Challenge becomes the lead demonstration. Keep hidden length as a distinct, simpler backup. |
| v1.2 after BolBoard Relay | Preflight, two checks, explicit commit, undo, last verified state, reject ambiguity, evidence of recovery | Add distinguishability checks and recovery before adding more lessons. Keep the user in charge of when a prediction is revealed. |
| Execution defence | Reusable supervised station, baseline comparisons, full pilot test targets and staged fallback | The larger validation matrix in section 14 supersedes the smaller rehearsal counts in v1. |

The original shortlist combined touch and sound from SparsaLens, the record of student work from Page Two, reference marks from Charan, scan refusal from JalCheck and comparative testing from Shruti. Medical and authenticity ideas such as Janani Sakhi, HomeSpeak Coach, AmrutKavach, Peeli, MediProof, MediGuard and AnemiaScan were considered. Their clinical or data-validation burdens did not improve this project. Do not re-open the track debate without a new reason.

**EkAur** was the strongest commercial comparison. It used a leather offcut layout to fit one more complete card sleeve. On its supplied 22 × 19 cm upright grid, allowing one back to move improved 9 of 323 synthetic valid defect positions. Another 69 already held three sets and 245 held two either way. A hypothetical 1 mm inter-piece gap made three sets infeasible on that geometry even without defects. This is a sensitivity test, not a claim about leather workshops. Transfer the smallest feasible physical intervention, visible verification and honest no-change answer.

**BolBoard Relay** matched the vacated card slot to an actual destination picture before a deliberate Speak action. Its synthetic tests reported 281 false matches among 1,200 subtle near-copies, falling to 79 with stricter checks while valid accepts fell from 1,117 to 1,039. That trade-off inspired rejection-rate tracking and deliberate confirmation. No card recognition, leather solver, AAC feature or unrelated domain belongs in PlotBack.

The old 84/100 figure was a planning forecast for a previous concept. It is obsolete as evidence of current ranking. No event judges have scored this proposal in the available record.

## 03. Competition requirements

Use the [organiser page](https://iqoobuilderscup.reskilll.com/) and [terms](https://iqoobuilderscup.reskilll.com/terms/) for changes. Snapshot as of 12 December 2026. Dates are in Indian Standard Time.

> **The iQOO angle, in every track.** Build mobile-first: make the most of local LLMs and on-device AI, and push the phone’s performance, camera and sensors to the max. AI can run on the phone, in the cloud or both, but the phone must be central.

| Stage | Published dates and expectations | Points out of 100 |
|---|---|---|
| Idea | Register, confirm team and submit by 15 Dec 2026, 23:59 IST | Innovation 25, mobile relevance 25, feasibility 25, real-world impact 25 |
| Prototype | About 300 builders, approximately 100 teams, shortlisted 16 Dec. Prototype 16-20 Dec. Any Android phone. | Technical merit and feasibility 35, innovation 20, business viability 20, phone readiness 15, team video 10 |
| Selection | Evaluation 21-22 Dec, top 15 teams announced 22 Dec. Confirm attendance 22-23 Dec if selected. | Technical score is a published tiebreaker. No reliable track-specific acceptance rate. |
| Bengaluru final | 26-27 Dec, 30-hour on-site build on iQOO 16. Two mentor rounds. Observe actual freeze notice. | Working solution 30, AI and phone use 20, HackTracker performance and integrity 10, innovation and track fit 15, business 15, pitch 10 |

The previous iQOO City Battles guide indicated that Smart Education was omitted from the earlier grand finale. Its absence on that podium tells us little about this Cup. Smart Education now explicitly covers assessment, skilling and classroom workflows. The audience, scientific task and evaluation fit the track directly. [01, 06, 07]

**Integrity and logistics**

- Build original work in the permitted window. Do not carry in a completed product. Keep dated commits, dependency notices and provenance of external material. Verify current handover rules for what can enter each phase. Do not invent a requirement to start from scratch if organisers permit earlier Cup work.
- Use public tools and legitimately licensed dependencies. Review commercial, redistribution and showcasing permissions for models, weights, datasets and code separately. Keep previous projects out of the submission.
- No personal or confidential information in submissions or on loaners. No personal login on the competition phone. Observe device terms, confidentiality and limitations on organiser marks or imagery. Use fictional session data and apparatus-only shots.
- HackTracker is organiser instrumentation for the final. Published signals include temperature, battery, memory, processor load, frame rate, device capabilities and agent activity. No live team telemetry or public formula for more vibration, TPU use or maxing out an NPU was established. Leave it intact. Never fabricate counters, simulate hardware acceleration or run busy loops.
- Phone work has 60 final points across functioning software, useful AI/device work and performance/integrity. Optimise for a reliable answer per unit of time and energy. Technical execution and business evidence also matter before the final.
- Any offered credits are optional. Plan for no new spend and no network calls in the core product. No submission, external contact or partnership is implied by this file.

## 04. Scope and priorities

**Release rule** — Finish one defensible lesson before adding another. A working phone experiment must survive interruption and support an accessible answer from start to finish. The following engineering defaults are proposed unless marked as a prior decision or measured result. Change them in response to evidence.

| Order | Deliverable | Keep it when |
|---|---|---|
| P0 | Local Android lesson, accessible controls, camera and timestamps, positioning, practice arc, target identity check, same-direction cycle timing | A phone measures an actual pendulum, including a failure, without network access. |
| P0 | Quality checks, pause and recovery, explicit run history, device movement warning | Contaminated intervals never silently become accepted observations. |
| P0 | Graph editor and accessible point list, commit, reveal, retry, teacher review | A deliberately wrong student point stays wrong until edited by the learner. |
| P0 | Two calibration lengths, independent check, feasible target selection, keep or change, ten full cycles | The learner can make a physical prediction and test it. Hidden length is the fallback when the target rig is unreliable. |
| P0 | Evidence and delivery | A clean build, private session reset, local voice test, measured failures, labelled replay, reproducible demo, short team video and attribution are ready. |
| P1 | Hand occlusion detection, offline explanation router, CPU/GPU profiling | Demonstrate useful on-device AI in the strongest build. Keep the better model only after comparison against a simpler path. Report omissions honestly. |
| P1 | Damping with paper, optional second graph | Same camera pipeline works. The paper modification is repeatable and the difference exceeds observed run variation. |
| P2 | Spring extension and mystery mass | A supervised loan, independent mass reference and enough time exist. |
| Later | Sonometer, resonance, additional languages, coordinate geometry, more lesson packs | Each has a real apparatus, an accessible learner action, independent reference, error checks and field validation. |

**Cut first under pressure** — Internet features, accounts, dashboards, social features, awards, decorative animations, AR, cloud backup, custom model training, generic chatbot, elaborate authentication, decorative vibration, a second apparatus and extra languages without tested voices. Prefer a small working local model to a large unverified download. If the router fails, ship labelled direct controls. Keep meaningful device work and record the AI gap.

**Non-negotiable product properties**

- No new mandatory purchase, printing, second phone, wired network or cloud inference. Installation and preparation may need connectivity. Test the actual lesson disconnected from a cold start.
- Pendulum works with one Android phone and household materials. No claim of a universal, fully independent setup. Show which jobs were assisted.
- The measurement, student's entries, predicted value, observed outcome and physical reference remain separate. No replacing a student prediction with an estimated optimum.
- Expose mistakes and bad runs in review. Keep accessible reject, retry, back, repeat, stop and clear actions. A rejected trial is never counted as a successful measurement.
- A judge choosing a goal must be able to see why the app accepts, rejects or proposes no change. A recorded run cannot appear under a live badge.

## 05. The zero-spend station

### Pack and prepare

| Existing or borrowed item | Preparation | If unavailable |
|---|---|---|
| Phone with rear camera, speaker and stable support | Use a secure existing stand or a stable book support outside the path. Keep the lens, controls and speaker clear. | Borrow support. Never suspend the phone as the bob. |
| String or nonstretch thread and compact light bob | Secure a soft, distinguishable eraser or similar item. Check the knot, fixed pivot and clear travel with supervision. | Borrow lab thread and a suitable bob. Avoid heavy, sharp, breakable or unstable items. |
| Stable pivot and plain background | Fix the pivot to a secure support. Use a contrasting existing wall, notebook cover or plain cloth. Keep bystanders out of frame. | Move to a better station. Do not balance a heavy object above anyone. |
| Borrowed ruler or measuring tape | Measure the taut distance from the suspension point to the centre of the bob at each setting. Recheck after changing knots. Use one reference method. | Timing only. No centimetre accuracy demonstration or invented effective length. |
| Distinguishable repeatable positions | Use existing loops or knots above the active pivot, indexed in tactile order. Verify the position cannot slip. Mark settings A, B, C and so on. | An assistant can change length while the learner decides which setting. Log the assistance. |
| Optional scrap strip, lab spring and weights | Borrow, supervise and test separately. | Skip those lessons. No shopping list. |

### Commission once, check every run

1. Choose a station ID. Record role of helper, preparation time, available positions, independently measured lengths, type of bob, lighting, support and whether position changes can be made by touch. Keep names and faces out.
2. Place the rear camera approximately perpendicular to the plane of motion. The resting bob and both extremes must fit with a margin. Use even lighting. Avoid similar objects, shiny surfaces, moving backgrounds and light directly behind the target. Lock orientation during one measurement.
3. Confirm output works offline. Ask the learner which speech mode and cue style they prefer. Offer an example cue. Make the physical controls reachable outside the swing path. Start a short countdown before release. Avoid touching the mounted phone or playing strong haptics during a capture.
4. At rest establish a stable centre, object appearance and apparent size. Use a small release angle, roughly 5–10° as an initial setup guide. Release gently without a push. Keep motion in one plane. Stop if the apparatus becomes unsafe or the bob starts circling.
5. Observe a complete practice swing. Verify both extremes, contrast, a single consistent target, adequate motion against position noise and phone stability. Give one correction at a time. Confirm from fresh observations. A single tracked frame is insufficient for “Ready”.
6. At each planned position verify repeatability. Start with two bracketing positions and one independent intermediate check. Prefer two or more additional usable stops. A proposed starting range is about 30–60 cm only if the actual station supports it. Never copy example values as live calibration.
7. Keep the pivot, bob, measuring convention, plane and camera geometry unchanged. A planned change between measured stops needs a fresh rest centre and practice arc. A moved camera requires fresh framing. A changed station invalidates dependent calibration until verified again.
8. Stop the bob before anyone adjusts it. Repeat the target setting by touch if possible. Measure the actual setting independently after the answer is locked. A helper may verify it. Label setup help and trial help separately.

If the apparatus is not available, develop against fixtures marked **REPLAY** or **SYNTHETIC**. The completion state remains “live test pending”.

## 06. Target Challenge and recovery

### The primary learner journey

1. **Question first.** “Can you make ten complete swings take a chosen time?” Let the learner predict whether a longer string increases or decreases the time. Store that initial hypothesis separately.
2. **Collect observations.** Time two known lengths using the same cycle definition. Repeat at each anchor. Check an independent middle point excluded from fitting. Ideally collect four or more points for the student graph. Say “ten full cycles”, never use ten passes as shorthand for ten periods.
3. **Construct the graph.** Offer observed length, period, period squared and total elapsed time as labelled quantities. The intended view is horizontal length in cm and vertical mean period squared in s². Offer a raw period view too. Let the student enter, place, inspect and edit each point. Keep errors. Separate the instrument’s calibration line from the student’s choices.
4. **Judge sets a goal.** Show available range, count and a tolerance fixed before the trial. Let the judge choose a supported time or type another one. Do not reveal which setting is best. Reject an impossible or indistinguishable goal before asking the learner to guess. Explain why. Do not secretly replace it.
5. **Student decides.** “Choose a setting, or keep the one you have. What in your graph made you choose it?” Read the intended position, predicted time, units and optional reason back. Confirm once. Preserve the commitment. A wrong but physically safe choice is allowed.
6. **Physical test.** Stop, adjust and frame again. Verify the selected setting by role or measured stop. Do not automatically feed the optimum into the selected setting. Take a fresh ten-cycle reading. Keep predicted and actual time independent.
7. **Review on request.** Speak actual time, signed error relative to the goal, tolerance and whether it was met. The learner chooses when to hear the model suggestion and reference. If the student chose an alternative that meets the target, credit the result. Log which adjustments were made and who made them.
8. **Revise.** “Would you keep this, shorten it or lengthen it? Which observation supports that?” Save revision as a new attempt. Retain the first answer, rejected intervals and help given. A missed goal is a valid scientific outcome.

### Two checks before committing to a goal

This is a proposed implementable policy. Confirm its thresholds on a separate calibration set and lock them before scored runs. Keep the original replay calculations in section 16 unchanged.

- **Check 1, trusted measurement.** Require a valid station, two ordered anchor lengths with positive, increasing times, repeated readings, adequate separation, and a passing independent interior check. If longer appears faster, a check point disagrees beyond tolerance or repeated measurements overlap badly, do not suggest an intervention. Try fresh observations. Never swap labels automatically.
- **Check 2, meaningful choice.** Compute expected times for the available, distinct, physically measured settings. Keep the current position if its expected interval fits the target band. Otherwise find attainable positions. If several succeed, rank first by smallest absolute physical change, then closest expected time, then stable position ID. Show all successful alternatives after commitment. Never call a tiny difference distinguishable when the uncertainty intervals overlap.
- **Provisional engineering defaults.** Begin rehearsals with three independent ten-cycle observations at each anchor, one or more withheld check stops and a proposed goal tolerance of ±0.30 s over ten cycles. Define a conservative working margin `u` as the largest repeat deviation from its setting median plus the largest withheld timing residual plus reference timing resolution. This is a heuristic, not a statistical confidence interval. Missing evidence means uncertainty unknown. For a small prototype a single station-wide margin is easier to explain.
- For goal `g` and tolerance `d`, offer a robust setting only if `abs(predicted - g) + u <= d`. If `abs(predicted - g) - u > d`, it is clearly outside. Other positions are borderline. For a ranked distinction between two settings require separated timing intervals. If uncertainty prevents a clear recommendation, report ambiguity and offer a different target or new repeat. Avoid a claim of unique optimality.
- Derive supported goals from the verified stops. No extrapolation. Return a reason for invalid calibration, unsupported target, poor separation, unavailable physical setting or missing current setting. Only say “keep” when the current setting really qualifies. Before the prediction, expose feasibility alone. The learner can always select “keep” as their own answer.
- Do not tune the allowed tolerance to turn a miss into a hit. Scoring uses actual total for a clean trial against the published tolerance. Track how many goals are rejected as well as how many offered goals are achieved.

### Recovery contract

| Event | What remains | Next action |
|---|---|---|
| View obstructed after four clean cycles | Four complete intervals remain in the audit history. Discard the unfinished interval. | Say “View blocked. Four saved. Clear the view.” Reacquire a stable target and a fresh start crossing. |
| Practice or period lesson, same setup | Accepted periods from several verified segments may contribute to a labelled average. | “Six more complete cycles needed.” Sum accepted intervals only. Exclude the interruption. |
| Timed ten-cycle challenge | Preserve the earlier segment in history. It cannot count toward a new uninterrupted total. | “The timed test needs ten in a row. Restart when ready.” Start the timed counter at zero. |
| Position, bob or pivot changed mid-run | Seal the old run with its setup ID. | Check setup, start a different run and revalidate calibration if required. |
| Wrong graph point, answer or reason | Student work remains visible. | Offer read-back, undo, explanation or a new revision. No measurement rejection. |
| No accessible speech or denied camera | No false readiness. | Offer verified offline alternatives or clearly labelled practice. Never show a practice pass as live. |

### Backup lesson

Have another person set an unknown intermediate length within the calibrated interval. Keep the value out of the app and hidden from the learner. Capture an accepted period. Ask the student for a length estimate and a reason using the graph. Commit, then have the judge measure and enter the independent ruler reference. Reveal student estimate, app estimate and ruler value separately. A measurement outside the calibrated range prompts a retry. If no ruler is available, demonstrate period and direction of change only.

## 07. Screens and accessibility

**Design brief** — A quiet instrument with a large primary action, explicit state, large values with units and a predictable set of controls. Visual polish should make the science easier to follow on a mirrored screen. No essential information can require looking at that mirror.

| Screen | Visible and announced information | Main interactions and expected focus |
|---|---|---|
| 1. Choose lab | Lesson, apparatus, LIVE or PRACTICE, offline voice state, objective | Select lesson, hear objective, answer initial prediction, start, repeat. Focus the selected lesson on return. |
| 2. Check view | One actionable warning or confirmed readiness, both ends checked, phone still | Guided setup, retry, cancel and countdown. Speak “Move phone back” only when the view supports that diagnosis. |
| 3. Measure | Run type, progress, last valid cycle, current issue and next action | Start, pause, recovery, stop. Avoid a stream of per-frame announcements. A lost target takes priority over progress sounds. |
| 4. Plot | Axes, units, point number, observation and typed values | Next or previous, read, edit X or Y, choose step, confirm, undo, play graph, return to observation. Restore focus to changed coordinate. |
| 5. Predict and test | Goal, permitted range, available physical stops, answer draft, locked status | Keep or change, enter value and reason, read back, commit, run, reveal and revise. Keep model answers out of accessibility semantics before reveal. |
| 6. Review | Anonymous attempt, source, rejected reasons, original and revised answer, assistance, observed result and independent check | Expand an observation, replay explanation, hand to teacher, repeat, start new run or clear all session data. |

### Detailed interaction rules

- Use native Compose controls and meaningful semantics, heading order and role, state descriptions, a logical traversal order and reachable actions. Aim for at least 48 dp targets, scalable text, large contrast, consistent placement and clear focus. Support large fonts without clipping controls. Prefer a scrollable column to small fixed cards. Test touch exploration and external keyboard or switch navigation where available. [34]
- The point list is complete without a canvas. “Point three of four. X, length, forty-five centimetres. Y, period squared, one point eight two seconds squared.” Offer numeric entry and plus/minus increments. Start at 1 or 0.1 cm and 0.1 or 0.01 s² with explicit step size. Accept local decimal formatting safely. No drag-only edits or surprise snap to a fitted line.
- Let the student choose axes and units. Indicate invalid syntax immediately. A scientifically wrong but well-formed value remains theirs. If the axes do not support the intended calculation, offer an explanation and allow an explicit revision. Never replace the original entry.
- For graph audio, traverse ordered points with deliberate gaps. Map higher Y to higher pitch over a stated range. Offer a reference tone and speak exact selected values. State when the range changes. Provide next and previous controls independently of playback. Use a short optional tactile cue for a selected point or confirmation. No essential distinction by pitch, vibration or colour alone.
- Use the installed offline Android voice. Confirm the voice works without network access, including after restarting. If unavailable, test a bundled local prompt and digit set with units or a supported screen reader. Do not say “voice ready” because an engine exists. Announce one corrective action, allow repeat, stop stale prompts, lower other audio and avoid talking over TalkBack. [35, 36]
- Limit haptics to useful confirmations and navigation outside capture. Check vibrator availability and settings. Never vibrate the measuring mount. No continuous buzz. Respect an off switch.
- Keep model predictions, hidden settings, physical references and future outcomes out of pre-commit screen text, descriptions, focus order, accessibility announcements, logs visible to the student and assistant responses. A reversible draft precedes confirmation. An explicit reveal follows it.
- Example of a failed run response — “The camera lost the bob after cycle four. That reading was excluded. Your graph is unchanged.” Example of a wrong prediction response — “The run took 0.42 seconds longer than your goal. Would you like to review the graph?” These are scripts for conditions verified by data.
- Test with TalkBack on, screen visually covered without covering the camera, audio-only, haptics off, 200% font scaling, denied permissions, no downloaded voice, interruption, background and resume, and airplane mode. A teammate exercising this path verifies controls only. It cannot establish usability for blind students.

## 08. Engineering architecture

**Default for an empty Android repo** — Kotlin, Android SDK, Jetpack Compose and Material 3, CameraX Preview and ImageAnalysis, coroutines and StateFlow, Android sensors, TextToSpeech and native haptics. Keep domain logic pure Kotlin and deterministic. Prefer a single app module with clear packages and JVM tests initially. If the checkout already has a working architecture, adapt it. Avoid a framework migration for its own sake.

| Boundary | Example location under the app source root | Responsibility and dependency rule |
|---|---|---|
| Lesson and session | `domain/session` | Pure state transition function. Own stage, observation IDs, acknowledgement and reveal policy. |
| Measurement | `domain/measurement` | Ordered samples, invalidation, crossings, periods, segment outcomes. No Android, ML or UI imports. |
| Science | `domain/physics` | Calibrate, estimate, check feasibility, score actual outcomes, provide units and typed errors. |
| Camera and motion | `device/camera` and `device/motion` | Acquire, transform and reduce frames, monitor stability. Emit observations and reasons. |
| Accessibility | `device/feedback` | Local utterance queue, audio cues and vibration policy. Never mutate an observation. |
| Optional models | `device/vision` and `device/language` | Verify model assets and backend. Reject stale or invalid outputs. Return typed results. |
| Presentation | `ui/lesson`, `ui/graph`, `ui/review` | Render immutable public view state, forward commands. No raw reference or hidden solution before reveal. |
| Evidence | `data/session` and `data/fixtures` | In-memory session and immutable snapshots. Clearly labelled fixture input through the same measurement interface. |
| Tests | `src/test`, `src/androidTest`, `src/test/resources` | Domain and reducer checks, Compose semantics and device workflows, plus tiny attributed fixtures. |

Choose the actual application ID after inspecting the repository. A provisional private package such as `org.plotback.lab` is sufficient for local testing. Do not imply ownership of an external domain. Reuse existing Gradle Kotlin DSL, wrapper, Java toolchain and version catalog where compatible. Select compatible stable versions from official metadata at implementation time and pin them. Record SDK versions, dependency coordinates, checksums and reasons for native libraries. Never invent a wrapper JAR, dependency version or hash.

**Data flow**

1. A live analyzer or labelled replay feeds a sample stream. The source is immutable during a run. Camera frames never pass through Compose state.
2. One ordered reducer owns each run. It receives observations in capture order, checks quality and emits completed intervals or rejection reasons. Serialise updates. Drop obsolete work explicitly. A missed sample must leave its real time gap intact.
3. Persist only the numerical evidence necessary for the current lesson. Use bounded buffers. Keep raw video out. Give UI state conflated progress updates, but deliver every irreversible transition once. Do not let rendering or speech backpressure block the analyzer.
4. Present observations read-only alongside a separately editable set of student points. Prediction and reveal logic gate all paths including voice, assistant and review. The same scoring code handles the chosen setting irrespective of source, while the source remains visible.
5. On clear, cancel jobs, invalidate session tokens, stop speech, release camera, model and sensor resources, clear numeric records and return to home. Default to no cross-session personal history. Persist settings only if safe. Process death must never cause a live interval to continue across a restart.

### Thin interface sketch, adapt to actual code

```kotlin
enum class Origin { LIVE, REPLAY, SYNTHETIC, MANUAL }
data class Sample(
    val runId: String, val tNs: Long, val signedPositionPx: Double?,
    val areaPx2: Double?, val issues: Set<Issue>
)
data class Interval(
    val segmentId: Int, val startNs: Long, val endNs: Long
)
data class Anchor(val lengthCm: Double, val tenSeconds: Double)
interface CycleEngine {
    fun push(sample: Sample): List<MeasurementEvent>
    fun interrupt(reason: Issue): List<MeasurementEvent>
}
interface GoalPlanner {
    fun evaluate(station: CheckedStation, targetSeconds: Double): GoalDecision
}
```

This sketch leaves domain types for the implementing team. Reject NaN, infinity, negative elapsed time, duplicate IDs, impossible lengths and mismatched units at boundaries. Expose typed failure reasons instead of making zero a missing-value sentinel. Use Double for derived values and Long for native timestamps. Subtract a local origin before converting timestamps to floating seconds. Round only for display.

## 09. State, records and failure policy

### Transitions

| State | Permitted next events | Required invariant |
|---|---|---|
| HOME → SETUP | Select lesson and source, check device capabilities | LIVE requires permission. Other sources are explicitly labelled and audible. |
| SETUP → PRACTICE | Establish rest, framing, mount and voice | No timing is counted yet. |
| PRACTICE → ARMED | Confirm reliable arc and identity | Start with a fresh crossing detector and empty timed counter. |
| ARMED → CAPTURING | First qualifying rising crossing | Crossing one means zero complete cycles. |
| CAPTURING → PAUSED | Lost target, gap, user pause, motion or ambiguity | Seal contaminated interval, drop open crossing and clear any provisional transitions. |
| PAUSED → PRACTICE | User retries and setup is rechecked | New segment, no interpolation across lost time. |
| CAPTURING → OBSERVED | Required valid cycles reached and any pending flags resolved | Freeze evidence snapshot before speaking the result. |
| OBSERVED → SETUP or GRAPH | Repeat, change position or inspect | New measurement gets a new ID. Original stays intact. |
| GRAPH → DRAFT → COMMITTED | Enter and explicitly confirm a physical prediction | Record exact graph revision, question, tolerance and answer. |
| COMMITTED → SETUP → OBSERVED | Fresh challenge measurement | The committed answer stays locked through retries and backgrounding. |
| OBSERVED → REVEALED → REVIEW | Learner requests result and optional comparison | Reveal only after the required commitment and valid observation for that lesson. |
| REVIEW → DRAFT or HOME | Revise, repeat or clear | Link revisions. A reset must clear hidden state as well as visible state. |

Represent measurement status separately from lesson stage so that taking a new measurement cannot bypass a previous commitment. Hidden-length trials capture before the answer. Target Challenge trials capture after the answer. An aborted attempt is reviewable with its reason. Clearing an active session is a deliberate, accessible action.

### Minimum evidence contract

| Record | Required fields |
|---|---|
| Session | Random local ID, schema version, mode, lesson, station revision, selected voice mode, nonidentifying capability flags |
| Setup | Setup revision, measured positions and units, measurement method, assistance by role, fitted anchor IDs, independent check IDs, invalidation reason |
| Run | ID, parent attempt, source, rig revision, position if known, timing method, goal count, segment IDs, status, selected backend, relevant configuration version |
| Interval | ID, segment, start and end offsets, elapsed seconds, quality result, reason or null, committed or provisional |
| Observation | ID, accepted interval IDs, N, total and mean, dispersion, rejection counts, unit, reference to raw numeric evidence if retained |
| Student point | Observation ID, selected quantities, axis order, unit, entered values, revision, prior revision, undo event |
| Prediction | Question and goal, tolerance fixed before trial, chosen position or keep, student value and unit, optional reason category, graph revision, lock and reveal state |
| Reference | Independent measured value, unit, method, role, availability and resolution. Distinguish check readings from final validation readings. |
| Outcome | Observed value, student difference, model difference, signed and absolute errors, assistance and actual state. Include “no independent check”. |

Keep submitted examples anonymous. Avoid names, free-text personal data, stable device identifiers, location, raw questions, photos, video or audio. Use elapsed offsets instead of wall-clock identifiers. The user can see and clear the local session. If a testing export is requested, use an explicit, reviewed, anonymous export separated from the student app. Avoid telemetry by default.

### Reason codes and exact behaviour

- `NO_TARGET`, `MULTIPLE_TARGETS`, `CLIPPED`, `LOW_CONTRAST`, `SMALL_ARC` → no count, explain the one actionable issue, recheck a practice arc.
- `TIME_GAP`, `NON_MONOTONIC_TIME`, `FROZEN_POSITION`, `TRACK_SWITCH`, `HAND_OVERLAP`, `PHONE_MOVED`, `USER_PAUSE`, `BACKGROUND` → invalidate affected open or provisional periods. Preserve untainted history. Never synthesize a missing crossing.
- `UNSTABLE_PERIOD`, `CALIBRATION_FAILED`, `OUT_OF_RANGE`, `AMBIGUOUS_GOAL`, `SETUP_CHANGED` → no definitive forecast. Give a repeat, reposition or recalibration option.
- `CAMERA_DENIED`, `VOICE_UNAVAILABLE`, `SENSOR_UNAVAILABLE`, `MODEL_UNAVAILABLE`, `MODEL_TIMEOUT` → state the exact remaining functionality. Missing gyro allows a tested visual stability fallback with a capability warning. Missing camera prevents live capture. Missing model leaves explicit rules and review actions.
- Accessibility announcement keys should be stable, localisable and deduplicated. A generic “signal uncertain” is more honest than blaming a hand if no hand was observed.

## 10. Capture and tracking

### CameraX baseline [25–27]

1. Bind Preview and ImageAnalysis to lifecycle. Use the rear camera and an analysis executor independent of UI. Begin with a modest supported resolution such as 640 × 480 equivalent at a requested 30 fps. Inspect the negotiated resolution and delivered cadence. Use `STRATEGY_KEEP_ONLY_LATEST`. Always close `ImageProxy` in a `finally` block, including early returns. If using asynchronous inference, transfer an owned downscaled copy before releasing the image.
2. Use `imageInfo.timestamp` in nanoseconds for measurement. Never time with frame number divided by nominal fps, speech timing or callback arrival. Check monotonic order and cadence distribution. Use one coordinate system after rotation, crop, scale and mirroring. Respect YUV plane row and pixel strides. Unit-test the transformation on landscape and portrait examples.
3. Learn a small rest-region colour or luminance signature and background. Prototype a threshold mask and connected components with size, aspect, contrast, motion continuity and border checks. Use simple Kotlin first, or OpenCV if it materially simplifies segmentation. Skip hand-drawn regions as a required nonvisual step. If automatic selection cannot isolate the bob, offer a contrast or framing correction.
4. Score candidates against last trusted size, expected path and limited displacement. Use the stable rest centre or a well-observed symmetric practice arc as the zero. If pivot and bob are reliably visible, angle relative to vertical is possible. A one-dimensional horizontal displacement is sufficient for timing in a controlled view. Lock the centre for each segment. Never chase the current bob with a moving zero.
5. Require one unambiguous candidate. Ambiguous similar objects, abrupt scale or position changes, object near edge, sustained near-constant measurements, erratic motion or inadequate amplitude cause a pause. A tracker may predict the next search region. Never count a predicted or interpolated path through an obstruction.
6. Start with a timestamp discontinuity candidate above 100 ms for cameras near 30 fps, informed by the replay only. Measure normal jitter before tuning. Maintain separate checks for repeated coordinates or duplicate frames despite advancing time. Distinguish a normal smooth turnaround from a freeze using prior motion, local variance, image evidence and expected travel. Revoke intervals touching a newly identified suspect span. A short rolling delay before finalising a crossing can prevent premature publication.
7. Use a hysteresis band based on stationary tracking noise and measured swing span. Arm on a clear negative excursion, interpolate the adjacent sign-changing pair, then confirm positive travel beyond the band. Do not count a second crossing until a corresponding return and fresh negative excursion. Reject micro-jitter, reverse direction, incomplete cycles or a zero plateau with ambiguous timing. Check plausibility against clean practice periods without forcing a value to match theory.
8. Treat accelerometer and gyro as a phone movement warning. Remove the static gravity baseline for the movement feature, measure stillness at setup and calibrate thresholds for this phone. A shared timebase with motion events requires a verified timestamp source, such as Camera2 REALTIME. If clocks are unrelated, use a conservative asynchronous pause and fresh setup. No unverified frame-level fusion.
9. On lifecycle stop, orientation change, camera rebinding or permission loss, end the segment. On return, re-establish framing and state. Close executors and unregister sensors. Bound buffers and avoid per-frame bitmap conversion on the main thread.
10. Apply exactly these rules to replay where the needed evidence is present. An angle-only trace cannot validate camera segmentation, hand detection or sensor fusion.

### Camera tests worth more than another model

Test a second object with similar colour, a sleeve crossing behind the path, a hand beside versus on the path, a pause near an extremum, an abrupt movement of the phone while the bob is still, a very small swing, missed frames around zero, repeated coordinates with fresh timestamps, a changed knot, an off-axis swing and equal-looking peaks. Check correct target identity and false rejections as well as period error. If tracking requires a particular marker, disclose it. Do not claim arbitrary-object recognition.

## 11. Physics and decision mathematics

### Pendulum

Take a stable signed displacement and consecutive valid samples bracketing an increasing zero. A complete cycle runs between equivalent crossings in the same direction. A crossing in the opposite direction is approximately half a cycle away.

```text
t_cross = t0 - x0 * (t1 - t0) / (x1 - x0)       when x0 < 0 <= x1
cycle_i = crossing[i+1] - crossing[i]             same segment only
N contiguous cycles require N + 1 accepted crossing times
total_N = crossing[N] - crossing[0]
mean_T = total_N / N
period_squared = mean_T * mean_T
small-angle check only: T ≈ 2π sqrt(L_metres / 9.81)
```

Use SI internally or explicit unit suffixes. Do not confuse cm with m, Hz with seconds, totals with means, squaring a mean with averaging squared values, or full cycles with passes. A robust median is a diagnostic alongside the actual total. It must never hide dropped cycles. The ideal formula is a plausibility check under small-angle assumptions, not independent ground truth. [19]

### Two-point interpolation and its inverse

```text
A = (La, Ta), B = (Lb, Tb), ordered by length
L_est = La + (Lb - La) * (T*T - Ta*Ta) / (Tb*Tb - Ta*Ta)
T_est(L) = sqrt(Ta*Ta + (L-La)/(Lb-La) * (Tb*Tb-Ta*Ta))
ten_est(L) = 10 * T_est(L)
L_goal = L_est evaluated at T = goal_seconds / 10
```

The same algebra works with ten-cycle totals in every time slot. Do not mix totals and means. Require finite positive lengths and times, resolvable separation, positive slope and a query within the calibrated interval. Keep more precision than the displayed value. Map an interpolated length to the available physical stops under section 06. Do not assume an arbitrary fractional centimetre can be set. Example only — 30 cm at 1.10 s and 60 cm at 1.56 s yield about 45.02 cm at 1.35 s.

Hold out a middle length and compare with an independent ruler measurement. Check multiple repeats and retest after setup changes. Consistent period estimates do not prove correct physical length. Mistaking the knot for the pivot or using an edge of the bob can shift every value. Reusing the check point for tuning makes it a calibration point. Reserve a different final test.

### Damping lesson

Measure peak displacement on the same side relative to the rest centre. Keep release angle, bob, camera, pivot and scale stable. Compare `abs(peak_5) / abs(peak_0)` after five complete cycles with and without a small scrap paper strip. Use corresponding full cycles, not five alternating extrema. Reject missing peaks, out-of-plane motion and amplitudes near noise. Repeat in alternating order. Ask which retains more motion and whether the difference exceeds run variation. Changing the strip can change more than drag. Avoid claiming a measured drag coefficient. [20]

### Borrowed spring and mystery mass

- Use a supervised vertical lab spring, fixed hanger, known labelled loads, safe range, stable stand, coplanar ruler and independent check mass. Keep the hanger constant. Stay within the lab’s permitted loads. Stop if the zero changes or the extension is not reversible.
- Collect at least four calibration loads across the working range and reserve separate unknown loads. Measure stable equilibrium after settling from both directions. Dynamic trials need small vertical motion and the same complete-cycle rules. Camera distance changes invalidate the ruler mapping. A ruler in the same plane is sufficient. ArUco and planar homography are optional if reference marks already exist. A homography does not correct motion out of plane. [22, 23, 28, 29]
- Fit `extension = a + b × mass` and `period² = c + d × mass` using ordinary least squares with free intercepts. For data pairs `(m, y)`, slope is `sum((m-mean_m)*(y-mean_y))/sum((m-mean_m)^2)` and intercept is `mean_y - slope*mean_m`. Invert each line separately. Require physical slopes, sufficient span, stable residuals and no extrapolation. Do not force the dynamic fit through zero. [24]
- Compare the two estimates with an independent reference. Report both errors and disagreement. Do not average out disagreement. Both can share the same wrong calibration label. Without an independently verified load, present an unverified estimate only.
- Later, sonometer work may use short ephemeral AudioRecord windows, YIN pitch estimation, a stable known tone, noise rejection and a reference instrument. Resonance still needs suitable equipment and an independent length or frequency. Keep microphone permission out of the pendulum build. [04, 42, 43]

## 12. On-device AI and performance

### Every capability has a job

| Capability | Job | Evidence to collect |
|---|---|---|
| Camera and CPU | Track the bob, recover crossings, validate measurements, compute graph and outcomes | Delivered frames, processed frames, p50 and p95 analysis time, gaps, retained cycles, reference error |
| On-device vision | Detect a hand overlapping the moving target or a relevant part of the travel path | Labelled true and false pauses, missed intrusions, delay and valid-run retention vs geometric checks alone |
| GPU | Trial MediaPipe GPU inference alongside preview | Same workload on CPU vs GPU, rendering stalls, thermal trend and feedback delay |
| NPU if genuinely supported | Separate compatible model and runtime for inference | Runtime identity, accelerator selection and evidence of executed delegated operations. Record any CPU fallback. |
| Gyroscope and accelerometer | Distinguish camera or mount movement from object motion | Still-object tests while moving the phone, false triggers, recovery |
| Speaker, touch and vibration | Nonvisual navigation, numeric read-back, editable graph, acknowledgement | Task completion, focus order, interruptions, support without vibration |
| Local language model | Convert an optional question to an allowed action on recorded evidence | Correct routes vs simple baseline, memory, first response, blocked leaks, offline availability |
| Microphone | Only a validated future sound experiment | No microphone permission for current core. No recording a class to look technically busy. |

### Vision integration [30–33]

Start with deterministic tracking and a quality baseline. Use MediaPipe Hand Landmarker in live-stream mode on timestamped reduced frames. Apply the same crop and rotation transform to hand bounds and bob coordinates. A hand at the edge of the image is not automatically interference. Test intersection with the bob neighbourhood and swept path, growth of uncertainty and temporal persistence. Associate every result with a run token and input timestamp. A late callback from a prior run has no authority. A missing callback is unknown, not proof of an empty image.

A/B test the same fault sequence with vision off and on. If the model is busy, permit frame skips on the model path only. Keep counting independent of inference latency. If a late result indicates a fault inside a provisional segment, mark that interval invalid before publishing. If the backend misses its deadline and deterministic quality is insufficient, pause. Make timeouts visible. Keep full-rate capture only when it improves evidence.

MediaPipe CPU and GPU delegates are the primary comparison. A Qualcomm AI Hub hand export with a compatible LiteRT or QNN runtime is an optional separate experiment. Verify device, SDK, licence, model input and output semantics, preprocessing and postprocessing. A model file on disk or a delegate initialisation message is insufficient evidence of NPU execution. Never label a GPU result as TPU or NPU.

### Local questions [38–41]

Candidate model is Qwen2.5-0.5B-Instruct, GGUF Q4_K_M, via a tested llama.cpp Android binding. The published file is about 491 MB. Runtime memory is a separate measurement. Stage approved assets before the offline test, verify integrity and licence, and avoid committing weights to Git by default. Keep the base APK usable without them. Avoid loading large models during live capture.

1. After measurement, accept accessible typed input or a direct action. Supply only eligible numeric event IDs and allowed intents. Do not put unrevealed answers in the model context.
2. Use constrained output, such as `{"intent":"EXPLAIN_RETRY","eventId":"e7"}`. Validate schema, permitted intent, event ownership, current state and allowed comparisons. Reject unknown keys, arbitrary IDs and malformed output. A model cannot edit observations, unlock a reveal, operate the phone, change settings or grade work.
3. Kotlin selects the exact recorded values and a reviewed explanation. Unknown event, ambiguity, timeout or unsupported request returns a short menu. Clear the question when done.
4. Test at least 30 fixed, held-out paraphrases, including ambiguous, unsupported and answer-seeking questions. Compare keyword routing with the local model on identical inputs. Proposed acceptance is at least 27 correct routes, zero fabricated readings and zero pre-commit leaks. Retain direct controls if the model adds no measurable value.

| Intent | Example | Permitted result |
|---|---|---|
| EXPLAIN_RETRY | “Did I get the fourth one wrong?” | If the record says four good cycles followed by obstruction, read exactly that. Never imply the student's work was wrong. |
| READ_POINT | “Read the third point again.” | Read the selected saved point and its units. |
| COMPARE_RUNS | “Which run took longer?” | Compare only eligible observations with comparable units, cycle counts and provenance. |
| UNKNOWN | “Tell me the hidden reference now.” | Decline the reveal, identify the next permitted action and leave state untouched. |

### Performance protocol [37]

- Record build revision, phone model, OS, analysis resolution, requested and observed cadence, charge state, brightness, thermal status, runtime and delegate. Explicitly identify unavailable metrics. Keep a separate record per device.
- Compare a baseline and each viable backend on the same 15-minute workload, in comparable conditions after cooling. Recheck the selected configuration for 30 minutes. Include multiple runs, scripted failures, graph playback, explanation requests and normal speech.
- Separate frame analysis latency from first useful warning latency. Use a common monotonic clock for local events. Measure physical event to audible feedback separately with an independent method when available. TTS enqueue time is not audible onset. Report sample count, p50, p95 and worst case. Include first vs final five minutes.
- Track gap rate, invalid cycles, completion, false stops, memory peak, startup, battery percentage-point change and permitted thermal data. A lower inference time that increases lost measurements fails the comparison.
- Use permitted local traces such as Perfetto where available. Respect device rules. Do not alter organiser instrumentation. If performance deteriorates, reduce optional model cadence or analysis resolution, switch to a proven backend or stop optional inference. Recheck accuracy after every change.

## 13. Build order

### M0 | Establish the real starting point

This snapshot ends before implementation. When Suhas asks Codex to start, inspect first. These are examples for the coding agent to run in its own compatible Linux environment, not instructions to ask Suhas to install Codex CLI.

```sh
pwd
git rev-parse --show-toplevel
git status --short --branch
git log -3 --oneline
find . -maxdepth 4 -type f \( -name AGENTS.md -o -name settings.gradle.kts -o -name settings.gradle -o -name gradlew -o -name libs.versions.toml -o -name AndroidManifest.xml \) -print
java -version
command -v gradle
command -v sdkmanager
command -v adb
```

Check existing build instructions and parent project guidance. Inspect only the relevant SDK paths. Do not dump environment variables, secrets or private files. Identify the wrapper version, AGP, Gradle JDK, compile and minimum SDK, available platforms, build tools, network or cache restrictions and attached devices. An empty Git history is possible.

**Deliverable** — Record the real repo path relative to root, branch, baseline, current event stage, approved scope, existing tests and missing prerequisites in section 00. Add the short bridge where appropriate. If the repo contains only this document and implementation is authorised, start M1. If the stage permits planning only, finish setup, submission copy, apparatus rehearsal plan and validation protocol. Never create fake results to fill the checkpoint.

### Implementation milestones and gates

| Step | Implement one coherent change | Exit check |
|---|---|---|
| M1 | Small native app shell, unit-aware period and interpolation functions, sample types and tests from section 16. Add explicit fixture mode. | App builds where SDK is available. Tests cover same-direction cycles, missing samples and invalid ranges. Practice is announced. |
| M2 | Connect camera permission, Preview and real analyzer. Show timestamp cadence, target centre and motion quality without storing frames. | Real phone identifies stationary and moving bob. Denial and lifecycle stop work. No resource leaks on repeat. |
| M3 | Add practice arc, directional crossing detector, contamination handling, motion warning and restart policy. | Correctly time an independent clean run, interrupt at four, recover, and show the measured difference between practice and scored modes. |
| M4 | Connect accessible controls, speech, student point list, graph and immutable revisions. | Finish one lesson without a visual-only control. Student can deliberately enter a wrong point, read it, undo and see its history. |
| M5 | Add calibration, independent check, feasible goals, keep/change, lock, live verification, reveal, retry and teacher summary. Implement hidden-length fallback with the same observation contract. | Demonstrate achievable, already good, impossible and ambiguous goals. No answer leaks. Judge can supply a withheld reference. |
| M6 | Add hand overlap on a separate path, measure effect, profile CPU/GPU. Add the local router only if the lesson remains stable. | Side-by-side results, honest backend identification, offline restart and fallback. No unsupported claims. |
| M7 | Run validation, privacy checks, accessibility pilot if possible, performance soak, backup demo and reproducible build. | Archive honest run counts, failures, tested revision, dependency notices and final pitch. |
| M8 | Optional damping or borrowed spring only after M1–M7 are stable. | Adds a genuinely different scientific task with a repeatable reference. Otherwise defer. |

Work can proceed in parallel across teammates on the agreed contracts. Integrate a small working path daily. Keep the active task focused. Do not use a milestone label to postpone a presently requested fix.

### Verification commands and failure handling

Inspect the actual build scripts and available tasks before executing project code. With a trusted wrapper and conventional `:app` module, adapt these commands as needed.

```sh
./gradlew --version
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --stacktrace
git diff --check
```

With a permitted attached Android test device only, verify it is the intended device and avoid publishing its serial. Run the project’s instrumented tests, for example `./gradlew :app:connectedDebugAndroidTest`. Install the debug variant on a test phone only when in scope. Report the actual APK path, variant and revision if produced. A debug install is not a signed public release.

- No SDK or blocked downloads → try compatible installed tooling, approved caches or environment setup. Keep writing and testing pure functions and fixtures where possible. Name the exact failed task and missing dependency. A Python calculation is a reference and never a substitute for a compiled Kotlin test.
- No phone → run available JVM, lint, build and emulator checks. Leave real latency, motion, optics, TalkBack and accelerator evidence pending. Give Suhas only the next small physical test when needed.
- Do not commit local.properties, signing credentials, secrets, private SDK paths, local caches, build output, private APKs, unreviewed model binaries, recordings or identifiable pilot data. Retain legitimate wrapper files, scripts, dependency notices, test inputs and documented rebuild steps.
- Keep app runtime offline. Dependency installation is a separate engineering activity. Do not add network access or a backend just to make setup easier. Inspect the merged manifest before the demo.
- A passing code review includes state transitions, boundary units, accessibility labels, lifecycle release, permission failure, offline behaviour, data provenance and preservation of prior student work. Avoid unrelated formatting changes.

## 14. Validation and release evidence

**Targets, not results.** Freeze protocol and thresholds before evaluation. Count every attempt, including rejected good trials. Report a shortfall with the denominator. Do not relabel rehearsal data as held-out validation. If time is limited, report the subset actually completed.

| Test | Design | Proposed target |
|---|---|---|
| Clean capture | 100 attempts, e.g. 5 positions × 2 backgrounds × 2 light conditions × 5 releases. Pre-label ground truth independently. | At least 95 valid successful runs. Show failures by condition. |
| Fault rejection | 50 deliberate faults, e.g. 10 each of obstruction, identity confusion, mount movement, frame loss and frozen coordinates. Separate physical from injected faults. | Zero silently accepted affected intervals in that sample. Count misses, correct pauses, wrong reasons and recovery delays. |
| Period accuracy | Independently timed same-direction crossings from a separate video or reference instrument. Compare identical cycles. | Median absolute relative error under 2%. Also show worst, p95, sample count and rejects. |
| Hidden length | 10 trials with new concealed lengths or independently reset stations. Record ruler resolution, bob centre and helper. | Median absolute error at most 1 cm. Show maximum and out-of-range count. |
| Target Challenge | Randomise feasible, already-good, infeasible and borderline requests. Separate the planner’s choice from the student’s actual answer. | Publish offered count, abstentions, correct no-change decisions, clean hits within locked tolerance, misses, retries and worst error. Do not invent a winning percentage. |
| Spring, conditional | 10 held-out known loads excluded from calibration. Evaluate static and dynamic separately. | Each method’s median absolute percentage error at most 5%. Show disagreement and exclusions. |
| Offline | Fresh cold launch, airplane mode, Wi-Fi off, no cached response, local voice checked, optional model present and absent | 100% of attempted core flows work offline. List denominator and what was installed beforehand. |
| Sustained use | 30 minutes on selected backend, first/last comparison and permitted metrics | No crash, stuck camera, lost confirmed work or silent acceptance under heat. Record degradation. |
| Language | 30 held-out paraphrases and unsupported requests compared with keyword routing | At least 27 correct. Zero answer leaks or invented readings. |
| Accessibility | Aim for 3 or more consenting blind or low-vision adults and an educator, when available. Compare preferred method and PlotBack. | Report each task, time, help, confusion, recovery and feedback. No generalisation from a small pilot. |
| Teacher cues | Matched 20-cycle activity with the usual method and app, same setup and counting convention | Aim for at most two human counting cues during the app run. Show all other assistance and setup costs separately. |

### What success means

A clean capture succeeds only when the intended object is tracked, cycle count is correct, a complete valid value is produced and no unreported intervention was required. Report unassisted and assisted results separately. An invalid attempt followed by a successful retry is two attempts. Recovery quality is measured independently. Do not pool physically induced errors with synthetic ones in a headline number.

- Absolute relative period error in percent = `100 × abs(T_app - T_ref) / T_ref` for a positive verified reference. Absolute length error in cm = `abs(L_est - L_ref)`. Signed challenge error = `measured_elapsed - chosen_goal`. A positive value means too slow.
- Report performance conditional on acceptance together with coverage. Include accepted clean / all clean, falsely rejected clean / all clean, affected intervals silently accepted / labelled affected intervals and affected trials missed / all fault trials. No observations means unavailable.
- Independent timing can use a borrowed reference video with actual timestamps and manual frame annotations. If only one phone exists, use a borrowed stopwatch over multiple cycles and report reaction-time limitations. A formula derived from the same input, or the same camera code run twice, cannot independently verify accuracy.
- Use a fresh final test set after threshold tuning. Never remove the worst error from the report. Do not publish a class-wide outcome, accuracy guarantee or real-user benefit from a controlled demo.

### Accessibility pilot script

Explain purpose and risks, allow stopping at any point and request consent before any evaluation. Prefer adult volunteers for first trials. Follow the institution’s permission and safeguarding procedures for any school activity. No registration data or participant media in the submission. Do not recruit or contact anyone without Suhas’s authorisation.

1. Ask about the person's preferred access method and normal classroom workflow. Keep existing tactile alternatives available. Offer a short practice lesson.
2. Compare the same scientific tasks using their usual method and the phone. Alternate order when possible. Log assistance with support setup, length change, release, timing, graph entry, recovery and interpretation separately.
3. Ask for an intentional interruption. Then ask the learner to identify the last valid result, resume, enter and revise a point, commit a prediction and explain the difference. Wait before helping unless safety requires intervention.
4. Ask “What did you think the phone measured?”, “What did you trust least?”, “When did you need help?” and “What would you keep from your usual method?” Record anonymous task-level observations. A second educator should be able to repeat the lesson from the written setup.
5. If no participant is available, state exactly which developer accessibility checks passed and that direct validation is pending. Never present a blindfold exercise as user research.

### Test record template

```text
revision,source,device_class,station_revision,trial_id,lesson,condition,backend,
reference_method,reference_value,reference_unit,cycle_count,accepted_count,
rejected_count,first_fault,observed_value,observed_unit,target_s,tolerance_s,
commit_before_reveal,help_setup,help_count,help_other,recovery_ms,outcome
```

Use one row per attempt with blank unavailable values. Store detailed interval records by trial ID where needed. Keep assisted, calibration, development, holdout and demo attempts distinguishable. Never include full device IDs, school names, private comments or raw media.

## 15. Evidence already available

### What the research actually tested

A desktop replay used ten published pendulum angle traces, the first 20 seconds per trace, from Marco Polo Moreno de Souza, SimuFísica Pendulum Tracker, Zenodo v1, 2025, [DOI 10.5281/zenodo.15569631](https://doi.org/10.5281/zenodo.15569631), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) [21]. The following is a derived summary. The time-angle data were truncated, increasing zero crossings interpolated and periods calculated. Traces were selected for a common observation window. An additional short 23.5 cm record was excluded. Lengths are file labels, not independently verified physical measurements. Different recordings are not one calibrated station.

**Hidden-length replay** used all complete periods in each window, anchored on the 34.2 and 63.3 cm labels. Seven of the other eight estimates were within 0.5 cm of their labels. The 44.2 cm record yielded about 40.43 cm, an error of 3.77 cm. Its first and last five mean periods differed by approximately 0.094%. Cause unknown. A stable stream can be systematically wrong. Keep the outlier, avoid causal speculation and require a check length.

**Target replay** used the first ten full intervals only. The anchors took 11.770914 and 15.965779 seconds. Predict time at each of the eight remaining labelled records using squared-time interpolation, then choose the closest expected total to each requested goal. Use input order on ties. Two records share a 37.3 cm label. This exploratory calculation did not enforce the later uncertainty policy, current position or no-change rule.

| Goal, s | Continuous estimate, cm | Chosen label, cm | Predicted total, s | Trace total, s | Absolute miss, s |
|---:|---:|---:|---:|---:|---:|
| 12.00 | 35.56 | 37.3 | 12.286 | 12.319 | 0.319 |
| 12.50 | 38.63 | 37.3 | 12.286 | 12.319 | 0.181 |
| 13.00 | 41.81 | 40.2 | 12.749 | 12.756 | 0.244 |
| 13.50 | 45.13 | 45.8 | 13.599 | 13.677 | 0.177 |
| 14.00 | 48.57 | 46.6 | 13.716 | 13.723 | 0.277 |
| 14.50 | 52.13 | 51.7 | 14.440 | 14.461 | 0.039 |
| 15.00 | 55.82 | 57.3 | 15.196 | 15.241 | 0.241 |
| 15.50 | 59.63 | 57.3 | 15.196 | 15.241 | 0.259 |

The 14.50 s example is a useful illustration. The 12.00 s example misses the proposed ±0.30 s rehearsal tolerance. The 44.2 cm candidate by itself predicts 13.362 s and actually takes 12.793 s. Do not select only favourable examples. Several goals reuse the same data. This is neither eight independent live trials nor a validation of v1.2 preflight.

### Fault injection

For each of ten traces, insert a single 0.8 s fault at each of 100 evenly spaced start times from 2 to 16 seconds inclusive. In one experiment remove all samples in the half-open fault window. In another hold the last preceding position while timestamps advance. Count trials containing any period above 1.5 times that trace's clean mean. Each condition has 1,000 overlapping simulated trials.

| Applied checks | Dropped samples, affected trials | Frozen coordinates, affected trials |
|---|---:|---:|
| None | 251 | 256 |
| Split gaps above 100 ms | 0 | 256 |
| Split gaps and reject stationary stretches | 0 | 0 |

In this replay, reset a position anchor whenever the angle changes by more than 0.05° from that anchor. Mark a stretch whose elapsed time reaches at least 0.15 s without such a reset. Remove marked stretches and split again across gaps. At original resolution the filters retained 139 of 139 clean intervals. At whole-degree resolution they retained only 112. The unguarded median period changed by just 0.048% at the 95th percentile in the freeze experiment despite 256 trials containing an oversized interval. Median accuracy alone conceals important faults.

These checks do not detect all short cycles, plausible false trajectories or wrong physical setups. Angular resolution and pixel resolution are different. No claim of perfect rejection on real camera input follows. An exploratory computer-vision exercise on existing video also tried coloured-component detection. It was not a blind evaluation of a classroom or target phone. Keep video experiments out of headline accuracy claims.

### Spring replay

Pearson's teacher example [24] gives seven calibration loads and a separate object with a measured mass of 318 g and period 0.560 s. For the same seven observations, forcing the squared-period fit through zero gives about 344.48 g, an 8.33% error. Fitting an intercept gives about 310.78 g, a 2.27% error. Leaving out each of the five interior calibration loads in turn gives mean absolute errors about 27.13 g and 3.84 g respectively. These data justify testing an intercept. They do not prove an accuracy bound. Scaling every training mass by 1.10 changes the inverse estimate by that same factor despite identical periods. Independent physical checks matter.

### Prior working materials and their limits

| Earlier item | Reusable part | Boundaries |
|---|---|---|
| `PlotBack_Decision.pdf` and `PlotBack_Kit.zip` | Original selection logic and coordinate-graph interaction | Earlier geometry exploration. Do not assume any Android implementation or import old scores. |
| `PlotBack_Lab_v1.pdf` | 32-page team handbook, station, graph, lessons, privacy, references and team plan | Target Challenge now leads. Earlier hidden-length demo and smaller tests are retained as fallbacks or superseded. |
| `PlotBack_Evidence.html` | Numerical replay of losses, freezes, rounding and spring bias | Desktop evidence, separate from live phone results. |
| `EkAur-Final-Comparison.pdf` | Feasibility, physical choices, minimal change | Other project. No workshop claims transfer. |
| `BolBoard-Relay.pdf` | Ambiguity checks, agency, deliberate confirmation | Other project. No AAC accuracy claims transfer. |

These files are provenance, not required imports. If provided later, review them only for the details required. No external assistant has to retrieve private previous conversations to start.

## 16. Runnable reference check

Copy just the following Python block to a temporary file and run `python3 reference_check.py` with normal assertions enabled. No downloads, third-party packages, camera or old files required. The ten tuples contain derived summaries from [21], ordered by source ID. Keep this block as an independent numerical oracle for Kotlin tests. It reproduces the summary calculations, a simple interruption case and rejection checks. The 2,000 full-signal injections require the original time series and the section 15 method.

```python
from math import isfinite, sqrt, isclose
from statistics import mean

# id, label in cm, all-valid mean period in s, first ten total in s, source file
# Adapted from Moreno de Souza, Zenodo 15569631, CC BY 4.0.
records = [
    (9, 34.2, 1.177566787301, 11.770913888311, "dados-quarto-esfera-34.2cm.txt"),
    (11, 37.3, 1.231872560309, 12.318836811057, "dados-quarto-esfera-37.3cm.csv"),
    (15, 40.2, 1.275364286908, 12.756098455878, "dados-quarto-esfera-40.2cm.txt"),
    (17, 46.6, 1.372717703536, 13.722756187528, "dados-quarto-esfera-46.6cm.txt"),
    (19, 51.7, 1.445330114667, 14.460782375045, "dados-quarto-esfera-51.7cm.txt"),
    (21, 57.3, 1.523810263517, 15.240584055709, "dados-quarto-esfera-57.3cm.txt"),
    (27, 63.3, 1.597638300899, 15.965779082798, "dados-quarto-esfera-63.3_v2cm.txt"),
    (33, 44.2, 1.279135129965, 12.792881850729, "dados-sala-cadeado-44.2cm.txt"),
    (37, 37.3, 1.232973062961, 12.325533439689, "dados-sala-esfera-37.3cm.txt"),
    (45, 45.8, 1.367633287990, 13.676952761006, "L=45.8cm.txt"),
]
r = {row[0]: row for row in records}
tests = [row for row in records if row[0] not in (9, 27)]

def interp(x, a, b, u, v):
    if not all(isfinite(z) for z in (x, a, b, u, v)):
        raise ValueError("nonfinite")
    if not (0 < a < b and 0 < u < v and a <= x <= b):
        raise ValueError("range or anchors")
    return u + (v-u)*(x-a)/(b-a)

def length(t, col):
    if not isfinite(t) or t <= 0:
        raise ValueError("bad time")
    return interp(t*t, r[9][col]**2, r[27][col]**2, r[9][1], r[27][1])

def predict(cm):
    return sqrt(interp(cm, r[9][1], r[27][1], r[9][3]**2, r[27][3]**2))

def must_reject(f):
    try:
        f()
    except ValueError:
        return
    raise AssertionError("expected rejection")

must_reject(lambda: predict(80))
must_reject(lambda: length(-1.4, 2))
must_reject(lambda: length(float("nan"), 2))
must_reject(lambda: interp(1, 1, 1, 2, 3))
assert isclose(length(predict(48), 3), 48)

errors = {k: abs(length(t, 2)-cm) for k,cm,t,_,_ in tests}
assert sum(e <= .5 for e in errors.values()) == 7
assert max(errors, key=errors.get) == 33
assert round(errors[33], 2) == 3.77
print("Hidden length, errors in cm", {k:round(v,3) for k,v in errors.items()})

# Historical closest-time replay, NOT the v1.2 goal selection policy.
picks = []
for i in range(8):
    goal = 12 + i*.5
    k,cm,_,actual,_ = min(tests, key=lambda row: abs(predict(row[1])-goal))
    picks.append(k)
    print("goal, continuous cm, stop cm, predicted, actual, absolute miss",
          goal, round(length(goal, 3),2), cm, round(predict(cm),3),
          round(actual,3), round(abs(actual-goal),3))
assert picks == [11,11,15,45,17,19,21,21]
assert round(length(14.5, 3), 2) == 52.13
assert round(r[19][3], 3) == 14.461

# Simplified directional crossing reference. No image quality or hysteresis.
def periods(samples, gap=.1):
    output, last, previous = [], None, None
    for t,x in samples:
        if previous is not None:
            t0,x0 = previous
            if t <= t0 or t-t0 > gap:
                last = None
            elif x0 < 0 <= x:
                cross = t0 - x0*(t-t0)/(x-x0)
                if last is not None:
                    output.append(cross-last)
                last = cross
        previous = (t,x)
    return output

# Period is 0.4 s. Peaks and opposite crossings are not full cycles.
samples = [(i*.05, [-1,0,1,2,1,0,-1,-2][i%8]) for i in range(82)]
clean = periods(samples)
assert len(clean) == 10 and all(isclose(t,.4) for t in clean)
cut = samples[:36] + samples[47:]
assert len(periods(cut)) < 10
assert all(isclose(t,.4) for t in periods(cut))
assert max(periods(cut, float("inf"))) > .6

# Pearson core practical 16. Mass in g, period in s.
spring = list(zip(range(100,701,100), [.397,.477,.551,.619,.676,.729,.776]))
def mass(data, period, free):
    xs = [m for m,t in data]
    ys = [t*t for m,t in data]
    xm,ym = (mean(xs),mean(ys)) if free else (0,0)
    slope = sum((x-xm)*(y-ym) for x,y in zip(xs,ys))/sum((x-xm)**2 for x in xs)
    return (period**2 - (ym-slope*xm))/slope

for free, wanted, wanted_mae in [(False,344.48,27.13),(True,310.78,3.84)]:
    estimate = mass(spring,.560,free)
    mae = mean(abs(mass(spring[:i]+spring[i+1:],spring[i][1],free)
                   - spring[i][0]) for i in range(1,6))
    print("free intercept, estimate g, error %, leave-one-out MAE g",
          free, round(estimate,3), round(100*abs(estimate-318)/318,2), round(mae,3))
    assert abs(estimate-wanted) < .01 and abs(mae-wanted_mae) < .01
    assert isclose(mass([(m*1.1,t) for m,t in spring],.560,free), 1.1*estimate)
print("PASS: numerical reference only")
```

**Additional Kotlin tests to write** — first crossing gives zero cycles, exactly eleven clean rising crossings give ten, dropping a crossing yields no bridged period, no duplicate after jitter, interrupted trial cannot be scored, resumed practice can finish from a fresh segment, changed rig invalidates anchors, backwards timestamps do not revive a stale detector, two equal stops are indistinguishable, keep is permitted, out-of-range targets abstain, wrong points survive, and hidden answers stay inaccessible through every UI and model route.

## 17. Team and schedule

The dates below reflect the competition snapshot in section 03. Verify official changes before acting. A date passing does not prove that the team progressed. Treat assignments as proposals until roster and availability are confirmed.

### Idea phase by 15 December, 23:59 IST

- Confirm team and eligibility, submission field limits, idea and track. Use section 19 as draft copy. Confirm whether a deck or video is required from the current portal. Suhas retains control of submission.
- Check the cost-free apparatus, practical room, actual phone, offline voice, shade and support. Ask about a supervised lab loan only if useful. Identify possible accessibility reviewers. Check which work is allowed before the prototype window.
- Agree on source labels, cycle definition, graph ownership, success criteria and one fallback. Keep a list of known limitations. Preserve dated evidence of original work. Leave room for a submission buffer.

### Prototype window, 16–20 December if selected

Planning estimate for the core is 46–60 combined engineering hours across three people. That is an estimate of effort, not five days of full-time development per person. Field recruitment, a new accelerator integration and all validation targets may require extra time. Report gaps. Retain one reproducible end-to-end path every evening.

| IST date | Suhas, device and integration | B S Sachin, learner flow | Third member, science and evidence |
|---|---|---|---|
| 16 Dec | Confirm environment, app shell, sample contracts, preview and timestamps | Lesson selection, voice state, focus and prediction draft | Unit types, reference fixtures, data schema, validation sheet |
| 17 Dec | Target lock, practice arc and direction-aware timing | Countdown, repeat, read-back and graph editor | Interpolation, target choice, hidden length, tests |
| 18 Dec | Gaps, freeze, hand and motion checks, recovery | Connect pause, edit history, commitment and reveal | Summary, independent reference, bad calibration and keep cases |
| 19 Dec | Profile CPU and GPU, try local routing after the core passes | TalkBack and offline tests, address issues found in access review | Clean and fault trials, held-out results and help counts |
| 20 Dec | Integrate and rebuild from a clean checkout, record exact tested revision | Record accessible phone walkthrough and team video | Final results, limitations, notices and submission checklist |

**Avoiding merge conflicts** — Agree on the event contract and units first. Suhas owns shared build settings, manifest, integration entry points and device code. Sachin owns learner screens and feedback. The third member owns physics, fixtures, reference calculations and evidence. Change shared fields in one small coordinated change. Merge through the team's chosen process. Keep one integrator for the master checkpoint. Follow the actual repository workflow. This document alone does not initiate a push or publication. With two people Suhas takes the physics and Sachin the trial log. Drop optional lessons and model variants first.

### Selection and Bengaluru final

Confirm attendance on 22–23 December only if invited. Check the permitted starting point, venue rules, borrowed materials and actual freeze. Do not assume every previous build or personal asset is allowed onto the loaner.

| Elapsed time | Goal | Fallback decision |
|---|---|---|
| 00–04 h | Verify iQOO 16 device capabilities, permissions, camera, voice, motion and locally available assets. Capture baseline. | Use approved resources only. No personal accounts. |
| 04–10 h | Establish real measurements, compare hand detection CPU and GPU. Time-box NPU attempt. | Revert to best proven backend if compatibility is uncertain. |
| 10–16 h | Run real failures, movement, station recheck, achievable and impossible targets and hidden-length fallback. | If reliable stops cannot be established, demonstrate the hidden length or period lesson. |
| 16–21 h | Stabilise accessibility, review and offline questions. Handle mentor feedback and preserve changes. | Direct controls remain available. No extra experiment before the full lesson works. |
| 21–25 h | Complete fresh trials, 30-minute soak, performance table and live rehearsal. | Report actual denominators and unresolved failure modes. |
| 25–30 h | Only blocking fixes, verification, video, notices, repository and pitch. | Respect both mentor rounds and the actual submission freeze even if earlier. |

## 18. Competitors, adoption and decision risks

### What a judge may already know

| Existing work | Credible overlap | Comparison PlotBack must earn |
|---|---|---|
| phyphox camera experiment [11] | A region and colour change can time a swinging object. | Can a learner set up without selecting a tiny visual region and diagnose a failed reading? |
| SimuFísica [12, 13] | Camera tracking, graphs, pendulum and spring measurement. | Can the learner recover their own data, author the point and predict a physical change? |
| Talking LabQuest [14] | Spoken collection, menus and data access with dedicated equipment. | Can a class run this particular task with an existing phone and borrowed apparatus? |
| DAVAI [15] | Accessible data-analysis work. A nine-user study reports issues such as swapped axes and incomplete charts. | Can the learner inspect the exact quantity, unit, observation and graph revision at every point? |
| LabLens [16] | Describes predictions and accessible diagram-based simulations. | Can a judge alter an actual physical setting and verify a fresh measurement independently? |

These are comparisons to documented features. Absence of a feature from a paper or project page does not establish that a product lacks it. No worldwide-first, monopoly, patentability or “no competition” claim. The proposed differentiator is the full interaction from a real failure through a student correction to a new, verifiable physical outcome.

### Why this might still lose

| Likely objection | Defence that can be demonstrated | When to narrow the claim |
|---|---|---|
| “A teacher still sets it up.” | Split first setup, per-student setup and ongoing cue count. Show repeatable stops and actual help. | If help remains frequent, call the result assisted group work. |
| “The app just gives the answer.” | Enter an incorrect point, lock an incorrect prediction, inspect original and revised work. | Any pre-commit leak is a release blocker for assessment mode. |
| “Your favourable graph is built in.” | Judge chooses a supported time, interrupts the experiment, verifies the physical setting and sees a new measurement ID. | Distinguish saved calibration, replay and live trial on every screen. |
| “How do you know the measurement is right?” | Use independent timing, held-out ruler values and the largest miss. | With no external check claim repeatability only. |
| “Why AI?” | Show a hand near versus across the path, and actual false stops with and without inference. Ask a grounded question. | If the simpler method wins, show that result and remove unsupported AI claims. |
| “Why build several experiments?” | Show that damping reuses the same observation, graph, correction and review workflow. | Defer it if it weakens the main task. |
| “Can a blind person really use it?” | Describe consented observations and unresolved barriers, or demonstrate screen-reader checks. | No real users means independent use is unvalidated. |

### Adoption plan

One science teacher or specialist sets up a supervised station on a shared phone. A learner measures, revises and explains. Another teacher repeats the setup from the written procedure. The adoption test asks whether more work is completed independently within one class period and how many extra minutes the teacher spends. Compare existing tactile materials fairly. A ten-person study found no significant accuracy difference among three exploration interfaces and the fastest performance on a refreshable tactile display [17]. Research on camera guidance also cautions against trusting confident but incorrect prompts [18].

Vision Empower reports 19 accessible science labs, 12 in Karnataka, and 1,000 learners across six states [05]. These are that organisation’s numbers. There is no confirmed partnership, pilot, customer count or endorsement. A possible first contact is a Bengaluru-area inclusive science educator, only if authorised. Ask about phone policies, preferred materials, apparatus, support needed, lesson throughput and approval process.

Keep the learner core free as a business hypothesis. Explore school, inclusion-programme or CSR funding for teacher onboarding, supported deployment, curriculum-specific lesson packs and maintenance. Validate who decides, who pays and what support they would fund. Do not invent pricing, savings, revenue, market share or procurement commitments. ₹0 describes the team's intended incremental prototype spend with available resources, not a zero-cost deployment for every school.

## 19. Submission, live demo and questions

### Idea-stage draft

**PlotBack Lab — Can you make ten swings take exactly the time you choose?**

Blind and low-vision students can understand a pendulum and still rely on someone else to announce each swing. PlotBack Lab aims to let the student measure, build a graph, make a prediction and test it on the real apparatus.

A teacher prepares a reusable station with a phone, string, a light object and a borrowed ruler. The Android app will check the view, time complete oscillations and warn when a hand, a moving phone or a lost target makes a reading unreliable. Through speech, touch and optional vibration, the learner can inspect readings and place or revise points. A classmate chooses a feasible target time for ten swings. The learner uses the graph to choose a setting, commits the answer and tries it. A bad camera reading is rejected. A wrong student prediction stays available for reflection.

We plan to compare on-device hand detection with simple tracking and use a small offline language model to route questions to verified trial information. Our initial public-data replay exposed a serious length-estimation miss despite stable timing. We will test the phone against independent measurements and compare teacher assistance with the usual method before making impact claims.

### Three-minute judge-controlled demo

Prepare a real stable station, approved device, local voice and a visible origin label. Check volume, permissions, battery, thermal condition, support and offline cold start. Have a tested recovery path. If using earlier measurements, mark them as saved calibration and show when and how they were obtained. Replace all example metrics with actual observed results.

| Time | Action | One sentence to convey |
|---|---|---|
| 0:00–0:18 | Show the phone and the pendulum. Invite the judge to choose a supported time. | “Choose how long ten full swings should take. Our student will decide what to change.” |
| 0:18–0:38 | Show the offline label, setup check and measured calibration points. | “One published activity asks a teacher to cue each swing. Here the learner gets the reading directly.” |
| 0:38–1:00 | During a practice run let a judge briefly obscure the camera view from a safe position. Restore it. | “The app saved completed cycles and rejected the interrupted one.” Say this only if it did. |
| 1:00–1:27 | Read a point aloud. Enter an intentional wrong value, review it and undo. | “The instrument can reject bad data. The student controls their own reasoning.” |
| 1:27–1:52 | Student selects keep or a physical stop, commits, then changes the stopped apparatus. | “The answer was locked before the physical test.” Acknowledge any helper. |
| 1:52–2:24 | Recheck the arc and run a fresh uninterrupted ten. Keep quiet for the actual spoken result. | “Check our elapsed time against yours.” |
| 2:24–2:45 | Reveal signed miss and independent check. If available, ask why the earlier cycle disappeared. | “You can trace that answer back to this recorded event.” |
| 2:45–3:00 | Show review, current denominator and biggest outstanding risk. | “We measure what the student can complete and how much assistance remains.” |

If a target misses, keep the result. Ask which direction to change and show the reasoning. If there is a technical failure, explain the reason and recover once. If that fails, switch to a disclosed replay. A live failure followed by replay remains a failed live attempt. Do not insert a prerecorded result into the live screen.

**90-second version** — 10 seconds for the problem, 15 for saved calibration and a judge’s target, 15 for a spoken point and commitment, 25 for the fresh timed run, 15 for error and recovery evidence, 10 for actual pilot status. If setup is too slow, let the judge choose an unknown intermediate length for the backup lesson.

**Submission package to verify against the active portal** — Current source revision, build instructions, tested device and variant, short accessible phone video with captions, model and dependency notices, deployment assumptions, real validation table, failures, privacy choices and team contributions. Test links in a separate session. Submit only requested materials and only with permission.

### Three hard questions and answer patterns

1. **“Isn't this just phyphox with speech?”** “Camera timing already exists. The part to judge here is whether the learner can recognise a bad reading, recover it, edit their own graph, choose a physical change and verify it without being given the answer.” Demonstrate that chain. [11–16]
2. **“How do you know the graph isn't confidently wrong?”** “In our public-data replay, one 44.2 cm label came out near 40.43 cm despite stable timing. That is why we use an independent check, preserve rejects and show our worst error.” Follow with the real device denominator, or clearly say it is pending. [21]
3. **“Where is the impact, and why this phone?”** “The camera measures the motion, sensors help flag movement, and speech and touch put the observations in the learner's hands. We compare human cues and completed steps with the usual method.” Name only backends demonstrated on the actual phone. If no pilot occurred, explicitly say so. [03, 17, 18, 25–37]

## 20. Research and technical references

Numbered references match the planning handbook. Links are included for future verification. Event terms, documentation, package availability and repository contents can change. Verify implementation versions at build time. Entries 08–10 explain earlier alternative-track research. They are not dependencies.

### Event, classroom and original shortlist

- **01** [iQOO Builders Cup, India edition](https://iqoobuilderscup.reskilll.com/) — Current track definitions, the mobile-first brief, published scoring and device FAQ.
- **02** [Reskilll and iQOO | Event terms](https://iqoobuilderscup.reskilll.com/terms/) — Sections 4 to 6 cover dates, original work, attribution, submissions and loaner rules.
- **03** [Vision Empower | Grade 7, Motion and Time](https://visionempowertrust.org/new/wp-content/uploads/learning-resources/Science-Grade7/TIK_SCI_G7_CH13_Motion%20and%20time.pdf#page=6) — Activity 5, page 6. Teacher sound cues, twenty oscillations and timing support.
- **04** [CBSE | Physics curriculum, 2026-27](https://cbseacademic.nic.in/web_material/CurriculumMain27/SecPart2/Physics_SecP2_2026-27.pdf#page=10) — Class XI practicals for visually impaired students, pp. 10-11. See also Class XII, p. 21.
- **05** [Vision Empower | Hands-on science for every child](https://visionempowertrust.org/what-does-it-take-to-make-science-hands-on-for-every-child/) — The organisation’s account of accessible labs and learners. No affiliation is implied.
- **06** [iQOO Hackathon 2026 | Earlier City Battles guide](https://iqoo.reskilll.com/guide) — Earlier track list and finale exclusions, as indexed. Historical pages may change.
- **07** [iQOO Community | Bengaluru grand finale results](https://community.iqoo.com/in/thread/176135) — Prior projects including physical workflow verification and accessible communication.
- **08** [Press Information Bureau | Water-quality screening](https://www.pib.gov.in/PressReleasePage.aspx?PRID=2240597&lang=1&reg=3) — Field testing kits provide indicative results. Adverse results need laboratory checks.
- **09** [Reserve Bank of India | MANI](https://www.rbi.org.in/commonperson/english/Scripts/SMSMANI.aspx) — Banknote denomination identification for visually impaired people.
- **10** [Khushi Baby | Community Health Integrated Platform](https://www.khushibaby.org/chip) — The provider describes linked ASHA, ANM and medical officer workflows.

### Prior art and accessibility research

- **11** [Physics Education | Real-time camera experiments with phyphox](https://doi.org/10.1088/1361-6552/ae6c86) — DOI 10.1088/1361-6552/ae6c86. A camera window times pendulum crossings.
- **12** [SimuFísica | Pendulum tracker](https://simufisica.com/en/pendulum-tracker/) — Published live workflow for camera measurement of angle and period.
- **13** [SimuFísica | Real-time mass-spring oscillator](https://simufisica.com/en/real-time-mass-spring-oscillator/) — Published camera workflow for vertical displacement, velocity and period.
- **14** [Vernier and Independence Science | Talking LabQuest](https://www.vernier.com/video/talking-labquest-hardware-overview-independence-science/) — Hardware overview and spoken access to collection, menus and tables.
- **15** [Concord Consortium | Usability studies on DAVAI](https://concord.org/blog/usability-studies-on-davai-making-data-inquiry-accessible/) — April 2026. Nine-user evaluation, accessible graph exploration and reported errors.
- **16** [LabLens | Devpost project](https://devpost.com/software/lablens-zyqxso) — Team description of diagram-driven simulations, prediction and sonification.
- **17** [Sound, Touch, or the Full Monty?](https://pmc.ncbi.nlm.nih.gov/articles/PMC13227614/) — Comparative exploration study with ten blind participants. See PMCID 13227614.
- **18** [Revisiting Blind Photography in the Context of Teachable Object Recognizers](https://pmc.ncbi.nlm.nih.gov/articles/PMC7415326/) — Nine-participant study of camera guidance and trust. See PMCID 7415326.

### Physics and numerical sources

- **19** [NCERT | Physics Laboratory Kit, experiment 6](https://ncert.nic.in/division/dek/pdf/Manual_Secondary_Stage_Physics_Laboratory_Kit-11%2612_EN.pdf#page=51) — Pendulum length, full periods, small oscillations and the two graphs.
- **20** [NCERT | Physics Laboratory Kit, damping activity](https://ncert.nic.in/division/dek/pdf/Manual_Secondary_Stage_Physics_Laboratory_Kit-11%2612_EN.pdf#page=108) — Use of an added paper strip and observation of successive amplitudes.
- **21** [Moreno de Souza | Pendulum Tracker data, Zenodo v1](https://doi.org/10.5281/zenodo.15569631) — DOI 10.5281/zenodo.15569631, CC BY 4.0. Adapted time-angle traces.
- **22** [NCERT | Project 9, helical spring](https://www.ncert.nic.in/pdf/publication/sciencelaboratorymanuals/classXI/physics/kelm111.pdf#page=1) — Static extension, apparatus, known masses and the load-extension graph.
- **23** [Michigan State University | The Spring, Hooke’s Law and Oscillations](https://web.pa.msu.edu/people/huston/phy251/labfiles/Lab7.pdf#page=5) — Two spring methods and the hanger and spring contributions to effective mass.
- **24** [Pearson | Physics core practical 16](https://qualifications.pearson.com/content/dam/pdf/A%20Level/Physics/2015/teaching-and-learning-materials/AS-and-A-level-Physics-Core-Practical-16-Oscillations-%28Student%2C-Teacher%2C-Technician-Worksheets%29.pdf#page=4) — Teacher sample data, seven calibration periods and one separately weighed object.

### Camera, sensors and device models

- **25** [Android Developers | CameraX image analysis](https://developer.android.com/media/camera/camerax/analyze) — Frame delivery, backpressure and dropping frames when an analyser falls behind.
- **26** [Android Developers | CaptureResult](https://developer.android.com/reference/android/hardware/camera2/CaptureResult.html) — Sensor exposure timestamps and the REALTIME clock condition.
- **27** [Android Developers | Motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion) — Gyroscope and accelerometer measurement types and availability.
- **28** [OpenCV | Detection of ArUco boards](https://docs.opencv.org/4.5.3/db/da9/tutorial_aruco_board_detection.html) — Marker-board geometry and pose estimation for an optional reference.
- **29** [OpenCV | Basic concepts of homography](https://docs.opencv.org/3.4.20/d9/dab/tutorial_homography.html) — Planar mapping, camera displacement and perspective correction.
- **30** [Google AI Edge | Hand Landmarker for Android](https://developers.google.com/edge/mediapipe/solutions/vision/hand_landmarker/android) — Landmarks, live-stream operation, timing and asynchronous results.
- **31** [Google AI Edge | MediaPipe Tasks on Android](https://developers.google.com/edge/mediapipe/solutions/setup_android) — CPU and GPU delegates. Device support must be tested on the actual handset.
- **32** [Google AI Edge | LiteRT on Qualcomm NPUs](https://developers.google.com/edge/litert/next/qualcomm) — QNN requirements and the CompiledModel API for supported hardware.
- **33** [Qualcomm AI Hub Models | MediaPipe hand detection](https://github.com/qualcomm/ai-hub-models/blob/main/src/qai_hub_models/models/mediapipe_hand/README.md) — Model export scripts and options for compatible edge runtimes.

### Accessibility and performance

- **34** [Android Developers | Accessibility principles](https://developer.android.com/guide/topics/ui/accessibility/principles) — Labelling, semantics and alternative actions for assistive technologies.
- **35** [Android Developers | Voice](https://developer.android.com/reference/kotlin/android/speech/tts/Voice) — Voice.isNetworkConnectionRequired helps identify local voice candidates.
- **36** [Android Developers | Haptics design principles](https://developer.android.com/develop/ui/views/haptics/haptics-principles) — Short, meaningful feedback for discrete actions.
- **37** [Android Developers | System tracing](https://developer.android.com/topic/performance/tracing) — Performance traces and Perfetto analysis for the measured Android workload.

### Local language and acoustic extensions

- **38** [Qwen | Qwen2.5-0.5B-Instruct-GGUF](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/tree/main) — Official repository, listed Apache 2.0 licence and quantisation options.
- **39** [Qwen | Q4_K_M model file](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/blob/main/qwen2.5-0.5b-instruct-q4_k_m.gguf) — Published download size of 491 MB. Actual runtime memory must be profiled.
- **40** [ggml-org | llama.cpp on Android](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md) — Android binding example, integration entry point and build instructions.
- **41** [ggml-org | llama.cpp grammars](https://github.com/ggml-org/llama.cpp/blob/master/grammars/README.md) — Constrain output forms with GBNF. Check meaning and authorisation in app code.
- **42** [Android Developers | AudioRecord](https://developer.android.com/reference/kotlin/android/media/AudioRecord) — Audio input API for a future acoustic practical.
- **43** [Essentia | PitchYin](https://essentia.upf.edu/reference/streaming_PitchYin.html) — Reference for YIN fundamental-frequency estimation on a single pitched signal.

### Continuity reference

- **44** [OpenAI | Custom instructions with AGENTS.md](https://developers.openai.com/codex/guides/agents-md/) — Explains instruction discovery, directory scope and the default size limit. Keep the short note at the project root and this master in a separate tracked file.

## 21. Continuation prompts and log

For the current move, use [CODEX_HANDOFF.md](CODEX_HANDOFF.md). The instructions below describe the general bootstrap workflow.

### Move to Codex Web once

1. Add `PlotBack_v1.2_MASTER.md` to the top level of the intended project repository. In the GitHub web interface, upload the file and save the change on the branch you plan to work from. If the project is new, use a dedicated private repository. This document contains planning information and team names. Review or remove those details before publishing it.
2. Open the correct project and branch in Codex Web. If the task instead provides the file as an attachment, have Codex place the attached master at the project root once it has a writable checkout. If the file already exists, reconcile the versions rather than overwriting later work.
3. Paste the launch message below. For continuity, keep the resulting master, small AGENTS.md bridge and implementation changes together on the branch future tasks will use. A file downloaded from this chat does not update automatically.

**Launch message**

```text
Read PlotBack_v1.2_MASTER.md fully, in sections if necessary. This is our existing
project. Continue from section 00 and inspect the actual repo. Add the short
AGENTS.md continuity note without removing existing instructions. Start M0 now.
Proceed to the first permitted build step when ready. Work step by step, run the
checks, and update the checkpoint and decision log with real results. Keep your
replies short. Ask only for a detail that genuinely blocks the next action.
```

**When returning after a break**

```text
Continue PlotBack from section 00 of the master and the current branch.
Verify what is already implemented. Finish the next incomplete step, test it,
and update the checkpoint. Give me the result and the next action in brief.
```

**When changing a decision**

```text
Change the following part of PlotBack: [describe the change in your own words].
Keep everything unrelated intact. Check which assumptions and tests change,
implement it, and update the relevant master sections and decision log.
Tell me briefly what changed and what remains unverified.
```

**When something breaks**

```text
Reproduce this issue on the current branch using the smallest relevant test.
Check which stage first goes wrong. Fix the cause, add a regression test and
record the result. If physical reproduction is essential, give me one short
phone test and tell me exactly what result you need.
```

These messages are optional shortcuts. Once the instructions are present, normal language such as “continue”, “make that simpler”, “why was that rejected?” or “change the experiment” should work. A question deserves an explanation. It does not automatically authorise an unrelated redesign.

### Decision log

| Version | Decision | Reason | Evidence status |
|---|---|---|---|
| Original | Explore accessible student-authored graph and coordinate work | Student autonomy and an inspectable record | Early planning and feasibility work |
| v1 | Choose Smart Education, PlotBack Lab and zero-spend pendulum. Add hidden length, conditional spring and damping. | Real experiment, independent check and meaningful phone role | Published task, numerical replay and prior art |
| v1.1 | Promote Target Challenge. Preserve keep, impossible and hidden-length paths. | A judge can set the goal and inspect the outcome. | Numerical illustration. Physical result pending. |
| v1.2 | Add preflight, distinguishability, deliberate commit and recovery. Retain prior work and expose uncertainty. | Protect the student from instrument mistakes while preserving their own reasoning. | Design and stress tests. Device validation pending. |
| Handover, 12 Dec 2026 | Integrate decisions and add a portable reference test, separate practice recovery from uninterrupted timing and propose an initial rehearsal policy. | Make continuation possible in a different coding environment without prior attachments. | Embedded Python reference executed successfully. Android implementation unverified. |
| M0, 12 Dec 2026 | Verify the private GitHub repository and add the project docs to `main` before creating the Cloud environment. Continue with Codex Web and use Linux terminal commands for development on Suhas's machine and tests on his Android phone. | Carry work and decisions into the new chat through the checkout. | GitHub access and starter files verified. Cloud setup and Android tests pending. |
| M1, 12 Dec 2026 | Suhas requested an installable practice app before preparing real apparatus. Use three ideal simulated lengths with fixed time goals. Keep the sampled signal, detector, lesson state, and UI separate. | Rehearse the learner flow now. Live validation requires a physical station. | JVM and Android UI simulation passed. The Cloud proxy returned 403 for official terms. Confirm permitted reuse before any submission. |
| Linux workflow, 12 Dec 2026 | Suhas requested that tested changes go to private GitHub `main`. Use a local clone and `./phone.sh` for USB installation and subsequent updates. | Direct APK download was unavailable to Suhas. | Phone installation and device tests pending. |
| Accessible lab library, 12 Dec 2026 | Suhas requested activities beyond pendulums. Add two live sensor experiments, pitch comparison, offline print reading and experimental camera timing alongside the simulation. Add `--copy` for MIUI. | Students can practise using the phone alone. Direct USB installation was restricted on Suhas’s Redmi, where he installed 0.1.0 through Downloads. | 19 automated tests passed. 0.2.0 needs phone testing and accessibility review. The tracker does not yet detect support motion independently. |
| Demo, 12 Dec 2026 | Suhas confirms the app and video are due on the 15th. Prioritise a demonstrable path today and keep all six activities. Add Data Lab and a short narrated Android UI video. | No apparatus needed to review editing and recovery. Clearly label fictional data and simulation. | 23 tests passed. Synthetic camera interruption is separate from device evidence. Verify portal format and rules before any upload. |
| Final demo polish, 12 Dec 2026 | Lead with the documented classroom cueing problem, show a real phone sensor when it works, and let students read and correct an example graph. Add pinned access and audio actions and a keyboard-free editor. | Make the recording easy to follow and distinguish student editing from measurement rejection. | 23 tests, lint and signature passed. Live practice recovery that retains clean swings, ruler validation, hand vision, local explanations and acceleration tests are future work. |
| 12–13 Dec IST · pre-shortlist A–B · `ce5c600` | Preserve later observations on repeated undo. Make both versions of a graph share a scale. Freeze each rainfall attempt. | Reproduced index 2 with one point. Old min/max mapping retuned untouched points. | Regression, tied X, full undo, range and disclosure tests. No physical playback claim. |
| 13 Dec IST · pre-shortlist C · 0.5.0 | Use one explorer for measurements, predictions and rainfall. Pause acquisition outside the activity. Keep only preferences across relaunch. | The 0.4.0 screenshots hid exact quantities and the old resume link opened a catalogue. | Native Compose renders and test fixtures. Physical focus and sensor accuracy remain pending. |
| 13 Dec IST · pre-shortlist D · 0.5.0 | Ask for two user-triggered, matching printed-table views and explicit acceptance. Retain the general line reader and fictional table. | A single missing digit can change the leader. On-device Latin OCR can still misread both views. | 47 standard tests passed including the alternate June winner, mismatches, refusal and stale callbacks. Real OCR remains experimental. |
| 13 Dec IST · pre-shortlist E · 0.5.0 · app `ccb7614` | Retain meaningful resume after a passive visit, label scan disagreement, verify the signed package and update the rehearsal. | A new route must preserve work. A rendered example must use the actual edited audio. | Clean build and 49 tests passed. See [checks](../review/CHECKLIST.md) and [recording plan](../review/FINAL_DEMO.md). Device, educator and learner evidence pending. |
| 13 Dec IST · pre-shortlist · 0.6.0 | Implement recoverable camera practice, preserve strict uninterrupted timing, add accessible confirmations and session clear. | The same app supports interrupted practice and strict measurement without mixing their results. | See the [0.6.0 checkpoint](../review/CHECKLIST.md#version-060) and the [release plan](../review/RELEASE_PLAN.md). |
| Build 1 · Evidence Challenge | Freeze source values and assess the student copy at spoken precision. Treat missing, already used or over-five-second-old sensor events at capture as insufficient. Save each repeat separately. | Three matching practice graphs require different decisions. Record the selected reason and preserve previous attempts even after a correction. | 60 tests passed including simulated sensor and Compose interaction checks. Debug lint clean. Debug assembly and APK signature verification passed. Physical sensor timing, TalkBack, audio and haptics pending. |
| Build 2 · 0.7.0 | Guide two sensor experiments and assess the first pair. Retrieve eight local notes by keyword. Offer Gemini Nano explanations through ML Kit Prompt only when the installed model returns a complete answer. | Source readback works independently of model availability. | 63 automated tests passed, debug lint clean, assembly and signature verified. Physical sensor, TalkBack and local inference checks pending. |
| Build 3 · 0.8.0 | Durable saved investigations (transactional store, idempotent saves, corrupt-recovery), pass-the-phone peer challenge with hidden answers, guided pendulum and dissolving studies with rubric assessment, CSV export with formula guard, ranked retrieval (stemmer, synonyms, no-answer calibration) and my-readings computed answers, tracker verified on synthetic fixtures. | Old literal token matching missed paraphrases and folded off-topic queries into notes; the store must survive interrupted writes without half documents; hidden answers must stay out of the semantics tree. | 102/102 unit tests passed, debug lint clean, debug APK built in sandbox. Physical phone, TalkBack, live sensors and camera remain unverified. Full details in the [Build 3 report](../review/BUILD3_REPORT.md). |
| Integrated 0.8.0 | Recover both GLM patches and remove the remaining sandbox mirror. Integrate the tutor with guided studies. Use measured lengths only, reset session data and protect saved work on failed writes. | Keep one accessible help panel with deterministic calculations and a separate frozen Build 2 comparator. Exclude peer and viva answers. | 154 combined tests, clean lint and a verified debug signature. Next run the physical phone checks in [integration checks](../review/INTEGRATED.md). |
| Recovery 0.9.0 | Keep exam identity and confirmed state independent of localized text. Use translated feedback and speech. | Preserve older records and learner-authored answers across language changes. | 323 automated tests passed on API 35. API 36 dependency and hardware checks remain open. |

**Cloud build** · Use the checked-in wrapper after verifying the SDK and JDK in this checkout. See [README](../../README.md).

### Update format for the next task

```text
Date and milestone
Branch and tested revision or change identifier
Current user request, in one sentence
Changed behaviour and reason
Files or modules affected
Tests actually run and result, including failures
Phone, reference method and denominator if measured
Known limitations and facts still unverified
Next concrete step
Only genuine blocking question, if any
```

After a meaningful change, update section 00 so a new contributor can identify the next task without reading a long history. Add a row here for a changed decision. Keep evidence dated and append new measurements without altering the original replay. If the implementation changes, remove stale instructions or mark them superseded. Do not rely on conversation memory for project facts.

**Ready-to-start definition** — The next coding task knows who the learner is, what must happen on the phone, what the user wants to spend, what has actually been demonstrated, what remains uncertain, which files to inspect, how to test the first feature, and how to keep that context accurate for the next task.

