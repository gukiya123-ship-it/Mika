package com.wangzan101.mika.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.wangzan101.mika.MainActivityRef
import com.wangzan101.mika.R

/**
 * 홈 화면 「빠른 질문」 위젯: 검색창처럼 생긴 막대를 누르면 Mika가 열리고,
 * 마이크를 누르면 음성 대화로 바로 들어간다(OpenPhoneUse의 검색바·QuickAsk 위젯에 해당).
 * 위젯 자체는 아무것도 저장하지 않고 여는 역할만 한다.
 */
class QuickAskWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, views(context))
    }

    companion object {
        fun views(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_quick_ask).apply {
            setOnClickPendingIntent(R.id.widget_ask_bar, activity(context, 1, MainActivityRef.intent(context)))
            setOnClickPendingIntent(R.id.widget_ask_mic, activity(context, 2, MainActivityRef.intentVoice(context)))
        }

        internal fun activity(context: Context, code: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
