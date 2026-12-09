package com.wangzan101.mika.chat.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wangzan101.mika.R
import com.wangzan101.mika.otp.OtpReader
import com.wangzan101.mika.ui.theme.MikaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 방금 온 인증번호 카드: AI를 부르지 않고 기기 안에서 뽑은 번호를 대화 첫 화면에 바로 띄운다.
 * 번호는 복사해서 붙여 넣으면 되고, 닫으면 같은 문자로는 다시 뜨지 않는다.
 */
@Composable
fun LatestOtpCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var dismissed by remember { mutableStateOf(false) }
    val otp by produceState<OtpReader.Latest?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { OtpReader.latest(context) }
    }
    val latest = otp?.takeIf { !dismissed && it.at > OtpCardDismiss.last(context) } ?: return
    val colors = MikaTheme.colors
    val time = SimpleDateFormat("HH:mm", Locale.KOREAN).format(Date(latest.at))
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.otp_card_title), color = colors.ink3, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(latest.code, color = colors.ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.otp_card_from, latest.sender, time), color = colors.ink3, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardButton(stringResource(R.string.otp_card_copy), primary = true) { copy(context, latest.code) }
            CardButton(stringResource(R.string.otp_card_close)) {
                dismissed = true
                OtpCardDismiss.dismiss(context, latest.at)
            }
        }
    }
}

/** 닫은 카드는 같은 문자(at)로 다시 뜨지 않는다. */
internal object OtpCardDismiss {
    private const val PREFS = "maka_otp_card"

    fun last(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("dismissed_at", 0L)

    fun dismiss(context: Context, at: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("dismissed_at", at).apply()
    }
}

private fun copy(context: Context, code: String) {
    runCatching {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("OTP", code))
    }
}
