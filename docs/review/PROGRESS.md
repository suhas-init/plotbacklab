# Recovery progress checkpoint (Claude session, 2026-12-20)

Branch `sprint/experience`. Updated after each step. Automated = Gradle/Robolectric. No physical device used.

- [x] Step 1: recovered Hindi work compiled; full unit suite 318 run, 0 failures, 1 skipped (automated). Needs JDK 21: `. /tmp/env.sh` equivalent = JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64, ANDROID_HOME=~/.cache/plotbacklab/android-sdk, `./gradlew --offline`.
- [x] Step 2: session-model Hindi recovered and completed. `domain/Say.kt` gives `tx()` (English key → `HindiText`, falls back to English so nothing is blank) and `en()` (marks constructor and enum text). `FaultySession`, `LabModel` continuation lines, and `Study` (stages, pendulum, dissolving, rubric lines) now translate; missing pieces `domain/HindiText.kt` and `HindiTextTest` (source-scan coverage, placeholder parity, Devanagari check) written. Suite 322 run, 0 failures, 1 skipped (automated). Machine-drafted Hindi — human review still pending (see SPRINT_STATUS "Hindi coverage").
