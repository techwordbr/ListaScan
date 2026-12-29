package com.listascan.app.scanner

import com.listascan.app.data.OcrLine
import com.listascan.app.data.ParsedPriceTag
import com.listascan.app.util.PriceFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Parses OCR lines from Brazilian supermarket shelf price tags ("etiquetas de gôndola").
 * Extracts product name, main price, weight/volume/pack measure, unit price (per kg/L/un),
 * promotions/wholesale details, and barcode.
 */
object PriceTagParser {

  // Matches R$ 12,90 | RS 12,90 | 12,90 | 1.299,90 | 12.90 | R$ 12 90 (when OCR drops tiny comma)
  private val PRICE_REGEX = Regex(
    """(?i)(?:(?:R\s*[\x24S§5]\s*)(\d{1,3}(?:\.\d{3})*|\d{1,4})\s*([,.\s])\s*(\d{2})|(\d{1,3}(?:\.\d{3})*|\d{1,4})\s*([,.])\s*(\d{2}))(?!\d|\s*(?:kg|kilo|quilo|g\b|gr\b|mg\b|ml\b|l\b|lt|litro|cm\b|mm\b|m\b|%))"""
  )

  private val CURRENCY_PREFIX_REGEX = Regex("""(?i)R\s*[\x24S§5]""")

  private val UNIT_PRICE_SUFFIX_REGEX = Regex(
    """(?i)(?:\/\s*(100\s*g|100\s*ml|kg|quilo|kilo|g|l|lt|litro|ml|un|und|unid\.?)|(?:pre[çc]o\s+)?por\s+(100\s*g|100\s*ml|kg|quilo|kilo|l|litro|un|unid\.?)|unid\.?\s*(?:R\s*[\x24S§5])?)"""
  )

  private val WEIGHT_VOLUME_REGEX = Regex(
    """(?i)\b(\d+(?:[.,]\d+)?)\s*(kg|kilos?|quilos?|g|gr|gramas?|mg|ml|lts?|litros?|l)\b"""
  )

  private val PACK_REGEX = Regex(
    """(?i)(?:(?:pack|emb\.?|cx\.?|caixa|pct\.?|pacote|fardo|kit)\s*)?(?:(?:c\/|com)\s*)?(\d{1,3})\s*(un|und|unid\.?|unidades?|rolos?|folhas?|c[áa]ps(?:ulas)?|sach[êe]s?|latas?|garrafas?|pcts?)\b"""
  )

  private val MULTI_PACK_REGEX = Regex(
    """(?i)\b(\d{1,2})\s*[xX]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|gr|ml|l|lt)\b"""
  )

  private val BULK_KG_REGEX = Regex("""(?i)(?:^|\b)(kg|quilo|kilo|a\s+granel)(?:\b|$)""")

  private val OLD_PRICE_REGEX = Regex("""(?i)\b(?:de|antes)\s*:?\s*(?:R\s*[\x24S§5]\s*)?\d""")
  private val WHOLESALE_REGEX = Regex("""(?i)\b(?:atacado|atac\.?|a\s+partir\s+de|cx\.?\s*fechada)\b""")
  private val CLUB_REGEX = Regex("""(?i)\b(?:clube|app|meu\s+desconto|fidelidade|cart[ãa]o)\b""")
  private val PROMO_BANNER_REGEX = Regex("""(?i)\b(?:oferta|promo[çc][ãa]o|imperd[íi]vel|leve\s+\d+\s+pague\s+\d+|desconto|baixa\s+de\s+pre[çc]o)\b""")
  private val LEVE_PAGUE_REGEX = Regex("""(?i)\bleve\s+\d+\s+pague\s+\d+\b""")
  private val BARCODE_REGEX = Regex("""\b(\d{8}|\d{12,14})\b""")
  private val DATE_REGEX = Regex("""\b\d{2}/\d{2}(?:/\d{2,4})?\b""")

