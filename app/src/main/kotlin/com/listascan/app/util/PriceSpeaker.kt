package com.listascan.app.util

import android.content.Context
import android.speech.tts.TextToSpeech
import com.listascan.app.data.CartItem
import java.util.Locale

class PriceSpeaker(context: Context) {

  private var tts: TextToSpeech? = null
  private var isReady = false

  init {
    tts = TextToSpeech(context.applicationContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        val result = tts?.setLanguage(Locale.forLanguageTag("pt-BR"))
        isReady = result != TextToSpeech.LANG_MISSING_DATA &&
          result != TextToSpeech.LANG_NOT_SUPPORTED
        tts?.setSpeechRate(1.05f)
      }
    }
  }

  fun announceItemAdded(item: CartItem) {
    if (!isReady) return
    val spokenPrice = PriceFormatter.formatSpokenPrice(item.price)
    val spokenMeasure = PriceFormatter.formatSpokenMeasure(item.measure)

    val message = buildString {
      if (item.name.isNotBlank() && item.name != "Item escaneado") {
        // Keep announcement short and crisp (first ~4 words of product name)
        val shortName = item.name.split(" ").take(4).joinToString(" ")
        append(shortName)
        append(", ")
      }
      if (spokenMeasure.isNotBlank() && !item.name.contains(item.measure, ignoreCase = true)) {
        append(spokenMeasure)
        append(", ")
      }
      append(spokenPrice)
      append(", adicionado.")
    }

    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "scan_${item.id}")
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    isReady = false
  }
}
