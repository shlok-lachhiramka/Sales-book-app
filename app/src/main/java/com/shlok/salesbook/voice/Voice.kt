package com.shlok.salesbook.voice

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import com.shlok.salesbook.data.VoiceLanguage

/**
 * Plain speech-to-text using the phone's own voice typing (Google). It works offline
 * once the language's offline pack is downloaded on the phone. No AI is involved:
 * the words come back as text and [VoiceParser] picks out item, quantity, amount and mode.
 *
 * Returns a function that starts listening. [onError] gets a message to show.
 */
@Composable
fun rememberVoiceInput(
    language: VoiceLanguage,
    onText: (String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val textCb = rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!text.isNullOrBlank()) textCb.value(text)
        }
    }
    val errCb = rememberUpdatedState(onError)
    val lang = rememberUpdatedState(language)
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.value.tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.value.tag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: item, quantity, amount, cash or online")
        }
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            errCb.value("Voice typing is not available. Install or update the Google app.")
        }
    }
}