  private val NOISE_ONLY_REGEX = Regex(
    """(?i)^[\s\-–—:|/*.,]*(?:oferta|super\s+oferta|promo[çc][ãa]o|aproveite|varejo|atacado|clube|pre[çc]o|por|de|cada|unid\.?|unidade|kg|quilo|r\s*[\x24s§5]|validade|val\.?|c[óo]d\.?|origem|setor|se[çc][ãa]o|a\s+partir\s+de\s+\d+\s*un\.?)[\s\-–—:|/*.,]*$"""
  )

  private val LOWERCASE_PT_WORDS = setOf(
    "de", "da", "do", "das", "dos", "e", "em", "com", "sem", "para", "por", "a", "o", "as", "os", "ao", "c/", "s/"
  )

  private val UPPERCASE_ACRONYMS = setOf(
    "UHT", "PET", "ZERO", "LIGHT", "DIET", "PLUS", "EXTRA", "PREMIUM", "VIP", "BBQ", "XXL", "XL", "G", "M", "P", "RN"
  )

  private data class PriceCandidate(
    val value: Double,
    val lineIndex: Int,
    val lineText: String,
    val height: Int,
    val hasCurrencySymbol: Boolean,
    val isUnitPrice: Boolean,
    val unitLabel: String?,
    val isOldPrice: Boolean,
    val isWholesale: Boolean,
    val isClub: Boolean,
    val hasPorPrefix: Boolean,
  )

