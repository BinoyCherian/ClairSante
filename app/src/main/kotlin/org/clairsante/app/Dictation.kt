package org.clairsante.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Speech to text using only the recogniser that runs on the phone itself. */
class Dictation(private val context: Context, private val onText: (String) -> Unit) : SpeechEngine {
    override var listening by mutableStateOf(false)
        private set
    override var partial by mutableStateOf("")
        private set
    /** A message to show, with the recogniser's error code if there is one. */
    override var problem by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    /** True after Stop until the last words have arrived. */
    override var finishing by mutableStateOf(false)
        private set

    private val handler = Handler(Looper.getMainLooper())
    // In case the phone's recogniser never answers.
    private val giveUp = Runnable { release() }

    private var recognizer: SpeechRecognizer? = null
    private var language = "en-US"

    override fun start(languageTag: String) {
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            problem = R.string.no_recognition to 0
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
    override fun stop() {
        listening = false
        finishing = true
        handler.postDelayed(giveUp, 3_000)
        recognizer?.stopListening()
    }

    override fun release() {
        listening = false
        finishing = false
        handler.removeCallbacks(giveUp)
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
            if (listening) listen() else release()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            partial = partialResults.firstText()
        }

        override fun onError(error: Int) {
            val silence = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (silence && listening) {
                listen()
            } else if (silence) {
                release()
            } else {
                release()
                problem = R.string.recognition_error to error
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
