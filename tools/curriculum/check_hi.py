#!/usr/bin/env python3
"""Consistency checker for the Hindi (Devanagari) curriculum assets.

Standard library only. Run with:  python3 -I tools/curriculum/check_hi.py [--root REPO_ROOT]

Compares  app/src/main/assets/curriculum/v1/hi/{activities,questions}.json
against   app/src/main/assets/curriculum/v1/{activities,questions}.json

Checks (all failures are printed as "FAIL ..."; exit status 1 if any):
  * same version, ids, order and counts as the English files
  * same type, correctIndex, activityId, mode, level, subject, source and choice counts
  * numeric tokens per text field: the English text writes numbers as words
    ("twenty two point five", "three quarters"); the Hindi text must write them as
    ASCII digits ("22.5", "3/4"). The English words are converted to digit tokens and
    the multiset of tokens must be identical per field (per list entry for lists).
    Some English number words are not quantities and are handled leniently:
      - "zero" used as a noun ("the zero", "a zero", "real zero", "is zero") is ignored; the
        Hindi side writes the word "शून्य" there and the digit 0 only for the value zero.
      - determiner counts (a bare "one" before a noun such as "one period", "the two
        samples", "all four sides", sentence-initial "Three lengths") are OPTIONAL: the
        Hindi side may write the digit or a word (एक, दोनों, चारों), but any digit it does
        write must be one of the optional numbers.
  * every Hindi text field is non-empty and has a Devanagari character, unless it is
    purely numeric/symbolic (digits, punctuation, single-letter variables such as x or P)
  * Devanagari digits are rejected (ASCII 0-9 only)
  * choices within a question are distinct
  * the repository validator (tools/curriculum/validate.py) rules are applied to the
    Hindi files too (ids, 2-5 distinct choices, spoken items, rubric, placeholders)
"""

import importlib.util
import re
import sys
from collections import Counter
from pathlib import Path

UNITS = {
    "zero": 0, "one": 1, "two": 2, "three": 3, "four": 4, "five": 5, "six": 6, "seven": 7,
    "eight": 8, "nine": 9, "ten": 10, "eleven": 11, "twelve": 12, "thirteen": 13,
    "fourteen": 14, "fifteen": 15, "sixteen": 16, "seventeen": 17, "eighteen": 18,
    "nineteen": 19,
}
TENS = {"twenty": 20, "thirty": 30, "forty": 40, "fifty": 50, "sixty": 60, "seventy": 70,
        "eighty": 80, "ninety": 90}
FRACTION_WORDS = {"half": 2, "halves": 2, "third": 3, "thirds": 3, "quarter": 4, "quarters": 4,
                  "fifth": 5, "fifths": 5, "sixth": 6, "sixths": 6}
# English "one" followed by one of these words is a determiner, not the number 1.
DETERMINER_ONE = {"period", "low", "end", "board", "entry", "is", "rectangle", "safe", "thing",
                  "ratio", "real", "missing", "of", "sample", "interval", "number"}

# A number 1-4 directly after one of these words is a counting determiner (optional digit).
COUNT_PRECEDERS = {"the", "all", "these", "those", "checking", "faster"}
# "zero" after one of these words is the noun "zero", not the value 0.
ZERO_NOUN_PRECEDERS = {"the", "a", "real", "that", "as", "is", "separate", "ramp"}

WORD_RE = re.compile(r"[A-Za-z]+|[^A-Za-z\s]")
DIGIT_RE = re.compile(r"\d+(?:\.\d+)?")
DEVANAGARI_RE = re.compile(r"[\u0900-\u097F]")
DEVANAGARI_DIGIT_RE = re.compile(r"[\u0966-\u096F]")
LATIN_WORD_RE = re.compile(r"[A-Za-z]{2,}")


