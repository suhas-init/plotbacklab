package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.curriculum.*
import org.plotback.lab.domain.MonotonicClock
import org.plotback.lab.examcorner.*
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExamAttemptTest {
    private class Clock(var now: Long = 1_000) : MonotonicClock { override fun elapsedMs() = now }

    private val choiceA = Question("q-one", "act-one", QType.CHOICE, "Eight cycles take 12 s. What is T?", listOf("12 s", "1.5 s", "8 s"), 1, "Divide.", listOf("Divide by the count."))
    private val spokenB = Question("q-two", "act-one", QType.SPOKEN, "Explain total versus period.", emptyList(), null, "Total over count.", listOf("States the division."))
    private val choiceC = Question("q-three", "act-one", QType.CHOICE, "Which is largest?", listOf("A", "B"), 0, "A.", emptyList())
    private val bank = Bank(emptyList(), listOf(choiceA, spokenB, choiceC), emptyList(), Origin.FIXTURE)
    private val ids = listOf("q-one", "q-two", "q-three")

    private fun attempt(timed: Boolean = false, extra: Int = 0, clock: Clock = Clock(), boot: () -> Long = { 1L }) =
        ExamAttempt.newAttempt(bank, ExamConfig(timed, 20, extra), ids, clock, boot, "att-1")!!.also { it.start() }

    private fun answerChoice(a: ExamAttempt, choice: Int) { assertEquals(Outcome.OK, a.chooseOption(choice)); assertEquals(Outcome.OK, a.confirm()) }

    @Test fun anAnswerIsOnlyADraftUntilConfirmed() {
        val a = attempt()
        a.chooseOption(0)
        assertEquals(Stage.CONFIRMING, a.stage)
        assertEquals(Status.DRAFT, a.status(0))
        assertNull(a.answerText(0))
        assertEquals("Option A. 12 s", a.answerText(0, forDraft = true))
        a.confirm()
        assertEquals(Status.ANSWERED, a.status(0))
        assertEquals("Option A. 12 s", a.answerText(0))
    }

    @Test fun changingAnAnswerNeedsConfirmationAndCancelKeepsTheOldOne() {
        val a = attempt()
        answerChoice(a, 0)
        a.chooseOption(1)
        assertEquals("Option A. 12 s", a.answerText(0))     // old answer untouched while the new one is a draft
        a.cancelDraft()
        assertEquals("Option A. 12 s", a.answerText(0))
        a.chooseOption(1); a.confirm()
        assertEquals("Option B. 1.5 s", a.answerText(0))
    }

    @Test fun keysExplanationsAndRubricsAreUnreachableBeforeSubmission() {
        val a = attempt()
        answerChoice(a, 1)
        assertNull(a.result())
        a.review()
        assertEquals(Outcome.NEEDS_CONFIRMATION, a.submit(false))
        assertNull(a.result())
        val text = a.view.toString() + a.view.utterances + a.message
        assertFalse(text.contains("Divide"))
        assertEquals(Outcome.OK, a.submit(true))
        val r = a.result()!!
        assertEquals(1, r.correct); assertEquals(2, r.closed); assertEquals(2, r.unanswered)
        assertEquals("Divide.", r.items[0].explanation)
        assertEquals(listOf("States the division."), r.items[1].rubric)
        assertNull(r.items[1].correct)
    }

    @Test fun submitNeedsReviewAndAnExplicitConfirmationAndHappensOnce() {
        val a = attempt()
        assertEquals(Outcome.NOT_ALLOWED, a.submit(true))      // not from a question screen
        a.review()
        assertEquals(Outcome.NEEDS_CONFIRMATION, a.submit(false))
        assertEquals(Stage.REVIEW, a.stage)
        assertEquals(Outcome.OK, a.submit(true))
        assertEquals(Outcome.NOT_ALLOWED, a.submit(true))
        assertEquals(Outcome.NOT_ALLOWED, a.chooseOption(0))
        assertEquals(Outcome.NOT_ALLOWED, a.goTo(0))
    }

    private fun toSpoken(a: ExamAttempt) { a.goTo(1); a.promptFinished() }

    @Test fun oneListeningTurnProducesOneDraftAndStaleOrDuplicateCallbacksAreIgnored() {
        val a = attempt(); toSpoken(a)
        val g = a.startListening()!!
        assertEquals(Stage.LISTENING, a.stage)
        assertNull(a.startListening())                               // no second turn while one is open
        assertEquals(Outcome.OK, a.onHeard(g, "q-two", "total divided by count", 0.9f))
        assertEquals(Stage.CONFIRMING, a.stage)
        assertEquals(Outcome.IGNORED, a.onHeard(g, "q-two", "something else", 0.9f))   // duplicate callback
        assertEquals("total divided by count", a.answerText(1, forDraft = true))
        assertNull(a.answerText(1))
        assertTrue(a.draftSpoken()!!.startsWith("I heard: total divided by count"))
    }

    @Test fun callbacksAfterCancellationNavigationOrExpiryAreIgnored() {
        val a = attempt(); toSpoken(a)
        val g1 = a.startListening()!!
        a.cancelListening()
        assertEquals(Outcome.IGNORED, a.onHeard(g1, "q-two", "late", 0.9f))
        toSpoken(a)
        val g2 = a.startListening()!!
        a.goTo(2)
        assertEquals(Outcome.IGNORED, a.onHeard(g2, "q-two", "from the old page", 0.9f))
        assertEquals(Outcome.IGNORED, a.onListenFailed(g2, "q-two", Fail.ERROR))
        assertEquals(Status.UNANSWERED, a.status(1))
        // wrong question id with the right generation
        a.goTo(1); a.promptFinished(); val g3 = a.startListening()!!
        assertEquals(Outcome.IGNORED, a.onHeard(g3, "q-three", "wrong question", 0.9f))
        assertEquals(Stage.LISTENING, a.stage)
    }

    @Test fun listeningNeedsAFinishedPromptAndASpokenQuestion() {
        val a = attempt()
        assertNull(a.startListening())            // choice question
        a.goTo(1)
        assertNull(a.startListening())            // prompt not finished
        a.promptFinished()
        assertNotNull(a.startListening())
        a.repeat()
        assertEquals(Stage.QUESTION, a.stage)     // repeat stops the turn and re-reads
        assertNull(a.startListening())
    }

    @Test fun silenceLowConfidenceMissingLanguageAndPermissionLeaveTheTypedPathOpen() {
        val a = attempt(); toSpoken(a)
        var g = a.startListening()!!
        a.onListenFailed(g, "q-two", Fail.SILENCE)
        assertTrue(a.message.contains("did not hear")); assertEquals(Stage.QUESTION, a.stage)
        a.promptFinished(); g = a.startListening()!!
        assertEquals(Outcome.LOW_CONFIDENCE, a.onHeard(g, "q-two", "mumble", 0.1f))
        assertEquals(Stage.QUESTION, a.stage); assertEquals(Status.UNANSWERED, a.status(1))
        a.promptFinished(); g = a.startListening()!!
        a.onListenFailed(g, "q-two", Fail.LANGUAGE_MISSING)
        assertTrue(a.message.contains("not installed"))
        a.promptFinished(); g = a.startListening()!!
        a.onListenFailed(g, "q-two", Fail.PERMISSION)
        assertTrue(a.message.contains("Type your answer"))
        assertEquals(Outcome.BLANK, a.typeAnswer("   "))
        assertEquals(Outcome.TOO_LONG, a.typeAnswer("x".repeat(601)))
        assertEquals(Outcome.OK, a.typeAnswer("Total over count.")); a.confirm()
        assertEquals(Status.ANSWERED, a.status(1))
    }

    @Test fun aDictatedCommandWordNeverActsAndSubmitIsNotAVoiceCommand() {
        assertNull(VoiceCommands.parse("please submit the exam and skip", Stage.QUESTION))
        assertNull(VoiceCommands.parse("submit", Stage.REVIEW))
        assertNull(VoiceCommands.parse("submit the exam", Stage.CONFIRMING))
        assertNull(VoiceCommands.parse("skip", Stage.LISTENING))              // dictation: nothing is a command
        assertNull(VoiceCommands.parse("confirm", Stage.QUESTION))            // scoped to the stage
        assertEquals(VoiceCommands.Command.SKIP, VoiceCommands.parse("Skip question.", Stage.QUESTION))
        assertEquals(VoiceCommands.Command.CONFIRM, VoiceCommands.parse("confirm", Stage.CONFIRMING))
        assertEquals(VoiceCommands.Command.TIME_LEFT, VoiceCommands.parse("how much time", Stage.REVIEW))
        // a dictated answer that contains command words is a draft, not a skip
        val a = attempt(); toSpoken(a); val g = a.startListening()!!
        a.onHeard(g, "q-two", "I would skip it and repeat the timing", 0.9f)
        assertEquals(Stage.CONFIRMING, a.stage); assertEquals(1, a.index)
    }

    @Test fun skipFlagReviewAndStatuses() {
        val a = attempt()
        a.skip()
        assertEquals(1, a.index); assertEquals(Status.SKIPPED, a.status(0))
        assertTrue(a.toggleFlag()); assertTrue(a.isFlagged(1))
        a.chooseOption(0)   // not a choice question: refused
        assertEquals(Stage.QUESTION, a.stage)
        a.goTo(2); a.chooseOption(0)
        a.goTo(0)                       // leaving with an open draft keeps it, unconfirmed
        a.goTo(2)
        assertEquals(Stage.CONFIRMING, a.stage)
        a.review()
        assertEquals(Stage.REVIEW, a.stage)
        assertEquals(3, a.unansweredCount())
        assertEquals(Status.DRAFT, a.status(2))
    }

    @Test fun expiryKeepsConfirmedWorkMarksDraftsAndNeverPromotesThem() {
        val clock = Clock()
        val a = attempt(timed = true, clock = clock)
        answerChoice(a, 1)
        a.goTo(2); a.chooseOption(0)                       // draft left unconfirmed
        clock.now += 20 * 60_000L
        a.tick()
        assertEquals(Stage.TIME_UP, a.stage)
        assertEquals(0L, a.remainingMs())
        assertEquals(Outcome.NOT_ALLOWED, a.confirm())      // a draft cannot be confirmed after time is up
        assertEquals(Outcome.NOT_ALLOWED, a.chooseOption(1))
        assertEquals(Outcome.NEEDS_CONFIRMATION, a.submit(false))
        assertEquals(Outcome.OK, a.submit(true))
        val r = a.result()!!
        assertEquals(1, r.correct)
        assertEquals(2, r.unanswered)
        assertEquals("No confirmed answer", r.items[2].answerText)
        assertEquals("Option A, A", r.items[2].unconfirmedDraft)
    }

    @Test fun extraTimeAndTheClockOnlyRunWhileThePracticeIsOpen() {
        val clock = Clock()
        val plain = attempt(timed = true, clock = clock)
        val extra = attempt(timed = true, extra = 50, clock = clock)
        assertEquals(20 * 60_000L, plain.remainingMs()); assertEquals(30 * 60_000L, extra.remainingMs())
        clock.now += 5 * 60_000L
        plain.interrupt()
        clock.now += 60 * 60_000L                         // an hour in the background does not use up the time
        assertEquals(15 * 60_000L, plain.remainingMs())
        assertEquals(Stage.INTERRUPTED, plain.stage)
        assertTrue(plain.interruptedNote.contains("stopped"))
        plain.resume()
        assertEquals(Stage.QUESTION, plain.stage)
        clock.now += 60_000L
        assertEquals(14 * 60_000L, plain.remainingMs())
        assertNull(attempt(timed = false).remainingMs())
        assertTrue(attempt().timeLeftSpoken().contains("untimed"))
    }

    @Test fun warningsComeOncePerThresholdAndNeverFromAnUntimedAttempt() {
        val clock = Clock()
        val a = attempt(timed = true, clock = clock)
        assertNull(a.pendingWarning())
        clock.now += 15 * 60_000L
        assertEquals("Five minutes left.", a.pendingWarning()); assertNull(a.pendingWarning())
        clock.now += 4 * 60_000L + 30_000L
        assertEquals("One minute left.", a.pendingWarning()); assertNull(a.pendingWarning())
        assertNull(attempt().pendingWarning())
    }

    @Test fun interruptionCancelsListeningAndInvalidatesItsCallback() {
        val a = attempt(); toSpoken(a)
        val g = a.startListening()!!
        a.interrupt()
        assertEquals(Stage.INTERRUPTED, a.stage)
        assertEquals(Outcome.IGNORED, a.onHeard(g, "q-two", "late words", 0.9f))
        assertEquals(Outcome.OK, a.resume())
        assertEquals(Status.UNANSWERED, a.status(1))
    }

    @Test fun snapshotRestoresAnswersDraftsFlagsAndRemainingTimeAsInterrupted() {
        val clock = Clock()
        var boot = 5L
        val a = attempt(timed = true, extra = 25, clock = clock, boot = { boot })
        answerChoice(a, 1); a.goTo(2); a.chooseOption(1); a.goTo(1); a.toggleFlag()
        clock.now += 3 * 60_000L
        val json = a.snapshot()
        assertTrue(json.length < 20_000)
        boot = 6                                            // the phone restarted before the restore
        val back = ExamAttempt.restore(json, bank, Clock(), { boot })!!
        assertEquals(Stage.INTERRUPTED, back.stage)
        assertEquals(a.remainingMs(), back.remainingMs())
        assertEquals(Status.ANSWERED, back.status(0)); assertEquals(Status.DRAFT, back.status(2))
        assertTrue(back.isFlagged(1))
        assertEquals("Option B. 1.5 s", back.answerText(0))
        assertEquals(a.order, back.order)
        assertTrue(back.interruptedNote.contains("restarted"))
        back.resume()
        assertEquals(Stage.QUESTION, back.stage)
        back.goTo(2)
        assertEquals(Stage.CONFIRMING, back.stage)        // the draft is still an unconfirmed draft
        assertNull(back.answerText(2))
    }

    @Test fun restoreRefusesChangedContentAndGarbage() {
        val a = attempt()
        answerChoice(a, 1)
        val json = a.snapshot()
        val smaller = Bank(emptyList(), listOf(choiceA), emptyList(), Origin.FIXTURE)
        assertNull(ExamAttempt.restore(json, smaller, Clock()))
        assertNull(ExamAttempt.restore("{nope", bank, Clock()))
        assertNull(ExamAttempt.restore("", bank, Clock()))
        assertNull(ExamAttempt.restore(json.replace("\"schema\":1", "\"schema\":7"), bank, Clock()))
        // an out-of-range stored choice is dropped, not trusted
        val tampered = json.replace("\"c\":1", "\"c\":9")
        assertEquals(Status.UNANSWERED, ExamAttempt.restore(tampered, bank, Clock())!!.status(0))
        assertEquals("", bankOnly().snapshot())
    }

    private fun bankOnly() = ExamAttempt.newAttempt(bank, ExamConfig(false), ids, Clock())!!.let { it }

    @Test fun orderIsImmutableAndStablePerSeed() {
        val one = ExamAttempt.newAttempt(bank, ExamConfig(false), ids, Clock(), shuffleSeed = 4)!!.order
        assertEquals(one, ExamAttempt.newAttempt(bank, ExamConfig(false), ids, Clock(), shuffleSeed = 4)!!.order)
        assertEquals(ids.toSet(), one.toSet())
        assertNull(ExamAttempt.newAttempt(bank, ExamConfig(false), listOf("missing"), Clock()))
    }

    @Test fun mathIsSpokenUnambiguously() {
        assertEquals("T squared equals 4 pi squared L divided by g", MathSpeech.say("T² = 4π²L/g").replace("  ", " "))
        assertEquals("9.81 metres per second squared", MathSpeech.say("9.81 m/s²"))
        assertEquals("20.0 seconds", MathSpeech.say("20.0 s"))
        assertEquals("10 to the power of minus 3 seconds", MathSpeech.say("10^-3 s"))
        assertEquals("open bracket a plus b close bracket divided by c", MathSpeech.say("(a+b)/c"))
        assertEquals("1 divided by 2 metres", MathSpeech.say("1/2 m"))
        assertEquals("minus 5 degrees Celsius", MathSpeech.say("-5 °C").replace("  ", " "))
        assertEquals("Option A. 12 seconds", MathSpeech.utterances("p", listOf("12 s"))[1])
        assertEquals(3, MathSpeech.utterances("p", listOf("a", "b")).size)
        assertEquals("seconds", MathSpeech.say("seconds"))   // words are never mangled
    }

    @Test fun switchingLanguageKeepsSelectionsAndStorageKeys() {
        val a = attempt()
        val old = org.plotback.lab.domain.Spoken.hindi
        try {
            org.plotback.lab.domain.Spoken.hindi = false
            val english = EXAM_NOTICE
            a.chooseOption(0)
            org.plotback.lab.domain.Spoken.hindi = true
            assertNotEquals(english, EXAM_NOTICE)
            assertEquals("1 दशमलव 0 5 सेकंड वर्ग", MathSpeech.say("1.05 s²"))
            assertTrue(MathSpeech.say("9.81 m/s²").endsWith("मीटर प्रति सेकंड वर्ग"))
            assertEquals("Practice exam", EXAM_KIND)
            assertEquals(0, a.selectedChoice())
            assertTrue(a.answerText(0, true)!!.startsWith("विकल्प"))
            a.confirm()
            a.review()
            a.submit(true)
            val items = a.result()!!.items
            assertTrue(items.first().answered)
            assertFalse(items.last().answered)
            assertEquals("कोई पक्का उत्तर नहीं", items.last().answerText)
        } finally {
            org.plotback.lab.domain.Spoken.hindi = old
        }
    }
}
