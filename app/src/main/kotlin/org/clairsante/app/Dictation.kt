package org.clairsante.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Speech to text using only the recogniser that runs on the phone itself. */
class Dictation(private val context: Context, private val onText: (String) -> Unit) {
    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    var problem by mutableStateOf<String?>(null)
        private set

    private var recognizer: SpeechRecognizer? = null
    private var language = "en-US"

    fun start(languageTag: String) {
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            problem = "This phone has no on-device speech recognition. Type the sentences instead."
            return
        }
        release()
        language = languageTag
        problem = null
        recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
        }
        listening = true
        listen()
    }

    /** Stops the microphone; the last words still arrive in onResults. */
    fun stop() {
        listening = false
        recognizer?.stopListening()
    }

    fun release() {
        listening = false
        partial = ""
        recognizer?.destroy()
        recognizer = null
    }

    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        recognizer?.startListening(intent)
    }

    private fun Bundle?.firstText(): String =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    private val listener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            val text = results.firstText()
            partial = ""
            if (text.isNotBlank()) onText(text)
            // The recogniser stops at each pause, so start it again while recording.
            if (listening) listen()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            partial = partialResults.firstText()
        }

        override fun onError(error: Int) {
            val silence = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (silence && listening) {
                listen()
            } else if (!silence) {
                release()
                problem = "Speech recognition stopped (code $error). Check that the offline " +
                    "language is installed on your phone, or type instead."
            }
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
