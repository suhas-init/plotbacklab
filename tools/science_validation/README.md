# Scientific checks

Run `python3 -B tools/science_validation/run_all.py` from the repository root with Python 3.10+. The offline run uses only the standard library. It runs the tests, compares the period model with a numerical integral, screens synthetic clock faults, verifies a measured input table and compares all generated results with the published files.

- [Method, source licence, extract changes and limitations](../../docs/research/science/README.md)
- [Published tables](../../docs/research/science/RESULTS.md)
- [Data checksums](data/sources.json)

To recalculate after a reviewed analysis change, run the same command with `--write`. Inspect the complete result diff, rebuild the browser companion with `python3 tools/lab/build.py` if the measured data changed, then rerun the offline checks without `--write`. Network acquisition is a separate audit step and never runs in the default suite.
