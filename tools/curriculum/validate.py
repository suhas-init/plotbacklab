#!/usr/bin/env python3
"""Offline validator for PlotBack curriculum assets (JSON contract v1).

Standard library only. Validates:
  app/src/main/assets/curriculum/v1/activities.json
  app/src/main/assets/curriculum/v1/questions.json

Prints per-subject, per-mode, per-level and per-type counts, then a summary.
Exits non-zero with the exact row and reason on the first failure set found.

Usage: python3 tools/curriculum/validate.py [--root REPO_ROOT] [activities.json] [questions.json]
"""

import json
import re
import sys
from pathlib import Path

ID_RE = re.compile(r"^[a-z][a-z0-9-]{2,63}$")
ALLOWED_MODES = ("practice", "manual", "partner", "sensor")
ALLOWED_LEVELS = ("Primary", "Middle", "Secondary", "Senior secondary")
ALLOWED_TYPES = ("choice", "spoken")
PLACEHOLDER_RE = re.compile(r"XXX|TODO|TBD|placeholder|Lorem|待补充")
HTML_RE = re.compile(r"<[a-zA-Z!/][^>]*>")
PATH_RE = re.compile(r"(/[\w.\-]+/[\w.\-]+|\b[a-zA-Z]:\\)")

ACTIVITY_FIELDS = {
    "id": str, "title": str, "subject": str, "level": str, "mode": str,
    "objective": str, "materials": list, "safety": str, "prediction": str,
    "steps": list, "evidence": str, "reflection": str, "source": dict,
}
QUESTION_FIELDS = {
    "id": str, "activityId": str, "type": str, "prompt": str,
    "choices": list, "correctIndex": (int, type(None)), "explanation": str,
    "rubric": list,
}


def _fail(kind, ident, reason, failures):
    failures.append(f"{kind} {ident!r}: {reason}")


def _check_text(value, field, ident, kind, failures, allow_empty=False):
    if not isinstance(value, str):
        _fail(kind, ident, f"{field} must be a string", failures)
        return False
    if not allow_empty and not value.strip():
        _fail(kind, ident, f"{field} is blank", failures)
        return False
    if PLACEHOLDER_RE.search(value):
        _fail(kind, ident, f"{field} contains placeholder text", failures)
    if HTML_RE.search(value):
        _fail(kind, ident, f"{field} contains HTML tags", failures)
    if PATH_RE.search(value):
        _fail(kind, ident, f"{field} looks like a file path", failures)
    return True


def _check_source(source, ident, failures):
    if not isinstance(source, dict):
        _fail("activity", ident, "source must be an object", failures)
        return
    for key in ("label", "url", "section"):
        if key not in source:
            _fail("activity", ident, f"source is missing {key!r}", failures)
    label = source.get("label", "")
    url = source.get("url", "")
    section = source.get("section", "")
    if not isinstance(label, str) or not label.strip():
        _fail("activity", ident, "source.label is blank", failures)
    if not isinstance(section, str) or not section.strip():
        _fail("activity", ident, "source.section is blank", failures)
    if not isinstance(url, str):
        _fail("activity", ident, "source.url must be a string", failures)
    elif url:
        if not url.startswith("https://"):
            _fail("activity", ident, "source.url is not an HTTPS link", failures)
        elif " " in url:
            _fail("activity", ident, "source.url contains spaces", failures)
    else:
        if "original" not in label.lower():
            _fail("activity", ident, "empty source.url requires an original-content label", failures)


def _reject_duplicate_keys(pairs, failures, filename):
    seen = {}
    for key, _ in pairs:
        if key in seen:
            failures.append(f"{filename}: duplicate JSON key {key!r}")
        seen[key] = True


def load_strict(path, failures):
    path = Path(path)
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as exc:
        failures.append(f"{path}: cannot read file ({exc})")
        return None
    try:
        name = path.name
        return json.loads(text, object_pairs_hook=lambda p: _reject_duplicate_keys(p, failures, name) or dict(p))
    except json.JSONDecodeError as exc:
        failures.append(f"{path.name}: malformed JSON at line {exc.lineno} column {exc.colno}: {exc.msg}")
        return None


