package org.plotback.lab.tutor

import org.junit.Assert.*
import org.junit.Test

class BilingualTest {
    private val index = Retriever(TutorEval.corpus().passages)
    private val engine = TutorEngine(index)
    @Test fun compareQueries() {
        val rows = listOf(
            Triple("LIGHT","लक्स क्या मापता है","B2-LGT-01"),
            Triple("LIGHT","छाया कैसे बनती है","LGT-06"),
            Triple("SIM","लोलक का आवर्तकाल का सूत्र क्या है","PEN-05"),
            Triple("SIM","length का आवर्तकाल पर क्या असर है","B2-PEN-02"),
            Triple("SOUND","ध्वनि तरंग क्या है","SND-01"),
            Triple("SOUND","pitch और प्रबलता में अंतर","SND-04"),
            Triple("DISSOLVE","विलेय और विलायक क्या होते हैं","DIS-01"),
            Triple("TILT","How does my phone measure tilt","B2-TLT-02"),
            Triple("LIGHT","What does the slope of a graph tell us","GRF-03"),
            Triple("SIM","लोलक","clarify"),
            Triple("LIGHT","मंगल ग्रह पर पानी है","refuse"),
            Triple("SOUND","What is the capital of Peru","refuse")
        )
        var before = 0
        var correct = 0
        var wrong = 0
        var ns = 0L
        for ((lab,q,id) in rows) {
            val old = when(val r = index.retrieve(q,lab)) {
                is Retrieval.Answer -> r.passage.id
                is Retrieval.Clarify -> "clarify"
                else -> "refuse"
            }
            if (old == id) before++
            val start = System.nanoTime()
            val actual = when(val r = engine.respond(q,lab,null)) {
                is Response.Concept -> r.passage.id
                is Response.Clarify -> "clarify"
                is Response.NoAnswer -> "refuse"
                else -> "unexpected"
            }
            ns += System.nanoTime()-start
            if (actual == id) correct++ else {
                if (actual !in setOf("refuse","clarify")) wrong++
                println("$q expected $id got $actual")
            }
        }
        println("Bilingual: baseline $before, correct $correct/${rows.size}, wrong answers $wrong, mean ${ns/rows.size/1000} us")
        assertEquals(rows.size,correct)
    }

    @Test fun calculationsAndLockedFacts() {
        val f = ExperimentFacts("LIGHT","light","lx","lux",Origin.SENSOR,listOf(ReadingFact(1,20.0), ReadingFact(2,15.0)))
        val q = "रीडिंग १ और २ में कितना अंतर है"
        val response = engine.respond(q, "LIGHT", f) as Response.Data
        assertTrue(response.answer.spoken.contains("5.00"))
        assertTrue(engine.respond(q, "LIGHT", f.copy(locked = true)) is Response.Unavailable)
        assertTrue(engine.respond("कौन सा पठन उच्चतम है", "LIGHT", f) is Response.Data)
    }
}
