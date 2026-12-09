package com.wangzan101.mika.widget

import android.content.Context
import com.wangzan101.mika.core.workspace.AtomicFiles
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * 「오늘 브리핑」 위젯이 보여 줄 마지막 브리핑. 앱이 만든 브리핑 글을 기기 안 파일 하나에만 적어 둔다.
 * 위젯은 이 파일을 읽기만 하고, 없거나 깨졌으면 안내 문구를 보여 준다.
 */
object BriefStore {
    data class Brief(val text: String, val at: Long)

    private fun file(context: Context) = File(context.filesDir, "brief/today.json")

    fun latest(context: Context): Brief? = runCatching {
        val f = file(context)
        if (!f.exists()) return null
        val o = Json.parseToJsonElement(f.readText()).jsonObject
        val text = o["text"]?.jsonPrimitive?.contentOrNull ?: return null
        val at = o["at"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
        Brief(text, at)
    }.getOrNull()

    fun save(context: Context, text: String, at: Long = System.currentTimeMillis()) {
        runCatching {
            val body: JsonObject = buildJsonObject {
                put("text", JsonPrimitive(text))
                put("at", JsonPrimitive(at))
            }
            AtomicFiles.write(file(context), body.toString(), durable = false)
            TodayBriefWidget.refresh(context)
        }
    }
}