  fun parse(rawLines: List<OcrLine>): ParsedPriceTag? {
    if (rawLines.isEmpty()) return null

    // Sort top-to-bottom, then left-to-right, and merge split prices ("R$" + "12,90" or "27" + ",90")
    val sorted = rawLines
      .map { it.copy(text = it.text.trim().replace(Regex("\\s+"), " ")) }
      .filter { it.text.isNotBlank() }
      .sortedWith(compareBy<OcrLine> { it.top / 12 }.thenBy { it.left })

    val lines = mergeSplitPriceLines(sorted)
    if (lines.isEmpty()) return null

    val fullText = lines.joinToString("\n") { it.text }

    // 1. Extract all price candidates with semantic classification
    val candidates = mutableListOf<PriceCandidate>()
    lines.forEachIndexed { index, line ->
      val text = line.text
      // Skip lines that look purely like dates or barcodes without decimals
      val textWithoutDates = DATE_REGEX.replace(text, " ")

      val isOld = OLD_PRICE_REGEX.containsMatchIn(textWithoutDates)
      val isWholesale = WHOLESALE_REGEX.containsMatchIn(textWithoutDates) && !textWithoutDates.contains("varejo", ignoreCase = true)
      val isClub = CLUB_REGEX.containsMatchIn(textWithoutDates)
      val hasPor = Regex("""(?i)\bpor\b""").containsMatchIn(textWithoutDates)
      val unitMatch = UNIT_PRICE_SUFFIX_REGEX.find(textWithoutDates)
      val lineHasUnitPriceCue = unitMatch != null ||
        Regex("""(?i)\b(?:pre[çc]o\s+(?:por|do)|valor\s+por)\s+(?:kg|quilo|litro|l|100\s*g|un)\b""").containsMatchIn(textWithoutDates) ||
        Regex("""(?i)\b(?:kg|quilo|litro)\s+R\s*[\x24S§5]""").containsMatchIn(textWithoutDates)

      val unitLabel = extractUnitLabel(textWithoutDates)

      val matches = PRICE_REGEX.findAll(textWithoutDates).toList()
      matches.forEachIndexed { matchIdx, match ->
        val rawInt = match.groupValues[1].ifBlank { match.groupValues[4] }
        val decPart = match.groupValues[3].ifBlank { match.groupValues[6] }
        val intPart = rawInt.replace(".", "")
        val value = "$intPart.$decPart".toDoubleOrNull() ?: return@forEachIndexed
        if (value <= 0.0 || value > 9999.99) return@forEachIndexed

        val matchedStr = match.value
        val hasCurrency = CURRENCY_PREFIX_REGEX.containsMatchIn(matchedStr) ||
          (match.range.first >= 2 && CURRENCY_PREFIX_REGEX.containsMatchIn(
            textWithoutDates.substring(maxOf(0, match.range.first - 4), match.range.first)
          ))

        // Check local context after this specific match (handles two prices on same line, e.g. varejo vs atacado)
        val afterMatch = textWithoutDates.substring(match.range.last + 1).trimStart()
        val beforeMatch = textWithoutDates.substring(0, match.range.first).trimEnd()
        val localIsUnit = Regex("""(?i)^/\s*(100\s*g|100\s*ml|kg|quilo|l|lt|litro|ml|un|und|unid)""").containsMatchIn(afterMatch) ||
          (lineHasUnitPriceCue && matches.size == 1)
        val localIsOld = Regex("""(?i)\b(?:de|antes)\s*:?\s*(?:R\s*[\x24S§5]\s*)?$""").containsMatchIn(beforeMatch) ||
          (isOld && matches.size == 1)
        val localIsWholesale = (isWholesale && matches.size == 1) ||
          (matches.size >= 2 && matchIdx > 0 && fullText.contains("atacado", ignoreCase = true))

        candidates.add(
          PriceCandidate(
            value = value,
            lineIndex = index,
            lineText = text,
            height = line.height,
            hasCurrencySymbol = hasCurrency,
            isUnitPrice = localIsUnit,
            unitLabel = if (localIsUnit) normalizeUnitDenominator(extractLocalUnit(afterMatch) ?: unitLabel) else null,
            isOldPrice = localIsOld,
            isWholesale = localIsWholesale,
            isClub = isClub && matches.size == 1,
            hasPorPrefix = hasPor || Regex("""(?i)\bpor\s*:?\s*(?:R\s*[\x24S§5]\s*)?$""").containsMatchIn(beforeMatch),
          )
        )
      }
    }

    if (candidates.isEmpty()) return null

    // 2. Pick main price using semantic priority + bounding-box height
    val primaryPool = candidates.filter { !it.isOldPrice && !it.isUnitPrice && !it.isWholesale && !it.isClub }
      .ifEmpty { candidates.filter { !it.isOldPrice && !it.isUnitPrice } }
      .ifEmpty { candidates.filter { !it.isOldPrice } }
      .ifEmpty { candidates }

    val maxHeight = primaryPool.maxOf { it.height }.coerceAtLeast(1)
    val mainCandidate = primaryPool.maxBy { candidate ->
      var score = (candidate.height.toDouble() / maxHeight) * 50.0
      if (candidate.hasCurrencySymbol) score += 20.0
      if (candidate.hasPorPrefix) score += 25.0
      if (!candidate.isUnitPrice) score += 15.0
      // Slight preference for typical retail price ranges over tiny noise
      if (candidate.value >= 0.50) score += 5.0
      score
    }

    val mainPrice = mainCandidate.value

    // 3. Extract barcode
    val barcode = BARCODE_REGEX.find(fullText)?.groupValues?.get(1).orEmpty()

    // 4. Extract weight / volume / pack measure
    val measureResult = extractMeasure(lines, mainCandidate.isUnitPrice && mainCandidate.unitLabel == "kg")

    // 5. Extract explicit unit price info (e.g., R$ 5,58/kg), or auto-compute from price + weight/volume
    val explicitUnitCandidate = candidates.firstOrNull { it.isUnitPrice && it.unitLabel != null }
    val unitPriceInfo = when {
      explicitUnitCandidate != null -> {
        "${PriceFormatter.formatBrl(explicitUnitCandidate.value)}/${explicitUnitCandidate.unitLabel}"
      }
      measureResult.isBulkKg -> {
        "${PriceFormatter.formatBrl(mainPrice)}/kg"
      }
      else -> {
        computeUnitPriceInfo(mainPrice, measureResult.weightGrams, measureResult.volumeMl, measureResult.packCount)
      }
    }

    // 6. Extract extra exposed details (Oferta, De R$ XX, Atacado R$ XX, Clube R$ XX, Leve X Pague Y)
    val extraDetails = mutableListOf<String>()
    LEVE_PAGUE_REGEX.find(fullText)?.let {
      extraDetails.add(formatBrazilianTitleCase(it.value))
    }
    if (extraDetails.isEmpty() && Regex("""(?i)\b(?:oferta|promo[çc][ãa]o)\b""").containsMatchIn(fullText)) {
      extraDetails.add("Oferta")
    }
    candidates.firstOrNull { it.isOldPrice && abs(it.value - mainPrice) > 0.009 }?.let {
      extraDetails.add("De ${PriceFormatter.formatBrl(it.value)}")
    }
    candidates.firstOrNull { it.isWholesale && abs(it.value - mainPrice) > 0.009 }?.let {
      extraDetails.add("Atacado ${PriceFormatter.formatBrl(it.value)}")
    }
    candidates.firstOrNull { it.isClub && abs(it.value - mainPrice) > 0.009 }?.let {
      extraDetails.add("Clube ${PriceFormatter.formatBrl(it.value)}")
    }
    // Check for "A partir de X un" wholesale condition
    Regex("""(?i)a\s+partir\s+de\s+(\d+)\s*(un|und|unid\.?|cx|pct)?""").find(fullText)?.let { match ->
      val qty = match.groupValues[1]
      val unit = match.groupValues[2].ifBlank { "un" }.lowercase()
      val tag = "A partir de $qty $unit"
      if (extraDetails.none { it.contains(qty) }) {
        extraDetails.add(tag)
      }
    }

    // 7. Extract clean product name from descriptive lines
    val priceLineIndices = candidates.map { it.lineIndex }.toSet()
    val productName = extractProductName(lines, priceLineIndices, mainCandidate.lineIndex)

    val category = com.listascan.app.data.CategoryClassifier.classify(productName, fullText)

    return ParsedPriceTag(
      name = productName,
      price = mainPrice,
      category = category,
      measure = measureResult.displayMeasure,
      unitPriceInfo = unitPriceInfo,
      extraDetails = extraDetails.distinct().take(4),
      barcode = barcode,
      rawText = fullText,
    )
  }

