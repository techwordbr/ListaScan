package com.listascan.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CartItem(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val price: Double,
  val quantity: Int = 1,
  val category: ProductCategory = ProductCategory.OUTROS,
  val measure: String = "",
  val unitPriceInfo: String = "",
  val extraDetails: List<String> = emptyList(),
  val barcode: String = "",
  val rawTagText: String = "",
  val checked: Boolean = false,
  val addedAtMillis: Long = System.currentTimeMillis(),
) {
  val subtotal: Double
    get() = price * quantity
}

data class OcrLine(
  val text: String,
  val top: Int = 0,
  val left: Int = 0,
  val height: Int = 20,
  val width: Int = 100,
)

data class ParsedPriceTag(
  val name: String,
  val price: Double,
  val category: ProductCategory = ProductCategory.OUTROS,
  val measure: String = "",
  val unitPriceInfo: String = "",
  val extraDetails: List<String> = emptyList(),
  val barcode: String = "",
  val rawText: String = "",
) {
  fun displayNameOrFallback(): String = name.ifBlank { "Item escaneado" }

  /** Stable signature used to check whether consecutive camera frames read the same price tag. */
  fun stabilityKey(): String {
    val cents = kotlin.math.round(price * 100).toLong()
    val normName = name.lowercase().replace(Regex("[^a-z0-9]"), "").take(16)
    return "$cents|$normName|${measure.lowercase()}"
  }
}
