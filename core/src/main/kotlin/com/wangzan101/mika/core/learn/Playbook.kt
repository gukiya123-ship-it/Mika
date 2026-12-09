package com.wangzan101.mika.core.learn

import kotlinx.serialization.Serializable

/**
 * 앱별 플레이북: 그 앱에서 해 본 작업의 순서와 요령을 앱 단위로 모아 둔 것.
 * FastPath가 "이 작업과 비슷한 경로"를 찾는 반면, 플레이북은 "이 앱에서 흔히 하는 일"을
 * 새 작업의 안내로 먼저 보여 준다(PocketAgent `assets/playbooks`의 방식).
 */
@Serializable
data class Playbook(
    val app: String,
    /** 앱을 부르는 이름(화면에 보이는 이름). */
    val label: String = "",
    /** 이 앱에서 성공한 작업들의 기록. */
    val steps: List<PlaybookStep> = emptyList(),
) {
    @Serializable
    data class PlaybookStep(
        /** 사용자가 맡긴 일 한 줄. */
        val task: String,
        /** 그 일을 끝낸 단계들. */
        val steps: List<String>,
        val at: Long = 0,
    )
}

object Playbooks {
    const val MAX_STEPS_PER_APP = 12
    const val MAX_STEPS_KEPT = 10

    /** [book]에 성공한 작업 하나를 더한다. 같은 작업 문장은 최신 것으로 바꾼다. */
    fun remember(book: Playbook, task: String, steps: List<String>, at: Long): Playbook {
        val kept = if (steps.size > MAX_STEPS_KEPT) steps.take(MAX_STEPS_KEPT) else steps
        val step = Playbook.PlaybookStep(task.trim(), kept, at)
        val rest = book.steps.filter { it.task != step.task }
        return book.copy(steps = (listOf(step) + rest).take(MAX_STEPS_PER_APP))
    }

    /** 새 작업 [task]에 참고할 만한 기록: 단어를 공유하는 것부터, 최근 것 우선. */
    fun relevant(book: Playbook, task: String, limit: Int = 2): List<Playbook.PlaybookStep> {
        val words = task.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }.toSet()
        if (words.isEmpty()) return book.steps.take(limit)
        return book.steps
            .map { it to it.task.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).count { w -> w in words } }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Playbook.PlaybookStep, Int>> { it.second }.thenByDescending { it.first.at })
            .take(limit)
            .map { it.first }
    }

    /** 모델에게 보여 줄 플레이북 안내문. 참고할 기록이 없으면 null. */
    fun note(book: Playbook, task: String): String? {
        val hits = relevant(book, task)
        if (hits.isEmpty()) return null
        return buildString {
            append("[플레이북 · ").append(book.label.ifBlank { book.app }).append("] 이 앱에서 해 본 일이에요. ")
            append("화면이 다르면 무시하고 직접 확인하세요.")
            hits.forEach { h ->
                append("\n- ").append(h.task).append(": ").append(h.steps.joinToString(" → "))
            }
        }
    }
}