  private fun mergeSplitPriceLines(lines: List<OcrLine>): List<OcrLine> {
    if (lines.size <= 1) return lines
    val merged = mutableListOf<OcrLine>()
    var i = 0
    while (i < lines.size) {
      val current = lines[i]
      val next = lines.getOrNull(i + 1)

      if (next != null) {
        // Case 1: "R$" alone followed by "12,90"
        if (Regex("""(?i)^R\s*[\x24S§5]$""").matches(current.text) &&
          Regex("""^\d{1,4}\s*[,.]\s*\d{2}.*$""").matches(next.text)
        ) {
          merged.add(
            current.copy(
              text = "R$ ${next.text}",
              height = maxOf(current.height, next.height),
              width = current.width + next.width,
            )
          )
          i += 2
          continue
        }

        // Case 2: "R$ 27" or "27" followed by ",90" or ".90" (superscript cents on big shelf tags)
        val intOnlyMatch = Regex("""(?i)^(R\s*[\x24S§5]\s*)?(\d{1,4})$""").matchEntire(current.text)
        val centsOnlyMatch = Regex("""^([,.])\s*(\d{2})$""").matchEntire(next.text)
        if (intOnlyMatch != null && centsOnlyMatch != null) {
          val prefix = if (intOnlyMatch.groupValues[1].isNotBlank()) "R$ " else ""
          val combined = "$prefix${intOnlyMatch.groupValues[2]},${centsOnlyMatch.groupValues[2]}"
          merged.add(
            current.copy(
              text = combined,
              height = maxOf(current.height, next.height),
              width = current.width + next.width,
            )
          )
          i += 2
          continue
        }
      }

      merged.add(current)
      i++
    }
    return merged
  }

