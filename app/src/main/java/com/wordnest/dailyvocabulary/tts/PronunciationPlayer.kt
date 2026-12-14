package com.wordnest.dailyvocabulary.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Thin wrapper around Android's on-device [TextToSpeech] engine — this is
 * what "offline pronunciation" (master spec section 6) means in practice:
 * no audio files are bundled, the OS's own installed TTS voice speaks the
 * headword. Vocabulary words are always English, so this always requests
 * [Locale.US] regardless of the app's current UI language; meanings/examples
 * shown in Tamil/Telugu/Hindi are a separate concern (WordEntity fields),
 * not something this class speaks.
 *
 * One instance lives for the process lifetime (created in AppContainer) so
 * screens don't repeatedly pay TextToSpeech's own init cost.
 */
class PronunciationPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false

    var isSpeaking by mutableStateOf(false)
        private set

    var isAvailable by mutableStateOf(true)
        private set

    init {
        tts = TextToSpeech(appContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                val result = tts?.setLanguage(Locale.US)
                isAvailable = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                isAvailable = false
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { isSpeaking = true }
            override fun onDone(utteranceId: String?) { isSpeaking = false }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { isSpeaking = false }
        })
    }

    fun speak(word: String) {
        if (!isReady || !isAvailable) return
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "wordnest_$word")
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }
}
