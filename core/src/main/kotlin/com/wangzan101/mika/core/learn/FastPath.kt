package com.wangzan101.mika.core.learn

import kotlinx.serialization.Serializable

/**
 * 한 앱에서 이미 성공한 작업 경로: 성공한 작업의 단계를 앱이 보여 주는 말투("탭: 검색") 그대로 적어 둔다.
 * 같은 앱에서 나중에 비슷한 작업이 오면 일치하는 경로를 미리 만든 묶음(batch)으로 제안해서,
 * 모델이 같은 화면을 한 단계씩 다시 탐색하지 않고 한 번에 보낼 수 있게 한다(호출 수·입력·시간이 줄어든다).
 *
 * 기계적인 단계만 남긴다([reusable]): 결제·송금·발송·삭제·예약·로그인 같은 단계가 있는 경로는 저장하지 않아,
 * 빠른 경로가 사용자의 돈을 쓰는 일을 되풀이할 수 없다. OpenPhoneUse `agent/FastPath`의 방식.
 */
@Serializable
data class FastRoute(
    val app: String,
    val steps: List<String>,
    val uses: Int = 1,
    val at: Long = 0,
)

object FastPath {
    /** 앱마다 보관하는 경로 수. */
    const val MAX_ROUTES_PER_APP = 6

    /** 경로 하나에 보관하는 단계 수: 더 길면 지름길이 아니다. */
    const val MAX_STEPS = 8

    /** 이보다 짧은 경로는 남길 가치가 없다. */
    const val MIN_STEPS = 2

    /** 다시 실행하면 위험한 단계를 알아보는 말들(한국어·영어). */
    private val RISKY = listOf(
        "결제", "구매", "송금", "이체", "전송", "삭제", "예약", "주문", "취소", "해지", "로그인", "비밀번호", "인증",
        "pay", "buy", "order", "send", "delete", "book", "cancel", "sign in", "log in", "password",
    )

    /** 화면만 움직이는 단계. 그 밖의 단계가 섞이면 경로를 끝낸다(모델이 스스로 판단할 일). */
    private val MECHANICAL = listOf(
        "탭", "tap", "길게", "long", "입력", "type", "스크롤", "scroll", "뒤로", "back", "엔터", "enter", "열기", "open",
    )

    /** 경로로 남길 만한 단계인지: 기계적이고, 돈을 쓰거나 무언가를 바꾸지 않는 단계. */
    fun reusable(step: String): Boolean {
        val t = step.lowercase()
        if (RISKY.any { it in t }) return false
        return MECHANICAL.any { it in t }
    }

    /** 성공한 작업의 [steps]에서 남길 경로. 남길 게 없으면 null. */
    fun route(app: String, steps: List<String>, at: Long): FastRoute? {
        val kept = ArrayList<String>()
        for (step in steps) {
            if (!reusable(step)) return null
            kept.add(step)
            if (kept.size == MAX_STEPS) break
        }
        if (kept.size < MIN_STEPS) return null
        return FastRoute(app, kept, 1, at)
    }

    /** [routes]에 [route]를 더한다: 같은 단계 순서는 같은 경로로 보고 uses를 올린다. */
    fun keep(routes: List<FastRoute>, route: FastRoute): List<FastRoute> {
        val same = routes.firstOrNull { it.steps == route.steps }
        val merged = if (same != null) route.copy(uses = same.uses + 1) else route
        return (listOf(merged) + routes.filter { it.steps != route.steps })
            .sortedByDescending { it.uses }
            .take(MAX_ROUTES_PER_APP)
    }

    /** [task]와 가장 잘 맞는 저장 경로: 단어를 가장 많이 공유하는 것, 같으면 더 많이 쓴 것. 없으면 null. */
    fun best(routes: List<FastRoute>, task: String, app: String? = null): FastRoute? {
        val terms = words(task)
        if (terms.isEmpty()) return null
        val pool = if (app == null) routes else routes.filter { it.app == app }
        val scored = pool.map { r -> r to words(r.steps.joinToString(" ")).count { it in terms } }
        val hit = scored.filter { it.second > 0 }
            .maxWithOrNull(compareBy<Pair<FastRoute, Int>> { it.second }.thenBy { it.first.uses })
        return hit?.first
    }

    /** 모델에게 [route]를 제안하는 안내문. 너무 짧으면 null. */
    fun note(route: FastRoute): String? {
        if (route.steps.size < MIN_STEPS) return null
        return buildString {
            append("[빠른 경로 · ").append(route.app).append("] 이 앱에서 전에 이 순서로 작업이 끝났어요(")
            append(route.uses).append("회). 지금 화면이 같으면 하나씩 누르지 말고 이 단계들을 batch 하나로 보내세요. ")
            append("화면이 다르면 무시하세요.\n- ")
            append(route.steps.joinToString(" → "))
        }
    }

    private fun words(text: String): Set<String> {
        val out = HashSet<String>()
        for (w in text.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))) {
            if (w.length >= 2) out.add(w)
        }
        return out
    }
}
