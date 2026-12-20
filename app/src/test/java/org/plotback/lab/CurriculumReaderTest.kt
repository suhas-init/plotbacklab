package org.plotback.lab

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.curriculum.*
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CurriculumReaderTest {
    private fun res(path: String) = javaClass.classLoader!!.getResourceAsStream(path)?.readBytes()?.toString(Charsets.UTF_8)

    @Test fun contractExamplesParseExactly() {
        val bank = CurriculumReader.read(res("curriculum/v1/activities.json"), res("curriculum/v1/questions.json"), Origin.FIXTURE)
        assertTrue(bank.issues.toString(), bank.issues.isEmpty())
        val a = bank.activities.single()
        assertEquals(Mode.PRACTICE, a.mode)
        assertEquals("Secondary", a.level)
        assertEquals("", a.source.url)
        val q = bank.questions.single()
        assertEquals(QType.CHOICE, q.type)
        assertEquals(1, q.correctIndex)
        assertEquals(3, q.choices.size)
    }

    @Test fun builtInFallbackBankIsValidAndCoversBothQuestionTypes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bank = CurriculumReader.load { path ->
            if (path.startsWith("curriculum/")) null   // simulate a build without the shipped curriculum
            else runCatching { context.assets.open(path).readBytes().toString(Charsets.UTF_8) }.getOrNull()
        }
        assertEquals(Origin.FALLBACK, bank.origin)
        assertTrue(bank.issues.toString(), bank.issues.all { it.startsWith("shipped:") })
        assertEquals(4, bank.activities.size)
        assertTrue(bank.questions.any { it.type == QType.SPOKEN })
        assertTrue(bank.questions.count { it.type == QType.CHOICE } >= 5)
        assertEquals(setOf(Mode.PRACTICE, Mode.MANUAL, Mode.PARTNER), bank.activities.map { it.mode }.toSet())
        assertTrue(bank.questions.all { it.activityId in bank.activities.map { a -> a.id } })
        assertTrue(bank.activities.all { it.source.label.contains("original") && it.source.url.isEmpty() })
    }

    @Test fun missingOrBrokenFilesGiveAnEmptyBankNotACrash() {
        assertFalse(CurriculumReader.load { null }.usable)
        assertEquals(Origin.NONE, CurriculumReader.read("{oops", "", Origin.SHIPPED).origin)
        assertTrue(CurriculumReader.read("{\"version\":2,\"activities\":[]}", null, Origin.SHIPPED).issues.any { it.contains("unsupported version") })
    }

    private val goodActivity = """{"id":"pendulum-count","title":"t","subject":"Physics","level":"Secondary","mode":"practice","objective":"o","materials":["m"],"safety":"s","prediction":"p","steps":["a"],"evidence":"e","reflection":"r","source":{"label":"l","url":"","section":"s"}}"""
    private fun acts(vararg items: String) = """{"version":1,"activities":[${items.joinToString(",")}]}"""
    private fun qs(vararg items: String) = """{"version":1,"questions":[${items.joinToString(",")}]}"""
    private fun choice() = """{"id":"q-one","activityId":"pendulum-count","type":"choice","prompt":"p","choices":["a","b"],"correctIndex":1,"explanation":"e","rubric":[]}"""

    @Test fun invalidActivitiesAreDroppedIndividuallyWithReasons() {
        val bad = listOf(
            goodActivity.replace("pendulum-count", "Bad_ID"),
            goodActivity.replace("\"practice\"", "\"holiday\""),
            goodActivity.replace("Secondary", "University"),
            goodActivity.replace("\"url\":\"\"", "\"url\":\"http://example.com\""),
            goodActivity.replace("\"url\":\"\"", "\"url\":\"javascript:alert(1)\""),
            goodActivity.replace("\"steps\":[\"a\"]", "\"steps\":[]"),
            goodActivity.replace("\"safety\":\"s\",", ""),
            "42"
        )
        val parsed = CurriculumReader.activities(acts(goodActivity, *bad.toTypedArray()))
        assertEquals(1, parsed.items.size)
        assertEquals(bad.size, parsed.issues.size)
        assertEquals(1, CurriculumReader.activities(acts(goodActivity, goodActivity)).items.size)
        assertEquals(1, CurriculumReader.activities(acts(goodActivity.replace("\"url\":\"\"", "\"url\":\"https://openstax.org/x\""))).items.size)
    }

    @Test fun invalidQuestionsAreRejectedByTheContractRules() {
        val ids = setOf("pendulum-count")
        assertEquals(1, CurriculumReader.questions(qs(choice()), ids).items.size)
        val bad = listOf(
            choice().replace("\"correctIndex\":1", "\"correctIndex\":2"),
            choice().replace("\"correctIndex\":1", "\"correctIndex\":null"),
            choice().replace("[\"a\",\"b\"]", "[\"a\",\"a\"]"),
            choice().replace("[\"a\",\"b\"]", "[\"a\"]"),
            choice().replace("[\"a\",\"b\"]", "[\"a\",\"b\",\"c\",\"d\",\"e\",\"f\"]"),
            choice().replace("pendulum-count", "unknown-activity"),
            choice().replace("\"type\":\"choice\"", "\"type\":\"essay\""),
            choice().replace("\"explanation\":\"e\",", ""),
            """{"id":"q-two","activityId":"pendulum-count","type":"spoken","prompt":"p","choices":["a"],"correctIndex":null,"explanation":"e","rubric":["r"]}""",
            """{"id":"q-three","activityId":"pendulum-count","type":"spoken","prompt":"p","choices":[],"correctIndex":0,"explanation":"e","rubric":["r"]}""",
            """{"id":"q-four","activityId":"pendulum-count","type":"spoken","prompt":"p","choices":[],"correctIndex":null,"explanation":"e","rubric":[]}"""
        )
        val parsed = CurriculumReader.questions(qs(*bad.toTypedArray()), ids)
        assertTrue(parsed.items.isEmpty())
        assertEquals(bad.size, parsed.issues.size)
        val spoken = """{"id":"q-ok","activityId":"pendulum-count","type":"spoken","prompt":"p","choices":[],"correctIndex":null,"explanation":"e","rubric":["r"]}"""
        assertEquals(QType.SPOKEN, CurriculumReader.questions(qs(spoken), ids).items.single().type)
    }

    @Test fun questionsWhoseActivityWasDroppedAreDropped() {
        val bank = CurriculumReader.read(acts(goodActivity.replace("practice", "holiday")), qs(choice()), Origin.SHIPPED)
        assertTrue(bank.questions.isEmpty())
        assertFalse(bank.usable)
    }

    @Test fun shippedAssetsWinOverFallbackWhenValid() {
        val bank = CurriculumReader.load { path ->
            if (path.startsWith("curriculum/v1/")) res(path) else error("fallback must not be read")
        }
        assertEquals(Origin.SHIPPED, bank.origin)
    }
}
