package com.wangzan101.mika.core.screen.visual

/**
 * 스크린샷 위에 좌표 격자를 그릴 때 쓸 격자 간격과 선 위치.
 * 그림은 축소돼 보이지만 탭은 실제 화면 픽셀을 쓰므로, 각 선은 실제 픽셀 값을 함께 적어
 * 모델이 산수 없이 위치를 읽을 수 있게 한다. PocketAgent `device/GridLines`의 방식.
 */
object GridLines {
    /** 화면 크기에 상관없이 쓸 수 있는 둥근 간격들. */
    private val STEPS = listOf(25, 50, 100, 200, 250, 500, 1000)

    /** 긴 변에 약 [target]개의 선이 생기는 가장 큰 간격. 두 축에 같은 값을 써서 칸이 정사각형이 된다. */
    fun stepFor(longSide: Int, target: Int = 12): Int =
        STEPS.firstOrNull { longSide / it <= target } ?: STEPS.last()

    /** [extent] 픽셀 길이에서 [step] 간격마다의 실제 픽셀 위치. 0은 그리지 않는다. */
    fun marks(extent: Int, step: Int): List<Int> =
        if (extent <= 0 || step <= 0) emptyList() else (step until extent step step).toList()

    /** 격자 옵션: 켜져 있으면 스크린샷에 격자를 그리고, 라벨에 실제 픽셀 값을 적는다. */
    data class Options(
        val enabled: Boolean = false,
        /** 긴 변에 그릴 선 수. 너무 많으면 그림이 지저분해진다. */
        val target: Int = 12,
        /** 십자선을 그릴지(선은 화면을 가로지르지 않고 눈금만 찍는다). */
        val crosshair: Boolean = true,
    ) {
        companion object {
            val OFF = Options()
        }
    }

    /** [width]x[height] 화면에서 그릴 세로선·가로선의 실제 픽셀 위치. */
    fun lines(width: Int, height: Int, options: Options = Options(enabled = true)): Pair<List<Int>, List<Int>> {
        if (!options.enabled) return emptyList<Int>() to emptyList()
        val step = stepFor(maxOf(width, height), options.target)
        return marks(width, step) to marks(height, step)
    }
}
