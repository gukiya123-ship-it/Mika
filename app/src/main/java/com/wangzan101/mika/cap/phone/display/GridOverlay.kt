package com.wangzan101.mika.cap.phone.display

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.wangzan101.mika.core.screen.visual.GridLines
import java.io.ByteArrayOutputStream

/**
 * 스크린샷에 좌표 격자를 그린다: 모델이 그림에서 위치를 읽고 바로 좌표로 누를 수 있게.
 * 설정에서 켜면 좌표를 읽어야 하는 화면(자유 배치 앱, 게임, 지도)에서 특히 도움이 된다.
 * (PocketAgent `device/GridLines` 방식: 선마다 실제 픽셀 값을 적는다)
 */
object GridOverlay {
    private const val PREFS = "maka_grid"
    private const val KEY = "screenshot_grid"

    fun enabled(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }

    /** [png]에 격자를 그려 새 PNG로. 실패하면 원본을 그대로 돌려준다. */
    fun apply(png: ByteArray, target: Int = 12): ByteArray = runCatching {
        val src = BitmapFactory.decodeByteArray(png, 0, png.size) ?: return png
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(src, 0f, 0f, null)
        val (xs, ys) = GridLines.lines(src.width, src.height, GridLines.Options(enabled = true, target = target))
        val line = Paint().apply { color = Color.argb(70, 14, 124, 102); strokeWidth = 2f }
        val text = Paint().apply {
            color = Color.argb(200, 14, 124, 102)
            textSize = (src.width / 55f).coerceAtLeast(18f)
            isAntiAlias = true
        }
        xs.forEach { x -> canvas.drawLine(x.toFloat(), 0f, x.toFloat(), src.height.toFloat(), line) }
        ys.forEach { y -> canvas.drawLine(0f, y.toFloat(), src.width.toFloat(), y.toFloat(), line) }
        xs.forEach { x -> canvas.drawText(x.toString(), x.toFloat() + 4f, text.textSize, text) }
        ys.forEach { y -> canvas.drawText(y.toString(), 4f, y.toFloat() - 4f, text) }
        src.recycle()
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.PNG, 100, bos)
        out.recycle()
        bos.toByteArray()
    }.getOrDefault(png)
}
