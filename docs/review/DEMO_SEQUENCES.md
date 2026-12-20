# Demonstration sequences (real phone, offline)

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

## 90 seconds
1. (0:00) Home with TalkBack: hear the three headings. Switch to हिन्दी with the language link; Home reads in Hindi (needs a Hindi voice for audio; text always shows).
2. (0:15) Practise an exam → pick a subject and level (optional) → Begin practice. Hear a question and its options; choose one; hear it as a draft; confirm. With TalkBack on, the app does not auto-speak over the screen reader; use "Read this step".
3. (0:35) A written question: dictate an answer (or type); hear "I heard…"; confirm. Open Review; Submit; hear the results and the teacher rubric.
4. (0:60) Home → Find the faulty trial → supplied readings: answer one record, see that no solution was shown first.
5. (1:15) Activity sheets → search "pendulum" → show prediction and spoken steps.
6. (1:35) Lab sheet checklist → Try the example sheet (say it is not scanned) → correct one line → confirm → mark a step, write an observation → Save. With a real printed sheet, use Scan a printed sheet instead.

Say only what was shown. Do not claim Duo unless two phones were used.

## 3 minutes
Add: a saved activity reopened from Saved work; the graph tools (pin A, compare B) on supplied data; Accessibility → starting points with Undo; the Duo pairing script if two phones are available.

## Install on Kali Linux
```
git clone git@github.com:suhas-init/plotbacklab.git && cd plotbacklab
git checkout sprint/experience
./phone.sh --build-only      # prints app/build/outputs/apk/debug/app-debug.apk and its SHA-256
./phone.sh                   # update over USB debugging; keep the original debug key
```
