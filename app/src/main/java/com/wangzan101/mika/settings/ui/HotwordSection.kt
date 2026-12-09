package com.wangzan101.mika.settings.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wangzan101.mika.R
import com.wangzan101.mika.ui.components.ButtonKind
import com.wangzan101.mika.ui.components.MikaButton
import com.wangzan101.mika.hotword.HotwordService
import com.wangzan101.mika.hotword.HotwordSettings
import com.wangzan101.mika.ui.components.GroupCard
import com.wangzan101.mika.ui.components.GroupLabel
import com.wangzan101.mika.ui.components.ListRow
import com.wangzan101.mika.ui.components.MikaDialog
import com.wangzan101.mika.ui.components.MikaSwitch
import com.wangzan101.mika.ui.theme.MikaIcons

/**
 * 설정 › 호출어로 부르기: 켜면 마이크로 부르는 말을 듣고, 알아들으면 음성 대화를 연다.
 * 부르는 말은 여기서 직접 적는다(기본 "마카야", "웬디야").
 */
@Composable
fun HotwordSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = remember { HotwordSettings.of(context) }
    var enabled by remember { mutableStateOf(settings.enabled) }
    var phrases by remember { mutableStateOf(settings.phrases) }
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            settings.enabled = true
            enabled = true
            HotwordService.start(context)
        }
    }

    fun toggle(on: Boolean) {
        if (on && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        settings.enabled = on
        enabled = on
        if (on) HotwordService.start(context) else HotwordService.stop(context)
    }

    Column(modifier) {
        GroupLabel(stringResource(R.string.hotword_settings_title))
        GroupCard(note = stringResource(R.string.hotword_settings_hint)) {
            ListRow(MikaIcons.Mic, stringResource(R.string.hotword_settings_title), first = true, onClick = { toggle(!enabled) }) {
                MikaSwitch(enabled, ::toggle)
            }
            ListRow(
                MikaIcons.Edit, stringResource(R.string.hotword_phrases),
                subtitle = phrases.joinToString(", "),
                onClick = { draft = phrases.joinToString("\n"); editing = true },
            )
            ListRow(MikaIcons.Sun, stringResource(R.string.hotword_screen_off), onClick = {
                settings.screenOff = !settings.screenOff
            }) {
                MikaSwitch(settings.screenOff, { settings.screenOff = it })
            }
            ListRow(MikaIcons.Bell, stringResource(R.string.hotword_announce), onClick = {
                settings.announce = !settings.announce
            }) {
                MikaSwitch(settings.announce, { settings.announce = it })
            }
        }
    }

    if (editing) {
        MikaDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.hotword_phrases), fontSize = 17.sp) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.hotword_phrases_hint), fontSize = 13.sp)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 6,
                    )
                }
            },
            confirmButton = {
                MikaButton(stringResource(R.string.save), onClick = {
                    val list = draft.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
                    if (list.isNotEmpty()) {
                        phrases = list
                        settings.phrases = list
                    }
                    editing = false
                    if (enabled) HotwordService.start(context)
                }, size = com.wangzan101.mika.ui.components.ButtonSize.Medium)
            },
            dismissButton = {
                MikaButton(stringResource(R.string.cancel), onClick = { editing = false }, kind = ButtonKind.Text, size = com.wangzan101.mika.ui.components.ButtonSize.Medium)
            },
        )
    }
}
