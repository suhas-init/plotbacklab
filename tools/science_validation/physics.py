"""SI calculations for the Evidence Lab. No implicit correction of observations."""
from math import fsum, hypot, isfinite, pi, cos, sqrt
from statistics import stdev


def numbers(*values):
    for value in values:
        if isinstance(value, bool) or not isinstance(value, (int, float)) or not isfinite(value):
            raise ValueError("Expected finite, measured numbers")


def positive(*values):
    numbers(*values)
    if min(values) <= 0:
        raise ValueError("Expected positive quantities")


def period(length_m, gravity=9.80665, amplitude_rad=0.0):
    """Conservative simple pendulum. K(k) = π / (2 AGM(1,cos(θ/2)))."""
    positive(length_m, gravity)
    numbers(amplitude_rad)
    if not 0 <= amplitude_rad < pi:
        raise ValueError("Release amplitude must be in [0, π) radians")
    a, b = 1.0, cos(amplitude_rad / 2)
    for _ in range(24):
        if abs(a - b) <= 2e-15 * a:
            return 2 * pi * sqrt(length_m / gravity) / a
        a, b = (a + b) / 2, sqrt(a * b)
    raise ArithmeticError("Arithmetic-geometric mean failed to converge")


def gravity_from_period(length_m, period_s, u_length_m=None, u_period_s=None):
    """Small-angle inversion and standard uncertainty for independent inputs."""
    positive(length_m, period_s)
    g = 4 * pi**2 * length_m / period_s**2
    for u in (u_length_m, u_period_s):
        if u is not None:
            numbers(u)
            if u < 0:
                raise ValueError("Uncertainty cannot be negative")
    if u_length_m is None or u_period_s is None:
        return g, None
    return g, g * hypot(u_length_m / length_m, 2 * u_period_s / period_s)


def fit(points):
    """Unweighted least squares with intercept. Caller must preserve source order."""
    points = list(points)
    n = len(points)
    if n < 2:
        raise ValueError("Need at least two observations")
    for x, y in points:
        numbers(x, y)
    xm = fsum(x for x, _ in points) / n
    ym = fsum(y for _, y in points) / n
    xx = fsum((x - xm)**2 for x, _ in points)
    yy = fsum((y - ym)**2 for _, y in points)
    positive(xx)
    slope = fsum((x - xm) * (y - ym) for x, y in points) / xx
    intercept = ym - slope * xm
    residuals = [y - (slope * x + intercept) for x, y in points]
    sse = fsum(e**2 for e in residuals)
    # Influence on slope from analytic case deletion, undefined when rank fails.
    changes = []
    for (x, _), e in zip(points, residuals):
        h = 1 / n + (x - xm)**2 / xx
        changes.append(-(x - xm) * e / xx / (1 - h) if 1 - h > 1e-12 else None)
    return dict(slope=slope, intercept=intercept, residuals=residuals,
                r2=1 - sse / yy if yy else None,
                slope_se=sqrt(sse / (n-2) / xx) if n > 2 else None,
                slope_change_without=changes)


def gravity_from_slope(slope, slope_se=None):
    """T² (s²) on length (m), small-angle approximation."""
    positive(slope)
    g = 4 * pi**2 / slope
    if slope_se is not None:
        numbers(slope_se)
        if slope_se < 0:
            raise ValueError("Negative slope error")
    return g, None if slope_se is None else g * slope_se / slope


def errors(pairs):
    """Each pair contains an observation (or None) and a known reference."""
    pairs = list(pairs)
    signed = []
    relative = []
    for value, reference in pairs:
        numbers(reference)
        if value is not None:
            numbers(value)
            signed.append(value - reference)
            if reference != 0:
                relative.append(abs(value - reference) / abs(reference))
    n = len(signed)
    mean_relative = fsum(relative) / len(relative) if relative else None
    return dict(total=len(pairs), valid=n,
                missing_rate=(len(pairs) - n) / len(pairs) if pairs else None,
                bias=fsum(signed) / n if n else None,
                mae=fsum(map(abs, signed)) / n if n else None,
                rmse=sqrt(fsum(e*e for e in signed) / n) if n else None,
                stdev_errors=stdev(signed) if n > 1 else None,
                relative_n=len(relative), mean_abs_relative=mean_relative,
                mape=100 * mean_relative if relative else None)
