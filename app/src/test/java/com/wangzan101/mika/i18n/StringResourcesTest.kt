package com.wangzan101.mika.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Maka는 기본 화면이 한국어다(`values/`가 한국어, 영어는 `values-en/`). 여기서는
 *  · 기본(한국어)과 영어가 같은 항목·같은 자리표시자를 갖는지,
 *  · 다른 언어들도 기본과 항목이 같은지,
 *  · 어느 언어에도 중국어가 남아 있지 않은지(일본어는 한자를 쓰므로 제외)
 * 를 확인한다.
 */
class StringResourcesTest {
    private class Other(val folder: String, val locale: Locale, val quantities: Set<String>) {
        val texts by lazy { ResFileTexts(folder, locale) }
    }

    private val others = listOf(
        Other("values-ja", Locale.JAPANESE, setOf("other")),
        Other("values-ko", Locale.KOREAN, setOf("other")),
        Other("values-ar", Locale.forLanguageTag("ar"), setOf("zero", "one", "two", "few", "many", "other")),
        Other("values-fa", Locale.forLanguageTag("fa"), setOf("one", "other")),
        Other("values-es", Locale.forLanguageTag("es"), setOf("one", "many", "other")),
        Other("values-pt", Locale.forLanguageTag("pt"), setOf("one", "many", "other")),
        Other("values-ru", Locale.forLanguageTag("ru"), setOf("one", "few", "many", "other")),
        Other("values-in", Locale.forLanguageTag("id"), setOf("other")),
        Other("values-tr", Locale.forLanguageTag("tr"), setOf("one", "other")),
        Other("values-vi", Locale.forLanguageTag("vi"), setOf("other")),
    )

    private val ko = ResFileTexts.korean
    private val en = ResFileTexts.english

    /** translatable="false"인 항목은 기본 파일에만 있다. */
    private val fixed: Set<String> = ResFileTexts.resFiles("values").flatMap { f ->
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getElementsByTagName("string")
        (0 until nodes.length).map { nodes.item(it) as Element }.filter { it.getAttribute("translatable") == "false" }.map { it.getAttribute("name") }
    }.toSet()

    @Test
    fun koreanAndEnglishHaveTheSameEntries() {
        assertEquals(ko.strings.keys - fixed, en.strings.keys - fixed)
        assertEquals(ko.plurals.keys, en.plurals.keys)
        assertTrue(ko.strings.size > 300)
    }

    @Test
    fun placeholdersMatch() {
        for (name in en.strings.keys - fixed - setOf("date_month_day", "date_year_month_day")) {
            assertEquals(name, args(ko.strings.getValue(name)), args(en.strings.getValue(name)))
        }
        for (name in en.plurals.keys) {
            val expected = args(en.plurals.getValue(name).getValue("other"))
            ko.plurals.getValue(name).values.forEach { assertEquals(name, expected, args(it)) }
        }
    }

    @Test
    fun otherLanguagesMatchKorean() {
        for (o in others) {
            val t = o.texts
            assertEquals(o.folder, ko.strings.keys - fixed, t.strings.keys - fixed)
            assertEquals(o.folder, ko.plurals.keys, t.plurals.keys)
            for (name in t.strings.keys - fixed - setOf("date_month_day", "date_year_month_day")) {
                assertEquals("${o.folder}/$name", args(ko.strings.getValue(name)), args(t.strings.getValue(name)))
            }
            for (name in t.plurals.keys) {
                val forms = t.plurals.getValue(name)
                assertEquals("${o.folder}/$name", o.quantities, forms.keys)
            }
        }
    }

    /** 한자를 쓰는 일본어를 뺀 어느 언어에도 중국어가 남아 있으면 안 된다. */
    @Test
    fun noChineseLeftInAnyLanguage() {
        val cjk = Regex("[\\u4e00-\\u9fff]")
        val folders = others.map { it.folder } + listOf("values", "values-en")
        for (folder in folders.filter { it != "values-ja" }) {
            val t = ResFileTexts(folder, Locale.ENGLISH)
            val left = t.strings.filter { (_, v) -> cjk.containsMatchIn(v) }.keys +
                t.plurals.filter { (_, forms) -> forms.values.any(cjk::containsMatchIn) }.keys
            assertEquals(folder, emptySet<String>(), left)
        }
    }

    @Test
    fun everyAppLanguageHasItsTexts() {
        val byLanguage = others.associateBy { AppLanguage.modernCode(it.locale.language) }
        for (l in AppLanguage.entries) {
            val code = l.language ?: continue
            if (code == "en") continue
            val o = byLanguage[code]
            assertTrue("$l has no folder", o != null)
            assertEquals(l.toString(), code, AppLanguage.modernCode(Locale.forLanguageTag(o!!.texts.strings.getValue("ui_locale")).language))
        }
    }

    @Test
    fun languageFromTag() {
        // 중국어 UI는 없앴다: 중국어권 기기·예전 선택은 한국어로 간다.
        fun of(tag: String?) = AppLanguage.fromTag(tag) { "Hans" }
        assertEquals(AppLanguage.System, of(null))
        assertEquals(AppLanguage.System, of(""))
        assertEquals(AppLanguage.Korean, of("zh-Hans"))
        assertEquals(AppLanguage.Korean, of("zh-Hant"))
        assertEquals(AppLanguage.Korean, of("zh"))
        assertEquals(AppLanguage.English, of("en"))
        assertEquals(AppLanguage.English, of("fr-FR"))
        assertEquals(AppLanguage.Arabic, of("ar"))
        assertEquals(AppLanguage.Arabic, of("ar-MA"))
        assertEquals(AppLanguage.Persian, of("fa-IR"))
        assertEquals(AppLanguage.Vietnamese, of("vi-VN"))
        assertEquals(AppLanguage.Japanese, of("ja-JP"))
        assertEquals(AppLanguage.Portuguese, of("pt-PT"))
        assertEquals(AppLanguage.Portuguese, of("pt-BR"))
        assertEquals(AppLanguage.Spanish, of("es-419"))
        assertEquals(AppLanguage.Indonesian, of("id-ID"))
        assertEquals(AppLanguage.Indonesian, of("in-ID"))
        assertEquals(AppLanguage.Korean, of("ko-KR"))
    }

    @Test
    fun eachLanguageHasItsOwnTag() {
        for (l in AppLanguage.entries) assertEquals(l, AppLanguage.fromTag(l.tag) { "Hans" })
    }

    private fun args(s: String): Set<String> = Regex("%(\\d+\\$)?[sd]").findAll(s).map { it.value }.toSet()
}
