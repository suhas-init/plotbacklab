package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Synthetic printed-sheet text goes through the parser and the full checklist route. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SheetChecklistTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun clickSub(label: String) { ui.onNodeWithText(label, substring = true).performScrollTo().performClick(); ui.waitForIdle() }
    private fun nav(page: LabPage) { ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle() }

    @Test fun parserFindsNumberedStepsJoinsWrappedLinesAndKeepsWarningsApart() {
        val p = SheetParser.parse(SheetParser.example)
        assertEquals("Floating and sinking", p.title)
        assertEquals(5, p.steps.size)
        assertEquals("Fill the bowl with water to about half full.", p.steps[0].text)
        assertEquals(listOf("Caution: wipe up spilled water at once."), p.warnings)
        assertFalse(p.numbersIrregular)
    }

    @Test fun parserAcceptsStepWordParenthesesAndBrackets() {
        val p = SheetParser.parse(listOf("Step 1: Measure 20 cm of thread.", "2) Tie the bob.", "(3) Swing it.", "4 - Count ten swings."))
        assertEquals(listOf(1, 2, 3, 4), p.steps.map { it.number })
        assertEquals("Count ten swings.", p.steps[3].text)
    }

    @Test fun printedWarningWordsFlagOnlyTheStepThatContainsThem() {
        val p = SheetParser.parse(listOf("1. Pour hot water into the cup.", "2. Stir gently."))
        assertTrue(p.steps[0].warning); assertFalse(p.steps[1].warning)
    }

    @Test fun skippedNumbersAreReportedAndNoNumbersGivesNoSteps() {
        assertTrue(SheetParser.parse(listOf("1. A.", "3. C.")).numbersIrregular)
        assertTrue(SheetParser.parse(listOf("Just a paragraph about ramps.", "Another line.")).steps.isEmpty())
        assertEquals(2, SheetParser.parse(listOf("Roll the ball.", "Measure the distance."), eachLineIsStep = true).steps.size)
    }

    @Test fun noisyRecognitionDoesNotInventSteps() {
        val p = SheetParser.parse(listOf("", "   ", "l1l", "~~~"))
        assertTrue(p.steps.isEmpty())
    }

    @Test fun sessionKeepsOriginalSeparateAndRestartKeepsProgress() {
        val s = SheetSession()
        s.load(listOf("1. Pour 2O mL of water.", "2. Wait 5 s."), SheetOrigin.CAMERA)
        s.correct(0, "1. Pour 20 mL of water.")
        assertEquals("1. Pour 2O mL of water.", s.original[0])
        assertEquals(1, s.changedCount)
        assertTrue(s.confirm())
        s.mark(0, true); s.note(0, "water was clear")
        val json = s.snapshot()
        val store = MemoryDraftStore()
        s.store = store; s.go(0); // persists
        val again = SheetSession().also { it.store = store }
        assertTrue(again.restore())
        assertEquals(SheetStage.CHECKLIST, again.stage)
        assertTrue(again.isDone(0)); assertEquals("water was clear", again.noteOf(0))
        assertEquals("1. Pour 2O mL of water.", again.original[0])
        assertTrue(json.isNotEmpty())
    }

    @Test fun editingAfterConfirmKeepsOnlyUnchangedSteps() {
        val s = SheetSession()
        s.load(listOf("1. A thing.", "2. Another thing."), SheetOrigin.TYPED)
        s.confirm(); s.mark(0, true); s.mark(1, true); s.note(1, "x")
        s.backToReview(); s.correct(1, "2. Changed thing."); s.confirm()
        assertTrue(s.isDone(0)); assertFalse(s.isDone(1)); assertEquals("", s.noteOf(1))
    }

    @Test fun corruptDraftIsDiscardedNotCrashed() {
        val store = MemoryDraftStore(); store.write(SHEET_DRAFT, "{not json")
        val s = SheetSession().also { it.store = store }
        assertFalse(s.restore()); assertEquals(SheetStage.SOURCE, s.stage)
    }

    @Test fun fullRouteFromHomeExampleCorrectConfirmTickSaveAndReopen() {
        ui.onNodeWithText("Lab sheet checklist", substring = true).performScrollTo().performClick(); ui.waitForIdle()
        assertEquals(LabPage.SHEET, model.page)
        click("Try the example sheet")
        assertEquals("Lab sheet · check the text", model.location)
        ui.onNodeWithText("Example sheet", substring = true).assertExists()
        ui.onNodeWithContentDescription("Line 3, recognised text. Edit to correct it.").performScrollTo().performTextReplacement("1. Fill the bowl with 500 mL of water")
        ui.waitForIdle()
        ui.onNodeWithText("Original scan: 1. Fill the bowl with water to about", substring = true).assertExists()
        click("I checked the text. Make my checklist")
        assertEquals("Lab sheet · step 1 of 5", model.location)
        ui.onNodeWithText("Caution: wipe up spilled water at once.").assertExists()
        ui.onNodeWithContentDescription("What I observed in this step").performScrollTo().performTextInput("bowl was blue")
        click("Mark step done")
        click("Next step")
        assertEquals("Lab sheet · step 2 of 5", model.location)
        click("Where am I?")
        ui.onNodeWithText("Step 2 of 5. 1 steps done.").assertExists()
        repeat(4) { click("Mark step done"); if (it < 3) click("Next step") }
        click("Finish checklist (5 of 5 done)")
        assertEquals("Lab sheet · finished", model.location)
        click("Save checklist on this phone")
        ui.onNodeWithText("Saved on this phone").assertExists()
        assertEquals(1, model.saved.count { it.title.startsWith("Lab sheet") })
        // duplicate save is not possible: the action is now disabled
        ui.onNodeWithText("Saved on this phone").assertIsNotEnabled()
        nav(LabPage.HOME)
        clickSub("Open Lab sheet")
        assertEquals(LabPage.SHEET, model.page)
        ui.onNodeWithText("bowl was blue", substring = true).assertExists()
        ui.onNodeWithText("1. Fill the bowl with water to about", substring = true).assertExists()   // original line kept
        ui.onAllNodesWithText("Built-in example sheet, not scanned, as captured, not edited", substring = true).assertCountEquals(8)
    }

    @Test fun scanRouteBringsLinesFromTheReaderAndNothingIsTrustedUntilConfirmed() {
        nav(LabPage.READER)
        ui.runOnUiThread { model.camera.lines = listOf("1. Light the lamp", "2. Wait") }; ui.waitForIdle()
        click("Make a checklist from this sheet")
        assertEquals(LabPage.SHEET, model.page)
        assertEquals(SheetStage.REVIEW, model.sheet.stage)
        assertTrue(model.sheet.steps.isEmpty())           // not confirmed: no checklist yet
        ui.onNodeWithText("Camera text recognition", substring = true).assertExists()
        click("I checked the text. Make my checklist")
        assertEquals(2, model.sheet.steps.size)
        assertEquals(SheetOrigin.CAMERA, model.sheet.origin)
    }

    @Test fun noNumbersOffersEachLineAsStepAndTypedFallbackWorks() {
        nav(LabPage.SHEET)
        ui.onNodeWithContentDescription("Type or paste the sheet text, one line per line").performScrollTo()
            .performTextInput("Roll the ball down the ramp\nMeasure how far it goes")
        click("Use my typed text")
        ui.onNodeWithText("No numbered steps were found", substring = true).assertExists()
        click("Use each line as a step")
        assertEquals(2, model.sheet.steps.size)
    }

    @Test fun switchingPagesKeepsTheChecklistAndHomeOffersResume() {
        nav(LabPage.SHEET)
        click("Try the example sheet"); click("I checked the text. Make my checklist"); click("Mark step done")
        nav(LabPage.HOME)
        assertEquals("Continue lab sheet checklist", model.resumeLabel())
        nav(LabPage.SHEET)
        assertTrue(model.sheet.isDone(0))
    }
}
