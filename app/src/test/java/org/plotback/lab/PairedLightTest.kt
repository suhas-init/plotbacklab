package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.duo.*

class PairedLightTest {
    private var aTime = 12000L
    private var bTime = 100L
    private val toA = mutableListOf<String>()
    private val toB = mutableListOf<String>()
    private val a = PairedLight(false, { aTime }, toB::add)
    private val b = PairedLight(true, { bTime }, toA::add)
    private fun start() {
        b.invite()
        a.receive(toA.last())
        a.capture()
        b.receive(toB.last())
    }

    @Test fun separateClocksStaleAndDuplicatePackets() {
        start()
        b.sensor(700.0, bTime-1)
        assertEquals(LightPhase.SAMPLE,b.phase)
        b.sensor(400.0,bTime)
        val first = toA.last()
        a.receive(first)
        a.sensor(100.0,aTime)
        aTime+=5000
        bTime+=5000
        a.capture()
        b.receive(toB.last())
        a.receive(first)
        a.sensor(105.0,aTime)
        assertNull(a.result)
        b.sensor(200.0,bTime)
        a.receive(toA.last())
        assertEquals(5.0,a.result!!.roomPercent!!,.001)
        assertEquals(-50.0,a.result!!.experimentalPercent!!,.001)
        a.receive(toA.last())
        assertEquals(LightPhase.DONE,a.phase)
    }

    @Test fun zeroIsNotAPercentageAndTimeoutIsNotData() {
        assertNull(LightComparison(LuxPair(0.0,5.0), LuxPair(4.0,5.0)).roomPercent)
        start()
        a.receive("L1 abcd1234-aaa VALUE 1 23")
        a.sensor(2.0,aTime)
        assertEquals(LightPhase.SAMPLE,a.phase)
        aTime += 5001
        a.tick()
        assertEquals(LightPhase.FAILED,a.phase)
        b.receive(toB.last())
        assertFalse(b.active)
        assertNull(a.result)
    }

    @Test fun graphRoundTripPreservesSourceAndMissing() {
        val g = SheetGraph(listOf("1,1O"),listOf("1,10"),"OCR","t","h",
            listOf(Observation(1.0,10.0),Observation(2.0,null)))
        val doc = InvestigationDoc.fromGraph(g, "sample")
        val copy = InvestigationDoc.fromJson(doc.toJson())!!
        assertEquals(g,SheetGraph.decode(copy.graphData!!))
        assertTrue(investigationCsv(copy).contains("1,1O"))
        assertNull(copy.readings.last().entry)
    }
}