def validate_activities(doc, failures):
    if not isinstance(doc, dict) or "version" not in doc or "activities" not in doc:
        _fail("file", "activities.json", "missing 'version' or 'activities'", failures)
        return []
    if doc["version"] != 1:
        _fail("file", "activities.json", f"wrong version {doc['version']!r} (expected 1)", failures)
    activities = doc["activities"]
    if not isinstance(activities, list):
        _fail("file", "activities.json", "'activities' must be a list", failures)
        return []
    ids = set()
    for index, act in enumerate(activities, start=1):
        ident = act.get("id", f"row {index}") if isinstance(act, dict) else f"row {index}"
        if not isinstance(act, dict):
            _fail("activity", f"row {index}", "entry is not an object", failures)
            continue
        for field, ftype in ACTIVITY_FIELDS.items():
            if field not in act:
                _fail("activity", ident, f"missing required field {field!r}", failures)
            elif ftype is str and not isinstance(act[field], str):
                _fail("activity", ident, f"{field!r} must be a string", failures)
            elif ftype is list and not isinstance(act[field], list):
                _fail("activity", ident, f"{field!r} must be an array", failures)
            elif ftype is dict and not isinstance(act[field], dict):
                _fail("activity", ident, f"{field!r} must be an object", failures)
        for field in act:
            if field not in ACTIVITY_FIELDS:
                _fail("activity", ident, f"unknown key {field!r}", failures)
        if not isinstance(act.get("id"), str) or not ID_RE.match(act["id"]):
            _fail("activity", ident, "id must match [a-z][a-z0-9-]{2,63}", failures)
        elif act["id"] in ids:
            _fail("activity", ident, "duplicate id", failures)
        else:
            ids.add(act["id"])
        if act.get("mode") not in ALLOWED_MODES:
            _fail("activity", ident, f"mode {act.get('mode')!r} not in {ALLOWED_MODES}", failures)
        if act.get("level") not in ALLOWED_LEVELS:
            _fail("activity", ident, f"level {act.get('level')!r} not in {ALLOWED_LEVELS}", failures)
        for field in ("title", "objective", "safety", "prediction", "evidence", "reflection"):
            _check_text(act.get(field), field, ident, "activity", failures)
        for field in ("materials", "steps"):
            value = act.get(field)
            if not isinstance(value, list):
                continue
            if len(value) < (3 if field == "steps" else 1):
                _fail("activity", ident, f"{field} needs at least {3 if field == 'steps' else 1} entries", failures)
            for entry in value:
                _check_text(entry, f"{field} entry", ident, "activity", failures)
        _check_source(act.get("source"), ident, failures)
    return activities


def validate_questions(doc, failures, activity_ids):
    if not isinstance(doc, dict) or "version" not in doc or "questions" not in doc:
        _fail("file", "questions.json", "missing 'version' or 'questions'", failures)
        return []
    if doc["version"] != 1:
        _fail("file", "questions.json", f"wrong version {doc['version']!r} (expected 1)", failures)
    questions = doc["questions"]
    if not isinstance(questions, list):
        _fail("file", "questions.json", "'questions' must be a list", failures)
        return []
    ids = set()
    for index, q in enumerate(questions, start=1):
        ident = q.get("id", f"row {index}") if isinstance(q, dict) else f"row {index}"
        if not isinstance(q, dict):
            _fail("question", f"row {index}", "entry is not an object", failures)
            continue
        for field, ftype in QUESTION_FIELDS.items():
            if field not in q:
                _fail("question", ident, f"missing required field {field!r}", failures)
            elif ftype is str and not isinstance(q[field], str):
                _fail("question", ident, f"{field!r} must be a string", failures)
            elif ftype is list and not isinstance(q[field], list):
                _fail("question", ident, f"{field!r} must be an array", failures)
            elif ftype is (int, type(None)) and (isinstance(q[field], bool) or not isinstance(q[field], int)):
                _fail("question", ident, f"{field!r} must be an integer or null", failures)
        for field in q:
            if field not in QUESTION_FIELDS:
                _fail("question", ident, f"unknown key {field!r}", failures)
        if not isinstance(q.get("id"), str) or not ID_RE.match(q["id"]):
            _fail("question", ident, "id must match [a-z][a-z0-9-]{2,63}", failures)
        elif q["id"] in ids:
            _fail("question", ident, "duplicate id", failures)
        else:
            ids.add(q["id"])
        activity_id = q.get("activityId")
        if not isinstance(activity_id, str) or activity_id not in activity_ids:
            _fail("question", ident, f"activityId {activity_id!r} does not reference a known activity", failures)
        qtype = q.get("type")
        if qtype not in ALLOWED_TYPES:
            _fail("question", ident, f"type {qtype!r} not in {ALLOWED_TYPES}", failures)
            continue
        _check_text(q.get("prompt"), "prompt", ident, "question", failures)
        choices = q.get("choices")
        correct = q.get("correctIndex")
        rubric = q.get("rubric")
        if qtype == "choice":
            if not isinstance(choices, list) or not (2 <= len(choices) <= 5):
                _fail("question", ident, "a choice item needs 2 to 5 options", failures)
            else:
                normalized = [re.sub(r"\s+", " ", str(c)).strip().lower() for c in choices]
                if len(set(normalized)) != len(normalized):
                    _fail("question", ident, "duplicated choices after normalization", failures)
                for choice in choices:
                    _check_text(choice, "choice option", ident, "question", failures)
            if isinstance(correct, bool) or not isinstance(correct, int):
                _fail("question", ident, "correctIndex must be an integer on a choice item", failures)
            elif not (0 <= correct < len(choices) if isinstance(choices, list) else False):
                _fail("question", ident, f"correctIndex {correct} is out of range", failures)
        else:  # spoken
            if choices not in ([], None):
                _fail("question", ident, "a spoken item must have empty choices", failures)
            if correct is not None:
                _fail("question", ident, "a spoken item must have null correctIndex (answers are not auto-graded)", failures)
            if not isinstance(rubric, list) or not rubric:
                _fail("question", ident, "a spoken item needs a nonempty rubric", failures)
        if not isinstance(rubric, list) or not rubric:
            _fail("question", ident, "rubric is required and must be a nonempty array", failures)
        else:
            for line in rubric:
                _check_text(line, "rubric entry", ident, "question", failures)
        _check_text(q.get("explanation"), "explanation", ident, "question", failures)
    return questions


