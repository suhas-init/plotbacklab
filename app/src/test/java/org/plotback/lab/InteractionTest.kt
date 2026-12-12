package org.plotback.lab

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*
import kotlin.math.abs

class InteractionTest {
    @Test fun explicitIntegerAndDecimalRules() {
        assertEquals(0, millimetres("0"))
        assertEquals(9999, millimetres(" 9999 "))
        for (bad in listOf("", "  ", "+1", "1.4", "1e2", "1 2", "-1", "10000", "09".repeat(500)))
            assertNull(millimetres(bad))
        assertEquals(12.35, coordinate(" 12,35 ")!!, 0.0)
        assertEquals(-.02, coordinate("-.02")!!, 0.0)
        for (bad in listOf("", ".", "1,2,3", "1e6", "NaN", "+", "9007199254740993", "10".repeat(500)))
            assertNull(coordinate(bad))
        val entry = RainLesson(stage = RainStage.PLOT).save(0)
        assertSame(entry, entry.save(0))
    }

    @Test fun staleTimersAndRapidTapsCannotAppendSamples() {
        val book = SensorNotebook(Quantity.LIGHT)
        book.active = true
        assertFalse(book.save(Double.NaN, 0))
        assertTrue(book.save(0.0, 1))
        assertFalse(book.save(15.0, 400))
        book.prediction = "Higher"
        book.startTimer()
        val first = book.timer!!
        book.deactivate()
        assertNull(book.timer)
        book.active = true
        book.startTimer()
        val second = book.timer!!
        assertFalse(book.finishTimer(first, 100.0, 3000))
        assertTrue(book.finishTimer(second, 100.0, 4000))
        assertFalse(book.finishTimer(second, 100.0, 4001))
        assertFalse(book.save(1.0, 4002))
        repeat(10) { assertTrue(book.save(100.0, 5000L + it * 1000)) }
        assertFalse(book.save(0.0, 17000))
        val old = book.selected
        book.undo()
        assertTrue(book.save(10.0, 18000))
        assertNotEquals(old, book.selected)
        assertTrue(difference(1.001, 1.004, "lux").contains("No change"))
    }

    @Test fun speechSplitsAtBoundariesWithoutBreakingCharacters() {
        val chunks = speechChunks("First. Second one. Third one.", 11)
        assertEquals(listOf("First.", "Second one.", "Third one."), chunks)
        val input = "aa🌙".repeat(30)
        val split = speechChunks(input, 7)
        assertEquals(input, split.joinToString(""))
        assertTrue(split.all { it.length <= 7 && !it.last().isHighSurrogate() })
        assertTrue(speechChunks("", 10).isEmpty())
    }

    @Test fun waveformHasGapsAndMatchesPointPlayback() {
        val frequencies = listOf(478.5, 594.0, 544.5)
        val all = toneSamples(frequencies)
        val n = sampleRate / 2
        assertArrayEquals(toneSamples(listOf(frequencies[1])), all.copyOfRange(n, 2 * n))
        assertTrue(all.copyOfRange(n * 4 / 5, n).all { it == 0.toShort() })
        assertTrue(all.maxOf { abs(it.toInt()) } in 6900..7000)
        assertEquals(all.size * 2, toneSamples(frequencies, true).size)
        assertThrows(IllegalArgumentException::class.java) { toneSamples(listOf(Double.POSITIVE_INFINITY)) }
    }

    @Test fun essentialMarksTextAndSelectionHaveContrast() {
        fun contrast(a: Color, b: Color): Float {
            val first = a.luminance() + .05f
            val last = b.luminance() + .05f
            return maxOf(first, last) / minOf(first, last)
        }
        for (night in listOf(false, true)) for (enhanced in listOf(false, true)) {
            val c = palette(enhanced, night)
            for (paper in listOf(c.background, c.surface)) {
                for (text in listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.error, c.tertiary))
                    assertTrue(contrast(text, paper) >= 4.5f)
                assertTrue(contrast(c.outline, paper) >= 3f)
                if (enhanced) assertTrue(contrast(c.onSurfaceVariant, paper) >= 7f)
                assertTrue(contrast(c.onSurface, c.primary.copy(alpha = .22f).compositeOver(paper)) >= 4.5f)
            }
            assertTrue(contrast(c.onPrimary, c.primary) >= 4.5f)
            assertTrue(contrast(c.onSurfaceVariant, c.surfaceVariant) >= 4.5f)
        }
    }
}
