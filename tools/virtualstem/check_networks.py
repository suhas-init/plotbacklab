"""Independent exact-rational check. Run after :app:compileDebugKotlin with JDK 21."""

from fractions import Fraction as Q
import os
from pathlib import Path
import random
import subprocess

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
CACHE = Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle"))
RNG = random.Random(1206)


def generate():
    """Build series/parallel trees without using nodal equations or floating point."""
    edges = []

    def combine(start, stop, leaves):
        if leaves == 1:
            resistance = RNG.choice([1, 10, 15, 22, 47, 68, 100, 150, 220, 330, 470, 1000, 4700, 10000])
            edges.append((start, stop, resistance))
            return Q(resistance), [Q(1)]
        n = RNG.randrange(1, leaves)
        if RNG.getrandbits(1):
            mid = object()
            a, c = combine(start, mid, n)
            b, d = combine(mid, stop, leaves - n)
            return a + b, c + d
        a, c = combine(start, stop, n)
        b, d = combine(start, stop, leaves - n)
        splits = [i * b / (a + b) for i in c] + [i * a / (a + b) for i in d]
        return a * b / (a + b), splits

    r, fractions = combine(0, 1, RNG.randrange(1, 10))
    volts = RNG.randrange(1, 25)
    pins = {0: 0, 1: 1}
    links = []
    parts = [f"CELL:{volts}"]
    for i, (a, b, value) in enumerate(edges, 1):
        parts.append(f"R:{value}")
        for node, pin in [(a, 2 * i), (b, 2 * i + 1)]:
            if node in pins:
                links.append(f"{pins[node]}:{pin}")
            else:
                pins[node] = pin
    current = Q(volts) / r
    board = ",".join(parts) + "|" + ",".join(links)
    return board, [current, -current] + [current * x for x in fractions]


def main():
    jars = CACHE / "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.21"
    stdlib = next(jars.glob("*/kotlin-stdlib-2.2.21.jar"))
    classes = ROOT / "app/build/tmp/kotlin-classes/debug"
    java = Path(os.environ["JAVA_HOME"]) / "bin/java"
    cases = [generate() for _ in range(1000)]
    result = subprocess.run(
        [java, "-cp", os.pathsep.join(map(str, (classes, stdlib))), HERE / "Inspect.java"],
        input="\n".join(board for board, _ in cases),
        stdout=subprocess.PIPE,
        text=True,
        check=True,
    )
    errors = []
    for (board, expected), line in zip(cases, result.stdout.splitlines(), strict=True):
        for target, value in zip(expected, line.split(), strict=True):
            error = abs(float(target) - float(value))
            if not error < 1e-8:
                raise ValueError(f"{board} expected {target} A but received {value} A")
            errors.append(error)
    print(f"{len(cases)} circuits, {len(errors)} signed current comparisons, max absolute error {max(errors)} A")


if __name__ == "__main__":
    main()
