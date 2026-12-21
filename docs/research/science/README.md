# What explains a slow swing?

[Results](RESULTS.md) · [Measured periods](periods.csv) · [Machine-readable evidence](results.json) · [Code and checks](../../../tools/science_validation/)

A pendulum released at a wider angle takes longer to return. How much of a real timing discrepancy can this explain? We tested two predictions against the same sensor traces. **Accounting for amplitude narrowed the gap. Every recording still had a longer mean period than predicted.** A student can investigate what the model leaves out without deleting a single observation.

Reproduce the tables from the repository root with Python 3.10+ and its standard library. The command runs offline and fails if checked-in reports differ.

```bash
python3 -B tools/science_validation/run_all.py
```

## Provenance and preparation

The measurements come from the [Damped Pendulum Dataset](https://github.com/EnzeXu/Damped_Pendulum_Dataset/tree/cbf82673641ecd65e902ad5c38a048387649a2a0). Enze Xu, Toon Tran, Hongjue Zhao, Yuchen Wang, Mengdi Huai and Huajie Shao cite their paper *Identifying Invariant Physical Dynamics Across Multiple Environments*, Transactions on Machine Learning Research (2026), in the [dataset description](https://github.com/EnzeXu/Damped_Pendulum_Dataset/blob/cbf82673641ecd65e902ad5c38a048387649a2a0/README.md). The authors recorded a PASCO PS-3220 wireless rotary motion sensor. This is external laboratory evidence. It cannot measure the accuracy of a phone or the learning outcomes of a student.

| Item | Source and handling |
|---|---|
| Version | Acquired 21 December 2026 UTC at revision `cbf82673641ecd65e902ad5c38a048387649a2a0`. [SHA-256 of each source file](../../../tools/science_validation/data/sources.json) |
| Permission | The authors explicitly apply [Apache 2.0](https://github.com/EnzeXu/Damped_Pendulum_Dataset/blob/cbf82673641ecd65e902ad5c38a048387649a2a0/LICENSE) to the data. A [copy](../../../LICENSE) accompanies this modified extract. |
| Settings | Lengths 0.236, 0.330, 0.426, 0.518 and 0.607 m. Conditions 1, 2 and 3 denote air, a small baffle and a large baffle. Three trials per combination give 45 separate recordings on the same apparatus. |
| Input | Cleaned files have 6,000 samples at 100 Hz. Time is in seconds, angle in radians and angular velocity in radians per second. [Source processing](https://github.com/EnzeXu/Damped_Pendulum_Dataset/blob/cbf82673641ecd65e902ad5c38a048387649a2a0/process.py) selects 5 to 65 s of raw data, shifts the time origin and formats angles to three decimal places. |
| PlotBack changes | After checking each full time grid and file hash, we extracted the first 1,000 angle samples per file (0 to 9.99 s on the cleaned clock) and aligned columns by sample time. We excluded the remaining window, velocity and peak labels. The [angle table](../../../tools/science_validation/data/angles_rad.csv) retains the source precision and file stems. No smoothing, interpolation of missing samples or recording exclusions. |
| Unit of analysis | One mean period per recording. Five complete cycles in each window provide that mean. Cycles from the same recording are dependent. The browser comparison uses trial 1 in air at each length. The report includes all conditions. |

To audit the extract against the upstream files, run `python3 -B tools/science_validation/acquisition.py` with network access. Alternatively pass `--cache DIRECTORY` containing the original cleaned CSVs and `pendulum_length.json` side by side. The script checks SHA-256 before parsing and refuses to replace a different extract. The offline suite independently checks the extract fingerprint, headers, sample clock and values.

A separate [IRIS publication](https://github.com/rasulkhanbayov/rasulkhanbayov.github.io/blob/HEAD/papers/iris/index.html) describes camera-based physics with measured references. Its [dataset host](https://huggingface.co/datasets/rasulkhanbayov/IRIS) returned HTTP 403 during this check, so we could not independently verify redistribution terms. No IRIS files, video timings or camera accuracy results enter this analysis.

## Reconstruct the comparison

1. Find each change from a non-positive to a positive angle. Interpolate the crossing time linearly between those two samples. The next crossing **in the same direction** completes a cycle. Timing both directions as full swings would halve the period.
2. Use the first six upward crossings to time five complete cycles. Estimate the amplitude for each cycle as half the difference between its maximum and minimum sampled angles. The first estimate is `peak_rad` in the CSV. It need not equal the original release angle.
3. Use the reported length and the authors’ approximate local gravity of 9.799 m/s². For the ideal small-angle model, the period in seconds is 2π times the square root of length divided by gravity, with the division inside the square root.
4. For the finite-amplitude model, divide that period by the arithmetic-geometric mean of 1 and cos(θ/2), with θ in radians. Compare the mean of five such predictions to the mean observed period. There are no fitted parameters in either calculation. The finite model uses angles measured in the same cycles, so this tests agreement given the amplitude rather than prediction before release.
5. Separately fit period squared against length **with an intercept** on all runs at the four shorter lengths. Take the positive square root of the predicted squared period at the longest setting and compare against its nine runs. This is a retrospective extrapolation check on one apparatus.

Both physical models assume a point mass, fixed effective length, uniform gravity and undamped motion within each cycle. The real apparatus has damping, a rotary sensor and finite angular resolution. Early cycles favor a stronger signal and a measurable amplitude effect. The estimates share the same sampled clock and the same nominal length for each setting. The study lacks independent uncertainties for effective length, sensor timing and apparatus inertia. Decimal places in the CSV support recomputation and do not establish measurement precision. We therefore make no claim of absolute gravity accuracy.

## Validation and interpretation

- **Numerical reference.** For length L and acceleration g, the nonlinear energy integral gives a period of 4√(L/g) times the integral of `1 / sqrt(1 - sin²(θ/2) sin²(φ))` from φ = 0 to π/2. Composite midpoint quadrature at 64 and 128 nodes checks convergence independently of the production arithmetic-geometric mean. Both relative discrepancies must stay below 10⁻¹². The generated sweep spans 0.05–5 m, 1–25 m/s² and 0–120°. Seeds and counts appear in the JSON. The period function rejects nonpositive length, nonpositive gravity and amplitudes outside [0, π). Agreement near π is outside the sweep.
- **Error conventions.** Signed error is measured minus reference. Bias averages signed errors. MAE averages absolute values and RMSE takes the square root of the mean squared error. Relative errors divide by the absolute reference and omit zero references, with their own count. Standard deviations use n−1. Missing observations contribute only to the denominator of the missing rate. An unavailable estimate is null.
- **Graph fitting.** The slope is centered cross-product divided by centered sum of squares in x. Intercept makes the line pass through the sample means. A residual is y minus the fitted value. R² describes explained variation and is undefined for a constant response. The change in slope on leaving out each point measures influence. No point is dropped from the published fit. Slope standard error assumes independent errors in y with constant variance and known x. It requires residual degrees of freedom. The repeated runs share length settings, so we omit inferential bounds for this dataset.
- **Units and uncertainty.** Fit voltage on current for resistance, extension on force for compliance, mass on volume for density and observation on prediction for a scale check. Under small-angle assumptions g is 4π² divided by the positive slope of period squared on length. For a single measurement g = 4π²L/T². Independent standard uncertainties give relative uncertainty in g of `hypot(u(L)/L, 2u(T)/T)` to first order. A missing uncertainty stays unknown.
- **Calibration check.** Fit reading = offset + gain × reference and invert the line at a separate check point. Compare the difference against twice the combined independent standard uncertainty of the reference and the repeat mean, with coefficients held fixed. The sample standard deviation measures repeat spread. This is a diagnostic with an incomplete uncertainty budget. Unknown input uncertainties prevent an agreement verdict.
- **Timing policy.** The constructed examples use a 100 Hz frame clock. Missing, duplicate and reversed clocks fail screening. Gaps above 1.5 intervals signal possible frame loss. Other deviations above 20% flag irregular sampling. Windows shorter than ten timer ticks and conflicting counts defer the calculation. These illustrative thresholds apply to the Python fixtures only. A count error without corroborating evidence can pass. Even a valid clock cannot remove human start and stop delays.

The software tests isolate arithmetic and data handling. For quantitative accuracy on iQOO 16, compare repeated trials against a controlled reference with measured release geometry. See the separate [functional phone report](../../release/PHYSICAL_DEVICE_CHECKLIST.md).
