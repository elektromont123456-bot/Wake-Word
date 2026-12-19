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
    private val verifier = VoiceVerifier()
    private var isAwake = false
    private var awakeTime = 0L

    // В реальном приложении загружается из SharedPreferences после первичной записи
    private var ownerVoicePrint = FloatArray(256) { 0.1f } 

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        initVoskModel()
    }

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
                    val recognizer = Recognizer(model, 16000.0f)
                    speechService = SpeechService(recognizer, 16000.0f)
                    speechService?.startListening(this)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { exception: Exception -> exception.printStackTrace() }
        )
    }

    override fun onResult(hypothesis: String?) {
        val text = parseVoskText(hypothesis)
        if (text.isEmpty()) return

        // Сброс режима ожидания команды через 8 секунд тишины
        if (isAwake && System.currentTimeMillis() - awakeTime > 8000) {
            isAwake = false
        }

        // Проверка кодового слова
        val isWakeWord = text.contains("треш двадцать шесть") || 
                         text.contains("трэш двадцать шесть") || 
                         text.contains("треш 26")

        if (isWakeWord) {
            // Здесь необходимо передать буфер последних 1.5-2 сек аудио в verifier.extractEmbedding()
            val currentAudioEmbedding = FloatArray(256) { 0.1f } 
            
            if (verifier.isOwnerVoice(ownerVoicePrint, currentAudioEmbedding)) {
                isAwake = true
                awakeTime = System.currentTimeMillis()
                // Можно проиграть короткий звуковой сигнал подтверждения (beep)
            }
            return
        }

        // Выполнение команды, если помощник активирован голосом владельца
        if (isAwake) {
            PhoneControlService.instance?.executeCommand(text)
            isAwake = false
        }
    }

    override fun onPartialResult(hypothesis: String?) {}
    override fun onFinalResult(hypothesis: String?) { onResult(hypothesis) }
    override fun onError(exception: Exception?) {}
    override fun onTimeout() {}

    private fun parseVoskText(json: String?): String {
        return try {
            JSONObject(json ?: "{}").optString("text", "")
        } catch (e: Exception) {
            ""
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speechService?.stop()
        speechService?.shutdown()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
