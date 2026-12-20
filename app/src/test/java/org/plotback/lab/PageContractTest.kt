package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every page opens from where a student expects, names itself, has something to read aloud and comes back. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageContractTest {
    @After fun reset() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private fun nav(page: LabPage) { ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle() }

    @Test fun everyPageHasATitleADescriptionAndAReadback() {
        for (page in LabPage.entries) {
            assertTrue(page.name, page.title.isNotBlank() && page.description.isNotBlank())
            nav(page)
            assertTrue("${page.name} location", model.location.isNotBlank())
            assertTrue("${page.name} readback", model.readback().isNotBlank())
        }
    }

    @Test fun everyHomeTaskOpensItsPageAndBackReturnsHome() {
        for (page in listOf(LabPage.FAULTY, LabPage.STUDY, LabPage.DUO, LabPage.EXAM, LabPage.ACTIVITIES, LabPage.SHEET, LabPage.EVIDENCE, LabPage.DATA, LabPage.EXPERIMENTS)) {
            nav(LabPage.HOME)
            ui.onAllNodesWithText(page.title, substring = true).onFirst().performScrollTo().performClick(); ui.waitForIdle()
            assertEquals(page.name, page, model.page)
            ui.onNodeWithText("Back").performClick(); ui.waitForIdle()
            assertEquals("back from ${page.name}", LabPage.HOME, model.page)
        }
    }

    @Test fun everyExperimentInTheLibraryOpens() {
        for (page in experiments) {
            nav(LabPage.EXPERIMENTS)
            ui.onAllNodesWithText(page.title, substring = true).onFirst().performScrollTo().performClick(); ui.waitForIdle()
            assertEquals(page.name, page, model.page)
            ui.onNodeWithText("Back").performClick(); ui.waitForIdle()
            assertEquals("back from ${page.name}", LabPage.EXPERIMENTS, model.page)
        }
    }

    @Test fun everyPageNamesItselfInHindiOrFallsBackToEnglishNotBlank() {
        ui.runOnUiThread { ui.activity.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        for (page in LabPage.entries) {
            nav(page)
            val title = ui.activity.getString(
                ui.activity.resources.getIdentifier("page_${page.name.lowercase()}_title", "string", ui.activity.packageName))
            assertTrue("${page.name}: $title", title.isNotBlank())
        }
    }
}
