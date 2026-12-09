package com.wangzan101.mika.core.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineRecorderTest {
    @Test fun recordsStepsInOneApp() {
        val r = RoutineRecorder { 100L }
        r.start("com.bank")
        assertTrue(r.onAction("com.bank", RecordedStep("tap", "송금")))
        assertTrue(r.onAction("com.bank", RecordedStep("type", "10000")))
        val routine = r.finish("송금 루틴")
        assertEquals("송금 루틴", routine?.name)
        assertEquals(2, routine?.steps?.size)
        assertTrue(routine!!.summary().contains("탭: 송금"))
    }

    @Test fun anotherAppEndsRecording() {
        val r = RoutineRecorder()
        r.start("com.a")
        r.onAction("com.a", RecordedStep("tap", "x"))
        assertFalse(r.onAction("com.b", RecordedStep("tap", "y")))
    }

    @Test fun tooShortIsNotARoutine() {
        val r = RoutineRecorder()
        r.start("com.a")
        r.onAction("com.a", RecordedStep("tap", "x"))
        assertNull(r.finish("one"))
    }

    @Test fun cancelThrowsAway() {
        val r = RoutineRecorder()
        r.start("com.a")
        r.onAction("com.a", RecordedStep("tap", "x"))
        r.cancel()
        assertNull(r.finish("x"))
        assertFalse(r.recording)
    }
}
