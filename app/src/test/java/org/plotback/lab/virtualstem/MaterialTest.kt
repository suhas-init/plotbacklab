package org.plotback.lab.virtualstem

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaterialTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun allSchematicsAndInputs() {
        val studio = Studio(ui.activity, muted) {}
        with(studio) {
            val white = android.graphics.Color.WHITE
            val black = android.graphics.Color.BLACK
            atlas().forEachIndexed { i, fig ->
                val b =
                    android.graphics.Bitmap.createBitmap(
                        640,
                        376,
                        android.graphics.Bitmap.Config.ARGB_8888,
                    )
                val canvas = android.graphics.Canvas(b)
                canvas.drawColor(white)
                canvas.scale(2f, 2f)
                Ink(canvas, black, 0xff006b60.toInt(), 0xff244f9d.toInt(), white)
                    .drawFigure(i, fig, -1)
                for ((index, r) in fig.regions.withIndex()) {
                    assertTrue(r.x in 18..302 && r.y in 18..170)
                    assertTrue(r.label.isNotBlank() && r.detail.isNotBlank())
                    for (d in Direction.entries) assertNotEquals(index, fig.toward(index, d))
                }
                System.getProperty("demoFrames")?.let { dir ->
                    java.io
                        .File(dir, "figure-${i.toString().padStart(2,'0')}.png")
                        .outputStream()
                        .use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                }
                b.recycle()
            }
            assertEquals(41, Lesson.targets.map { title(it) }.size)
            labs().forEachIndexed { i, lab ->
                val model = Practical.entries[i]
                for (j in lab.start.indices) {
                    val step = lab.increments[j]
                    for (n in model.limits[j] step step) {
                        val current = lab.start.toMutableList().apply { set(j, n) }
                        assertTrue(model.calculate(current).all { it.isFinite() })
                    }
                }
            }
        }
    }

    @Test
    fun lessonValidationAndColdStore() {
        val pack = Lesson("Circuit", "circuit:6", "Predict", "Close the switch", "Why?")
        assertEquals(pack, Lesson.read(pack.json().byteInputStream()))
        for (s in
            listOf(
                "{}",
                pack.json() + "{}",
                pack.json().replace("circuit:6", "exam:5"),
                pack.json().replace("lesson-1", "lesson-2"),
                "x".repeat(16385),
            )) {
            assertThrows(Exception::class.java) { Lesson.read(s.byteInputStream()) }
        }
        val first = Studio(ui.activity, muted) {}
        first.go("circuit:1")
        first.write("prediction" to "open", "board" to setup(1).encode())
        first.save()
        first.write("prediction" to "changed")
        val second = Studio(ui.activity, muted) {}
        assertEquals("circuit:1", second.route)
        assertEquals("changed", second.get("prediction"))
        second.reopen(second.snapshots().first())
        assertEquals("open", second.get("prediction"))
        assertEquals(setup(1), Board.decode(second.get("board")))
    }

    private val muted =
        object : LabAudio {
            override val voice = VoiceState.AVAILABLE
            override val error: String? = null
            override val cursor: Int? = null
            override val playing = false
            override val touchExploration = true
            override var quiet = true
            override var slow = false
            override var slowTones = false

            override fun read(message: String) = fail("unexpected speech")

            override fun playTones(frequencies: List<Double>, highlight: Boolean) =
                fail("unexpected audio")

            override fun stop() {}
        }

    @Test
    fun verifyMaterialsAndLocalization() {
        for (lang in AppLanguage.entries) {
            val studio = Studio(ui.activity.withLanguage(lang), muted) {}
            with(studio) {
                assertEquals(17, atlas().size)
                atlas().forEachIndexed { i, fig ->
                    if (lang == AppLanguage.HINDI)
                        assertTrue(fig.title.any { it.code in 2304..2431 })
                    val sheet = handout(i)
                    for (j in fig.regions.indices) {
                        assertTrue(sheet.plain().contains(fig.regions[j].detail))
                        assertTrue(fig.adjacent(j).all { it in fig.regions.indices })
                    }
                    assertTrue(fig.process.all { it in fig.regions.indices })
                    if (i == 0 || i == 16) {
                        val pages = mutableListOf<android.graphics.Bitmap>()
                        sheet.render { n ->
                            assertEquals(pages.size + 1, n)
                            val bitmap =
                                android.graphics.Bitmap.createBitmap(
                                    595,
                                    842,
                                    android.graphics.Bitmap.Config.ARGB_8888,
                                )
                            pages.add(bitmap)
                            android.graphics.Canvas(bitmap).apply {
                                drawColor(android.graphics.Color.WHITE)
                            }
                        }
                        assertTrue(pages.size in 1..3)
                        pages.forEachIndexed { j, b ->
                            System.getProperty("demoFrames")?.let { folder ->
                                java.io
                                    .File(folder, "vstem-sheet-$i-${lang.tag}-$j.png")
                                    .outputStream()
                                    .use {
                                        b.compress(
                                            android.graphics.Bitmap.CompressFormat.PNG,
                                            100,
                                            it,
                                        )
                                    }
                            }
                            b.recycle()
                        }
                    }
                }
                for (f in formulas()) {
                    val tree = Parser(f.body).parse()
                    assertTrue(tree.eval(f.samples.mapValues { it.value.toDouble() }).isFinite())
                }
                commands().getValue("virtualstem.open.diagram")()
                assertEquals("diagram", route)
                setFeedback(1)
                cue(440.0)
                repeat("sample")
            }
        }
    }
}
