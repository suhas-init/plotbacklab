"""Conservative example screening rules for manual timing and sampled clocks."""
from dataclasses import dataclass
from math import hypot
from statistics import mean, stdev
from physics import fit, numbers, positive


@dataclass(frozen=True)
class Assessment:
    action: str
    reason: str
    period_s: float | None = None


def inspect_clock(times_s, nominal_s):
    """Example policy for regularly sampled frames, never for irregular events."""
    positive(nominal_s)
    if len(times_s) < 3 or any(t is None for t in times_s):
        return "incomplete clock"
    numbers(*times_s)
    intervals = [b-a for a, b in zip(times_s, times_s[1:])]
    if min(intervals) <= 0:
        return "non-increasing clock"
    if max(intervals) > 1.5 * nominal_s:
        return "possible frame loss"
    if any(abs(dt - nominal_s) > 0.2 * nominal_s for dt in intervals):
        return "inconsistent frame interval"
    return None


def assess(elapsed_s, count, *, full_cycle=True, second_count=None,
           clock_s=None, nominal_s=0.01, resolution_s=0.001):
    """Screen elapsed time and cycle count. Never silently repair a count."""
    positive(resolution_s)
    if count is None or elapsed_s is None or full_cycle is None:
        return Assessment("abstain", "missing source")
    numbers(elapsed_s)
    if type(count) is not int or count <= 0 or elapsed_s <= 0:
        return Assessment("reject", "nonphysical duration or count")
    if full_cycle is not True:
        return Assessment("reject", "check full cycles")
    if second_count is not None and (type(second_count) is not int or count != second_count):
        return Assessment("abstain", "conflicting counts")
    if elapsed_s < 10 * resolution_s:
        return Assessment("abstain", "window too short for clock")
    if clock_s is not None:
        issue = inspect_clock(clock_s, nominal_s)
        if issue:
            return Assessment("reject", issue)
    return Assessment("accept", "usable under supplied assumptions", elapsed_s/count)


def agreement(a, b, ua=None, ub=None):
    """Review signal only, assuming independent standard uncertainties."""
    numbers(a, b)
    for u in (ua, ub):
        if u is not None:
            numbers(u)
            if u < 0:
                raise ValueError("Negative standard uncertainty")
    if ua is None or ub is None:
        return None
    return abs(a - b) <= 2 * hypot(ua, ub)


def calibration(references, readings, check_reference, check_readings, u_reference=None):
    """Separate check against a held-out reference. All values in the same unit."""
    refs, data = list(references), list(readings)
    checks = list(check_readings)
    if len(refs) != len(data) or not checks:
        raise ValueError("Need matched calibration pairs and independent checks")
    numbers(check_reference, *checks)
    line = fit(zip(refs, data))
    gain, zero = line["slope"], line["intercept"]
    positive(gain)
    corrected = [(x-zero)/gain for x in checks]
    scatter = stdev(corrected) if len(checks) > 1 else None
    # Only repeat scatter and reference uncertainty included. Calibration
    # coefficients are held fixed, so no absolute accuracy claim follows.
    within = agreement(mean(corrected), check_reference,
                       scatter / len(checks)**0.5 if scatter is not None else None, u_reference)
    return dict(scale=gain, zero=zero, before=mean(checks)-check_reference,
                after=mean(corrected)-check_reference, repeat_sd=scatter, agreement=within)


def fault_cases():
    """Constructed cases. Expected actions state policy, not device reliability."""
    ok = dict(elapsed_s=14.2, count=10)
    clock = [i/100 for i in range(1421)]
    jitter = [t + (0.0002 if i % 2 else 0) for i, t in enumerate(clock)]
    variants = {
        "regular": ("accept", dict(clock_s=clock)),
        "subsample jitter": ("accept", dict(clock_s=jitter)),
        "constant clock offset": ("accept", dict(clock_s=[t+100 for t in clock])),
        "missed swing": ("abstain", dict(count=9, second_count=10)),
        "extra swing": ("abstain", dict(count=11, second_count=10)),
        "half cycles": ("reject", dict(count=20, full_cycle=False)),
        "missing count": ("abstain", dict(count=None)),
        "unknown cycle convention": ("abstain", dict(full_cycle=None)),
        "too few ticks": ("abstain", dict(elapsed_s=0.003)),
        "duplicate": ("reject", dict(clock_s=[*clock[:40], *clock[39:]])),
        "absent timestamp": ("reject", dict(clock_s=[*clock[:40], None, *clock[41:]])),
        "reversed": ("reject", dict(clock_s=[*clock[:40], 0.38, *clock[41:]])),
        "frame gap": ("reject", dict(clock_s=[*clock[:40], *clock[41:]])),
        "uneven spacing": ("reject", dict(clock_s=[*clock[:40], 0.404, *clock[41:]]))
    }
    results = {}
    for name, (expected, overrides) in variants.items():
        assessment = assess(**(ok | overrides))
        if assessment.action != expected:
            raise AssertionError(f"{name}: {assessment} instead of {expected}")
        results[name] = dict(action=assessment.action, reason=assessment.reason)
    counts = {key: sum(item["action"] == key for item in results.values())
              for key in ("accept", "reject", "abstain")}
    return dict(cases=results, total=len(results), counts=counts,
                rejection_rate=counts["reject"]/len(results),
                abstention_rate=counts["abstain"]/len(results))
