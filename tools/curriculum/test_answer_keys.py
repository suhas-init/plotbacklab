"""Regression checks for answer keys that arithmetic review found wrong. Run: python3 -I test_answer_keys.py"""
import json, pathlib, unittest

ROOT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/curriculum/v1"


class AnswerKeys(unittest.TestCase):
    def test_seedling_rate_key_is_plant_p(self):
        # P: (14-6)/2 = 4 cm/day. Q: (9-6)/1 = 3 cm/day. P is faster per day.
        q = {x["id"]: x for x in json.loads((ROOT / "questions.json").read_text())["questions"]}["seedling-total-vs-rate"]
        self.assertEqual((14 - 6) / 2 > (9 - 6) / 1, True)
        self.assertTrue(q["choices"][q["correctIndex"]].startswith("Plant P"))


if __name__ == "__main__":
    unittest.main()