def validate_coverage(activities, questions, failures):
    """Require one choice and one spoken question per delivered activity."""
    by_activity = {}
    for q in questions:
        if isinstance(q, dict):
            by_activity.setdefault(q.get("activityId"), set()).add(q.get("type"))
    for act in activities:
        ident = act.get("id", "?")
        kinds = by_activity.get(ident, set())
        if "choice" not in kinds:
            _fail("coverage", ident, "missing a choice question", failures)
        if "spoken" not in kinds:
            _fail("coverage", ident, "missing a spoken question", failures)


def print_counts(activities, questions):
    def tally(rows, key):
        counts = {}
        for row in rows:
            value = row.get(key)
            counts[value] = counts.get(value, 0) + 1
        return counts

    print("Activities by subject:", json.dumps(tally(activities, "subject"), sort_keys=True))
    print("Activities by mode:", json.dumps(tally(activities, "mode"), sort_keys=True))
    print("Activities by level:", json.dumps(tally(activities, "level"), sort_keys=True))
    print("Questions by type:", json.dumps(tally(questions, "type"), sort_keys=True))
    per_subject_q = {}
    act_subject = {a.get("id"): a.get("subject") for a in activities}
    for q in questions:
        subject = act_subject.get(q.get("activityId"))
        per_subject_q[subject] = per_subject_q.get(subject, 0) + 1
    print("Questions by subject:", json.dumps(per_subject_q, sort_keys=True))


def main(argv):
    args = [p for p in argv[1:] if not p.startswith("--")]
    root = Path(argv[argv.index("--root") + 1]) if "--root" in argv else Path(__file__).resolve().parents[2]
    paths = args
    if not paths:
        paths = [root / "app/src/main/assets/curriculum/v1/activities.json",
                 root / "app/src/main/assets/curriculum/v1/questions.json"]
    failures = []
    act_doc = load_strict(paths[0], failures)
    q_doc = load_strict(paths[1], failures) if len(paths) > 1 else None
    if act_doc is None or q_doc is None:
        for line in failures:
            print("FAIL " + line)
        return 1
    activities = validate_activities(act_doc, failures)
    questions = validate_questions(q_doc, failures, ids := {a.get("id") for a in activities if isinstance(a, dict) and isinstance(a.get("id"), str)})
    if activities:
        validate_coverage(activities, questions, failures)
    if failures:
        for line in failures:
            print("FAIL " + line)
        return 1
    print(f"OK: {len(activities)} activities, {len(questions)} questions validated")
    print_counts(activities, questions)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
