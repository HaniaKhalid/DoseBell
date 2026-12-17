package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceReminderHelper(context: Context) : TextToSpeech.OnInitListener {
  private var tts: TextToSpeech? = null
  private var ready = false
  private var pendingText: String? = null
  private var pendingLocale: Locale = Locale.ENGLISH
  private var pendingRate: Float = 0.92f
  private var pendingVolume: Float = 0.9f

  init {
    tts = TextToSpeech(context.applicationContext, this)
  }

  override fun onInit(status: Int) {
    ready = (status == TextToSpeech.SUCCESS)
    if (ready) {
      pendingText?.let { text ->
        speak(text, languageCodeFromLocale(pendingLocale), pendingRate, pendingVolume)
        pendingText = null
      }
    }
  }

  fun speak(
    message: String,
    languageCode: String,
    speechRate: Float = 0.92f,
    volume: Float = 0.9f,
  ) {
    val locale = when (languageCode) {
      "ur" -> Locale("ur", "PK")
      "ar" -> Locale("ar")
      "es" -> Locale("es", "ES")
      else -> Locale.ENGLISH
    }
    if (!ready) {
      pendingText = message
      pendingLocale = locale
      pendingRate = speechRate
      pendingVolume = volume
      return
    }
    val engine = tts ?: return
    val langResult = engine.setLanguage(locale)
    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
      engine.setLanguage(Locale.ENGLISH)
    }
    engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.3f))
    val params = Bundle().apply {
      putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1.0f))
    }
    engine.speak(message, TextToSpeech.QUEUE_FLUSH, params, "dosebell_utterance_${System.currentTimeMillis()}")
  }

  fun stop() {
    tts?.stop()
  }

  private fun languageCodeFromLocale(locale: Locale): String =
    when (locale.language) {
      "ur", "ar", "es" -> locale.language
      else -> "en"
    }
}
