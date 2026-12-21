"""Recompute timing from angle samples. The original peak labels are unused."""
import csv
import io
from math import ceil, isfinite, sqrt
from statistics import mean
from acquisition import digest, EXTRACT, RECORDINGS, LENGTHS, SAMPLES
from physics import errors, fit, period

EXPECTED_DIGEST = "1aa7a856f66132d2387618b93c397f51c598a1dfa131652b021b984373472c64"
G = 9.799  # Dataset's approximate local gravity, m/s².


def cycles(angles, hz=100, count=5):
    """Return durations and half peak-to-peak ranges for complete cycles."""
    crossings = [i - x / (y - x) for i, (x, y) in enumerate(zip(angles, angles[1:]))
                 if x <= 0 < y]
    if len(crossings) < count + 1:
        raise ValueError("Insufficient complete cycles")
    for left, right in zip(crossings[:count], crossings[1:count+1]):
        window = angles[ceil(left):ceil(right)]
        if len(window) < 4 or not min(window) < 0 < max(window):
            raise ValueError("Unresolved cycle")
        yield (right - left) / hz, (max(window) - min(window)) / 2


def read_angles(path=EXTRACT):
    source = path.read_bytes()
    if digest(source) != EXPECTED_DIGEST:
        raise ValueError("Angle extract hash mismatch")
    reader = csv.DictReader(io.StringIO(source.decode()))
    if reader.fieldnames != ["time_s", *RECORDINGS]:
        raise ValueError("Unexpected data schema")
    rows = list(reader)
    if len(rows) != SAMPLES or any(float(r["time_s"]) != i/100 for i, r in enumerate(rows)):
        raise ValueError("Sample clock mismatch")
    for name, (index, damping, trial) in RECORDINGS.items():
        angles = [float(r[name]) for r in rows]
        if not all(map(isfinite, angles)):
            raise ValueError(f"Missing sample in {name}")
        yield name, LENGTHS[index-1], damping, trial, angles


def measure():
    for name, length, damping, trial, angles in read_angles():
        durations, peaks = zip(*cycles(angles))
        yield dict(recording=name, length_m=length, damping=damping, trial=trial,
                   period_s=mean(durations), ideal_s=period(length, G),
                   finite_s=mean(period(length, G, theta) for theta in peaks),
                   peak_rad=peaks[0], **{f"cycle{i}_s": t for i, t in enumerate(durations, 1)})


def table(rows):
    stream = io.StringIO()
    writer = csv.DictWriter(stream, fieldnames=list(rows[0]), lineterminator="\n")
    writer.writeheader()
    for row in rows:
        writer.writerow({k: format(v, ".10g") if isinstance(v, float) else v
                         for k, v in row.items()})
    return stream.getvalue()


def evaluate(rows):
    # Nominal theory is fixed in advance. A separate empirical line extrapolates
    # to the longest setting. Do not use this line to calibrate either model.
    train = [r for r in rows if r["length_m"] < LENGTHS[-1]]
    test = [r for r in rows if r["length_m"] == LENGTHS[-1]]
    line = fit((r["length_m"], r["period_s"]**2) for r in train)
    slope, intercept = line["slope"], line["intercept"]
    empirical = errors((r["period_s"], sqrt(slope*r["length_m"] + intercept)) for r in test)
    groups = {}
    for length in LENGTHS:
        group = [r for r in rows if r["length_m"] == length]
        groups[f"{length:.3f}"] = dict(
            n=len(group),
            ideal_ms=1000 * mean(abs(r["period_s"] - r["ideal_s"]) for r in group),
            finite_ms=1000 * mean(abs(r["period_s"] - r["finite_s"]) for r in group))
    return dict(by_length_m=groups, sha256=EXPECTED_DIGEST, recordings=len(rows), cycles_per_recording=5,
                ideal=errors((r["period_s"], r["ideal_s"]) for r in rows),
                finite_amplitude=errors((r["period_s"], r["finite_s"]) for r in rows),
                extrapolation=dict(train_count=len(train), test_length_m=LENGTHS[-1],
                                   slope_s2_per_m=slope, intercept_s2=intercept,
                                   training_r2=line["r2"], test=empirical))
