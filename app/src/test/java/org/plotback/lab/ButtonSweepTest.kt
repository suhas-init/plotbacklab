package org.plotback.lab

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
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
import kotlin.random.Random

/**
 * Seeded random walk over every screen: press whatever is enabled and type short synthetic values into whatever accepts text.
 * It finds crashes and dead ends, and checks that a screen always offers at least one way forward. Camera start is skipped
 * because Robolectric has no camera. Failures print the seed and the path so they can be replayed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ButtonSweepTest {
    @After fun reset() { org.plotback.lab.domain.Spoken.hindi = false }
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val skip = Regex("camera|कैमरा|Android settings|Allow", RegexOption.IGNORE_CASE)
    private val clickable get() = hasClickAction() and isEnabled()
    private val typed = listOf("12", "3.5", "0", "abc", "1. Pour water\n2. Wait", "20", "1.5 s", "total 15 s")

    private fun label(n: androidx.compose.ui.semantics.SemanticsNode): String =
        n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "?"

    private fun scrolled(n: SemanticsNodeInteraction): SemanticsNodeInteraction =
        try { n.performScrollTo() } catch (e: AssertionError) { if (e.message?.contains("Scroll") == true) n else throw e }

    private val violations = LinkedHashSet<String>()
    private fun audit(where: String, nodes: List<androidx.compose.ui.semantics.SemanticsNode>) {
        val minPx = 47 * ui.activity.resources.displayMetrics.density
        for (n in nodes) {
            val name = label(n)
            if (name == "?" || name.isBlank()) violations += "$where: a control has no spoken name at ${n.boundsInRoot}"
            val b = n.size
            if (b.width < minPx || b.height < minPx) violations += "$where: '$name' is ${b.width}x${b.height}px, under 47dp"
        }
    }

    private var performed = 0
    private var missed = 0
    private val locations = LinkedHashSet<String>()

    private fun walk(page: LabPage, seed: Int, steps: Int) {
        ui.runOnUiThread { model.navigate(LabPage.HOME); model.navigate(page) }; ui.waitForIdle()
        val rnd = Random(seed)
        val path = ArrayList<String>()
        var home = 0
        repeat(steps) {
            val nodes = ui.onAllNodes(clickable).fetchSemanticsNodes()
            val fields = ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
            assertTrue("${page.name} seed $seed: no actions at all after $path", nodes.isNotEmpty())
            audit(model.location, nodes)
            try {
                if (fields.isNotEmpty() && rnd.nextInt(100) < 35) {
                    val i = rnd.nextInt(fields.size)
                    val text = typed[rnd.nextInt(typed.size)]
                    path += "type '$text' into ${label(fields[i])}"
                    scrolled(ui.onAllNodes(hasSetTextAction())[i]).performTextReplacement(text)
                } else {
                    val candidates = nodes.indices.filter { !skip.containsMatchIn(label(nodes[it])) }
                    if (candidates.isEmpty()) return@repeat
                    val i = candidates[rnd.nextInt(candidates.size)]
                    path += "click ${label(nodes[i])}"
                    scrolled(ui.onAllNodes(clickable)[i]).performClick()
                }
                ui.waitForIdle()
                performed++; locations += model.location
            } catch (e: AssertionError) {
                missed++; if (missed < 4) println("MISSED ${page.name}: ${e.message?.take(160)}")
                // the node disappeared between listing and acting: not a defect
            } catch (e: Throwable) {
                fail("${page.name} seed $seed crashed after ${path.takeLast(6)}: $e")
            }
            if (model.page == LabPage.HOME && page != LabPage.HOME) {
                home++
                ui.runOnUiThread { model.navigate(page) }; ui.waitForIdle()
            }
        }
    }

    @Test fun everyPageSurvivesRandomPressesInEnglish() {
        for (page in LabPage.entries) for (seed in 1..2) walk(page, seed, 25)
        assertTrue("Controls without a name or under 47dp: ${violations.take(20)}", violations.isEmpty())
        println("SWEEP en performed=$performed missed=$missed locations=${locations.size}")
        assertTrue("too few presses worked: $performed vs $missed", performed > missed * 2)
    }

    @Test fun everyPageSurvivesRandomPressesInHindi() {
        ui.runOnUiThread { ui.activity.switchLanguage(AppLanguage.HINDI) }; ui.waitForIdle()
        for (page in listOf(LabPage.HOME, LabPage.EXAM, LabPage.ACTIVITIES, LabPage.SHEET, LabPage.FAULTY, LabPage.DATA))
            walk(page, 7, 25)
    }

    @Test fun deepWalksThroughTheLongRoutes() {
        for (page in listOf(LabPage.FAULTY, LabPage.EXAM, LabPage.ACTIVITIES, LabPage.SHEET, LabPage.DATA, LabPage.STUDY, LabPage.EVIDENCE,
            LabPage.DISSOLVE, LabPage.SIM, LabPage.LIGHT, LabPage.TILT, LabPage.SOUND, LabPage.DUO, LabPage.READER, LabPage.CAMERA, LabPage.EXPERIMENTS))
            for (seed in 11..16) walk(page, seed, 80)
        assertTrue("Controls without a name or under 47dp: ${violations.take(20)}", violations.isEmpty())
        println("SWEEP deep performed=$performed missed=$missed locations=${locations.size} ${locations.take(60)}")
        assertTrue("too few presses worked: $performed vs $missed", performed > missed * 2)
    }

    @Test fun longRoutesSurviveRandomPressesAtTwoHundredPercentText() {
        org.robolectric.RuntimeEnvironment.setFontScale(2.0f)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        for (page in listOf(LabPage.HOME, LabPage.FAULTY, LabPage.EXAM, LabPage.SHEET, LabPage.ACTIVITIES, LabPage.DATA))
            for (seed in 21..22) walk(page, seed, 40)
        assertTrue("Controls without a name or under 47dp: ${violations.take(20)}", violations.isEmpty())
    }
}
