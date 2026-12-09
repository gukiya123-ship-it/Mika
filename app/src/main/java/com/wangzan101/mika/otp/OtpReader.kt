package com.wangzan101.mika.otp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.wangzan101.mika.core.device.OtpCode

/**
 * 최근 문자에서 인증번호를 찾는다. AI를 부르지 않고 기기 안에서만 처리한다(원탭 로컬 카드).
 * 읽는 것은 최근 [WINDOW_MS] 안에 온 문자뿐이고, 뽑은 번호·보낸 사람·시각만 돌려준다.
 */
object OtpReader {
    data class Latest(val code: String, val sender: String, val at: Long, val kind: OtpCode.Kind)

    /** 이보다 오래된 문자는 카드로 띄우지 않는다. */
    const val WINDOW_MS = 10 * 60_000L

    fun canRead(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    /** 방금 온 인증번호. 없거나 권한이 없으면 null. */
    fun latest(context: Context, now: Long = System.currentTimeMillis()): Latest? {
        if (!canRead(context)) return null
        val since = now - WINDOW_MS
        val uri = Telephony.Sms.Inbox.CONTENT_URI
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                "${Telephony.Sms.DATE} > ?",
                arrayOf(since.toString()),
                "${Telephony.Sms.DATE} DESC",
            )?.use { c ->
                var checked = 0
                while (c.moveToNext() && checked < MAX_ROWS) {
                    checked++
                    val body = c.getString(1) ?: continue
                    val found = OtpCode.extract(body) ?: continue
                    val sender = c.getString(0)?.trim().orEmpty()
                    return@use Latest(found.code, sender.ifBlank { "-" }, c.getLong(2), found.kind)
                }
                null
            }
        }.getOrNull()
    }

    private const val MAX_ROWS = 10
}
