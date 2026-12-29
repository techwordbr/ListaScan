package com.listascan.app.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

object PriceFormatter {
  private val ptBrLocale: Locale = Locale.forLanguageTag("pt-BR")

  fun formatBrl(value: Double): String {
    val nf = NumberFormat.getCurrencyInstance(ptBrLocale)
    return nf.format(value).replace("\u00A0", " ")
  }

  fun formatDecimalInput(value: Double): String {
    return String.format(ptBrLocale, "%.2f", value)
  }

  fun parseUserPrice(input: String): Double? {
    val cleaned = input
      .trim()
      .replace("R$", "", ignoreCase = true)
      .replace(" ", "")
    if (cleaned.isBlank()) return null

    val normalized = when {
      cleaned.contains(",") && cleaned.contains(".") -> {
        // Brazilian thousands dot + decimal comma: 1.234,56
        cleaned.replace(".", "").replace(",", ".")
      }
      cleaned.contains(",") -> cleaned.replace(",", ".")
      else -> cleaned
    }
    return normalized.toDoubleOrNull()?.takeIf { it > 0.0 && it < 100_000.0 }
  }

  fun formatSpokenPrice(value: Double): String {
    val totalCents = (value * 100.0).roundToInt()
    val reais = totalCents / 100
    val centavos = totalCents % 100
    return when {
      reais > 0 && centavos > 0 -> {
        val reaisWord = if (reais == 1) "real" else "reais"
        val centWord = if (centavos == 1) "centavo" else "centavos"
        "$reais $reaisWord e $centavos $centWord"
      }
      reais > 0 -> {
        val reaisWord = if (reais == 1) "real" else "reais"
        "$reais $reaisWord"
      }
      else -> {
        val centWord = if (centavos == 1) "centavo" else "centavos"
        "$centavos $centWord"
      }
    }
  }

  fun formatSpokenMeasure(measure: String): String {
    if (measure.isBlank()) return ""
    return measure
      .replace(Regex("\\bkg\\b", RegexOption.IGNORE_CASE), "quilos")
      .replace(Regex("\\bg\\b", RegexOption.IGNORE_CASE), "gramas")
      .replace(Regex("\\bml\\b", RegexOption.IGNORE_CASE), "emeles")
      .replace(Regex("\\bL\\b"), "litros")
      .replace(Regex("\\bun\\b", RegexOption.IGNORE_CASE), "unidades")
      .replace("1 quilos", "1 quilo")
      .replace("1 litros", "1 litro")
      .replace("1 unidades", "1 unidade")
  }
}
