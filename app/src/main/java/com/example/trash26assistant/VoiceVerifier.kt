package com.example.trash26assistant

/**
 * Fail-closed placeholder.
 *
 * The previous implementation compared two hard-coded constant vectors, which made
 * every voice appear to match. Do not unlock phone commands until a real speaker
 * embedding model and calibrated verification threshold are integrated.
 */
class VoiceVerifier {
    fun isOwnerVoice(ownerEmbedding: FloatArray, currentEmbedding: FloatArray): Boolean = false
}
