"""Independent fixtures and boundary checks for the scientific methods."""
import math
import tempfile
from pathlib import Path
import unittest

from physics import errors, fit, gravity_from_period, gravity_from_slope, period
from recordings import cycles, evaluate, measure, read_angles
from reference import integral
from timing import assess, agreement, calibration, fault_cases, inspect_clock


class OscillationTests(unittest.TestCase):
    def test_known_limit(self):
        self.assertAlmostEqual(period(1, math.pi**2), 2)
        self.assertAlmostEqual(period(1, 9.81), 2.00606668071, places=10)

    def test_length_units(self):
        for centimetres in (1, 25, 123):
            self.assertAlmostEqual(period(centimetres / 100), period(centimetres) / 10)

    def test_mass_cancels(self):
        # In torque balance I=mL², restoring stiffness=m g L.
        for mass in (.015, .5, 3):
            inertia = mass * .7**2
            stiffness = mass * 9.81 * .7
            self.assertAlmostEqual(2*math.pi*math.sqrt(inertia/stiffness), period(.7, 9.81))

    def test_radians_and_amplitude(self):
        for angle in (0, 5, 20, 60, 90, 120):
            params = (.81, 9.8, math.radians(angle))
            self.assertAlmostEqual(period(*params), integral(*params, 256), places=12)
        self.assertLess(period(1), period(1, amplitude_rad=.1))

    def test_limits(self):
        for args in ((0,), (-1,), (1, 0), (1, 10, math.pi), (1, 10, -1),
                     (None,), (True,), (math.nan,), (math.inf,)):
            with self.assertRaises(ValueError):
                period(*args)

    def test_known_uncertainty(self):
        g, u = gravity_from_period(1, 2, .03, .04)
        self.assertAlmostEqual(g, math.pi**2)
        self.assertAlmostEqual(u, .05*g)
        self.assertEqual(gravity_from_period(1, 2, 0, 0)[1], 0)

    def test_unknown_uncertainty(self):
        self.assertIsNone(gravity_from_period(1, 2, u_length_m=.01)[1])
        with self.assertRaises(ValueError):
            gravity_from_period(1, 2, u_period_s=-.02)


class FitTests(unittest.TestCase):
    def test_units(self):
        # (x,y) ordered as current/voltage, force/extension, volume/mass,
        # and predicted/observed. Numeric fixtures are generated.
        for slope, intercept in ((15, 0), (.005, .01), (800, 0), (1, -.2)):
            line = fit((x, slope*x+intercept) for x in (.04, .1, .28))
            self.assertAlmostEqual(line["slope"], slope)
            self.assertAlmostEqual(line["intercept"], intercept)
            self.assertAlmostEqual(line["r2"], 1)

    def test_influence_preserves_input(self):
        points = [(1, 2), (2, 4), (3, 5), (4, 11)]
        before = points.copy()
        line = fit(points)
        self.assertGreater(line["slope_se"], 0)
        self.assertAlmostEqual(sum(line["residuals"]), 0)
        self.assertEqual(len(line["slope_change_without"]), len(points))
        for i, change in enumerate(line["slope_change_without"]):
            removed = fit(points[:i]+points[i+1:])
            self.assertAlmostEqual(removed["slope"], line["slope"] + change)
        self.assertEqual(points, before)

    def test_degenerate_fits(self):
        for points in ([], [(1, 1)], [(1, 2), (1, 3)], [(1, 1), (2, None)]):
            with self.assertRaises(ValueError):
                fit(points)
        line = fit([(1, 2), (3, 2)])
        self.assertIsNone(line["r2"])
        self.assertIsNone(line["slope_se"])
        self.assertEqual(line["slope_change_without"], [None, None])

    def test_slope_gravity(self):
        points = [(x, period(x, 9.799)**2) for x in (.2, .4, .8)]
        slope = fit(points)["slope"]
        g, uncertainty = gravity_from_slope(slope, .01*slope)
        self.assertAlmostEqual(g, 9.799)
        self.assertAlmostEqual(uncertainty, .01*g)
        self.assertIsNone(gravity_from_slope(slope)[1])
        with self.assertRaises(ValueError):
            gravity_from_slope(-4)

    def test_errors(self):
        result = errors([(0, 1), (3, 2), (1, 0), (None, 1)])
        self.assertEqual(result["valid"], 3)
        self.assertEqual(result["missing_rate"], .25)
        self.assertEqual(result["mae"], 1)
        self.assertEqual(result["rmse"], 1)
        self.assertEqual(result["bias"], 1/3)
        self.assertEqual(result["stdev_errors"], math.sqrt(4/3))
        self.assertEqual(result["relative_n"], 2)
        self.assertEqual(result["mape"], 75)

    def test_no_denominator(self):
        self.assertIsNone(errors([(None, 1)])["mae"])
        self.assertIsNone(errors([(1, 0)])["mape"])
        self.assertIsNone(errors([(1, 1)])["stdev_errors"])
        self.assertIsNone(errors([])["missing_rate"])


