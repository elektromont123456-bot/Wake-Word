package com.example.trash26assistant

import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

class VoiceAssistantService : Service(), RecognitionListener {
    private var speechService: SpeechService? = null
    private var isAwake = false
    private var awakeTime = 0L

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (!isSessionUnlocked()) {
            stopSelf()
            return
        }
        initVoskModel()
    }

    private fun isSessionUnlocked(): Boolean =
        getSharedPreferences("trash26_security", MODE_PRIVATE).getBoolean("session_unlocked", false)

    private fun startForegroundNotification() {
        val channelId = "voice_assistant_channel"
        val channel = NotificationChannel(channelId, "Треш 26 Помощник", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Помощник активен")
            .setContentText("Ожидание команды «треш 26»...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, notification)
    }

    private fun initVoskModel() {
        StorageService.unpack(this, "model-ru", "model",
            { model: Model ->
                try {
                    if (!isSessionUnlocked()) {
                        stopSelf()
                        return@unpack
                    }
                    val recognizer = Recognizer(model, 16000.0f)
                    speechService = SpeechService(recognizer, 16000.0f)
                    speechService?.startListening(this)
                } catch (e: Exception) {
                    e.printStackTrace()
                    stopSelf()
                }
            },
            { exception: Exception ->
                exception.printStackTrace()
                stopSelf()
            }
        )
    }

    override fun onResult(hypothesis: String?) {
        if (!isSessionUnlocked()) {
            isAwake = false
            stopSelf()
            return
        }
        val text = parseVoskText(hypothesis)
        if (text.isEmpty()) return
        if (isAwake && System.currentTimeMillis() - awakeTime > 8000) isAwake = false

        val isWakeWord = text.contains("треш двадцать шесть") ||
            text.contains("трэш двадцать шесть") || text.contains("треш 26")
        if (isWakeWord) {
            // PIN открывает локальную сессию. Это НЕ биометрическая проверка голоса.
            isAwake = true
            awakeTime = System.currentTimeMillis()
            return
        }
        if (isAwake) {
            PhoneControlService.instance?.executeCommand(text)
            isAwake = false
        }
    }

    override fun onPartialResult(hypothesis: String?) {}
    override fun onFinalResult(hypothesis: String?) { onResult(hypothesis) }
    override fun onError(exception: Exception?) { exception?.printStackTrace() }
    override fun onTimeout() {}

    private fun parseVoskText(json: String?): String = try {
        JSONObject(json ?: "{}").optString("text", "")
    } catch (_: Exception) { "" }

    override fun onDestroy() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
