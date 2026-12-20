package org.plotback.lab

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.2 contrast of every text and control pairing, in all four themes. */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val x = a.luminance().toDouble(); val y = b.luminance().toDouble()
        return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
    }

    private val themes = listOf("light" to (false to false), "dark" to (false to true),
        "light high contrast" to (true to false), "dark high contrast" to (true to true))

    @Test fun textPairsMeetFourPointFive() {
        val failures = ArrayList<String>()
        for ((name, t) in themes) {
            val c = palette(t.first, t.second)
            listOf(
                "body on background" to (c.onBackground to c.background), "body on surface" to (c.onSurface to c.surface),
                "secondary text on background" to (c.onSurfaceVariant to c.background),
                "secondary text on surface" to (c.onSurfaceVariant to c.surface),
                "secondary text on quiet" to (c.onSurfaceVariant to c.surfaceVariant),
                "tinted link" to (c.primary to c.primaryContainer),
                "teal link on background" to (c.primary to c.background), "teal on surface" to (c.primary to c.surface),
                "button label" to (c.onPrimary to c.primary), "blue on background" to (c.secondary to c.background),
                "source label" to (c.secondary to c.secondaryContainer), "chosen option" to (c.onPrimaryContainer to c.primaryContainer),
                "warning" to (c.error to c.errorContainer), "error on background" to (c.error to c.background),
                "violet on surface" to (c.tertiary to c.surface), "tertiary label" to (c.onTertiary to c.tertiary)
            ).forEach { (label, pair) ->
                val r = ratio(pair.first, pair.second)
                if (r < 4.5) failures += "$name · $label ${"%.2f".format(r)}"
            }
        }
        assertTrue(failures.toString(), failures.isEmpty())
    }

    @Test fun controlsAndFocusRingMeetThree() {
        val failures = ArrayList<String>()
        for ((name, t) in themes) {
            val c = palette(t.first, t.second)
            listOf("outline on background" to (c.outline to c.background), "outline on surface" to (c.outline to c.surface),
                "focus ring on surface" to (c.tertiary to c.surface), "focus ring on background" to (c.tertiary to c.background),
                "primary fill on background" to (c.primary to c.background)).forEach { (label, p) ->
                val r = ratio(p.first, p.second)
                if (r < 3.0) failures += "$name · $label ${"%.2f".format(r)}"
            }
        }
        assertTrue(failures.toString(), failures.isEmpty())
    }

    @Test fun essentialTextPrefersSevenInHighContrast() {
        for ((name, t) in themes.filter { it.second.first }) {
            val c = palette(t.first, t.second)
            assertTrue(name, ratio(c.onBackground, c.background) >= 7.0)
            assertTrue(name, ratio(c.onSurfaceVariant, c.background) >= 7.0)
            assertTrue(name, ratio(c.primary, c.background) >= 7.0)
        }
    }
}
