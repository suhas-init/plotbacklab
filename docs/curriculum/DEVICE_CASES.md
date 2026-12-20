# Curriculum v1 · device cases for a 10-minute teacher rehearsal

Prepare an Android phone in airplane mode with TalkBack and offline speech installed. These are planned teacher checks. Record the phone, language, accessibility settings and observed results alongside the [phone checklist](../release/PHYSICAL_DEVICE_CHECKLIST.md).

## Planned rehearsal checks (10 minutes)

| # | Case | Do this | Expected |
|---|---|---|---|
| 1 | Successful spoken answer | Open pendulum-count, answer the spoken justification item aloud, submit | draft preserved; no auto-grading; the explanation is available only after submission |
| 2 | Correction | Retake the spoken answer and change it | the later draft replaces the earlier one; the first answer is not lost silently if saved |
| 3 | Silence | Stay quiet on a spoken item and submit nothing | no crash; the item simply records no attempt |
| 4 | Time warning | Let the session sit idle | any time warning the app shows is spoken and focus-visible |
| 5 | No speech model | Disable offline speech or use a device without it | spoken items still show as text; keyboard input path works |
| 6 | Keyboard-only fallback | Answer the choice items with keyboard/switch only | every choice reachable without touch; focus order matches spoken order |
| 7 | No permission | Revoke microphone permission before a spoken item | the app states the missing permission; the practice route still works fully |
| 8 | TalkBack focus | Swipe through one full activity | every field reads in order: title, objective, materials, steps, evidence |
| 9 | No partner available | Open dissolve-fair alone | partner-required endpoint confirmation is stated; the supplied-data questions still work |
| 10 | App restart | Force-stop mid-activity and reopen | local draft answers persist; nothing is sent anywhere (no INTERNET permission in the APK) |
| 11 | Evidence export | Export the attempt record | export contains attempts, times and answers; no names, health data or school identifiers |

## Observation form (per rehearsal, anonymous)

| Field | Record |
|---|---|
| Task success per case | eleven checkboxes |
| Restarts needed | count |
| Requests for human help | count |
| One voluntary open comment | one short line, optional |

Collect no names, recordings, health information or school identifiers. The comment is
voluntary and optional.

## Teacher guide: three ideas adopted from the 220-ideas.csv patterns

From the builders' idea bank (SahiTaul repeated-scale readings; Kaagaz arithmetic judge;
Thakaan provenance) we carried three ideas that fit our offline classroom:

1. Reference-and-repeat drill (from repeated scale readings, rounding and drift).
   Teach one measurement with a known reference value, four repeats and one suspect
   decimal; the student says whether the set is precise, accurate, both or neither.
   Acceptance check: given repeats 2.0, 2.0, 2.0, 2.0 against a true 2.5, the student
   says "precise but not accurate" and names the re-measure action for the outlier.
2. One-misconception follow-up (from the arithmetic judge's discriminating hints).
   After a wrong choice, ask exactly one follow-up with changed numbers targeting the
   same misconception (period versus total, cm versus m, rate versus amount).
   Acceptance check: for period-transfer answered wrong, the follow-up with 15 cycles
   and 22.5 seconds is offered once, and the second answer is recorded beside the first.
3. Provenance tags on every recorded value (from evidence provenance tracking).
   Each notebook row carries supplied, partner-confirmed or self-measured, and spoken
   review reads the tag back with the value.
   Acceptance check: after export, every row shows its provenance tag, and a partner
   confirmation appears with its tag on the dissolve-fair endpoint.

## Completed automated checks (separate from the rehearsal above)

| Check | Command | Result |
|---|---|---|
| Asset validation | python3 tools/curriculum/validate.py | OK, 16 activities, 64 questions, counts printed |
| Validator unit tests | python3 -m unittest discover -s tools/curriculum | 36 tests, all pass |
| Arithmetic self-check | python3 tools/curriculum/batch2_questions.py | 30 checks pass |
| Whitespace | git diff --check | clean |

Android unit/Robolectric suites were not re-run in this task: no Kotlin, Gradle or
manifest file changed, so the 154-test integrated state of `sprint/integrated` is
unaffected. This is stated, not claimed as re-verified.
