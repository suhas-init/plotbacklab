# Physical TalkBack and device checklist (all pending)

> Historical snapshot · 2026-12-20. For the current app, see the [evaluation guide](../release/EVALUATOR_GUIDE.md) and [verified builds](../release/VERIFICATION.md).

Run with TalkBack on, airplane mode on, once in English and once in Hindi. Mark pass/fail and write what you heard.

**Start**
- [ ] First launch: introduction is announced, language options say selected, Skip is reachable at every step.
- [ ] Hindi chosen: text appears in Devanagari; if no Hindi voice is installed, the app says how to install it.
- [ ] Home: headings "Start a practical", "Practise", "Graphs, tables and sheets" are announced as headings; swipe order is top to bottom; no control is read twice.
- [ ] Accessibility: language, text size, starting points; Undo restores exactly; Restore defaults works.

**Exam Corner**
- [ ] Begin practice: question is read, then each option as a separate item ("Option A. …").
- [ ] Choose an option: "Draft, not saved yet" is announced; Confirm saves; Cancel returns to the question.
- [ ] Spoken question: type an answer; confirm. Then dictation: first without microphone permission (denial explained), then with permission ("I heard: …" before confirm). Dictation does not hear the app's own speech.
- [ ] Review lists each question with its state; Submit asks first; the results and rubric appear only after submit; the tutor panel is absent until then, on every page.
- [ ] Leave the app mid-question; return; Resume continues; answers kept. Rotate the phone mid-question.
- [ ] Timed: warnings come only between answers; "How much time is left?" works.

**Activity sheets**
- [ ] Search and filters announce counts. Open one: prediction → steps → evidence → reflection → save. Reopen from Saved work.

**Faulty trial and graphs**
- [ ] A record is answerable without sight; no correct answer is announced before commit.
- [ ] Graph: pin A, compare B, jump to maximum; touch exploration with TalkBack on does not fight the screen reader.

**Display**
- [ ] Font scale 130%, 150%, 200%: no clipped buttons, all actions reachable by scrolling. Landscape. Dark and high contrast.

**Other devices**
- [ ] Switch Access or an external keyboard reaches every control on Home, an exam question and Settings.
- [ ] Duo: follow `DUO_TEST_SCRIPT.md`.