def english_numbers(text):
    """Return (required, optional) lists of digit-string tokens for the number words in a text."""
    toks = WORD_RE.findall(text)
    low = [t.lower() for t in toks]
    out = []
    optional = []
    i, n = 0, len(toks)
    while i < n:
        w = low[i]
        if w == "twice":
            out.append("2")
            i += 1
            continue
        if w == "thousand":
            out.append("1000")
            i += 1
            continue
        if w not in UNITS and w not in TENS:
            i += 1
            continue
        prev = low[i - 1] if i > 0 else ""
        if w == "zero" and prev in ZERO_NOUN_PRECEDERS and not (i + 1 < n and low[i + 1] == "point"):
            i += 1
            continue
        is_optional = False
        if w == "one" and (prev == "faster" or (i + 1 < n and low[i + 1] in DETERMINER_ONE)):
            is_optional = True
        if w in ("two", "three", "four") and prev in COUNT_PRECEDERS:
            is_optional = True
        if (w in ("two", "three", "four") and prev in ("", ".") and i + 1 < n
                and low[i + 1].endswith("s") and low[i + 1] not in ("tenths", "hundredths", "thousandths")):
            is_optional = True
        j = i
        if low[j] in TENS:
            value = TENS[low[j]]
            j += 1
            if j < n and low[j] in UNITS and 1 <= UNITS[low[j]] <= 9:
                value += UNITS[low[j]]
                j += 1
        else:
            value = UNITS[low[j]]
            j += 1
            if j < n and low[j] == "hundred":
                value *= 100
                j += 1
                if j < n and low[j] in TENS:
                    value += TENS[low[j]]
                    j += 1
                    if j < n and low[j] in UNITS and 1 <= UNITS[low[j]] <= 9:
                        value += UNITS[low[j]]
                        j += 1
                elif j < n and low[j] in UNITS and low[j] != "zero":
                    value += UNITS[low[j]]
                    j += 1
        token = str(value)
        if j + 1 < n and low[j] == "point" and low[j + 1] in UNITS and UNITS[low[j + 1]] <= 9:
            digits = ""
            k = j + 1
            while k < n and low[k] in UNITS and UNITS[low[k]] <= 9:
                digits += str(UNITS[low[k]])
                k += 1
            token += "." + digits
            j = k
        (optional if is_optional else out).append(token)
        if j < n and low[j] in FRACTION_WORDS:
            out.append(str(FRACTION_WORDS[low[j]]))
            j += 1
        i = j
    return out, optional


def hindi_numbers(text):
    return DIGIT_RE.findall(text)


def is_symbolic(text):
    """True when the text has no real words: digits, punctuation, single-letter variables."""
    stripped = re.sub(r"\b[A-Za-z]\b", "", text)
    return not any(ch.isalpha() for ch in stripped)


