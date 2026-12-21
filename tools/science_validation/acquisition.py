"""Reconstruct the offline angle extract from pinned Apache-2.0 data."""
import argparse
import csv
import hashlib
import io
from itertools import product
import json
from pathlib import Path
import urllib.request

DATA = Path(__file__).resolve().parent / "data"
REVISION = "cbf82673641ecd65e902ad5c38a048387649a2a0"
BASE = f"https://raw.githubusercontent.com/EnzeXu/Damped_Pendulum_Dataset/{REVISION}"
LABELS = ["air", "small baffle", "large baffle"]
RECORDINGS = {f"len{i}_cond{c}_{n}": (i, LABELS[c-1], n)
              for i, c, n in product(range(1, 6), range(1, 4), range(1, 4))}
LENGTHS = [0.236, 0.330, 0.426, 0.518, 0.607]
EXTRACT = DATA / "angles_rad.csv"
SAMPLES = 1000


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def rebuild(cache=None):
    """Verify complete input files before selecting any samples."""
    hashes = json.loads((DATA / "sources.json").read_text())

    def read(name):
        if cache:
            raw = (cache / Path(name).name).read_bytes()
        else:
            with urllib.request.urlopen(f"{BASE}/{name}", timeout=30) as stream:
                raw = stream.read(200000)
        if digest(raw) != hashes[name]:
            raise ValueError(f"SHA-256 mismatch for {name}")
        return raw.decode("utf-8")

    if json.loads(read("pendulum_length.json"))["listData"] != LENGTHS:
        raise ValueError("Length settings changed")
    series = {}
    for name in RECORDINGS:
        rows = list(csv.DictReader(io.StringIO(read(f"cleaned_data/{name}.csv"))))
        if len(rows) != 6000 or any(float(row["time"]) != i / 100 for i, row in enumerate(rows)):
            raise ValueError(f"Incomplete or irregular clock in {name}")
        series[name] = [row["angle"] for row in rows[:SAMPLES]]
    text = io.StringIO()
    writer = csv.writer(text, lineterminator="\n")
    writer.writerow(["time_s", *RECORDINGS])
    for i in range(SAMPLES):
        writer.writerow([f"{i / 100:.2f}", *(a[i] for a in series.values())])
    raw = text.getvalue().encode()
    if EXTRACT.exists() and raw != EXTRACT.read_bytes():
        raise ValueError("Extract differs. Inspect provenance before replacing it.")
    EXTRACT.write_bytes(raw)
    print("Source hashes and sample clocks verified. Angle extract SHA-256", digest(raw))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path, help="Optional flat directory of verified source files")
    rebuild(parser.parse_args().cache)
