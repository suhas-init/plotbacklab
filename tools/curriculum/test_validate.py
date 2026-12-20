"""Unit tests for tools/curriculum/validate.py. Standard library only.

Positive path: the shared-contract examples from PlotBack-GLM.md pass.
Negative paths: every rejection rule is exercised on temporary fixtures.
Run: python3 -m unittest discover -s tools/curriculum
"""

import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import validate  # noqa: E402

ACTIVITY = {
    "version": 1,
    "activities": [{
        "id": "pendulum-count", "title": "What does the stopwatch measure?",
        "subject": "Physics", "level": "Secondary", "mode": "practice",
        "objective": "Distinguish total time from one period.",
        "materials": ["Supplied example readings"],
        "safety": "Use the supplied data only.",
        "prediction": "Would doubling the number of cycles change one period?",
        "steps": [
            "Read the count of ten complete cycles.",
            "Read the example total time of twenty seconds.",
            "Calculate the time per cycle and give the unit."],
        "evidence": "Record total time, count and period separately.",
        "reflection": "What would you do if the count was missing?",
        "source": {"label": "PlotBack original practice", "url": "", "section": "Cycle timing"},
    }],
}

QUESTION = {
    "version": 1,
    "questions": [{
        "id": "period-transfer", "activityId": "pendulum-count", "type": "choice",
        "prompt": "Eight complete cycles take twelve seconds. What is one period?",
        "choices": ["Twelve seconds", "One point five seconds", "Eight seconds"],
        "correctIndex": 1,
        "explanation": "Divide twelve seconds by eight complete cycles.",
        "rubric": ["Distinguish the total from one cycle.", "Include seconds."],
    }],
}

SPOKEN = {
    "id": "period-justify", "activityId": "pendulum-count", "type": "spoken",
    "prompt": "Explain why the count matters when using total time.",
    "choices": [], "correctIndex": None,
    "explanation": "The total time covers every counted cycle, so the count sets the division.",
    "rubric": ["Name both quantities.", "State the operation between them."],
}


class Harness(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.dir = Path(self.tmp.name)
        self.failures = []

    def tearDown(self):
        self.tmp.cleanup()

    def write(self, name, doc):
        path = self.dir / name
        if isinstance(doc, str):
            path.write_text(doc, encoding="utf-8")
        else:
            path.write_text(json.dumps(doc), encoding="utf-8")
        return path

    def check(self, doc_pair):
        act, q = doc_pair
        failures = []
        activities = validate.validate_activities(act, failures)
        ids = {a.get("id") for a in activities if isinstance(a, dict)}
        questions = validate.validate_questions(q, failures, ids)
        validate.validate_coverage(activities, questions, failures)
        return failures

    def variant(self, act_mutator=None, q_mutator=None):
        import copy
        act = copy.deepcopy(ACTIVITY)
        q = copy.deepcopy(QUESTION)
        q["questions"] = q["questions"] + [dict(SPOKEN)]
        if act_mutator:
            act_mutator(act)
        if q_mutator:
            q_mutator(q)
        return act, q


class TestPositive(Harness):
    def test_contract_examples_pass_without_coverage_rule(self):
        failures = []
        activities = validate.validate_activities(ACTIVITY, failures)
        ids = {a.get("id") for a in activities if isinstance(a, dict)}
        validate.validate_questions(QUESTION, failures, ids)
        self.assertEqual(failures, [])

    def test_contract_examples_with_spoken_pass(self):
        q = {"version": 1, "questions": QUESTION["questions"] + [SPOKEN]}
        self.assertEqual(self.check((ACTIVITY, q)), [])


class TestFileLevel(Harness):
    def test_malformed_json_reports_line(self):
        path = self.write("bad.json", '{"version": 1, "activities": [}')
        failures = []
        validate.load_strict(path, failures)
        self.assertTrue(any("malformed JSON" in f for f in failures))

    def test_duplicate_json_key_rejected(self):
        path = self.write("dup.json", '{"version": 1, "version": 2}')
        failures = []
        validate.load_strict(path, failures)
        self.assertTrue(any("duplicate JSON key" in f for f in failures))

    def test_wrong_version_rejected(self):
        def mutate(act):
            act["version"] = 2
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("wrong version" in f for f in failures))

    def test_missing_activities_key_rejected(self):
        def mutate(act):
            del act["activities"]
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("missing 'version' or 'activities'" in f for f in failures))


