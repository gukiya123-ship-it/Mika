package com.wangzan101.mika.core.learn

import kotlinx.serialization.Serializable

/**
 * 사용자가 직접 하던 조작을 녹화해 루틴으로 만든다(OpenPhoneUse의 루틴 녹화에 해당, Mika에는 teach가 있지만
 * "화면에서 직접 한 번 해 보이면 그대로 루틴이 되는" 기록 형식은 없어서 새로 둔다).
 *
 * 접근성 서비스가 사용자의 탭·입력·스크롤을 [Recorder.onAction]으로 넘겨 주면, 같은 앱 안에서 이어진
 * 조작만 모아 [RecordedRoutine]으로 끝낸다. 저장한 루틴은 `phone_run` 묶음이나 teach 단계로 그대로 쓸 수 있다.
 */
@Serializable
data class RecordedStep(
    /** tap / long_press / type / clear / scroll / back / key / launch / open_link */
    val op: String,
    /** 누른 요소의 화면 글자(있으면). */
    val target: String = "",
    /** type일 때 넣은 글자. */
    val text: String = "",
    val x: Int = 0,
    val y: Int = 0,
)

@Serializable
data class RecordedRoutine(
    val name: String,
    val app: String,
    val steps: List<RecordedStep>,
    val at: Long = 0,
) {
    /** 모델에게 보여 주는 한 줄 요약. */
    fun summary(): String = steps.joinToString(" → ") { s ->
        when (s.op) {
            "type" -> "입력: ${s.text}"
            "tap" -> "탭: ${s.target.ifBlank { "(${s.x},${s.y})" }}"
            "long_press" -> "길게: ${s.target.ifBlank { "(${s.x},${s.y})" }}"
            "scroll" -> "스크롤"
            "back" -> "뒤로"
            "launch" -> "앱 열기: ${s.target}"
            "open_link" -> "링크 열기: ${s.target}"
            else -> "${s.op}: ${s.target}"
        }
    }
}

/**
 * 지금 녹화 중인 조작들. 화면이 바뀌어 앱이 달라지면 그때까지를 한 루틴으로 끊는다.
 * 조작이 [MAX_STEPS]보다 많아지면 앞에서부터 버리지 않고 녹화를 멈춘다(중간이 빠진 루틴은 위험하다).
 */
class RoutineRecorder(private val now: () -> Long = System::currentTimeMillis) {
    private val steps = ArrayList<RecordedStep>()
    private var app: String? = null
    private var startedAt = 0L

    val recording: Boolean get() = steps.isNotEmpty()
    val size: Int get() = steps.size
    val appPackage: String? get() = app

    /** 녹화 시작(앱을 정한다). 이미 녹화 중이면 지금까지를 버리고 새로 시작한다. */
    fun start(packageName: String) {
        steps.clear()
        app = packageName
        startedAt = now()
    }

    /**
     * 조작 하나를 기록한다. 다른 앱에서 일어난 조작이면 녹화를 끝내고 false를 돌려준다
     * (호출한 쪽이 [finish]로 지금까지를 루틴으로 저장하면 된다).
     */
    fun onAction(packageName: String, step: RecordedStep): Boolean {
        val current = app ?: return false
        if (packageName != current) return false
        if (steps.size >= MAX_STEPS) return false
        if (step.op.isBlank()) return false
        steps.add(step)
        return true
    }

    /** 녹화를 끝내고 루틴을 돌려준다. 단계가 [MIN_STEPS]보다 적으면 null. */
    fun finish(name: String): RecordedRoutine? {
        val pkg = app ?: return null
        val kept = steps.toList()
        steps.clear()
        app = null
        if (kept.size < MIN_STEPS) return null
        return RecordedRoutine(name.trim().ifBlank { pkg }, pkg, kept, startedAt)
    }

    /** 녹화를 버린다. */
    fun cancel() {
        steps.clear()
        app = null
    }

    companion object {
        const val MIN_STEPS = 2
        const val MAX_STEPS = 40

        /** 두 조작 사이가 이보다 벌어지면 같은 루틴으로 보지 않는다. */
        const val IDLE_GAP_MS = 8 * 60_000L
    }
}
