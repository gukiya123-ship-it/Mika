package com.wangzan101.mika.core.cap.phone

import com.wangzan101.mika.core.prompt.Prompts
import com.wangzan101.mika.core.tool.ArgError
import com.wangzan101.mika.core.tool.Args
import com.wangzan101.mika.core.tool.Entry
import com.wangzan101.mika.core.tool.Risk
import com.wangzan101.mika.core.tool.ToolContext
import com.wangzan101.mika.core.tool.ToolDef
import com.wangzan101.mika.core.tool.ToolExecution
import com.wangzan101.mika.core.tool.Verb
import com.wangzan101.mika.core.tool.str
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * 클립보드 읽기/쓰기: 화면을 보지 않고도 지금 복사된 글(인증번호, 주소, 문장)을 가져오거나,
 * 모델이 만든 글을 클립보드에 넣어 다른 앱에 붙여 넣게 한다(pinky의 클립보드 툴에 해당).
 * 글자는 기기 밖으로 나가지 않고, 읽은 내용은 결과에만 담긴다.
 */
internal object ClipboardRead : PhoneTool {
    override val verb = Verb.ClipboardRead
    override val label = "클립보드 읽기"
    override val risk = Risk.Read
    override val entry = Entry.Alone
    override val logged = true
    override val def = ToolDef("clipboard_read", Prompts.tool("clipboard_read"), mapOf(
        "max" to str("Longest text to return, in characters (default 2000)."),
    ))

    override suspend fun execute(a: Args, ctx: ToolContext): ToolExecution {
        val max = a.int("max", 1, 20000) ?: 2000
        val text = ctx.phone.screen.clipboardRead()
            ?: return ToolExecution(buildJsonObject {
                put("ok", false)
                put("error", "clipboard_unavailable")
                put("message", "이 기기에서는 클립보드를 읽을 수 없어요. 화면에서 직접 확인하세요.")
            })
        val cut = if (text.length > max) text.substring(0, max) else text
        return ToolExecution(buildJsonObject {
            put("ok", true)
            put("length", text.length)
            put("truncated", cut.length < text.length)
            put("text", cut)
        })
    }
}

internal object ClipboardWrite : PhoneTool {
    override val verb = Verb.ClipboardWrite
    override val label = "클립보드에 복사"
    override val risk = Risk.Write
    override val entry = Entry.Alone
    override val logged = false
    override val def = ToolDef("clipboard_write", Prompts.tool("clipboard_write"), mapOf(
        "text" to str("Text to put on the clipboard."),
    ), listOf("text"))

    override suspend fun execute(a: Args, ctx: ToolContext): ToolExecution {
        val text = a.str("text", max = 20000) ?: throw ArgError("text", "required")
        val ok = ctx.phone.screen.clipboardWrite(text)
        return ToolExecution(buildJsonObject {
            put("ok", ok)
            if (!ok) {
                put("error", "clipboard_unavailable")
                put("message", "클립보드에 넣지 못했어요. 입력란에 직접 입력하세요.")
            }
            put("length", text.length)
        }, changed = false)
    }
}
