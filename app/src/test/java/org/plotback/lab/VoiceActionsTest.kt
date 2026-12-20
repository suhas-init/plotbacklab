package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test

class VoiceActionsTest {
    private val choices = listOf("A", "B", "C").map { SpokenAction(it, it, true) {} }
    @Test fun challengeVocabularyAndConfirmation() {
        fun action(key: String) = SpokenAction("action",key,false) {}
        listOf("open science challenge" to "science.open", "resume investigation" to "science.resume",
            "read evidence" to "science.evidence", "प्रमाण सुनें" to "science.evidence",
            "अगला" to "science.commit", "save investigation" to "science.save").forEach { (word,key) ->
            assertEquals(key,resolveVoice(word,listOf(action(key)))?.key)
        }
        assertTrue(action("science.save").needsConfirmation(true))
        assertTrue(choices.first().needsConfirmation(true))
        assertNull(resolveVoice("save investigation",listOf(action("science.commit"))))
    }

    @Test fun ordinalsHindiAndAmbiguity() {
        for (q in listOf("select the second option", "option two", "२", "दूसरा विकल्प चुनें"))
            assertEquals(q, choices[1], resolveVoice(q, choices))
        assertNull(resolveVoice("A", choices + choices))
        assertNull(resolveVoice("submit", choices))
        assertNull(resolveVoice("option 4", choices))
    }

    @Test fun delayedResultsDuplicatesTimeoutAndCancellation() {
        var time = 0L
        val engine = FakeRecognizer()
        val turns = CommandTurns(engine) { time }
        val heard = mutableListOf<String?>()
        turns.begin { heard += it }
        val first = engine.onResult!!
        first("one", .9f)
        first("two", .9f)
        turns.begin { heard += it }
        first("three", .9f)
        time += 10001
        engine.onResult!!("one", .9f)
        turns.begin { heard += it }
        val obsolete = engine.onResult!!
        turns.cancel()
        obsolete("next", .9f)
        turns.begin { heard += it }
        engine.onResult!!("home", .1f)
        assertEquals(listOf("one", null, null), heard)
    }
}
