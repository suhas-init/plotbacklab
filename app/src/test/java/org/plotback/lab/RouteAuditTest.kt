package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.curriculum.QType
import org.plotback.lab.examcorner.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Walks the demonstration routes and checks the actions stay reachable at 200% text and in landscape. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RouteAuditTest {
    @After fun resetSpokenLanguage() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val hub get() = model.exam

    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun clickSub(label: String) { ui.onNodeWithText(label, substring = true).performScrollTo().performClick(); ui.waitForIdle() }
    private fun enter(description: String, text: String) { ui.onNodeWithContentDescription(description).performScrollTo().performTextInput(text); ui.waitForIdle() }
    private fun reachable(label: String, substring: Boolean = false) {
        ui.onAllNodesWithText(label, substring = substring).onFirst().performScrollTo().assertIsDisplayed()
    }
    private fun nav(page: LabPage) { ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle() }

    @Test fun activityRouteRecordsSavesAndReopensFromSavedWork() {
        nav(LabPage.ACTIVITIES)
        val a = hub.bank.activity("pendulum-count")!!
        clickSub(a.title); click("Begin")
        assertTrue(model.location, model.location.contains("prediction"))
        enter("My prediction", "It stays the same"); click("Save prediction and start steps")
        assertTrue(model.location, model.location.contains("steps 1 of ${a.steps.size}"))
        enter("Note for this step", "total 15 s, 10 cycles")
        repeat(a.steps.size) { click(if (it == a.steps.lastIndex) "Finish steps" else "Done, next step") }
        enter("My evidence", "period 1.5 s"); click("Save evidence")
        enter("My reflection", "a lost count"); click("Finish activity"); click("Save this activity")
        nav(LabPage.HOME)
        val title = a.title + " · activity"
        ui.onNodeWithText("Open ${title.take(40)}").performScrollTo().performClick(); ui.waitForIdle()
        assertEquals(LabPage.ACTIVITIES, model.page)
        ui.onNodeWithText("It stays the same").assertExists()
        ui.onNodeWithText("period 1.5 s").assertExists()
        ui.onNodeWithText("Step 1", substring = true).assertExists()
        // the observation typed in step 1 is kept beside that step
        ui.onNodeWithText("total 15 s, 10 cycles", substring = true).assertExists()
    }

    @Test fun deniedMicrophoneStillAllowsTypedAnswerAndNeverStartsListening() {
        val fake = FakeRecognizer(VoiceSupport.NEEDS_PERMISSION)
        ui.runOnUiThread { hub.recognizer = fake }
        nav(LabPage.EXAM); click("Begin practice")
        val i = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.SPOKEN }
        ui.runOnUiThread { hub.act { it.goTo(i); it.promptFinished() } }; ui.waitForIdle()
        ui.runOnUiThread { hub.permissionDenied() }; ui.waitForIdle()
        ui.onNodeWithText("The microphone is not allowed. Type your answer instead.").assertExists()
        assertEquals(0, fake.listens)
        enter("Type your answer", "one swing there and back"); click("Check my typed answer"); click("Confirm this answer")
        assertEquals("one swing there and back", hub.attempt!!.answerText(i))
    }

    @Test fun dictationHeardAfterNavigationOrExpiryIsIgnored() {
        val fake = FakeRecognizer()
        ui.runOnUiThread { hub.recognizer = fake }
        nav(LabPage.EXAM); click("Begin practice")
        val i = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.SPOKEN }
        ui.runOnUiThread { hub.act { it.goTo(i); it.promptFinished() } }; ui.waitForIdle()
        click("Answer by voice")
        val late = fake.onResult!!
        ui.runOnUiThread { hub.act { it.goTo(if (i == 0) 1 else 0) } }; ui.waitForIdle()   // the student moves on
        ui.runOnUiThread { late("next submit the exam", 0.9f) }; ui.waitForIdle()
        assertEquals(Stage.QUESTION, hub.attempt!!.stage)
        assertEquals(Status.UNANSWERED, hub.attempt!!.status(i))
    }

    @Test fun dictatedWordsLikeNextAndSubmitStayAnAnswerAndNeverNavigate() {
        val fake = FakeRecognizer()
        ui.runOnUiThread { hub.recognizer = fake }
        nav(LabPage.EXAM); click("Begin practice")
        val i = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.SPOKEN }
        ui.runOnUiThread { hub.act { it.goTo(i); it.promptFinished() } }; ui.waitForIdle()
        click("Answer by voice")
        ui.runOnUiThread { fake.onResult!!("next submit the exam", 0.9f) }; ui.waitForIdle()
        assertEquals(Stage.CONFIRMING, hub.attempt!!.stage)
        assertEquals(i, hub.attempt!!.index)
        ui.onNodeWithText("I heard: next submit the exam").assertExists()
        assertEquals(Status.DRAFT, hub.attempt!!.status(i))
    }

    private fun routes() {
        // Home
        nav(LabPage.HOME)
        listOf("Find the faulty trial", "Practise an exam", "Activity sheets").forEach { reachable(it) }
        // Exam question, spoken
        nav(LabPage.EXAM); reachable("Begin practice"); click("Begin practice")
        listOf("Repeat question", "Review all answers", "Where am I?").forEach { reachable(it) }
        ui.runOnUiThread { hub.act { it.review() } }; ui.waitForIdle()
        listOf("Submit and see results", "Discard this practice").forEach { reachable(it) }
        ui.runOnUiThread { hub.discard() }
        // Activities
        nav(LabPage.ACTIVITIES); reachable("Only my bookmarks")
        // Faulty trial
        nav(LabPage.FAULTY)
        listOf("Time a real pendulum", "Practise with supplied readings").forEach { reachable(it) }
        click("Practise with supplied readings")
        reachable("Show total, count and unit separately")
        ui.runOnUiThread { model.faulty.clear() }
    }

    @Test fun routesStayReachableAtTwoHundredPercentText() {
        RuntimeEnvironment.setFontScale(2.0f)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        routes()
    }

    @Test @Config(qualifiers = "w844dp-h390dp-land-xhdpi") fun routesStayReachableInLandscape() { routes() }

    @Test fun hindiLongTextRoutesStayReachableAtLargeText() {
        ui.runOnUiThread { model.language = AppLanguage.HINDI; model.textScale = TextScale.EXTRA }
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().putString(AppLanguage.KEY, "hi").commit() }
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        nav(LabPage.EXAM)
        ui.onAllNodesWithText("अभ्यास शुरू करें").onFirst().performScrollTo().assertIsDisplayed()
        ui.onAllNodesWithText("अभ्यास शुरू करें").onFirst().performClick(); ui.waitForIdle()
        ui.onAllNodesWithText("सभी उत्तरों की समीक्षा करें").onFirst().performScrollTo().assertIsDisplayed()
        ui.runOnUiThread { hub.discard() }
        ui.activityRule.scenario.onActivity { it.getSharedPreferences(AppLanguage.PREFS, 0).edit().remove(AppLanguage.KEY).commit() }
    }
}