def load_module(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def compare_text(kind, ident, field, en, hi, failures):
    where = f"{kind} {ident!r} {field}"
    if not isinstance(hi, str) or not hi.strip():
        failures.append(f"{where}: Hindi text is empty")
        return
    if DEVANAGARI_DIGIT_RE.search(hi):
        failures.append(f"{where}: contains Devanagari digits, use ASCII 0-9")
    if not DEVANAGARI_RE.search(hi) and not is_symbolic(hi):
        failures.append(f"{where}: no Devanagari character in {hi!r}")
    required, optional = english_numbers(en)
    want = Counter(required)
    got = Counter(hindi_numbers(hi))
    extra = got - want
    missing = want - got
    if missing or (extra - Counter(optional)):
        failures.append(f"{where}: numbers differ. English required {sorted(want.elements())} "
                        f"(optional {sorted(optional)}) vs Hindi {sorted(got.elements())}"
                        f"\n    EN: {en}\n    HI: {hi}")


def compare_list(kind, ident, field, en_list, hi_list, failures):
    if not isinstance(hi_list, list) or len(hi_list) != len(en_list):
        failures.append(f"{kind} {ident!r} {field}: expected {len(en_list)} entries, "
                        f"got {len(hi_list) if isinstance(hi_list, list) else 'non-list'}")
        return
    for k, (e, h) in enumerate(zip(en_list, hi_list)):
        compare_text(kind, ident, f"{field}[{k}]", e, h, failures)


def check_activities(en_doc, hi_doc, failures):
    en, hi = en_doc["activities"], hi_doc["activities"]
    if [a["id"] for a in en] != [a.get("id") for a in hi]:
        failures.append("activities: ids/order/count differ from English")
        return
    for e, h in zip(en, hi):
        ident = e["id"]
        if set(h) != set(e):
            failures.append(f"activity {ident!r}: keys differ {sorted(set(h) ^ set(e))}")
        for key in ("subject", "level", "mode", "source"):
            if h.get(key) != e[key]:
                failures.append(f"activity {ident!r}: {key} must equal English ({e[key]!r})")
        for field in ("title", "objective", "safety", "prediction", "evidence", "reflection"):
            compare_text("activity", ident, field, e[field], h.get(field), failures)
        for field in ("materials", "steps"):
            compare_list("activity", ident, field, e[field], h.get(field), failures)


def check_questions(en_doc, hi_doc, failures):
    en, hi = en_doc["questions"], hi_doc["questions"]
    if [q["id"] for q in en] != [q.get("id") for q in hi]:
        failures.append("questions: ids/order/count differ from English")
        return
    for e, h in zip(en, hi):
        ident = e["id"]
        if set(h) != set(e):
            failures.append(f"question {ident!r}: keys differ {sorted(set(h) ^ set(e))}")
        for key in ("type", "correctIndex", "activityId"):
            if h.get(key) != e[key]:
                failures.append(f"question {ident!r}: {key} must equal English ({e[key]!r})")
        compare_text("question", ident, "prompt", e["prompt"], h.get("prompt"), failures)
        compare_text("question", ident, "explanation", e["explanation"], h.get("explanation"), failures)
        compare_list("question", ident, "rubric", e["rubric"], h.get("rubric"), failures)
        hc = h.get("choices")
        if not isinstance(hc, list) or len(hc) != len(e["choices"]):
            failures.append(f"question {ident!r}: choice count differs from English")
        else:
            compare_list("question", ident, "choices", e["choices"], hc, failures)
            norm = [re.sub(r"\s+", " ", c).strip().lower() for c in hc]
            if len(set(norm)) != len(norm):
                failures.append(f"question {ident!r}: Hindi choices are not distinct")


def main(argv):
    root = Path(argv[argv.index("--root") + 1]) if "--root" in argv else Path(__file__).resolve().parents[2]
    base = root / "app/src/main/assets/curriculum/v1"
    failures = []
    validate = load_module(root / "tools/curriculum/validate.py", "plotback_validate")
    docs = {}
    for name in ("activities", "questions"):
        for label, path in (("en", base / f"{name}.json"), ("hi", base / "hi" / f"{name}.json")):
            docs[(label, name)] = validate.load_strict(path, failures)
    if any(v is None for v in docs.values()):
        for line in failures:
            print("FAIL " + line)
        return 1
    for name in ("activities", "questions"):
        if docs[("en", name)]["version"] != docs[("hi", name)]["version"]:
            failures.append(f"{name}: version differs from English")

    # Repository validator rules applied to the Hindi files.
    hi_acts = validate.validate_activities(docs[("hi", "activities")], failures)
    ids = {a.get("id") for a in hi_acts if isinstance(a, dict)}
    hi_qs = validate.validate_questions(docs[("hi", "questions")], failures, ids)
    if hi_acts:
        validate.validate_coverage(hi_acts, hi_qs, failures)

    if not failures:
        check_activities(docs[("en", "activities")], docs[("hi", "activities")], failures)
        check_questions(docs[("en", "questions")], docs[("hi", "questions")], failures)

    if failures:
        for line in failures:
            print("FAIL " + line)
        print(f"{len(failures)} problem(s)")
        return 1
    print(f"OK: {len(hi_acts)} Hindi activities and {len(hi_qs)} Hindi questions match the English "
          f"structure, numbers and validator rules")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
