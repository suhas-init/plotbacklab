# PlotBack Lab · Sources and development credits

**PIRATEHUNTERS** · Suhas, Sachin and Ritvik · Smart Education

The team used Codex, Claude Code and GLM during development. The [commit history](https://github.com/suhas-init/plotbacklab/commits/main/) records contributions. The project is distributed under [Apache 2.0](../LICENSE). Dependencies and referenced teaching materials retain their own licences.

## Learning materials and accessibility

- [Curriculum sources](curriculum/SOURCES.md) track subject references, authorship and review status for the activities and practice questions.
- [Hindi review](curriculum/HINDI_REVIEW.md) identifies terminology and classroom checks for machine-drafted language resources.
- [Virtual STEM sources](virtualstem/SOURCES.md) connect the simulation and accessibility design to physics, mathematics, biology and assistive technology references.
- [Tutor evaluation](review/TUTOR.md) describes the local corpus, retrieval method, calibration data, baseline and limitations of the authored question sets.

## Experimental references

An early desktop analysis used the first 20 seconds of ten angle traces from Marco Polo Moreno de Souza’s [SimuFísica Pendulum Tracker, Zenodo v1 (2025)](https://doi.org/10.5281/zenodo.15569631), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The analysis derived periods and estimated lengths. Seven of eight estimates were within 0.5 cm of the label. One missed by 3.77 cm despite stable timing. This is why the [phone protocol](release/PHYSICAL_DEVICE_CHECKLIST.md) calls for an independent reference.

Other design references include [Vision Empower’s motion and time materials](https://visionempowertrust.org/new/wp-content/uploads/learning-resources/Science-Grade7/TIK_SCI_G7_CH13_Motion%20and%20time.pdf#page=6), [camera experiments with phyphox](https://doi.org/10.1088/1361-6552/ae6c86), [Talking LabQuest](https://www.vernier.com/video/talking-labquest-hardware-overview-independence-science/) and [the DAVAI usability studies](https://concord.org/blog/usability-studies-on-davai-making-data-inquiry-accessible/).

## Speech and device features

The bilingual build uses [Alpha Cephei Vosk models](https://alphacephei.com/vosk/models). The [packaging script](../tools/offline-english.sh) records model versions, checksums and notice text. The [device feature guide](release/ADVANCED_FEATURES_STATUS.md) explains Android speech recognition, camera input, Bluetooth and optional on-device explanations.

## What the evidence covers

[Build verification](release/VERIFICATION.md) separates automated results from handset testing. The [screen gallery](release/frames/) uses Android test renders. The [pendulum exercise](media/) uses supplied practice values. Use the [phone protocol](release/PHYSICAL_DEVICE_CHECKLIST.md) and [classroom pilot plan](release/IMPACT_AND_ADOPTION.md) for prospective evaluation.
