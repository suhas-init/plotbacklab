# PlotBack Build 3 report

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Branch `glm/build-3-durable-investigations`, 20 Dec 2026. Built on Build 2 (`f669794`).
App version 0.8.0 (versionCode 8). All verification below ran in a Linux sandbox
(JDK 21, Android SDK platform 36, build-tools 36.0.0, Gradle 8.13).

## What was built

### 1. Durable accessible lab notebook (Milestone A)

- `InvestigationDoc`: one versioned JSON document per saved investigation (schema 1)
  with readings (raw + notebook copy + capture quality + elapsed timestamps of the
  original boot, stored verbatim), viva attempts, conclusion, peer reviews and study rows.
- `NotebookStore`: transactional SQLite store (`investigations.db`), idempotent saves
  (same id replaces once), rename, delete, list ordered by recency. A corrupt database
  is discarded and rebuilt once so the lesson keeps working; failures surface in `storeNotice`.
- Home gained a Saved investigations section with reopen, rename and delete-with-confirmation.
  Session clear keeps saved investigations; practice copies stay session-only.
- Teacher review: CSV export through the Android document picker (SAF, no storage
  permission). Formula-injection guard prefixes `'` before `= + - @` and tab/cr in
  user text; every cell is quoted and embedded quotes are doubled.
- Home/Experiments IA updated: pendulum study and dissolving study are first-class pages.

### 2. Peer challenge — pass the phone (Milestone A)

- Learner B hears the graph, inspects one reading against the instrument snapshot,
  decides Keep/Correct/Repeat with a reason, and answers "what would change your mind".
- B's answers stay hidden (UI and semantics) until submission; the evidence trail is
  revealed only after B submits, with one specific next step based on the evidence.
- Completed reviews save durably and export as CSV. Practice copies are labelled.

### 3. Guided experiments and assessment (Milestone B)

- Shared guided structure (question, apparatus and safety, prediction, capture,
  table, graph, inference, practice assessment, review) for two new investigations.
- Pendulum multi-length study: manual timing with cycle count, metre lengths, T squared
  against length graph with real numeric x spacing, spread (uncertainty) reporting,
  g practice estimate with an explicit "practice, not calibrated" caveat.
- Dissolving study: equal portions in equal room-temperature water, controlled
  stirring, partner-confirmed endpoint with the observer's name recorded.
- Practice assessment: stepwise prompts, revisable answers, explicit final submission,
  model answers hidden until then, rubric (process/evidence/reasoning) dimensions.

### 4. Ranked offline retrieval and computed answers (Milestone C)

- `SearchIndex`: deterministic ranked lexical retrieval — Porter-lite stemmer,
  hand-reviewed synonym table, filler dropping, idf-weighted log-tf scoring,
  idf-coverage gating (>= 0.5), absolute floor 0.25, runner-up margin 5%,
  exact-question preference, absent-term dropping, and a lone-surviving-common-term
  no-answer rule (a price question never folds into an angle note).
- "My readings" questions route to deterministic computation from the student's own
  saved readings: first/last values, change, ratio, uncertainty framing, cited
  reading numbers. Concept questions use the notes and cite their source.
- Corpus expanded from 8 to 13 notes with experiment/level/topic metadata; NCERT
  Class 11 lab manual (L versus T squared) and Class 6/7 changes chapters cited.

### 5. Tracker verification on synthetic fixtures (Milestone D)

- `TrackingFixtureTest`: synthetic pendulum signals with known periods (0.5 s to
  2 s, amplitudes to 0.12, mild noise, dropped frames) fed through the real
  `CycleDetector`. Reports period error under 2-3% and confirms dropped frames
  interrupt rather than misreport. Includes a false-cycle guard test (no cycles
  without a return excursion below the arming threshold) and reversed-time tests.

## Test and build results

- `:app:testDebugUnitTest` — **102 tests, 0 failures** (was 63 at Build 2;
  39 new tests across SearchIndexTest, TrackingFixtureTest, ExportTest, PeerStudyTest,
  NotebookStoreTest; RecoveryTest updated for the new Home IA).
