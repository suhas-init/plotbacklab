# Hindi curriculum assets: review status

Files: `app/src/main/assets/curriculum/v1/hi/activities.json` (16 activities) and
`app/src/main/assets/curriculum/v1/hi/questions.json` (64 questions).

## Status

These translations are machine-drafted by an AI model. They have NOT been reviewed by a native
Hindi speaker or by a teacher. Treat them as a draft. Do not describe them as verified Hindi in
the app, the demo or any submission text until the review below is done and recorded here.

What is checked automatically (`python3 -I tools/curriculum/check_hi.py`): same ids, order and
counts as English; same `type`, `correctIndex`, `activityId`, `mode`, `level`, `subject` and
`source`; same choice counts; choices distinct; every number matches the English text field by
field; Devanagari present in every text field; the repository rules of `validate.py`. This does
not check that the Hindi is correct, natural or pedagogically sound.

## Conventions

- JSON keys, ids, and enum-like values (`subject`, `level`, `mode`, `type`) are unchanged English.
- Numbers are ASCII digits (0-9), never Devanagari digits. The English assets spell numbers as
  words ("twenty two point five"); the Hindi writes them as digits ("22.5"), so a Hindi speech
  engine can read them. Fractions are written "3/4", "2/3", "3/5". Arithmetic uses "+", "=" and
  "×" where the English says plus, equals, times.
- The noun "zero" ("a real zero", "not a zero") is written as the word शून्य; the value 0 is a digit.
- A counting determiner such as "one period" is written as the word एक, "both" as दोनों.
- `source.label`, `source.url`, `source.section` are unchanged.
- Sentence end is the danda (।); decimals use a full stop.

## Terminology choices

| English | Hindi used | Note |
|---|---|---|
| period (of a pendulum) | आवर्तकाल (period) | first use in each text shows the English |
| cycle, complete cycle | दोलन, पूरे दोलन | "cycles" in brackets on first use |
| pendulum | लोलक | |
| period squared, seconds squared | आवर्तकाल का वर्ग, सेकंड वर्ग | "seconds squared per metre" is सेकंड वर्ग प्रति मीटर |
| trace (light trace) | रेखा (trace) | review: a screen-reader user may prefer "ग्राफ़" |
| dip / recovery | गिरावट / वापस बढ़ना | |
| reference reading | संदर्भ रीडिंग | "रीडिंग" kept as common classroom usage instead of पाठ्यांक |
| stale / missing sample | पुराना / छूटा हुआ नमूना | |
| lux, hertz, ohm, volt, ampere, milliampere | लक्स, हर्ट्ज़, ओम, वोल्ट, एम्पियर, मिलीएम्पियर | |
| endpoint | अंतिम बिंदु (endpoint) | |
| rate (of dissolving, cooling, growth) | दर | "growth per day" is प्रतिदिन वृद्धि |
| offset, drift | ऑफ़सेट, ड्रिफ़्ट | transliterated, English shown on first use; check if teachers prefer a Hindi term |
| baseline, flat reference, raised end | आधार रेखा, समतल संदर्भ, उठा हुआ सिरा | |
| absolute angle | निरपेक्ष कोण | degrees written as डिग्री for both angle and temperature |
| precision / accuracy | परिशुद्धता / यथार्थता | English in brackets on first use |
| mean, spread | माध्य, फैलाव | |
| true value | वास्तविक मान | |
| suspect decimal | संदिग्ध दशमलव | |
| rounding | पूर्णांकन | |
| fraction germinated | अंकुरण की भिन्न | |
| perimeter, area, square centimetre | परिमाप, क्षेत्रफल, वर्ग सेंटीमीटर | |
| tenths, hundredths | दशमांश, शतांश | English "hundredths place" is सौवाँ स्थान (शतांश) in one question |
| filtrate, residue | छनित द्रव (filtrate), अवशेष | |
| suspended / dissolved | निलंबित / घुला हुआ | |
| reversible / irreversible | उत्क्रमणीय / अनुत्क्रमणीय | English in brackets on first use |
| tied (equal values) | बराबर | |
| peak, coordinates | शिखर, निर्देशांक | |
| correlation vs cause | सहसंबंध vs कारण | |
| pitch / loudness / frequency | तारत्व / तीव्रता / आवृत्ति | |
| insufficient evidence | अपर्याप्त प्रमाण | |

## Known issue carried over from the English asset

`seedling-total-vs-rate` (English and Hindi): the explanation computes plant P at 4 cm per day
and plant Q at 3 cm per day, then says "Q is slower per day", yet `correctIndex` is 1, which is
the choice "Plant Q". By the numbers, plant P grows faster per day, so the correct answer would
be index 0. The Hindi copy keeps index 1 and the same explanation on purpose, so both languages
stay identical. Fix the English asset and both Hindi fields together, then rerun the checks.

## Review steps

1. Ask a native Hindi speaker who teaches or studies science and maths (Classes 5 to 12) to read
   all 80 entries aloud, with a screen reader or text-to-speech voice active, and mark wording
   that is unnatural, wrong, or hard to hear.
2. Check each term in the table above against the Hindi textbook usage the students know (for
   example NCERT Hindi-medium books) and replace terms the class does not use.
3. Check that each spoken digit string reads correctly in the Hindi voice: "22.5", "0.015",
   "3/4", "x = 1", "2 × 8 + 2 × 5 = 26".
4. Check gender and number agreement, honorific form (आप), and the instruction verbs in steps.
5. Confirm the safety lines (never taste a sample, hot water only with an adult, do not stand on
   the board, keep the volume low) read as clear warnings.
6. Edit only the human-text fields in `hi/*.json`, then run
   `python3 -I tools/curriculum/check_hi.py` and `python3 -I tools/curriculum/validate.py`.
7. Record the reviewer (role and date, not personal data beyond what they agree to), the number
   of entries changed, and the outcome below. Until this is filled in the assets stay "draft".

## Review record

| Date | Reviewer role | Entries changed | Outcome |
|---|---|---|---|
| (none yet) | | | Not reviewed |
