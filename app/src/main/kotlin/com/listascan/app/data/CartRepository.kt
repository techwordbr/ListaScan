package com.listascan.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class CartRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = false
  }

  private val cartFile: File
    get() = File(context.filesDir, "listascan_cart.json")

  private val prefs by lazy {
    context.getSharedPreferences("listascan_prefs", Context.MODE_PRIVATE)
  }

  fun loadItems(): List<CartItem> {
    val file = cartFile
    if (!file.exists()) return emptyList()
    return runCatching {
      json.decodeFromString<List<CartItem>>(file.readText())
    }.getOrDefault(emptyList())
  }

  fun saveItems(items: List<CartItem>) {
    runCatching {
      val tmpFile = File(context.filesDir, "listascan_cart.json.tmp")
      tmpFile.writeText(json.encodeToString(items))
      if (!tmpFile.renameTo(cartFile)) {
        cartFile.writeText(tmpFile.readText())
        tmpFile.delete()
      }
    }
  }

  fun isVoiceEnabled(): Boolean = prefs.getBoolean(KEY_VOICE_ENABLED, true)

  fun setVoiceEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_VOICE_ENABLED, enabled).apply()
  }

  fun isAutoAddEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_ADD_ENABLED, true)

  fun setAutoAddEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_ADD_ENABLED, enabled).apply()
  }

  companion object {
    private const val KEY_VOICE_ENABLED = "voice_enabled"
    private const val KEY_AUTO_ADD_ENABLED = "auto_add_enabled"
  }
}
