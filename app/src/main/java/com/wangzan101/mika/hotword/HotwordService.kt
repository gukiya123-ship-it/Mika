package com.wangzan101.mika.hotword

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.wangzan101.mika.MainActivityRef
import com.wangzan101.mika.R
import com.wangzan101.mika.core.hotword.HotwordWords
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 호출어 상시 대기: 화면이 꺼져 있거나 다른 앱을 쓰는 동안에도 마이크로 부르는 말("마카야")을 듣는다.
 * 알아들으면 짧게 울리고 Mika를 음성 대화로 연다(OpenPhoneUse `voice/HotwordService`의 방식).
 *
 * 인식은 안드로이드 기본 음성 인식을 반복해서 돌린다: 결과가 오거나 오류·침묵으로 세션이 끝나면
 * 잠깐 쉬었다가 다시 연다. 소리는 기기 밖으로 나가지 않고, 알아들은 말은 메모리에만 잠깐 있다.
 * 무음·절전에서도 돌도록 전경 서비스(마이크형)로 뜨고, 끄면 바로 내려간다.
 */
class HotwordService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recognizer: SpeechRecognizer? = null
    private var restart: Job? = null
    private var running = false
    private var lastHit = 0L
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var settings: HotwordSettings

    override fun onCreate() {
        super.onCreate()
        settings = HotwordSettings.of(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopListening()
                return START_NOT_STICKY
            }
        }
        if (!running) startListening()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopListening()
        scope.cancel()
        super.onDestroy()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.w(TAG, "no speech recognizer on this device")
            stopSelf()
            return
        }
        running = true
        startForeground(NOTIFICATION_ID, notification(getString(R.string.hotword_notification_listening)))
        wakeLock = (getSystemService(PowerManager::class.java))
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Maka:hotword")
            ?.apply { setReferenceCounted(false); runCatching { acquire(60 * 60 * 1000L) } }
        listen()
    }

    private fun stopListening() {
        running = false
        restart?.cancel()
        restart = null
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching { wakeLock?.release() }
        wakeLock = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun listen() {
        if (!running) return
        runCatching { recognizer?.destroy() }
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}

            override fun onError(error: Int) {
                // 조용하거나 잠깐 끊긴 것은 정상: 조금 쉬었다 다시 연다.
                scheduleRestart(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1200L else 400L)
            }

            override fun onResults(results: android.os.Bundle?) {
                handle(candidates(results))
                scheduleRestart(350L)
            }

            override fun onPartialResults(partialResults: android.os.Bundle?) {
                // 부르는 말은 대개 말이 끝나기 전에 들린다: 부분 결과에서 먼저 알아본다.
                if (handle(candidates(partialResults))) scheduleRestart(350L)
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L)
        }
        runCatching { r.startListening(intent) }.onFailure {
            Log.w(TAG, "startListening failed", it)
            scheduleRestart(2000L)
        }
    }

    private fun candidates(bundle: android.os.Bundle?): List<String> =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()

    /** 알아들었으면 true(열었거나 여는 중). */
    private fun handle(heard: List<String>): Boolean {
        val phrases = settings.phrases
        val hit = heard.firstOrNull { HotwordWords.firstMatch(it, phrases) != null } ?: return false
        val now = SystemClock.elapsedRealtime()
        if (now - lastHit < COOLDOWN_MS) return true
        lastHit = now
        Log.i(TAG, "hotword heard: $hit")
        vibrate()
        openVoice()
        return true
    }

    private fun vibrate() {
        runCatching {
            val v = getSystemService(Vibrator::class.java) ?: return
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
            else @Suppress("DEPRECATION") v.vibrate(60)
        }
    }

    /** Mika를 음성 대화로 연다. 화면이 꺼져 있으면 켜고, 잠금 화면 위로 띄운다. */
    private fun openVoice() {
        runCatching { MainActivityRef.openVoice(this) }.onFailure { Log.w(TAG, "open failed", it) }
        if (settings.announce) {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID + 1, notification(getString(R.string.hotword_notification_heard)))
        }
        // 열고 나면 마이크를 잠깐 놓아 준다: Mika가 바로 음성을 받을 수 있게.
        restart?.cancel()
        restart = scope.launch {
            runCatching { recognizer?.cancel() }
            delay(2500)
            listen()
        }
    }

    private fun scheduleRestart(afterMs: Long) {
        if (!running) return
        restart?.cancel()
        restart = scope.launch {
            delay(afterMs)
            listen()
        }
    }

    private fun notification(text: String): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm?.getNotificationChannel(CHANNEL) == null) {
            nm?.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.hotword_channel), NotificationManager.IMPORTANCE_LOW).apply {
                    setShowBadge(false)
                },
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, MainActivityRef.intent(this), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, HotwordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notification), getString(R.string.hotword_stop), stop).build())
            .build()
    }

    companion object {
        private const val TAG = "MakaHotword"
        private const val CHANNEL = "maka_hotword"
        private const val NOTIFICATION_ID = 7311
        private const val COOLDOWN_MS = 5_000L
        private const val LANGUAGE = "ko-KR"

        const val ACTION_START = "com.maka.agent.hotword.START"
        const val ACTION_STOP = "com.maka.agent.hotword.STOP"

        /** 켜져 있으면 시작, 꺼져 있으면 멈춘다(설정 화면과 부팅 직후가 부른다). */
        fun sync(context: Context) {
            val settings = HotwordSettings.of(context)
            val intent = Intent(context, HotwordService::class.java).setAction(if (settings.enabled) ACTION_START else ACTION_STOP)
            runCatching {
                if (settings.enabled) context.startForegroundService(intent) else context.startService(intent)
            }
        }

        fun start(context: Context) {
            runCatching { context.startForegroundService(Intent(context, HotwordService::class.java).setAction(ACTION_START)) }
        }

        fun stop(context: Context) {
            runCatching { context.startService(Intent(context, HotwordService::class.java).setAction(ACTION_STOP)) }
        }
    }
}
