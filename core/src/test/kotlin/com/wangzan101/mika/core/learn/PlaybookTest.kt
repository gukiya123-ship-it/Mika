package com.wangzan101.mika.core.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybookTest {
    private val book = Playbook("com.coupang", "쿠팡")

    @Test fun remembersAndReplacesSameTask() {
        var b = Playbooks.remember(book, "우유 사기", listOf("탭: 검색", "입력: 우유"), 1L)
        b = Playbooks.remember(b, "우유 사기", listOf("탭: 검색", "탭: 장바구니"), 2L)
        assertEquals(1, b.steps.size)
        assertEquals(listOf("탭: 검색", "탭: 장바구니"), b.steps.first().steps)
    }

    @Test fun relevantPicksMatchingTask() {
        var b = Playbooks.remember(book, "우유 사기", listOf("탭: 검색", "입력: 우유"), 1L)
        b = Playbooks.remember(b, "반품 신청", listOf("탭: 주문", "탭: 반품"), 2L)
        assertEquals("반품 신청", Playbooks.relevant(b, "반품 어떻게 해").first().task)
    }

    @Test fun noteNeedsHistory() {
        assertNull(Playbooks.note(book, "아무거나"))
        val b = Playbooks.remember(book, "우유 사기", listOf("탭: 검색"), 1L)
        assertNotNull(Playbooks.note(b, "우유 사기"))
    }
}
