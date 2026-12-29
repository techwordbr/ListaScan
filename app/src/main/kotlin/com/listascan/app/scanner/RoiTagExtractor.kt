package com.listascan.app.scanner

import com.listascan.app.data.OcrLine
import com.listascan.app.data.ParsedPriceTag

data class BoundingBox(
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
) {
  val centerX: Int get() = (left + right) / 2
  val centerY: Int get() = (top + bottom) / 2

  fun contains(x: Int, y: Int): Boolean = x in left..right && y in top..bottom

  fun intersects(other: BoundingBox): Boolean {
    return left < other.right && right > other.left && top < other.bottom && bottom > other.top
  }
}

data class PositionedOcrLine(
  val line: OcrLine,
  val box: BoundingBox?,
)

/**
 * Pure Kotlin ROI filter that prioritizes OCR lines inside the camera viewfinder reticle
 * so neighboring supermarket shelf tags don't pollute the detected product or price.
 */
object RoiTagExtractor {

  fun extractBestTag(
    lines: List<PositionedOcrLine>,
    imageWidth: Int,
    imageHeight: Int,
  ): ParsedPriceTag? {
    if (lines.isEmpty()) return null

    val roi = BoundingBox(
      left = (imageWidth * 0.04f).toInt(),
      top = (imageHeight * 0.14f).toInt(),
      right = (imageWidth * 0.96f).toInt(),
      bottom = (imageHeight * 0.58f).toInt(),
    )

    val roiLines = lines
      .filter { (_, box) ->
        if (box == null) true
        else roi.contains(box.centerX, box.centerY) || roi.intersects(box)
      }
      .map { it.line }

    // Prefer lines strictly inside the reticle so neighboring shelf tags are ignored
    PriceTagParser.parse(roiLines)?.let { return it }

    // Fallback to full frame only if the reticle itself contained no readable price
    return PriceTagParser.parse(lines.map { it.line })
  }
}
