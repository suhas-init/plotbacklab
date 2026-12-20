# Curriculum v1 · source ledger and equations

The original curriculum ledger was prepared by GLM 5.3 Max on `sprint/curriculum`. The checked column identifies the evidence for each reference. “PlotBack original practice” marks independently authored lessons. The ledger makes no claim of board endorsement.

## Ledger

| ID | Authority | Grade / edition | Locator | URL | Checked | Fact supported | Nonvisual change |
|---|---|---|---|---|---|---|---|
| S1 | OpenStax University Physics Vol. 1 | University | section 15.4 Pendulums | https://openstax.org/books/university-physics-volume-1/pages/15-4-pendulums | opened 2026-12-20 | T = 2pi sqrt(L/g); period depends on length, not mass | data supplied as spoken values; no graph reading required |
| S2 | OpenStax Chemistry 2e | University | section 11.1 The Dissolution Process | https://openstax.org/books/chemistry-2e/pages/11-1-the-dissolution-process | opened 2026-12-20 | stirring "speed[s] up the dissolution process"; no rate framework | rate framing and fair-test design are our original teaching text |
| S3 | OpenStax Chemistry 2e | University | section 11.3 Solubility | https://openstax.org/books/chemistry-2e/pages/11-3-solubility | opened 2026-12-20 | solubility is an equilibrium amount, not a rate | amount-versus-rate contrast authored from the two sections |
| S4 | NCERT Class X Science lab manual (jelm105) | Class X | Ohm's law activity | https://ncert.nic.in/pdf/publication/sciencelaboratorymanuals/classX/science/jelm105.pdf | search snippet only, PDF fetch failed (TLS) | the manual exists and treats Ohm's law | teacher-supplied data only; no circuit |
| S5 | vestemlab ncert-activities.js | primary 1-28 leads | index of maths objectives | https://github.com/visionempowertrust/vestemlab/blob/HEAD/data/ncert-activities.js | not opened this session | none used as fact | triaged as leads only; not delivered |
| S6 | LabVerse MSCL catalogue | secondary index | MSCL-EXP rows | https://github.com/snchat78-svg/LabVerse/blob/HEAD/data/catalogues/ncert_mscl_manual_experiment_index.csv | not opened this session | none used as fact | triaged as needs verification; not delivered |
| S7 | phyphox experiments reference | general | experiment collection | https://github.com/phyphox/phyphox-experiments | not opened this session | none used as fact | PB-6/7/8/9/10 rows triaged; only topics used |
| S8 | Vision Empower (organisation) | general | project vestemlab | https://github.com/visionempowertrust | not opened this session | none used as fact | accessibility framing informed design only |

Unavailable or partial: NCERT ncert.nic.in PDFs and manual listing page failed from this
sandbox (TLS certificate errors on direct fetch; `curl` and WebFetch both fail). The
jelm105 URL is recorded from the supplied 76-activities.csv row 66 and corroborated by a
search snippet naming it "How Things Work" with Ohm's law content. Status above says so.
vestemlab, LabVerse and phyphox URLs are third-party indexes: leads, never cited in an
activity as a fact source. Uncertainties are stated; nothing unverified is attributed.

## Equations (independently recomputed; see batch2_questions.py self-check)

| Quantity | Equation | Verified values |
|---|---|---|
| One period | T = total / cycles | 18 s / 12 = 1.5 s; 22.5 / 15 = 1.5 s; 12.0/12=1.0 s, 16.8/12=1.4 s, 24.0/12=2.0 s |
| Pendulum period | T = 2pi sqrt(L/g), g = 9.81 | L=0.25 m: T=1.0030 s, T^2=1.0061; L=0.49: T=1.4042, T^2=1.9719; L=1.00: T=2.0061, T^2=4.0243; T^2/L = 4.0243 s2/m constant |
| Ramp change | change = raised - flat reference | 5 - 0 = 5 deg; 6 - 1 = 5 deg |
| Rainfall partial sum | sum of measured days | 12+0+5+8+3+4 = 32 mm; 10+0+6+2+5+9 = 32 mm |
| Pitch ratio | f2/f1 | 660/440 = 1.5 |
| Ohm's law | R = V / I, with mA/1000 | 4.5/0.015 = 300 ohm; 9/0.030 = 300; 6/0.020 = 300 |
| Repeat mean | mean = sum/n | (2.0*4)/4 = 2.0 cm; (2.1+2.0+2.0)/3 = 2.0333 cm |
| Germination fraction | germinated / planted | 18/24 = 3/4; 12/16 = 3/4; 15/25 = 3/5; 8/12 = 2/3; 10/15 = 2/3 |
| Cooling rate | drop / minutes | (62-55)/5 = 1.4 deg/min; (55-40)/10 = 1.5; (60-54)/3 = 2.0; (54-40)/7 = 2.0 |
| Perimeter | P = 2(l + w) | 2(8+5) = 26 cm; 2(6+4) = 20 cm |
| Area | A = l * w | 8*5 = 40 cm2; 16*10 = 160 cm2 (4x); 6*4 = 24 cm2 |
| Place value | x * 100 shifts two places | 1.58*100 = 158; 0.47*100 = 47 |
| Growth per day | growth / days in interval | (14-6)/2 = 4 cm/day vs (9-6)/1 = 3; (8-6)/1 = 2 vs (12-8)/3 = 1.33 |
| Rate of dissolving | equal endpoint time comparison | 40 s vs 80 s (fixed volume, temperature, mass, grain size) |

All arithmetic is computed in `tools/curriculum/batch2_questions.py` (30 checks) and the
build log; never derived by hand in the assets.

## What changed for nonvisual access

- All data arrives as labelled spoken values; no diagram, chart colour or position is
  required by any item.
- Endpoints that would normally be seen (dissolving finished, chalk caught) are supplied
  as records and partner confirmations.
- Traces (light, cooling, graphs) are pre-verbalised: initial value, dip, recovery.
- Every activity names what to record, so evidence exists as text or speech, not sight.
