package com.piecer.app.util

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

object VoiceRecognitionHelper {

    const val MAX_RESULTS = 3
    const val LANGUAGE_ID = "id-ID"

    fun createRecognizerIntent(prompt: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_ID)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGUAGE_ID)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            if (prompt.isNotBlank()) {
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
        }
    }

    fun createSpeechRecognizerIntent(callingPackage: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_ID)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LANGUAGE_ID)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_RESULTS)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, callingPackage)
        }
    }

    fun isDirectSpeechRecognizerAvailable(context: Context): Boolean {
        return runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    fun isActivityRecognizerAvailable(context: Context, prompt: String = ""): Boolean {
        val intent = createRecognizerIntent(prompt)
        return intent.resolveActivity(context.packageManager) != null
    }

    fun isSpeechRecognitionAvailable(context: Context, prompt: String = ""): Boolean {
        return isDirectSpeechRecognizerAvailable(context) || isActivityRecognizerAvailable(context, prompt)
    }

    fun extractCandidates(data: Intent?): List<String> {
        return data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.take(MAX_RESULTS)
            .orEmpty()
    }
}
