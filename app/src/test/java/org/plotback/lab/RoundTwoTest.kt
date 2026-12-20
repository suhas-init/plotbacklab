package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.SubmissionGate.Result.*

class RoundTwoTest {
    @Test fun submissionNeedsTwoSpecificConsecutiveReviewCommands() {
        val gate = SubmissionGate()
        assertEquals(OTHER, gate.consume("submit exam", null))
        assertEquals(OTHER, gate.consume("my answer is submit exam", "a"))
        for (word in listOf("yes", "cancel", "option one", "confirm")) {
            assertEquals(REQUEST, gate.consume("submit exam", "a"))
            assertEquals(CANCEL, gate.consume(word, "a"))
        }
        gate.consume("submit exam", "a")
        assertEquals(CANCEL, gate.consume("confirm submission", "b"))
        gate.consume("submit exam", "a")
        gate.reset()
        assertEquals(OTHER, gate.consume("confirm submission", "a"))
        assertEquals(REQUEST, gate.consume("परीक्षा जमा करें", "a"))
        assertEquals(ACCEPT, gate.consume("जमा करने की पुष्टि करें", "a"))
        assertEquals(OTHER, gate.consume("confirm submission", "a"))
    }

    @Test fun decimalsFractionsAndUnits() {
        assertEquals("minus 0 point 0 5 centimetres, 1 over 2 seconds, 45 degrees",
            spokenQuantities("-0.05 cm, 1/2 s, 45°", false))
        assertEquals("0 लक्स, 12 दशमलव 5 प्रतिशत, 440 हर्ट्ज़",
            spokenQuantities("0 lux, 12.5%, 440 Hz", true))
        assertEquals("2 cm/s", spokenQuantities("2 cm/s", false))
    }
}
