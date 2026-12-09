package com.wangzan101.mika.core.device

/**
 * 문자에서 인증번호만 뽑는다: AI를 부르지 않고 기기 안에서 끝나는 일이라, 원탭으로 바로 보여 줄 수 있다.
 * (PocketAgent의 "Latest OTP" 로컬 카드와 같은 목적)
 *
 * 숫자 4~8자리 가운데 인증·확인 문맥이 있는 것을 고른다. 광고·이벤트 문자는 인증 문맥이 없어 걸러진다.
 * 문자 원문은 저장하지 않고, 뽑은 번호와 보낸 사람만 카드에 쓴다.
 */
object OtpCode {
    data class Found(
        val code: String,
        /** 인증번호를 뽑은 근거가 된 문맥(문자 종류를 알아보는 데 쓴다). */
        val kind: Kind,
    )

    enum class Kind { Auth, Payment, Login, Delivery, Other }

    private val CONTEXT = listOf(
        "인증" to Kind.Auth,
        "인증번호" to Kind.Auth,
        "인증코드" to Kind.Auth,
        "verification" to Kind.Auth,
        "code" to Kind.Auth,
        "otp" to Kind.Auth,
        "승인" to Kind.Payment,
        "결제" to Kind.Payment,
        "입금" to Kind.Payment,
        "이체" to Kind.Payment,
        "로그인" to Kind.Login,
        "login" to Kind.Login,
        "배송" to Kind.Delivery,
        "운송장" to Kind.Delivery,
    )

    /** 광고로 보이는 문자는 인증번호 후보에서 뺀다. */
    private val ADS = listOf("광고", "(광고)", "수신거부", "무료수신거부", "이벤트", "할인", "쿠폰", "당첨")

    private val NUMBERS = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    /** 인증번호처럼 보이는 숫자들(등장 순서). */
    fun candidates(text: String): List<String> = NUMBERS.findAll(text).map { it.groupValues[1] }
        .filter { it.any { c -> c != '0' } } // 000000 같은 자리표시자는 뺀다
        .toList()

    /** 문자에서 인증번호를 뽑는다. 없으면 null. */
    fun extract(text: String): Found? {
        if (text.isBlank()) return null
        val lower = text.lowercase()
        if (ADS.any { it in lower }) return null
        val kind = CONTEXT.firstOrNull { (word, _) -> word in lower }?.second ?: return null
        val code = candidates(text).firstOrNull() ?: return null
        return Found(code, kind)
    }

    /** 인증번호가 있을 만한 문자인지(카드에 띄울지 정할 때). */
    fun looksLikeOtp(text: String): Boolean = extract(text) != null
}
