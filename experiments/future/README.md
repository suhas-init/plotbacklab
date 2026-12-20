# Future scope · executable examples

These Python exercises use invented inputs. They sit outside the Android build. Run from the repository root with Python 3.9+ and no extra packages.

```sh
python3 -B -m unittest discover -s experiments/future -v
```

| File | Decision exercised | Still needed for Android |
|---|---|---|
| [measurement.py](measurement.py) | Preserve an angle before offset correction. Ask for confirmation after identical decimal and unit readings. | Orientation handling, calibrated tolerance, OCR capture, accessible readback and consent to save |
| [navigation.py](navigation.py) | Accept ordered events once, including retries at a boundary | Authenticated session setup, transport, timeout, acknowledgement and process recovery |
| [tutor_policy.py](tutor_policy.py) | Choose a response path from supplied facts | Connect actual capability checks and evaluate output on target devices |

Passing examples establish only the decisions in [test_design.py](test_design.py). Thresholds are illustrative. Three identical OCR errors could still agree. An offset cannot correct arbitrary sensor errors. The navigation example assumes a trusted caller. No example runs an LLM or classifies images.
