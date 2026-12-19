package com.example.trash26assistant

import kotlin.math.sqrt

class VoiceVerifier {
    // Порог совпадения (0.75 - 0.85 оптимально для фильтрации чужих голосов)
    private val SIMILARITY_THRESHOLD = 0.80f

    // Косинусное сходство двух голосовых векторов (эмбеддингов)
    fun isOwnerVoice(ownerEmbedding: FloatArray, currentEmbedding: FloatArray): Boolean {
        if (ownerEmbedding.size != currentEmbedding.size) return false
        var dotProduct = 0.0f
        var normA = 0.0f
        var normB = 0.0f

        for (i in ownerEmbedding.indices) {
            dotProduct += ownerEmbedding[i] * currentEmbedding[i]
            normA += ownerEmbedding[i] * ownerEmbedding[i]
            normB += currentEmbedding[i] * currentEmbedding[i]
        }

        val similarity = dotProduct / (sqrt(normA) * sqrt(normB) + 1e-6f)
        return similarity >= SIMILARITY_THRESHOLD
    }
    
    // Здесь подключается TFLite-модель (например, Speaker Embedding / ECAPA-TDNN / Resemblyzer)
    // которая превращает массив PCM-аудио (16kHz) в FloatArray размером 256 или 512.
    fun extractEmbedding(audioPcm: ShortArray): FloatArray {
        // Заглушка: передайте float-буфер audioPcm в ваш TFLite Interpreter
        // val interpreter = Interpreter(modelBuffer)
        // interpreter.run(inputAudio, outputEmbedding)
        return FloatArray(256) { 0.1f } 
    }
}
