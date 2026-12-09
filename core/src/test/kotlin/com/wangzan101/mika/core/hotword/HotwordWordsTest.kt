package com.wangzan101.mika.core.hotword

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HotwordWordsTest {
    @Test fun plainPhraseMatches() {
        assertTrue(HotwordWords.matches("마카야", "마카야"))
        assertTrue(HotwordWords.matches("마카야 오늘 날씨 알려줘", "마카야"))
        assertTrue(HotwordWords.matches("웬디야", "웬디야"))
    }

    @Test fun spacingAndPunctuationDoNotMatter() {
        assertTrue(HotwordWords.matches("마카 야!", "마카야"))
        assertTrue(HotwordWords.matches("헤이, 마카야.", "마카야"))
        assertTrue(HotwordWords.matches("Wendy-ya", "wendyya"))
    }

    @Test fun trailingParticleIsIgnored() {
        assertTrue(HotwordWords.matches("마카", "마카야"))
        assertTrue(HotwordWords.matches("마카야야", "마카야"))
    }

    @Test fun unrelatedSpeechDoesNotMatch() {
        assertFalse(HotwordWords.matches("오늘 날씨 어때", "마카야"))
        assertFalse(HotwordWords.matches("", "마카야"))
        assertFalse(HotwordWords.matches("마카야", ""))
    }

    @Test fun oneLetterSlipIsToleratedOnLongPhrases() {
        assertTrue(HotwordWords.matches("마카아", "마카야"))
        // 짧은 말은 엄격하게: 두 글자짜리에서 한 글자가 틀리면 다른 말이다.
        assertFalse(HotwordWords.matches("마카", "머카"))
    }

    @Test fun firstMatchPicksThePhraseHeard() {
        val phrases = listOf("마카야", "웬디야")
        assertEquals("웬디야", HotwordWords.firstMatch("어 웬디야", phrases))
        assertNull(HotwordWords.firstMatch("아무 말", phrases))
    }
}
