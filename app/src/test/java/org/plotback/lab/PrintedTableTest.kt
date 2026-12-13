package org.plotback.lab

import org.junit.Assert.*
import org.junit.Test
import org.plotback.lab.domain.*

internal fun teacherPage(vararg rows: String): PrintedPage {
    val source = if (rows.isEmpty()) arrayOf("June 90 mm", "July 45 mm", "August 65 mm") else rows
    return PrintedPage(800, 800, 90, source.mapIndexed { i, text ->
        PrintedLine(text, 90, 100 + 145 * i, 600, 160 + 145 * i)
    })
}

internal fun CameraSession.captureFixture(page: PrintedPage = teacherPage()) {
    start()
    receive(session, page)
}

class PrintedTableTest {
    @Test fun caseOrderAndZeroArePreserved() {
        val page = teacherPage(" AuGuSt 9999 MM ", "JULY    0045   mm", "June\t0 mm")
        assertEquals(RainSource(0, 45, 9999, true), checkTable(page).candidate)
    }

    @Test fun noGuessingDigitsUnitsOrMissingRows() {
        for (bad in listOf("June 10000 mm", "June -2 mm", "June 1.5 mm", "June 1,5 mm",
            "June 90 80 mm", "June 9 0 mm", "June 9O mm", "June ?0 mm", "June mm", "June 90",
            "June 90 m", "June 90 cm", "July 90 mm", "June 90 mm total", "June\n90 mm", "june90mm")) {
            assertNull(bad, checkTable(teacherPage(bad, "July 45 mm", "August 65 mm")).candidate)
        }
        assertNull(checkTable(teacherPage("June 90 mm", "August 65 mm")).candidate)
        assertNull(checkTable(teacherPage("Table", "June 90 mm", "July 45 mm", "August 65 mm")).candidate)
        assertNull(checkTable(teacherPage().copy(lines = emptyList())).candidate)
    }

    @Test fun offFrameSmallSlantedAndAmbiguousTextRejected() {
        val page = teacherPage()
        val first = page.lines.first()
        fun change(line: PrintedLine) = checkTable(page.copy(lines = listOf(line) + page.lines.drop(1)))
        assertTrue(change(first.copy(top = 4)).guidance.contains("top edge"))
        for (bad in listOf(first.copy(left = -1), first.copy(right = 800), first.copy(bottom = 810),
            first.copy(bottom = 109), first.copy(angle = 19f), first.copy(left = 400),
            first.copy(largestGap = 220), first.copy(bottom = 300), first.copy(top = 200))) {
            assertNull(change(bad).candidate)
        }
    }

    @Test fun secondFreshCaptureAndExplicitReplacementOnly() {
        val model = LabModel()
        model.navigate(LabPage.DATA)
        model.startData(RainSource.example)
        model.editRain(0, false)
        model.rainDraft.text = "17"
        model.scanTable()
        val cam = model.camera
        cam.start()
        val stale = cam.session
        cam.suspendCapture()
        cam.start()
        cam.receive(stale, teacherPage())
        assertNull(cam.candidate)
        val token = cam.session
        cam.receive(token, teacherPage())
        cam.receive(token, teacherPage())
        assertNull(cam.confirmedView)
        cam.captureFixture(teacherPage("June 9 mm", "July 45 mm", "August 65 mm"))
        assertTrue(cam.status.contains("disagree"))
        assertNull(cam.confirmedView)
        cam.captureFixture(teacherPage("July 45 mm", "June 90 MM", "August 65 mm"))
        assertEquals(90, cam.confirmedView!!.source.june)
        assertEquals(45, model.rain.source.june)
        assertEquals("17", model.rainDraft.text)
        model.back()
        assertEquals(LabPage.DATA, model.page)
        assertEquals("17", model.rainDraft.text)
        assertNull(cam.candidate)
        assertNull(cam.confirmedView)
    }

    @Test fun changedWinnerDroppedZeroAndFrozenReview() {
        val source = checkTable(teacherPage()).candidate!!
        val entered = RainLesson(source, RainStage.PLOT).save(90).copy(selected = 1).save(45)
            .copy(selected = 2).save(65).copy(selected = 0)
        val edited = entered.save(9)
        assertEquals(2, edited.points.indexOf(edited.points.max()))
        assertEquals(90, edited.rows[0].mm)
        assertTrue(edited.series().let { it.compare(it.marks.first()) }.contains("81 millimetres lower"))
        val restored = edited.undo()
        assertEquals(entered.series().frequencies, restored.series().frequencies)
        val locked = restored.copy(stage = RainStage.QUESTION, choice = 0).lock()
        assertTrue(locked.reveal().solution().contains("June has the highest"))
        val next = RainLesson(RainSource.example)
        assertNotEquals(next.source, locked.attempts.single().source)
        assertEquals(source, locked.attempts.single().source)
    }

    @Test fun tiesNeverSelectAnArbitraryMonth() {
        val source = checkTable(teacherPage("June 65 mm", "July 0 mm", "August 65 mm")).candidate!!
        val solved = RainLesson(source, RainStage.PLOT).save(65).copy(selected = 1).save(0)
            .copy(selected = 2).save(65).copy(stage = RainStage.QUESTION, choice = TIE).lock().reveal()
        assertTrue(solved.solution().contains("Your choice matches"))
        assertTrue(solved.solution().contains("June and August"))
        assertFalse(solved.solution().contains("June has the highest"))
    }

    @Test fun trackerInterruptionKeepsTheChosenModeAndRejectsResults() {
        val model = LabModel()
        model.navigate(LabPage.CAMERA)
        model.camera.goal = 3
        model.camera.start()
        model.interrupt()
        assertFalse(model.camera.active)
        assertTrue(model.readback().contains("zero with 3 swings"))
        model.camera.start()
        assertEquals(3, model.camera.goal)
        assertTrue(model.camera.completed.isEmpty())
    }

    @Test fun pausedPracticeRetainsConfirmedCountAndDropsLateFrames() {
        val model = LabModel()
        model.navigate(LabPage.CAMERA)
        val camera = model.camera
        camera.chooseMotionMode(true)
        camera.start()
        val token = camera.session
        camera.recordMotion(token, Tracking(periods = listOf(1.4), running = true))
        model.interrupt()
        assertEquals(1, camera.practice.periods.size)
        assertFalse(camera.practice.running)
        assertTrue(camera.completed.isEmpty())
        camera.recordMotion(token, Tracking(periods = List(10) { 1.4 }))
        assertEquals(1, camera.practice.periods.size)
        assertTrue(camera.completed.isEmpty())
        camera.start()
        assertEquals(1, camera.practice.periods.size)
    }
}
