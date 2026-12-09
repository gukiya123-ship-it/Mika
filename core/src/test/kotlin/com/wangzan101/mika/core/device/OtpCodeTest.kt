package com.wangzan101.mika.core.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpCodeTest {
    @Test fun findsAuthCode() {
        assertEquals("482913", OtpCode.extract("[카카오] 인증번호 482913을 입력해 주세요.")?.code)
        assertEquals("1234", OtpCode.extract("인증코드: 1234")?.code)
    }

    @Test fun findsPaymentApprovalCode() {
        val found = OtpCode.extract("[국민카드] 승인번호 559120 결제금액 12,000원")
        assertEquals("559120", found?.code)
        assertEquals(OtpCode.Kind.Payment, found?.kind)
    }

    @Test fun skipsAds() {
        assertNull(OtpCode.extract("(광고) 이벤트 쿠폰 1000원 할인"))
        assertNull(OtpCode.extract("[광고] 인증하면 5000원"))
    }

    @Test fun needsAuthContext() {
        assertNull(OtpCode.extract("택배가 도착했습니다 2026"))
        assertNull(OtpCode.extract(""))
    }

    @Test fun ignoresZeroOnlyPlaceholder() {
        assertNull(OtpCode.extract("인증번호 000000"))
    }

    @Test fun looksLikeOtpMatchesExtract() {
        assertTrue(OtpCode.looksLikeOtp("인증번호 991122"))
        assertFalse(OtpCode.looksLikeOtp("안녕하세요"))
    }
}
