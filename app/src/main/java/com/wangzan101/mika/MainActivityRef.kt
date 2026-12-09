package com.wangzan101.mika

import android.content.Context
import android.content.Intent
import com.wangzan101.mika.ui.MainActivity

/**
 * 다른 구성 요소(위젯·타일·호출어 서비스)가 Mika를 여는 한 곳.
 * 같은 앱 안에서만 쓰는 얇은 도우미이고, 여는 방식은 MainActivity가 이미 아는 extra만 쓴다.
 */
object MainActivityRef {
    /** 그냥 대화 화면 열기. */
    fun intent(context: Context): Intent =
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** 입력란에 [text]를 채워 새 대화를 연다(보내지는 않는다). */
    fun intentDraft(context: Context, text: String): Intent =
        intent(context).putExtra(MainActivity.EXTRA_DRAFT_TEXT, text)

    /** 음성 대화로 바로 연다. */
    fun intentVoice(context: Context): Intent =
        intent(context).putExtra(MainActivity.EXTRA_OPEN_VOICE_CALL, true)

    fun openVoice(context: Context) {
        context.startActivity(intentVoice(context))
    }

    fun openDraft(context: Context, text: String) {
        context.startActivity(intentDraft(context, text))
    }

    fun open(context: Context) {
        context.startActivity(intent(context))
    }
}
