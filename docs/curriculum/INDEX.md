# Curriculum v1 · index

Branch `sprint/curriculum` (from `sprint/integrated` `c3d141c`). Owner: GLM 5.3 Max.
Assets: `app/src/main/assets/curriculum/v1/activities.json` (16 activities),
`questions.json` (64 questions). Contract: shared contract v1 in the assignment prompt;
schema enforced by `tools/curriculum/validate.py`.

## Counts

| Dimension | Breakdown |
|---|---|
| Activities by mode | practice 15, partner 1, manual 0, sensor 0 |
| Activities by level | Primary 2, Middle 6, Secondary 7, Senior secondary 1 |
| Activities by subject | Physics 8, Maths 3, Biology 2, Chemistry 2, Geography 1 |
| Questions by type | choice 32, spoken 32 |
| Questions per activity | exactly 4 (one choice + one spoken required minimum met for all 16) |
| Route counting | practice 15, partner 1 (dissolve-fair), manual 0, sensor 0 |

No manual or sensor items were delivered: every physical setup in this batch is
teacher-supplied data (practice) or needs a partner (dissolve-fair). The app reader has no
verified curriculum-launched sensor route in this branch, so per the assignment a
worksheet claim of live sensing is not made anywhere.

## Activities

| ID | Title | Subject | Level | Mode |
|---|---|---|---|---|
| pendulum-count | What does the stopwatch measure? | Physics | Secondary | practice |
| light-control | Reading a light trace | Physics | Secondary | practice |
| dissolve-fair | Fair dissolving comparison | Chemistry | Middle | partner |
| seedling-rate | Growth per day | Biology | Middle | practice |
| pendulum-length-square | Pendulum length and period squared | Physics | Secondary | practice |
| ramp-zero | Ramp zero and raised end | Physics | Secondary | practice |
| rainfall-table | Reading a rainfall table | Geography | Middle | practice |
| quiet-pitch | Quiet pitch comparison | Physics | Secondary | practice |
| ohm-teacher-data | Ohm's law from supplied readings | Physics | Senior secondary | practice |
| measurement-resolution | Precision, accuracy and a suspect decimal | Physics | Secondary | practice |
| germination-fractions | Germination fractions with unequal groups | Biology | Middle | practice |
| cooling-data | Cooling readings and rate | Physics | Secondary | practice |
| geometry-tactile | Perimeter and area from supplied lengths | Maths | Primary | practice |
| place-value-decimal | Place value and a misplaced decimal | Maths | Primary | practice |
| mixture-separation | Reading a separation record | Chemistry | Middle | practice |
| graph-authoring | Reconstruct a graph by ear | Maths | Middle | practice |

Every activity has one choice and one spoken question (contract minimum) plus a
second-opportunity item with changed data and a common-error check item.

## CSV triage (76-activities.csv)

Triage of all 76 rows into usable now / original alternative / needs verification / later:

| Bucket | Rows | Disposition |
|---|---|---|
| Usable now (adapted into v1) | 4 | PB-7 light-control, PB-11 dissolving time, PB-12 growth, PB-13 germination, PB-15 reference display (precision), plus pendulum rows 63-64 -> pendulum-count, pendulum-length-square; NCERT X Ohm row 66 -> ohm-teacher-data; PB-6 ramp -> ramp-zero; PB-9 pitch -> quiet-pitch; PB-14 graph authoring -> graph-authoring |
| Original alternative (v1 delivers as original practice) | 12 | The twelve section 4 topics above not attributable to an opened primary source |
| Needs verification | 3 | MSCL index leads (chemistry rows 29-62) rely on a third-party catalogue CSV, no primary manual opened; rainfall table app example must differ (it does); place value and geometry need a primary check before any board reference is claimed |
| Later | 57 | Remaining maths rows 2-28 (vestemlab index leads: original adaptations of indexed objectives, primary text not opened) and the full MSCL chemistry set 29-62 |

No row was copied; every used lead was re-authored with new data, and the used lead sets
are recorded in [SOURCES.md](SOURCES.md).

## 220-ideas.csv inspection

Educationally relevant patterns observed: measurement-error pedagogy (repeated scale
readings, rounding, drift, offset, weakest-digit checks), evidence-source separation
(sensor versus payout records, estimates versus observations), judge/diagnostic flows
(cm versus m, time versus period confusion, one hint per request, repeat with changed
numbers), and evidence-store robustness (duplicate saves, interrupted writes,
provenance tags, anonymity on shared phones). Three high-value ideas carried into the
teacher guide in [DEVICE_CASES.md](DEVICE_CASES.md) with acceptance checks.

## Reproduce

```sh
python3 tools/curriculum/build_assets.py     # rebuild the two JSON assets from source
python3 tools/curriculum/validate.py          # validate; prints counts; exit 1 on any rule
python3 -m unittest discover -s tools/curriculum   # 36 tests, positive + negative paths
git diff --check                             # no whitespace errors
```

`build_assets.py` is the single source of truth for the JSON; regenerate rather than
hand-editing. `batch2_questions.py` self-checks its 30 arithmetic results on import run.

## Proposed further lessons (not delivered)

Biological structures (leaf and flower parts by touch with spoken labels), economics
tables (unit price with unequal pack sizes), geography rainfall normals (different city
data, missing-entry discipline), languages (spoken place-value drills in Hindi and the
medium of instruction), tactile maps (border length versus area with string). All would
be published only as complete activities with the same validation gate.

## Unresolved source gaps

Recorded in [SOURCES.md](SOURCES.md): NCERT manual PDFs unreachable from this sandbox
(TLS failures; verified by search snippets only), vestemlab and LabVerse indexes are
third-party leads, OpenStax Chemistry 11.1/11.3 do not explicitly teach rate-versus-amount
of dissolving (so that framing is labelled original teaching text).
