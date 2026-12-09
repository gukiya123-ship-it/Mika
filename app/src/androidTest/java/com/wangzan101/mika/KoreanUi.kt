package com.wangzan101.mika

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.wangzan101.mika.i18n.AppLanguage
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * 기기 테스트에서 Maka의 화면 언어를 앱의 기본 언어(한국어)로 고정한다. 중국어 UI는 앱에서 없앴으므로,
 * 중국어권 기기에서도 화면은 한국어로 뜬다(安卓 13부터는 시스템의 「앱 언어」로 임시로 바꾸고, 끝나면 되돌린다).
 * 화면이 뜨기 전에 바꿔야 하므로 가장 바깥(`@get:Rule(order = Int.MIN_VALUE)`)에 둔다.
 * 安卓 12 이전에는 앱별 언어가 없어 기기 언어를 따르므로, 한국어 기기에서 돌려야 한다.
 */
class KoreanUi : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return base.evaluate()
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val korean = { context.resources.getString(R.string.ui_locale) == AppLanguage.Korean.tag }
            if (korean()) return base.evaluate()
            val lm = context.getSystemService(LocaleManager::class.java)
            val before = lm.applicationLocales
            lm.applicationLocales = LocaleList.forLanguageTags(AppLanguage.Korean.tag)
            waitFor(korean)
            try {
                base.evaluate()
            } finally {
                lm.applicationLocales = before
            }
        }
    }

    private fun waitFor(ok: () -> Boolean) {
        val until = SystemClock.uptimeMillis() + 5_000
        while (!ok() && SystemClock.uptimeMillis() < until) SystemClock.sleep(50)
    }
}
