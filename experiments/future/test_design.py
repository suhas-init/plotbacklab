import unittest
from measurement import display_preview, tilt
from navigation import Receiver
from tutor_policy import route, Route


class DesignTests(unittest.TestCase):
    def test_offset(self):
        self.assertEqual(tilt([1, 1, 1.1], 9, max_spread=.2), (9, 1, 8))

    def test_repeat(self):
        for values in ([1, 2], [1, 1, 4], [1, float("nan"), 1]):
            with self.assertRaises(ValueError):
                tilt(values, 5, max_spread=.2)

    def test_decimal(self):
        sample = [("1.20", "g")] * 3
        self.assertEqual(display_preview(sample), "Confirm 1.20 grams")
        for change in ("120", "g"), ("1.20", "kg"):
            self.assertIsNone(display_preview(sample + [change]))
        self.assertIsNone(display_preview([("I.2", "g")] * 3))

    def test_retry(self):
        r = Receiver("new", 3)
        for seq, result in [(1, "moved"), (1, "duplicate"), (3, "gap")]:
            self.assertEqual(r.receive("new", seq, "next"), result)
        self.assertEqual(r.step, 1)

    def test_boundaries(self):
        r = Receiver("new", 2)
        self.assertEqual(r.receive("old", 1, "next"), "closed")
        self.assertEqual(r.receive("new", 1, "submit"), "invalid")
        self.assertEqual(r.receive("new", 1, "back"), "boundary")
        r.active = False
        self.assertEqual(r.receive("new", 2, "next"), "closed")
        self.assertEqual(r.step, 0)

    def test_tutor(self):
        base = dict(locked=False, question="concept", has_source=True,
                    requested=True, model_state="available")
        for changes, expected in [
            ({}, Route.EXPLAIN), (dict(locked=True), Route.LOCKED),
            (dict(question="measurement"), Route.CALCULATE),
            (dict(has_source=False), Route.ABSTAIN),
            (dict(requested=False), Route.READ),
            (dict(model_state="downloadable"), Route.READ)]:
            self.assertEqual(route(**{**base, **changes}), expected)
