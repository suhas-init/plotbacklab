package org.plotback.lab

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.curriculum.*
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HindiCurriculumTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val en = CurriculumReader.fromAssets(context, "en")
    private val hi = CurriculumReader.fromAssets(context, "hi")
    private val digits = Regex("\\d+(?:\\.\\d+)?")

    @Test fun hindiBankLoadsAndHasTheSameShapeAsEnglish() {
        assertEquals(Origin.SHIPPED, hi.origin)
        assertTrue(hi.issues.toString(), hi.issues.isEmpty())
        assertEquals(16, hi.activities.size); assertEquals(64, hi.questions.size)
        assertEquals(en.activities.map { it.id }, hi.activities.map { it.id })
        assertEquals(en.questions.map { it.id }, hi.questions.map { it.id })
        assertEquals(en.questions.map { it.correctIndex }, hi.questions.map { it.correctIndex })
        assertEquals(en.questions.map { it.type }, hi.questions.map { it.type })
        assertEquals(en.questions.map { it.choices.size }, hi.questions.map { it.choices.size })
    }

    @Test fun textIsActuallyHindiAndEnglishIsUnchanged() {
        assertNotEquals(en.activities.first().title, hi.activities.first().title)
        assertTrue(hi.activities.all { a -> a.title.any { it in '\u0900'..'\u097F' } })
        assertTrue(hi.questions.all { q -> q.prompt.any { it in '\u0900'..'\u097F' } })
        assertTrue(en.questions.none { q -> q.prompt.any { it in '\u0900'..'\u097F' } })
    }

    @Test fun numbersThatAreDigitsInBothLanguagesAgreeInEveryChoiceQuestion() {
        // English spells numbers in words (for speech), Hindi uses digits, so only compare where English also has digits.
        val bad = en.questions.zip(hi.questions).filter { (e, h) ->
            val ed = digits.findAll(e.prompt).map { it.value }.toList()
            ed.isNotEmpty() && ed != digits.findAll(h.prompt).map { it.value }.toList()
        }.map { it.first.id }
        assertTrue(bad.toString(), bad.isEmpty())
    }

    @Test fun seedlingRateAnswerKeyIsPlantPFasterPerDay() {
        // 8 cm in 2 days = 4 cm/day beats 3 cm/day. The English key was wrong in the first drop and is fixed in both languages.
        listOf(en, hi).forEach { bank ->
            val q = bank.questions.first { it.id == "seedling-total-vs-rate" }
            assertEquals(0, q.correctIndex)
        }
    }

    @Test fun unknownLanguageFallsBackToEnglish() {
        assertEquals(en.questions.map { it.prompt }, CurriculumReader.fromAssets(context, "kn").questions.map { it.prompt })
    }
}
