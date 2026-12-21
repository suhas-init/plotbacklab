# PlotBack Lab • Virtual STEM

Open **Home → Virtual STEM** in the Android app. The studio includes offline simulations, diagrams, mathematics and teacher-authored lessons. The captured numbers are model outputs. All frames are synthetic Robolectric or Android canvas renders, with no pupil data.

[Current verification](../release/VERIFICATION.md) · [Circuit walkthrough](../release/EVALUATOR_GUIDE.md) · [Sources and design decisions](SOURCES.md)

## Sample lessons

Save a JSON file to the phone, open **Teacher lessons → Import lesson**, inspect its contents and choose **Keep lesson**. Each lesson opens its own workspace. Only the lesson text and activity identifier travel in the pack.

- [Balance puzzle](lessons/Balance-puzzle.json) explores equivalent moments.
- [The silent lamp](lessons/Silent-lamp.json) asks which readings establish that the lamp receives power.
- [जल की यात्रा](lessons/Water-cycle-hi.json) follows evaporation and condensation in Hindi.

## Selected screens

| Studio | Circuit | Teacher preview |
| --- | --- | --- |
| ![Offline landing page and lab links](frames/vstem-studio.png) | ![Closed circuit showing 0.03 amperes and 200 ohms](frames/vstem-circuit.png) | ![Preview with objective, instructions and reflection](frames/vstem-teacher.png) |

| Diagram | Formula | Lever |
| --- | --- | --- |
| ![Navigate north from the park to the library](frames/vstem-map.png) | ![Denominator selected in a fraction](frames/vstem-math.png) | ![Left moment exceeds the right moment](frames/vstem-lever.png) |

| Hindi on a 320 dp screen | Android 16 at 200% text | Buoyancy |
| --- | --- | --- |
| ![Cell membrane selected in Hindi](frames/vstem-narrow-hi.png) | ![Wave at 0.75 metre wavelength](frames/vstem-wave-200.png) | ![A dense object sinks in the model fluid](frames/vstem-density.png) |

[Landscape connection](frames/vstem-landscape.png) · [All 35 frame files](frames/)

## Classroom output

The English and Hindi pages below exercise the shared worksheet renderer. For the iQOO 16 run, check the saved file in the chosen document provider. Physical printing also depends on a printer. A flat print needs additional preparation for tactile use.

- Plant cell in English [page 1](frames/vstem-sheet-0-en-0.png) and [page 2](frames/vstem-sheet-0-en-1.png)
- Plant cell in Hindi [page 1](frames/vstem-sheet-0-hi-0.png) and [page 2](frames/vstem-sheet-0-hi-1.png)
- Map in English [page 1](frames/vstem-sheet-16-en-0.png) and [page 2](frames/vstem-sheet-16-en-1.png)
- Map in Hindi [page 1](frames/vstem-sheet-16-hi-0.png) and [page 2](frames/vstem-sheet-16-hi-1.png)