  private data class MeasureExtraction(
    val displayMeasure: String,
    val weightGrams: Double? = null,
    val volumeMl: Double? = null,
    val packCount: Int? = null,
    val isBulkKg: Boolean = false,
  )

  private fun extractMeasure(lines: List<OcrLine>, forcedBulkKg: Boolean): MeasureExtraction {
    // Filter out lines that are strictly unit-price disclosures ("PREÇO POR KG: R$ 5,58")
    val productLinesText = lines
      .filterNot { line ->
        Regex("""(?i)\b(?:pre[çc]o\s+(?:por|do)|valor\s+por)\s+(?:kg|quilo|litro|l|100\s*g|100\s*ml|un)\b""").containsMatchIn(line.text) ||
          Regex("""(?i)R\s*[\x24S§5]?\s*\d+[,.]\d{2}\s*/\s*(?:kg|g|100\s*g|l|lt|litro|ml|un)""").containsMatchIn(line.text)
      }
      .joinToString(" ") { it.text }

    // Check multipack like "12x350ml" or "6 x 200g"
    MULTI_PACK_REGEX.find(productLinesText)?.let { m ->
      val count = m.groupValues[1].toIntOrNull()
      val qty = m.groupValues[2].replace(",", ".").toDoubleOrNull()
      val unit = normalizeMeasureUnit(m.groupValues[3])
      if (count != null && qty != null && count > 1) {
        val qtyStr = formatCompactNumber(qty)
        val totalGrams = toGrams(qty * count, unit)
        val totalMl = toMilliliters(qty * count, unit)
        return MeasureExtraction(
          displayMeasure = "$count × $qtyStr $unit",
          weightGrams = totalGrams,
          volumeMl = totalMl,
          packCount = count,
        )
      }
    }

    var weightGrams: Double? = null
    var volumeMl: Double? = null
    var weightVolumeDisplay: String? = null

    WEIGHT_VOLUME_REGEX.find(productLinesText)?.let { m ->
      val qty = m.groupValues[1].replace(",", ".").toDoubleOrNull()
      val unit = normalizeMeasureUnit(m.groupValues[2])
      if (qty != null && qty > 0.0) {
        weightVolumeDisplay = "${formatCompactNumber(qty)} $unit"
        weightGrams = toGrams(qty, unit)
        volumeMl = toMilliliters(qty, unit)
      }
    }

    var packCount: Int? = null
    var packDisplay: String? = null
    PACK_REGEX.find(productLinesText)?.let { m ->
      val count = m.groupValues[1].toIntOrNull()
      val rawUnit = m.groupValues[2].lowercase()
      if (count != null && count > 1 && !Regex("""(?i)a\s+partir\s+de\s+$count""").containsMatchIn(productLinesText)) {
        packCount = count
        val normalizedPackUnit = when {
          rawUnit.startsWith("un") -> "un"
          rawUnit.startsWith("rolo") -> "rolos"
          rawUnit.startsWith("folha") -> "folhas"
          rawUnit.startsWith("c") -> "cáps."
          rawUnit.startsWith("sach") -> "sachês"
          rawUnit.startsWith("lata") -> "latas"
          rawUnit.startsWith("garrafa") -> "garrafas"
          else -> "un"
        }
        packDisplay = "$count $normalizedPackUnit"
      }
    }

    if (weightVolumeDisplay != null && packDisplay != null) {
      // Multiply total weight/volume if pack has multiple items (e.g. 6 un of 330 ml)
      val multiplier = packCount ?: 1
      return MeasureExtraction(
        displayMeasure = "$packDisplay • $weightVolumeDisplay",
        weightGrams = weightGrams?.let { it * multiplier },
        volumeMl = volumeMl?.let { it * multiplier },
        packCount = packCount,
      )
    }

    val wvDisplay = weightVolumeDisplay
    if (wvDisplay != null) {
      return MeasureExtraction(
        displayMeasure = wvDisplay,
        weightGrams = weightGrams,
        volumeMl = volumeMl,
      )
    }

    val pDisplay = packDisplay
    if (pDisplay != null) {
      return MeasureExtraction(
        displayMeasure = pDisplay,
        packCount = packCount,
      )
    }

    if (forcedBulkKg || BULK_KG_REGEX.containsMatchIn(productLinesText)) {
      return MeasureExtraction(
        displayMeasure = "1 kg",
        weightGrams = 1000.0,
        isBulkKg = true,
      )
    }

    return MeasureExtraction(displayMeasure = "")
  }

