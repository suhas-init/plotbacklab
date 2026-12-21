"""Independent reference by numerical quadrature of the energy integral."""
from functools import lru_cache
from math import fsum, pi, sin, sqrt
import random

from physics import period, gravity_from_period

SEEDS = (314159, 271828, 161803, 141421)
COUNT_PER_SEED = 2500
TOLERANCE = 1e-12


@lru_cache(maxsize=2)
def nodes(count):
    return tuple(sin((i + .5) * pi / (2*count))**2 for i in range(count))


def integral(length_m, g, amplitude, count):
    """Composite midpoint rule after removing the turning-point singularity."""
    k2 = sin(amplitude/2)**2
    integral_k = pi/(2*count) * fsum(1/sqrt(1-k2*s) for s in nodes(count))
    return 4 * sqrt(length_m/g) * integral_k


def sweep():
    inputs = set()
    worst = 0.0
    convergence = 0.0
    for seed in SEEDS:
        rng = random.Random(seed)
        for _ in range(COUNT_PER_SEED):
            length = rng.uniform(.05, 5)
            g = rng.uniform(1, 25)
            amplitude = rng.uniform(0, 2*pi/3)
            params = (length, g, amplitude)
            inputs.add(params)
            reference = integral(*params, 128)
            value = period(*params)
            residual = abs(value/reference - 1)
            delta = abs(integral(*params, 64)/reference - 1)
            worst, convergence = max(worst, residual), max(convergence, delta)
            if max(residual, delta) > TOLERANCE:
                raise AssertionError((params, residual, delta))
            base = period(length, g)
            if (abs(period(4*length, g)/base - 2) > TOLERANCE
                    or abs(gravity_from_period(length, base)[0]/g - 1) > TOLERANCE
                    or value < period(length, g, amplitude/2)):
                raise AssertionError(f"Scaling, inversion or amplitude failure for {params}")
    if len(inputs) != COUNT_PER_SEED * len(SEEDS):
        raise AssertionError("Duplicate generated inputs")
    print(f"Numerics: {len(inputs)} unique inputs, max relative discrepancy {worst:.3g}, "
          f"max reference change {convergence:.3g}")
    return dict(seeds=SEEDS, cases_per_seed=COUNT_PER_SEED, unique_cases=len(inputs),
                domains=dict(length_m=[.05, 5], gravity_m_s2=[1, 25], amplitude_deg=[0, 120]),
                reference_nodes=[64, 128], relative_tolerance=TOLERANCE, failures=0)
