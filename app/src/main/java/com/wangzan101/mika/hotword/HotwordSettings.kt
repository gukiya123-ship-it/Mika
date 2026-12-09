package com.wangzan101.mika.hotword

import android.content.Context
import android.content.SharedPreferences
import com.wangzan101.mika.core.hotword.HotwordWords

/**
 * 호출어 설정: 켜고 끄기, 부르는 말들, 반응 방식.
 * 기본 호출어는 "마카야"이고, 사용자가 쓰던 "웬디야"도 함께 넣어 두었다가 지우거나 더할 수 있다.
 * 설정은 앱 저장소의 SharedPreferences 한 곳에만 있고 기기 밖으로 나가지 않는다.
 */
class HotwordSettings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** 부르는 말들. 비어 있으면 기본값. */
    var phrases: List<String>
        get() = prefs.getString(KEY_PHRASES, null)
            ?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?.takeIf { it.isNotEmpty() }
            ?: HotwordWords.DEFAULT_PHRASES
        set(value) {
            val clean = value.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(HotwordWords.MAX_PHRASES)
            prefs.edit().putString(KEY_PHRASES, clean.joinToString("\n")).apply()
        }

    /** 호출어를 알아들었을 때 알림을 띄울지(소리 없이 진동만). */
    var announce: Boolean
        get() = prefs.getBoolean(KEY_ANNOUNCE, true)
        set(value) = prefs.edit().putBoolean(KEY_ANNOUNCE, value).apply()

    /** 화면이 꺼져 있을 때도 들을지. */
    var screenOff: Boolean
        get() = prefs.getBoolean(KEY_SCREEN_OFF, true)
        set(value) = prefs.edit().putBoolean(KEY_SCREEN_OFF, value).apply()

    companion object {
        private const val PREFS = "maka_hotword"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_PHRASES = "phrases"
        private const val KEY_ANNOUNCE = "announce"
        private const val KEY_SCREEN_OFF = "screen_off"

        fun of(context: Context): HotwordSettings = HotwordSettings(context.applicationContext)
    }
}