  private fun computeUnitPriceInfo(
    price: Double,
    weightGrams: Double?,
    volumeMl: Double?,
    packCount: Int?,
  ): String {
    if (weightGrams != null && weightGrams > 0.0) {
      // Avoid redundant "R$ 7,99/kg" when item is already 1 kg unless helpful; actually showing R$/kg is always helpful!
      val perKg = price / (weightGrams / 1000.0)
      if (perKg in 0.10..9999.99) {
        return "${PriceFormatter.formatBrl(perKg)}/kg"
      }
    }
    if (volumeMl != null && volumeMl > 0.0) {
      val perLiter = price / (volumeMl / 1000.0)
      if (perLiter in 0.10..9999.99) {
        return "${PriceFormatter.formatBrl(perLiter)}/L"
      }
    }
    if (packCount != null && packCount > 1) {
      val perUnit = price / packCount
      if (perUnit in 0.05..9999.99) {
        return "${PriceFormatter.formatBrl(perUnit)}/un"
      }
    }
    return ""
  }

  private fun extractProductName(
    lines: List<OcrLine>,
    priceLineIndices: Set<Int>,
    mainPriceIndex: Int,
  ): String {
    val nameParts = mutableListOf<String>()

    lines.forEachIndexed { index, line ->
      val text = line.text.trim()
      if (text.length < 2) return@forEachIndexed
      if (NOISE_ONLY_REGEX.matches(text)) return@forEachIndexed
      if (DATE_REGEX.matches(text)) return@forEachIndexed
      if (Regex("""^\d[\d\s\-./]*$""").matches(text)) return@forEachIndexed
      if (Regex("""(?i)^(?:c[óo]d\.?|ean|sku|plu|origem|validade|val\.?|lote|pre[çc]o\s+por|valor\s+por|a\s+partir\s+de|varejo\s+atacado)\b""").containsMatchIn(text)) {
        return@forEachIndexed
      }

      // If this line has a price, only keep non-price descriptive text if it has enough letters
      var cleaned = if (index in priceLineIndices) {
        var stripped = PRICE_REGEX.replace(text, " ")
        stripped = UNIT_PRICE_SUFFIX_REGEX.replace(stripped, " ")
        stripped = Regex("""(?i)\b(?:R\s*[\x24S§5]|por|de|antes|varejo|atacado|clube|cada|unid\.?)\b""").replace(stripped, " ")
        stripped
      } else {
        text
      }

      // Strip promo banners and barcodes from name lines
      cleaned = PROMO_BANNER_REGEX.replace(cleaned, " ")
      cleaned = BARCODE_REGEX.replace(cleaned, " ")
      cleaned = Regex("""(?i)\b(?:c[óo]d\.?:?\s*\d+|varejo|atacado)\b""").replace(cleaned, " ")
      cleaned = cleaned.replace(Regex("""[|_*•]+"""), " ").replace(Regex("""\s+"""), " ").trim(' ', '-', ':', '/', '.')

      val letterCount = cleaned.count { it.isLetter() }
      // Prefer lines above or near the price that contain real alphabetic words
      if (letterCount >= 3 && !NOISE_ONLY_REGEX.matches(cleaned)) {
        // Avoid adding footer lines far below the price if we already have a strong product title
        if (index > mainPriceIndex && nameParts.isNotEmpty() && cleaned.length < 6) {
          return@forEachIndexed
        }
        nameParts.add(cleaned)
      }
    }

    if (nameParts.isEmpty()) return ""

    // Combine descriptive lines to preserve the complete product name from the shelf tag
    val combined = nameParts.take(4).joinToString(" ")
      .replace(Regex("""\s+"""), " ")
      .trim()

    return formatBrazilianTitleCase(combined).trim()
  }

