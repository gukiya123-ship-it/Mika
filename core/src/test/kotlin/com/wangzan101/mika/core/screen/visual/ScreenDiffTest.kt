package com.wangzan101.mika.core.screen.visual

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenDiffTest {
    private fun screen(vararg lines: String) =
        "<screen_data app=\"com.example\">\n" + lines.joinToString("\n") + "\n</screen_data>"

    @Test fun firstScreenIsNotShortened() {
        assertNull(ScreenDiff.shorten(null, screen("[a1] hello")))
    }

    @Test fun repeatedPlainLinesAreCountedButActionsStay() {
        val before = screen(
            "[a1] Title", "[a2] Same text here", "[a3] Same text here", "[a4] Same text here",
            "[a5] Button clickable", "[a6] Another identical line", "[a7] Another identical line",
        )
        val now = screen(
            "[b1] Title", "[b2] Same text here", "[b3] Same text here", "[b4] Same text here",
            "[b5] Button clickable", "[b6] Another identical line", "[b7] Another identical line",
        )
        val out = ScreenDiff.shorten(before, now, minSaving = 0.1)
        assertNotNull(out)
        assertTrue(out!!.contains("[b5] Button clickable"))
        assertTrue(out.contains("diff=\"true\""))
    }

    @Test fun differentAppIsShownWhole() {
        val before = screen("[a1] one")
        val now = "<screen_data app=\"com.other\">\n[b1] one\n</screen_data>"
        assertNull(ScreenDiff.shorten(before, now))
    }

    @Test fun unparsableTextIsShownWhole() {
        assertNull(ScreenDiff.shorten("plain text", "plain text"))
    }
}