class TestActivityRules(Harness):
    def test_unknown_key_rejected(self):
        def mutate(act):
            act["activities"][0]["bonus"] = "extra"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("unknown key" in f.lower() for f in failures))

    def test_duplicate_activity_id_rejected(self):
        def mutate(act):
            act["activities"].append(dict(act["activities"][0]))
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("duplicate id" in f for f in failures))

    def test_missing_required_field_rejected(self):
        def mutate(act):
            del act["activities"][0]["objective"]
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("missing required field 'objective'" in f for f in failures))

    def test_blank_field_rejected(self):
        def mutate(act):
            act["activities"][0]["evidence"] = "   "
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("evidence is blank" in f for f in failures))

    def test_invalid_type_rejected(self):
        def mutate(act):
            act["activities"][0]["steps"] = "not a list"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("'steps' must be an array" in f for f in failures))

    def test_bad_id_rejected(self):
        def mutate(act):
            act["activities"][0]["id"] = "Bad_ID"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("id must match" in f for f in failures))

    def test_unknown_mode_rejected(self):
        def mutate(act):
            act["activities"][0]["mode"] = "simulation"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("mode 'simulation' not in" in f for f in failures))

    def test_unknown_level_rejected(self):
        def mutate(act):
            act["activities"][0]["level"] = "College"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("level 'College' not in" in f for f in failures))

    def test_two_steps_rejected(self):
        def mutate(act):
            act["activities"][0]["steps"] = ["one", "two"]
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("steps needs at least 3 entries" in f for f in failures))

    def test_placeholder_text_rejected(self):
        def mutate(act):
            act["activities"][0]["title"] = "TODO activity"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("placeholder text" in f for f in failures))

    def test_html_rejected(self):
        def mutate(act):
            act["activities"][0]["objective"] = "Use <b>bold</b> sparingly"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("HTML tags" in f for f in failures))

    def test_file_path_rejected(self):
        def mutate(act):
            act["activities"][0]["materials"] = ["See /usr/share/dataset.csv"]
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("file path" in f for f in failures))

    def test_http_url_rejected(self):
        def mutate(act):
            act["activities"][0]["source"]["url"] = "http://openstax.org/example"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("not an HTTPS link" in f for f in failures))

    def test_empty_url_needs_original_label(self):
        def mutate(act):
            act["activities"][0]["source"]["label"] = "External manual"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertTrue(any("original-content label" in f for f in failures))

    def test_https_url_with_bad_label_passes(self):
        def mutate(act):
            act["activities"][0]["source"]["url"] = "https://openstax.org/example"
        failures = self.check(self.variant(act_mutator=mutate))
        self.assertEqual(failures, [])


class TestQuestionRules(Harness):
    def test_missing_activity_reference_rejected(self):
        def mutate(q):
            q["questions"][0]["activityId"] = "no-such-activity"
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("does not reference a known activity" in f for f in failures))

    def test_duplicate_question_id_rejected(self):
        def mutate(q):
            q["questions"][1]["id"] = q["questions"][0]["id"]
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("duplicate id" in f for f in failures))

    def test_duplicate_normalized_choices_rejected(self):
        def mutate(q):
            q["questions"][0]["choices"] = ["Two seconds", "two  seconds"]
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("duplicated choices after normalization" in f for f in failures))

    def test_out_of_range_correct_index_rejected(self):
        def mutate(q):
            q["questions"][0]["correctIndex"] = 5
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("out of range" in f for f in failures))

    def test_boolean_correct_index_rejected(self):
        def mutate(q):
            q["questions"][0]["correctIndex"] = True
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("must be an integer" in f for f in failures))

    def test_single_choice_rejected(self):
        def mutate(q):
            q["questions"][0]["choices"] = ["Only option"]
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("2 to 5 options" in f for f in failures))

    def test_spoken_with_answer_rejected(self):
        def mutate(q):
            q["questions"][1]["correctIndex"] = 0
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("null correctIndex" in f for f in failures))

    def test_spoken_with_choices_rejected(self):
        def mutate(q):
            q["questions"][1]["choices"] = ["A", "B"]
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("empty choices" in f for f in failures))

    def test_absent_rubric_rejected(self):
        def mutate(q):
            q["questions"][0]["rubric"] = []
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("rubric is required" in f for f in failures))

    def test_unknown_question_type_rejected(self):
        def mutate(q):
            q["questions"][0]["type"] = "essay"
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("type 'essay' not in" in f for f in failures))

    def test_blank_prompt_rejected(self):
        def mutate(q):
            q["questions"][0]["prompt"] = ""
        failures = self.check(self.variant(q_mutator=mutate))
        self.assertTrue(any("prompt is blank" in f for f in failures))


class TestCoverage(Harness):
    def test_missing_spoken_question_rejected(self):
        failures = self.check((ACTIVITY, QUESTION))  # only choice provided
        self.assertTrue(any("missing a spoken question" in f for f in failures))

    def test_missing_choice_question_rejected(self):
        q = {"version": 1, "questions": [SPOKEN]}
        failures = self.check((ACTIVITY, q))
        self.assertTrue(any("missing a choice question" in f for f in failures))


class TestEndToEnd(Harness):
    def test_validate_main_passes_on_good_files(self):
        act_path = self.write("activities.json", ACTIVITY)
        q_path = self.write("questions.json", {"version": 1, "questions": QUESTION["questions"] + [SPOKEN]})
        import io, contextlib
        buf = io.StringIO()
        with contextlib.redirect_stdout(buf):
            code = validate.main(["validate.py", str(act_path), str(q_path)])
        self.assertEqual(code, 0)
        self.assertIn("1 activities, 2 questions", buf.getvalue())

    def test_validate_main_fails_on_bad_files(self):
        def mutate(q):
            q["questions"][0]["correctIndex"] = 99
        act, q = self.variant(q_mutator=mutate)
        act_path = self.write("activities.json", act)
        q_path = self.write("questions.json", q)
        import io, contextlib
        buf = io.StringIO()
        with contextlib.redirect_stdout(buf):
            code = validate.main(["validate.py", str(act_path), str(q_path)])
        self.assertEqual(code, 1)
        self.assertIn("FAIL", buf.getvalue())


if __name__ == "__main__":
    unittest.main()
