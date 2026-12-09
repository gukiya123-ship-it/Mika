package com.wangzan101.mika.core.hotword

/**
 * 호출어 알아듣기: 음성 인식이 준 글에서 부르는 말이 나왔는지 본다.
 *
 * 인식 결과는 띄어쓰기·조사·받침이 매번 달라진다("마카야", "마카 야", "마카아", "헤이 마카").
 * 그래서 양쪽을 같은 방식으로 다듬어(소문자, 공백·문장부호 제거) 비교하고, 끝에 붙은 흔한 조사도 떼어 낸다.
 * 그래도 안 맞으면 글자 사이 한 칸 오차까지 인정한다(인식기가 한 글자를 흘릴 때).
 */
object HotwordWords {
    val DEFAULT_PHRASES = listOf("마카야", "웬디야")

    const val MAX_PHRASES = 6

    /** 흔한 한국어 조사·어미: 호출어 뒤에 붙어도 같은 말로 본다. */
    private val TAILS = listOf("야", "아", "이야", "님", "씨", "좀", "라고", "라구", "요")

    /** 비교용으로 다듬기: 소문자, 공백·문장부호 제거. */
    fun normalize(text: String): String = buildString {
        for (c in text.lowercase()) {
            if (c.isLetterOrDigit()) append(c)
        }
    }

    /**
     * [heard]에 [phrase]가 나왔는지. 인식 결과 어디에 있어도(앞에 다른 말이 붙어도) 맞다고 본다.
     */
    fun matches(heard: String, phrase: String): Boolean {
        val h = normalize(heard)
        val p = normalize(phrase)
        if (p.isEmpty() || h.isEmpty()) return false
        if (h.contains(p)) return true
        // 끝에 붙은 조사를 뗀 형태도 본다: "마카야" ↔ "마카"
        val bare = TAILS.firstOrNull { p.endsWith(it) && p.length > it.length }?.let { p.dropLast(it.length) } ?: p
        if (bare != p && h.contains(bare)) return true
        return near(h, p) || (bare != p && near(h, bare))
    }

    /** [phrases] 중 [heard]에 나온 것. 없으면 null. */
    fun firstMatch(heard: String, phrases: List<String>): String? = phrases.firstOrNull { matches(heard, it) }

    /** 긴 쪽 길이의 15%까지는 한 글자 차이를 봐준다(짧은 말은 엄격하게). */
    private fun near(heard: String, phrase: String): Boolean {
        val window = phrase.length
        if (window < 2) return false
        val slack = if (window >= 6) 1 else 0
        if (slack == 0) return false
        for (i in 0..(heard.length - window).coerceAtLeast(0)) {
            val part = heard.substring(i, (i + window).coerceAtMost(heard.length))
            if (part.length == window && distance(part, phrase) <= slack) return true
        }
        return false
    }

    private fun distance(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val cur = IntArray(b.length + 1)
            cur[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                cur[j + 1] = minOf(prev[j + 1] + 1, cur[j] + 1, prev[j] + cost)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
