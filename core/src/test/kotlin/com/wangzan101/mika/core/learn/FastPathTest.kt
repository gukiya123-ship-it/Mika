package com.wangzan101.mika.core.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FastPathTest {
    @Test fun mechanicalStepsAreReusable() {
        assertTrue(FastPath.reusable("탭: 검색"))
        assertTrue(FastPath.reusable("입력: 강남역"))
        assertTrue(FastPath.reusable("scroll down"))
    }

    @Test fun spendingStepsAreNotReusable() {
        assertFalse(FastPath.reusable("결제하기"))
        assertFalse(FastPath.reusable("송금 3만원"))
        assertFalse(FastPath.reusable("delete note"))
    }

    @Test fun routeNeedsTwoSafeSteps() {
        assertNull(FastPath.route("com.a", listOf("탭: 검색"), 1L))
        assertNull(FastPath.route("com.a", listOf("탭: 검색", "결제"), 1L))
        val r = FastPath.route("com.a", listOf("탭: 검색", "입력: 강남역", "탭: 결과"), 1L)
        assertNotNull(r)
        assertEquals(3, r!!.steps.size)
    }

    @Test fun keepMergesSameRouteAndRanksByUse() {
        val r = FastPath.route("com.a", listOf("탭: 검색", "입력: x"), 1L)!!
        val other = FastPath.route("com.a", listOf("탭: 지도", "탭: 길찾기"), 2L)!!
        var list = FastPath.keep(emptyList(), r)
        list = FastPath.keep(list, other)
        list = FastPath.keep(list, r)
        assertEquals(2, list.size)
        assertEquals(2, list.first { it.steps == r.steps }.uses)
        assertEquals(r.steps, list.first().steps)
    }

    @Test fun bestPicksRouteSharingWords() {
        val search = FastPath.route("com.a", listOf("탭: 검색", "입력: 강남 맛집"), 1L)!!
        val map = FastPath.route("com.a", listOf("탭: 지도", "탭: 길찾기"), 2L)!!
        assertEquals(search, FastPath.best(listOf(search, map), "강남 맛집 찾아줘"))
        assertNull(FastPath.best(listOf(search, map), "날씨"))
    }

    @Test fun noteShowsSteps() {
        val r = FastPath.route("com.a", listOf("탭: 검색", "입력: 강남"), 1L)!!
        val note = FastPath.note(r)!!
        assertTrue(note.contains("빠른 경로"))
        assertTrue(note.contains("탭: 검색 → 입력: 강남"))
    }
}
