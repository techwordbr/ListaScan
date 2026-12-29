package com.listascan.app.scanner

import com.listascan.app.data.ParsedPriceTag
import kotlin.math.roundToLong

/**
 * Tracks consecutive camera OCR frames so auto-add triggers reliably even when
 * minor 1-2 character OCR flickers occur on small product-name text, while still
 * preventing accidental duplicate additions of the same shelf tag.
 */
class ScanStabilityTracker(
  private val requiredStableFrames: Int = 3,
  private val sameTagCooldownMs: Long = 4500L,
) {
  data class FrameResult(
    val bestTag: ParsedPriceTag?,
    val stableFrames: Int,
    val shouldAutoAdd: Boolean,
    val tagToCommit: ParsedPriceTag? = null,
  ) {
    val progress: Float
      get() = stableFrames.toFloat() / 3f
  }

  private var currentBestTag: ParsedPriceTag? = null
  private var stableFrames: Int = 0
  private var lastCommittedTag: ParsedPriceTag? = null
  private var lastCommittedAtMs: Long = 0L

  fun onFrame(
    tag: ParsedPriceTag?,
    autoAddEnabled: Boolean,
    inConfirmationWindow: Boolean,
    nowMs: Long,
  ): FrameResult {
    if (tag == null) {
      if (stableFrames > 0) stableFrames = (stableFrames - 1).coerceAtLeast(0)
      if (stableFrames == 0) currentBestTag = null
      return FrameResult(
        bestTag = currentBestTag,
        stableFrames = stableFrames,
        shouldAutoAdd = false,
      )
    }

    val isRecentDuplicate = lastCommittedTag != null &&
      (nowMs - lastCommittedAtMs) < sameTagCooldownMs &&
      isSameShelfTag(lastCommittedTag!!, tag)

    if (inConfirmationWindow || isRecentDuplicate) {
      stableFrames = 0
      currentBestTag = tag
      return FrameResult(
        bestTag = tag,
        stableFrames = 0,
        shouldAutoAdd = false,
      )
    }

    val previous = currentBestTag
    if (previous != null && isSameShelfTag(previous, tag)) {
      stableFrames = (stableFrames + 1).coerceAtMost(requiredStableFrames)
      currentBestTag = pickRicherTag(previous, tag)
    } else {
      stableFrames = 1
      currentBestTag = tag
    }

    val best = currentBestTag!!
    if (autoAddEnabled && stableFrames >= requiredStableFrames) {
      markCommitted(best, nowMs)
      return FrameResult(
        bestTag = best,
        stableFrames = 0,
        shouldAutoAdd = true,
        tagToCommit = best,
      )
    }

    return FrameResult(
      bestTag = best,
      stableFrames = stableFrames,
      shouldAutoAdd = false,
    )
  }

  fun markCommitted(tag: ParsedPriceTag, nowMs: Long) {
    lastCommittedTag = tag
    lastCommittedAtMs = nowMs
    stableFrames = 0
  }

  fun clearCooldown() {
    lastCommittedTag = null
    lastCommittedAtMs = 0L
  }

  companion object {
    /**
     * Two OCR reads represent the same shelf tag when they share the exact price in cents
     * and either have compatible product names (tolerating minor OCR character flickers)
     * or at least one frame read only the price without a name.
     */
    fun isSameShelfTag(a: ParsedPriceTag, b: ParsedPriceTag): Boolean {
      val centsA = (a.price * 100.0).roundToLong()
      val centsB = (b.price * 100.0).roundToLong()
      if (centsA != centsB) return false

      val wordsA = normalizeWords(a.name)
      val wordsB = normalizeWords(b.name)
      if (wordsA.isEmpty() || wordsB.isEmpty()) return true

      // Same shelf tag if they share at least one meaningful word (>= 3 chars) or high prefix overlap
      val shared = wordsA.intersect(wordsB)
      if (shared.isNotEmpty()) return true

      // Fallback: check token prefix similarity (e.g. "arroz" vs "arr0z" / "branco" vs "branc")
      for (wa in wordsA) {
        for (wb in wordsB) {
          if (wa.length >= 4 && wb.length >= 4 && (wa.startsWith(wb.take(4)) || wb.startsWith(wa.take(4)))) {
            return true
          }
        }
      }
      return false
    }

    private fun pickRicherTag(a: ParsedPriceTag, b: ParsedPriceTag): ParsedPriceTag {
      fun richness(t: ParsedPriceTag): Int {
        var score = t.name.length
        if (t.measure.isNotBlank()) score += 20
        if (t.unitPriceInfo.isNotBlank()) score += 15
        score += t.extraDetails.size * 10
        if (t.barcode.isNotBlank()) score += 8
        return score
      }
      return if (richness(b) >= richness(a)) b else a
    }

    private fun normalizeWords(name: String): Set<String> {
      return name.lowercase()
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .split(Regex("\\s+"))
        .filter { it.length >= 3 }
        .toSet()
    }
  }
}
