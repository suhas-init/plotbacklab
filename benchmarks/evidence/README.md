# When should a student challenge a reading?

A number alone cannot tell us whether a counter worked. This offline check compares recommendations against a specified classroom rubric. Run `node benchmarks/evidence/run.js` from the repository root with Node 20 or newer. The [same policy](policy.js) handles the four counter cases in the [Evidence Lab](../../docs/media/evidence-lab.html). The remaining fixtures exercise additional rules outside that particular activity.

## What the test measures

Every row presents a single notebook entry against three earlier values. Units are seconds (`s`), illuminance (`lx`) or signed potential difference (`V`). Synthetic histories give numerical baselines some context. A primary instrument value in notebook units, when available, is recorded separately as `source`. Exact equality is intentional for literal copying at the recorded precision. A primary number alone cannot settle conflicts between witnesses.

- **Keep** a verified unusual value, including a changed condition or reversed electrical polarity.
- **Correct** a transcription only when a traceable original gives the replacement. Preserve both.
- **Repeat** a failed acquisition, clipped signal, duplicate sample or reversed timing interval.
- **Clarify** unresolved provenance, unknown calibration, unit ambiguity or conflicting counts. Ask for an independent measurement before reusing the value.

Every case has one expected action. For a negative light reading with no original the rubric asks for clarification. For a known failed counter it requests another trial. A proposed mean creates a fifth response, **replace**. An average may describe a set but cannot stand in for an individual observed trial.

## Evaluation

<!-- scores -->
| Method | Correct actions | Answered | Correct among answered | Invented replacements |
|---|---:|---:|---:|---:|
| Keep everything | 24/96 | 96/96 | 24/96 | 0/96 |
| Repeat outliers | 16/96 | 96/96 | 16/96 | 0/96 |
| Replace with mean | 8/96 | 96/96 | 8/96 | 52/96 |
| Numerical QC | 28/96 | 52/96 | 16/52 | 0/96 |
| Primary number + numerical QC | 60/96 | 76/96 | 48/76 | 0/96 |
| Evidence rule without witnesses | 44/96 | 20/96 | 20/20 | 0/96 |
| Full evidence rule | 96/96 | 72/96 | 72/72 | 0/96 |
<!-- end -->

The [full report](results.json) gives raw numerator and denominator pairs, every confusion matrix (expected rows, predicted columns), per-template counts, errors and case numbers where a baseline wins. [Individual decisions](results.csv) align to one-based line numbers in [inputs](evaluation.jsonl) and the [scoring key](evaluation-key.jsonl). No baseline beat the full rule on these fixtures. The witness-removal check shows what happens if the primary values and counter reports are unavailable. Other sensor status fields remain.

Correct actions include justified clarification. Coverage counts any non-clarification, including a repeat request. Answered accuracy excludes clarifications. Incorrect acceptance counts keeping any non-keep. Incorrect rejection counts changing, averaging or repeating a valid entry. False alarms additionally count asking for clarification on a valid entry. Replacement rate uses all entries. Appropriate and unnecessary abstentions use expected clarifications and expected non-clarifications respectively.

## Design and limits

[Case definitions](cases.js) use fixed seeds 977 for 20 development entries and 482019 for 96 evaluation entries. Evaluation has 24 templates with four variants each and 24 entries per action. Four interacting templates occur only in evaluation. The generator's “transposed digits” group represents a generic +18 copying error, which need not be an exact digit reversal. The “units copied” group records milliseconds in a seconds column. Templates describe generated failure modes rather than physical measurements.

The [evaluation digests](evaluation.freeze) fix both facts and rubric before scoring. Reproduction checks generation, uniqueness across splits, label balance, unchanged inputs, browser counter cases and result drift. Each decision receives only the facts. The key joins predictions by row after inference. The same author designed the examples and rules, and several templates share their structure with development entries. Treat these results as rule conformance. They cannot establish independent field accuracy, witness reliability, classroom outcomes or general reasoning skill.

All methods receive the same input. The outlier trigger is an absolute distance above three sample standard deviations from the three prior readings. Missing values also trigger the reject and mean methods. Numerical QC requests a repeat for missing values or reversed timestamps, asks for clarification on invalid signs or outliers and otherwise keeps. The cross-check compares any available primary number first, then falls back to numerical QC. Neither numerical method interprets witness status. These contrasts measure the value of structured evidence under this rubric. Further work requires independently authored records with noisy or contradictory instrument metadata.