- `:app:lintDebug` — clean.
- `:app:assembleDebug` — BUILD SUCCESSFUL; `app-debug.apk` 58.0 MB (debug, unshrunk;
  release shrinking and signing stay under Suhas's control).
- Device notes: TalkBack usability, live sensor accuracy and camera tracking on a
  physical phone remain unverified in this sandbox run.

## Research table

| # | Source (title, publisher, year) | Section / page | What it was checked for | Finding | Limitation | Design change it drove | Test |
|---|---|---|---|---|---|---|---|
| 1 | NCERT Physics Laboratory Manual (Class 11), NCERT | Experiment: simple pendulum, L versus T squared graph | Standard method for the pendulum length study | Timing multiple swings and dividing, plotting T squared against L with a metre-length set | Book methods assume sighted graph reading | Study uses the same method with accessible graph and table; ten-swing timing rationale note | StudyTest, assessment keys |
| 2 | NCERT Science Class 6, "Light, Shadows and Reflections" | What exactly are shadows? | Shade explanation in light notes | Hand blocking light explains lowered lux | Class 6 scope only | Existing note retained verbatim in expanded corpus | SearchIndexTest paraphrase tests |
| 3 | NCERT Science Class 6/7, "Changes Around Us" / "Physical and Chemical Changes" | dissolving, reversibility | Dissolving study grounding | Dissolving spreads through liquid, can be reversed by evaporation | No stirring-rate protocol given | Fair-test stirring controls authored from first principles with the note's caveat | Dissolving rubric + notes |
| 4 | OpenStax University Physics Volume 1, 2024 update | 15.4 Pendulums | Small-angle law, mass independence | T = 2pi sqrt(L/g); mass-free for ideal pendulum | Ideal-model caveat | "Keep the swing small" study note + g estimate labelled practice | PendulumStudy inference |
| 5 | OpenStax Algebra and Trigonometry 2e | 7.2 Right Triangle Trigonometry | Angle-from-horizontal ramp explanation | Rise over board length framing | — | Retained angle note | SearchIndexTest |
| 6 | Android Developers documentation | Sensors overview, motion/environment sensors | Gravity/accelerometer tilt basis, lux units | Gravity sensor estimate with hold-still sampling advice | Device variability | Tilt note unchanged; capture-quality rules kept | InstrumentsTest (Build 2) |
| 7 | BM25 (Robertson & Zaragoza, "The Probabilistic Relevance Framework: BM25 and Beyond", 2009) | scoring function | Ranking design choices | idf x tf saturation with k1/b controls; common terms cannot discriminate | Corpus here is tiny (2-5 notes/page) | Recalibrated to idf x (1+ln(1+f)) with coverage gating, floor and margin; single-common-term no-answer rule | 9 SearchIndexTest cases |
| 8 | OWASP CSV Injection guidance (owasp.org, CSV Injection) | formula characters | CSV export safety | Prefix `'` for cells starting with = + - @ (and tab/cr) | Guard is display-level, not a sandbox | Export guard implemented on every cell | ExportTest formula tests |
| 9 | W3C WAI / WCAG 2.2 (2023) | 3.3 Input Assistance; 4.1 Name/Role/Value | Answer-hiding and semantics rules | Hidden content must stay out of the semantics tree; labels need names | Mobile-native translation needed | Peer answers hidden from semantics until submit; Action/Option labels carry state | PeerTest domain rules; RecoveryTest UI assertions |
| 10 | ACM survey of sonification systems for data access (2026) | — | Whether sonified graph trends are established practice | Sonified line/trend navigation is an active research practice; no consensus math-accuracy guarantee | Survey-level evidence only | Kept tone-mapping approach; deterministic spoken numbers always available alongside tones | Existing EvidenceTest comparisons |

Sources 1-6 are quoted inside the app's note corpus with full citations shown to the
student. Sources 7-9 informed engineering decisions and are documented here only.

## Known gaps (carried into the continuation note)

- TalkBack walkthrough of the new screens was authored to the existing semantics
  conventions (Action/Option/Label/Notice with pane titles) but not executed on a
  physical device with a screen reader.
- Hindi/Kannada key controls were not added: offline TTS language availability is
  not verifiable in this sandbox, and the handoff forbids unverified language paths.
- Camera tracker detector changes beyond fixtures were not made: the handoff says
  measure before changing. Fixture infrastructure now exists for any such change.
- Gemini Nano path from Build 2 is unchanged in Build 3 except the retrieval layer
  in front of it.

## Handoff for the next run

- Baseline: branch `glm/build-3-durable-investigations` (see repo for the SHA);
  local verification commands in this report.
- The Gradle sandbox workaround `settings.gradle.kts` Aliyun mirror block is marked
  and must be removed before merging to main.
- The next builder should run the TalkBack pass on a physical phone, live-sensor
  accuracy checks, and only then consider tracker detector changes with the fixture
  harness in place.
- `docs/review/CHECKLIST.md` carries the day-by-day log; append Build 3's row.
