package com.wangzan101.mika.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.wangzan101.mika.MainActivityRef
import com.wangzan101.mika.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 홈 화면 「오늘 브리핑」 위젯: 오늘 날짜와 함께 브리핑을 한 번에 받아 보는 카드.
 *
 * Mika는 밤새 아무것도 하지 않으므로 위젯이 스스로 브리핑을 만들지 않는다. 대신
 *  · 지난번에 만든 브리핑이 있으면 그 내용을 보여 주고(앱이 [BriefStore]에 저장),
 *  · 카드를 누르면 대화에 "오늘 브리핑 정리해줘"를 채워 열어 준다.
 * OpenPhoneUse의 TodayBriefWidget과 같은 방식이다.
 */
class TodayBriefWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, views(context))
    }

    companion object {
        private val DAY = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)

        fun views(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_today_brief).apply {
            setTextViewText(R.id.widget_brief_day, LocalDate.now().format(DAY))
            val last = BriefStore.latest(context)
            setTextViewText(
                R.id.widget_brief_body,
                last?.text?.takeIf { it.isNotBlank() } ?: context.getString(R.string.widget_brief_hint),
            )
            setOnClickPendingIntent(
                R.id.widget_brief_card,
                QuickAskWidget.activity(context, 3, MainActivityRef.intentDraft(context, context.getString(R.string.widget_brief_prompt))),
            )
        }

        /** 앱이 브리핑을 새로 만들었을 때 홈 화면의 위젯들을 다시 그린다. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TodayBriefWidget::class.java))
            if (ids.isEmpty()) return
            for (id in ids) manager.updateAppWidget(id, views(context))
        }
    }
}