  private fun formatBrazilianTitleCase(input: String): String {
    val words = input.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return words.mapIndexed { idx, rawWord ->
      val upper = rawWord.uppercase(Locale.forLanguageTag("pt-BR"))
      val lower = rawWord.lowercase(Locale.forLanguageTag("pt-BR"))
      when {
        // Preserve compact measurement tokens like "5kg", "500g", "1L", "350ml"
        Regex("""^\d+(?:[.,]\d+)?(?:kg|g|gr|mg|ml|l|lt|un)$""", RegexOption.IGNORE_CASE).matches(rawWord) -> {
          rawWord.lowercase(Locale.forLanguageTag("pt-BR")).replace(Regex("(?<=\\d)l$"), "L")
        }
        upper in UPPERCASE_ACRONYMS -> upper
        idx > 0 && lower in LOWERCASE_PT_WORDS -> lower
        rawWord.contains("-") -> rawWord.split("-").joinToString("-") { part ->
          part.lowercase(Locale.forLanguageTag("pt-BR")).replaceFirstChar { it.titlecase(Locale.forLanguageTag("pt-BR")) }
        }
        else -> lower.replaceFirstChar { it.titlecase(Locale.forLanguageTag("pt-BR")) }
      }
    }.joinToString(" ")
  }

  private fun extractUnitLabel(text: String): String? {
    val m = Regex("""(?i)(?:\/\s*|por\s+|do\s+)(100\s*g|100\s*ml|kg|quilo|kilo|g|l|lt|litro|ml|un|und|unid\.?)""").find(text)
    if (m != null) return normalizeUnitDenominator(m.groupValues[1])
    if (Regex("""(?i)\b(?:kg|quilo)\s+R\s*[\x24S§5]""").containsMatchIn(text)) return "kg"
    if (Regex("""(?i)\bunid\.?\s+R\s*[\x24S§5]""").containsMatchIn(text)) return "un"
    return null
  }

  private fun extractLocalUnit(afterMatch: String): String? {
    val m = Regex("""(?i)^/\s*(100\s*g|100\s*ml|kg|quilo|kilo|g|l|lt|litro|ml|un|und|unid\.?)""").find(afterMatch)
    return m?.groupValues?.get(1)
  }

  private fun normalizeUnitDenominator(raw: String?): String {
    if (raw == null) return "un"
    val clean = raw.lowercase().replace(" ", "").trimEnd('.')
    return when {
      clean == "100g" -> "100g"
      clean == "100ml" -> "100ml"
      clean.startsWith("kg") || clean.startsWith("quil") || clean.startsWith("kil") -> "kg"
      clean == "g" -> "g"
      clean == "ml" -> "ml"
      clean.startsWith("l") -> "L"
      else -> "un"
    }
  }

  private fun normalizeMeasureUnit(raw: String): String {
    val clean = raw.lowercase().trimEnd('.')
    return when {
      clean.startsWith("kg") || clean.startsWith("kil") || clean.startsWith("quil") -> "kg"
      clean == "mg" -> "mg"
      clean == "g" || clean == "gr" || clean.startsWith("gram") -> "g"
      clean == "ml" -> "ml"
      clean.startsWith("l") -> "L"
      else -> clean
    }
  }

  private fun toGrams(qty: Double, unit: String): Double? = when (unit) {
    "kg" -> qty * 1000.0
    "g" -> qty
    "mg" -> qty / 1000.0
    else -> null
  }

  private fun toMilliliters(qty: Double, unit: String): Double? = when (unit) {
    "L" -> qty * 1000.0
    "ml" -> qty
    else -> null
  }

  private fun formatCompactNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
      value.toInt().toString()
    } else {
      String.format(Locale.forLanguageTag("pt-BR"), "%.2f", value).trimEnd('0').trimEnd(',')
    }
  }
}
