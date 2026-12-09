package com.wangzan101.mika.widget

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.wangzan101.mika.MainActivityRef
import com.wangzan101.mika.R

/**
 * 알림창 빠른 설정 타일: 어느 화면에서든 타일을 누르면 Mika가 음성 대화로 열린다
 * (PocketAgent의 상단 타일과 같은 역할; Mika에는 캡슐 타일만 있었다).
 * 길게 누르면 시스템이 타일 설정 화면 대신 Mika를 연다(MainActivity의 QS_TILE_PREFERENCES 필터).
 */
class QuickAskTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.tile_quick_ask)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = MainActivityRef.intentVoice(this).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            if (isLocked) {
                // 잠금 화면에서는 바로 열 수 없으니 잠금을 풀고 나서 열린다.
                unlockAndRun { startActivityAndCollapse(intent) }
            } else {
                startActivityAndCollapse(intent)
            }
        }
    }
}
