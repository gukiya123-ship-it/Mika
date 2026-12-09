package com.wangzan101.mika.core.screen.visual

/**
 * 모델이 이미 거의 본 화면을 더 짧게 보여 주는 경량 모드(PocketAgent `device/ScreenDiff` 방식).
 * 모델이 누를 수 있는 요소(clickable·editable·scrollable)는 언제나 새 id와 함께 그대로 나간다.
 * 지난 화면과 똑같은 보통 글줄만 개수로 줄인다. id가 최신 화면에만 속한다는 규칙은 그대로다.
 */
object ScreenDiff {
    private val ID = Regex("""\[[a-z]\d+]""")
    private val ACTIONABLE = listOf("clickable", "editable", "scrollable", "탭 가능", "편집 가능", "스크롤 가능")

    /**
     * 줄인 화면. 줄일 값이 없으면(다른 화면이거나 절감이 [minSaving] 미만) null을 돌려주어 원문을 보내게 한다.
     * [previous]가 null이면(첫 화면) null.
     */
    fun shorten(previous: String?, current: String, minSaving: Double = 0.25): String? {
        if (previous == null) return null
        val before = parse(previous) ?: return null
        val now = parse(current) ?: return null
        if (before.header != now.header) return null
        val seen = HashMap<String, Int>()
        before.lines.forEach { seen.merge(key(it), 1, Int::plus) }

        val out = StringBuilder()
        var omitted = 0
        fun flush() {
            if (omitted > 0) out.append("… 같은 글줄 ").append(omitted).append("개 생략\n")
            omitted = 0
        }
        for (line in now.lines) {
            val k = key(line)
            val left = seen[k] ?: 0
            if (!actionable(line) && left > 0) {
                seen[k] = left - 1
                omitted++
            } else {
                flush()
                if (left > 0) seen[k] = left - 1
                out.append(line).append('\n')
            }
        }
        flush()
        val body = out.toString()
        val shortened = now.header.replaceFirst(">", " diff=\"true\">") + "\n" + body + "</screen_data>"
        return if (shortened.length <= current.length * (1 - minSaving)) shortened else null
    }

    private class Parsed(val header: String, val lines: List<String>)

    private fun parse(text: String): Parsed? {
        val lines = text.split('\n').filter { it.isNotEmpty() }
        if (lines.size < 2) return null
        if (!lines.first().trimStart().startsWith("<screen_data")) return null
        if (!lines.last().trimEnd().endsWith("</screen_data>")) return null
        if (lines.any { it.startsWith("[truncated") }) return null
        return Parsed(lines.first(), lines.subList(1, lines.size - 1))
    }

    /** id를 지워 같은 요소가 화면이 바뀌어도 같은 줄로 맞춰지게 한다. 들여쓰기는 트리 모양이라 남긴다. */
    private fun key(line: String): String = ID.replaceFirst(line, "[")

    private fun actionable(line: String): Boolean = ACTIONABLE.any { it in line }
}
