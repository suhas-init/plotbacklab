package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test

/**
 * BM25 retrieval contract: each note's own question returns that note,
 * paraphrases and synonyms still retrieve, irrelevant questions and questions
 * from the wrong lab get no answer, and ambiguous queries return nothing
 * rather than a coin flip.
 */
class SearchIndexTest {
    @Test fun eachNoteAnswersItsOwnQuestion() {
        for (page in listOf(LabPage.SIM, LabPage.LIGHT, LabPage.TILT, LabPage.STUDY, LabPage.DISSOLVE)) {
            val notes = notesFor(page)
            notes.forEach { assertEquals(it, retrieve(notes, it.question)) }
        }
    }

    @Test fun paraphrasesRetrieveTheRightNote() {
        assertTrue(retrieve(notesFor(LabPage.LIGHT), "Why did shade reduce the lux reading?")!!.passage.contains("blocks"))
        assertTrue(retrieve(notesFor(LabPage.LIGHT), "my hand made the reading go down why")!!.passage.contains("blocks"))
        assertTrue(retrieve(notesFor(LabPage.TILT), "Why did the angle change?")!!.passage.contains("rise"))
        assertTrue(retrieve(notesFor(LabPage.TILT), "why is the ramp steeper when i lift it")!!.passage.contains("rise"))
        assertTrue(retrieve(notesFor(LabPage.SIM), "Does length affect the period?")!!.passage.contains("square root"))
        assertTrue(retrieve(notesFor(LabPage.SIM), "does a longer string swing slower")!!.passage.contains("square root"))
        assertTrue(retrieve(notesFor(LabPage.STUDY), "how should i measure the length")!!.passage.contains("centre of the bob"))
        assertTrue(retrieve(notesFor(LabPage.DISSOLVE), "what is dissolving")!!.passage.contains("reversed by evaporation"))
        assertTrue(retrieve(notesFor(LabPage.DISSOLVE), "why keep the stirring the same")!!.passage.contains("not fair"))
    }

    @Test fun irrelevantQuestionsGetNoAnswer() {
        assertNull(retrieve(notesFor(LabPage.LIGHT), "What is the cost of a sensor?"))
        assertNull(retrieve(notesFor(LabPage.SIM), "What is lux?"))
        assertNull(retrieve(notesFor(LabPage.TILT), "who invented the telephone"))
        assertNull(retrieve(notesFor(LabPage.DISSOLVE), "how do birds fly"))
    }

    @Test fun wrongLabQuestionsGetNoAnswerNotACrossTopicMatch() {
        // Asking the pendulum page about light must not return a pendulum note.
        assertNull(retrieve(notesFor(LabPage.SIM), "why can shade lower the reading"))
        assertNull(retrieve(notesFor(LabPage.LIGHT), "why keep the swing small"))
    }

    @Test fun stemFoldsVerbAndPluralForms() {
        assertEquals(SearchIndex.stem("measuring"), SearchIndex.stem("measured"))
        assertEquals(SearchIndex.stem("swings"), SearchIndex.stem("swing"))
        assertEquals(SearchIndex.stem("stirred"), SearchIndex.stem("stirring"))
        assertEquals(SearchIndex.stem("plotted"), SearchIndex.stem("plot"))
        assertEquals("dissolv", SearchIndex.stem("dissolving"))
        assertEquals("dissolv", SearchIndex.stem("dissolves"))
        assertEquals("lux", SearchIndex.stem("lux"))
        assertEquals("chang", SearchIndex.stem("changing"))
    }

    @Test fun analyzeDropsFillerAndAppliesSynonyms() {
        val tokens = SearchIndex.analyze("why does the brightness of my shadow change")
        // brightness -> light -> stem "light"; shadow -> shade -> stem "shad".
        assertTrue("brightness -> light: $tokens", "light" in tokens)
        assertTrue("shadow -> shade: $tokens", "shad" in tokens)
        assertFalse("filler kept: $tokens", tokens.contains("why"))
        assertFalse("filler kept: $tokens", tokens.contains("does"))
        assertFalse("filler kept: $tokens", tokens.contains("the"))
    }

    @Test fun retrievalIsDeterministic() {
        val a = retrieve(notesFor(LabPage.LIGHT), "why repeat a stale reading")
        val b = retrieve(notesFor(LabPage.LIGHT), "why repeat a stale reading")
        assertEquals(a, b)
    }

    @Test fun ambiguousQueryReturnsNullRatherThanGuessing() {
        // Words absent from the whole corpus carry no evidence: no answer.
        assertNull(retrieve(notesFor(LabPage.SIM), "elephant"))
        // An empty question has no evidence at all.
        assertNull(retrieve(notesFor(LabPage.LIGHT), ""))
        assertNull(retrieve(notesFor(LabPage.LIGHT), "the a of to"))
        // A question from a different lab entirely: terms absent here, no answer.
        assertNull(retrieve(notesFor(LabPage.TILT), "why can shade lower the reading"))
    }
}