class TimingTests(unittest.TestCase):
    def test_screening(self):
        self.assertEqual(fault_cases()["counts"], dict(accept=3, reject=6, abstain=5))

    def test_no_period_from_missing_or_bad_count(self):
        for count in (None, 0, -1, 1.5, True):
            self.assertIsNone(assess(19.1, count).period_s)
        self.assertIsNone(assess(None, 10).period_s)
        self.assertIsNone(assess(19.1, 10, second_count=9).period_s)
        self.assertAlmostEqual(assess(19.1, 10, second_count=10).period_s, 1.91)

    def test_reaction_time(self):
        # A common clock origin cancels. A late stop adds bias / count.
        for count in (1, 10):
            t = assess(1.4*count + .2, count).period_s
            self.assertAlmostEqual(t - 1.4, .2/count)

    def test_bad_clocks(self):
        for clock in ([], [0, .01], [0, .01, .01], [0, .2, .3]):
            self.assertIsNotNone(inspect_clock(clock, .01))
        with self.assertRaises(ValueError):
            inspect_clock([0, math.nan, .02], .01)

    def test_calibration(self):
        result = calibration([0, 1, 2], [1, 3, 5], 4, [8.9, 9, 9.1], .01)
        self.assertAlmostEqual(result["scale"], 2)
        self.assertAlmostEqual(result["zero"], 1)
        self.assertAlmostEqual(result["after"], 0)
        self.assertAlmostEqual(result["repeat_sd"], .05)
        self.assertTrue(result["agreement"])
        self.assertIsNone(calibration([0, 1], [1, 3], 4, [9])["agreement"])
        with self.assertRaises(ValueError):
            calibration([0, 1], [2], 1, [1])

    def test_agreement(self):
        self.assertIsNone(agreement(1, 1, .1))
        self.assertTrue(agreement(1, 1.1, .03, .05))
        self.assertFalse(agreement(1, 1.3, .03, .05))


class DataTests(unittest.TestCase):
    def test_extraction(self):
        angles = [math.sin(2*math.pi*i/123.45 + .15) for i in range(1000)]
        observed = list(cycles(angles))
        self.assertEqual(len(observed), 5)
        for t, amplitude in observed:
            self.assertAlmostEqual(t, 1.2345, places=5)
            self.assertAlmostEqual(amplitude, 1, places=3)

    def test_insufficient_signal(self):
        with self.assertRaises(ValueError):
            list(cycles([1, 2, 1, -1, 0, 1]*3))

    def test_tamper(self):
        with tempfile.TemporaryDirectory() as d:
            f = Path(d) / "angles.csv"
            f.write_text("time_s,len1\n0,5")
            with self.assertRaisesRegex(ValueError, "hash"):
                list(read_angles(f))

    def test_complete_source_groups(self):
        rows = list(measure())
        self.assertEqual(len({r["recording"] for r in rows}), 45)
        self.assertEqual(len({r["length_m"] for r in rows}), 5)
        stats = evaluate(rows)
        self.assertEqual(stats["ideal"]["valid"], 45)
        self.assertEqual(stats["extrapolation"]["train_count"], 36)
        self.assertEqual(stats["extrapolation"]["test"]["valid"], 9)


if __name__ == "__main__":
    unittest.main()
