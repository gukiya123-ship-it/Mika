package com.wangzan101.mika.core.screen.uistate

/**
 * 判动作效果用的全部门槛,集中在一处。都是先定的初值,要按真机上记下的运行(动作前后的界面与结果)校准,
 * 改动时连同 ActionEffectTest、FrameDiffTest 的样例一起看。坐标都按 0–999 归一化。
 */
object EffectTuning {
    // ---- 界面结构 ----
    /** 明显变了:至少这么多处变化…… */
    const val MAJOR_MIN = 3
    /** ……且至少占元素的这个比例。 */
    const val MAJOR_SHARE = 0.10
    /** 同一个输入框换了字:前后中心相距不超过这么远。 */
    const val NEAR = 50
    /** 读回时认同一个输入框:中心相距不超过这么远。 */
    const val SAME_FIELD = 120
    /** 有信息量的元素少于这么多(自绘界面)时,大面积的画面变化也算明显变了。 */
    const val FEW_ELEMENTS = 3

    // ---- 画面(旁证;格子与阈值见 FrameTuning) ----
    /** 坐标动作看落点周围多大一块(半宽)。 */
    const val POINT_REGION = 60

    // ---- 等待 ----
    /**
     * 포트가 동작 안에서 화면을 기다리지 않았을 때, 효과를 판단하기 전에 화면이 잠잠해지기를 기다리는 상한.
     * Maka는 반응 속도를 위해 1.5초 → 1.1초로 줄였다: 실제로는 waitStable이 화면이 멈추는 즉시 돌아오므로
     * 대부분의 경우 이 값에 닿지 않고, 느린 화면에서만 짧아진 만큼 일찍 판단한다(그때는 아래 RECHECK가 보완한다).
     */
    const val SETTLE_MS = 1_100L
    /** 看起来没变时再等这么久重看一次(界面可能是异步更新的)。 */
    const val RECHECK_MS = 700L
    /** 动作前看一眼最多花的时间;来不及就只按端口的事实判。 */
    const val PROBE_MS = 1_000L
    /** 动作之后判效果最多多花的时间(等待加读界面);到了就按已有的事实下结论。 */
    const val BUDGET_MS = 2_500L
}
