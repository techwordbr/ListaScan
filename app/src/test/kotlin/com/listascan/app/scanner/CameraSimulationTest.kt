package com.listascan.app.scanner

import com.listascan.app.data.CartItem
import com.listascan.app.data.OcrLine
import com.listascan.app.data.ProductCategory
import com.listascan.app.ui.CartUiState
import com.listascan.app.util.PriceFormatter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end camera capture and supermarket shopping trip simulation suite.
 * Exercises ROI viewfinder filtering, multi-frame stability with OCR flicker,
 * auto-add + duplicate cooldown, real-world Brazilian price tags, categorization,
 * category filtering, running totals, editing/undo, and JSON persistence roundtrip.
 */
class CameraSimulationTest {

  @Test
  fun simulatesPortraitCameraFrameIgnoringNeighboringShelfTags() {
    // Simulated 720x1280 portrait camera frame with 3 shelf tags visible at once
    val frameWidth = 720
    val frameHeight = 1280

    val positionedLines = listOf(
      // Upper shelf neighbor (outside reticle: top 30..130)
      PositionedOcrLine(
        OcrLine("FEIJAO CARIOCA CAMIL 1KG", top = 30, left = 40, height = 28, width = 500),
        BoundingBox(40, 30, 540, 58),
      ),
      PositionedOcrLine(
        OcrLine("R$ 8,99", top = 70, left = 200, height = 56, width = 240),
        BoundingBox(200, 70, 440, 126),
      ),
      // Target shelf tag inside centered reticle (top 260..500, within 14%..58% of 1280 = 179..742)
      PositionedOcrLine(
        OcrLine("ARROZ BRANCO TIPO 1 TIO JOAO 5KG", top = 280, left = 60, height = 30, width = 600),
        BoundingBox(60, 280, 660, 310),
      ),
      PositionedOcrLine(
        OcrLine("R$ 27,90", top = 340, left = 180, height = 84, width = 340),
        BoundingBox(180, 340, 520, 424),
      ),
      PositionedOcrLine(
        OcrLine("PREÇO POR KG: R$ 5,58", top = 440, left = 160, height = 22, width = 360),
        BoundingBox(160, 440, 520, 462),
      ),
      // Lower shelf neighbor (outside reticle: top 860..990)
      PositionedOcrLine(
        OcrLine("MACARRAO GALO ESPAGUETE 500G", top = 860, left = 50, height = 28, width = 540),
        BoundingBox(50, 860, 590, 888),
      ),
      PositionedOcrLine(
        OcrLine("R$ 4,49", top = 910, left = 220, height = 60, width = 220),
        BoundingBox(220, 910, 440, 970),
      ),
    )

    val detected = RoiTagExtractor.extractBestTag(positionedLines, frameWidth, frameHeight)
    assertNotNull(detected)
    assertEquals(27.90, detected!!.price, 0.001)
    assertEquals("Arroz Branco Tipo 1 Tio Joao 5kg", detected.name)
    assertEquals("5 kg", detected.measure)
    assertEquals("R$ 5,58/kg", detected.unitPriceInfo)
    assertEquals(ProductCategory.ALIMENTACAO, detected.category)
  }

  @Test
  fun simulatesMultiFrameCameraTremorOcrFlickerAutoAddAndCooldown() {
    val tracker = ScanStabilityTracker(requiredStableFrames = 3, sameTagCooldownMs = 4500L)

    // Frame 1 (t=0ms): slight OCR blur on "BRANCO" -> "BRANC"
    val f1 = PriceTagParser.parse(
      listOf(
        OcrLine("ARROZ BRANC TIPO 1 TIO JOAO 5KG", top = 10, height = 24),
        OcrLine("R$ 27,90", top = 50, height = 70),
      )
    )!!
    val r1 = tracker.onFrame(f1, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 0L)
    assertEquals(1, r1.stableFrames)
    assertFalse(r1.shouldAutoAdd)

    // Frame 2 (t=300ms): crystal-clear frame with full metadata
    val f2 = PriceTagParser.parse(
      listOf(
        OcrLine("OFERTA", top = 5, height = 20),
        OcrLine("ARROZ BRANCO TIPO 1 TIO JOAO 5KG", top = 30, height = 26),
        OcrLine("R$ 27,90", top = 70, height = 74),
        OcrLine("PREÇO POR KG: R$ 5,58", top = 155, height = 18),
      )
    )!!
    val r2 = tracker.onFrame(f2, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 300L)
    assertEquals(2, r2.stableFrames)
    assertFalse(r2.shouldAutoAdd)

    // Frame 3 (t=600ms): minor flicker "TIPO 1" -> "TIPO I" without weight line
    val f3 = PriceTagParser.parse(
      listOf(
        OcrLine("ARROZ BRANCO TIPO I TIO JOAO", top = 10, height = 24),
        OcrLine("R$ 27,90", top = 50, height = 70),
      )
    )!!
    val r3 = tracker.onFrame(f3, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 600L)
    assertTrue("Should auto-add after 3 consistent frames despite 1-char OCR flicker", r3.shouldAutoAdd)
    assertNotNull(r3.tagToCommit)
    // Must select the richest read (Frame 2) with full name, 5 kg, R$ 5,58/kg and Oferta!
    assertEquals("Arroz Branco Tipo 1 Tio Joao 5kg", r3.tagToCommit!!.name)
    assertEquals("5 kg", r3.tagToCommit!!.measure)
    assertEquals("R$ 5,58/kg", r3.tagToCommit!!.unitPriceInfo)
    assertTrue(r3.tagToCommit!!.extraDetails.contains("Oferta"))

    // Frame 4 (t=1200ms) while confirmation banner is visible -> must NOT re-add
    val r4 = tracker.onFrame(f2, autoAddEnabled = true, inConfirmationWindow = true, nowMs = 1200L)
    assertFalse(r4.shouldAutoAdd)
    assertEquals(0, r4.stableFrames)

    // Frame 5 (t=3200ms) after banner closes, still inside 4.5s cooldown -> must NOT double-add
    val r5 = tracker.onFrame(f3, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 3200L)
    assertFalse(r5.shouldAutoAdd)
    assertEquals(0, r5.stableFrames)

    // Frame 6-8 (t=3500..4100ms): user aims at a DIFFERENT shelf tag (Sabonete Dove) -> immediately tracks & adds!
    val soap = PriceTagParser.parse(
      listOf(
        OcrLine("SABONETE DOVE ORIGINAL 90G", top = 10, height = 24),
        OcrLine("R$ 4,29", top = 50, height = 64),
      )
    )!!
    assertFalse(tracker.onFrame(soap, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 3500L).shouldAutoAdd)
    assertFalse(tracker.onFrame(soap, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 3800L).shouldAutoAdd)
    val rSoap = tracker.onFrame(soap, autoAddEnabled = true, inConfirmationWindow = false, nowMs = 4100L)
    assertTrue(rSoap.shouldAutoAdd)
    assertEquals(ProductCategory.HIGIENE_PESSOAL, rSoap.tagToCommit!!.category)
    assertEquals(4.29, rSoap.tagToCommit!!.price, 0.001)
  }

  @Test
  fun simulatesFullBrazilianSupermarketShoppingTripAndCartOperations() {
    val simulatedShelfTags = listOf(
      listOf(
        OcrLine("ARROZ BRANCO TIPO 1 TIO JOAO 5KG", top = 10, height = 26),
        OcrLine("R$ 27,90", top = 50, height = 74),
        OcrLine("PREÇO POR KG: R$ 5,58", top = 135, height = 18),
      ),
      listOf(
        OcrLine("OFERTA", top = 5, height = 22),
        OcrLine("CAFE PILAO TRADICIONAL 500G", top = 32, height = 24),
        OcrLine("DE R$ 22,90", top = 65, height = 20),
        OcrLine("POR R$ 17,98", top = 95, height = 68),
      ),
      listOf(
        OcrLine("PICANHA BOVINA RESFRIADA KG", top = 10, height = 26),
        OcrLine("R$ 69,90", top = 55, height = 72),
      ),
      // Missing comma OCR on big yellow price tag ("R$ 9 49")
      listOf(
        OcrLine("REFRIGERANTE COCA-COLA ZERO 2L", top = 10, height = 24),
        OcrLine("R$ 9 49", top = 50, height = 70),
      ),
      listOf(
        OcrLine("SABONETE DOVE ORIGINAL 90G", top = 10, height = 24),
        OcrLine("R$ 4,29", top = 50, height = 64),
      ),
      listOf(
        OcrLine("PAPEL HIGIENICO NEVE FOLHA DUPLA 12 ROLOS", top = 10, height = 24),
        OcrLine("R$ 21,90", top = 50, height = 64),
      ),
      listOf(
        OcrLine("SABAO EM PO OMO LAVAGEM PERFEITA 1,6KG", top = 10, height = 24),
        OcrLine("R$ 23,90", top = 50, height = 66),
      ),
      listOf(
        OcrLine("RACAO PEDIGREE ADULTO CARNE 3KG", top = 10, height = 24),
        OcrLine("R$ 42,50", top = 50, height = 66),
      ),
    )

    val tracker = ScanStabilityTracker(requiredStableFrames = 3, sameTagCooldownMs = 4500L)
    val cartItems = mutableListOf<CartItem>()
    var simTimeMs = 1000L

    for (tagLines in simulatedShelfTags) {
      val parsed = PriceTagParser.parse(tagLines)
      assertNotNull("Expected valid parse for $tagLines", parsed)
      var committed = false
      repeat(3) {
        val res = tracker.onFrame(parsed, autoAddEnabled = true, inConfirmationWindow = false, nowMs = simTimeMs)
        simTimeMs += 300L
        if (res.shouldAutoAdd && res.tagToCommit != null) {
          val tag = res.tagToCommit!!
          cartItems.add(
            0,
            CartItem(
              name = tag.displayNameOrFallback(),
              price = tag.price,
              quantity = 1,
              category = tag.category,
              measure = tag.measure,
              unitPriceInfo = tag.unitPriceInfo,
              extraDetails = tag.extraDetails,
              barcode = tag.barcode,
              rawTagText = tag.rawText,
            )
          )
          committed = true
        }
      }
      assertTrue("Tag ${parsed!!.name} should auto-add after 3 frames", committed)
      simTimeMs += 1000L
    }

    // Verify full cart running sum & categorization
    val state = CartUiState(items = cartItems)
    assertEquals(8, state.itemCount)
    assertEquals(8, state.totalUnits)
    // 27.90 + 17.98 + 69.90 + 9.49 + 4.29 + 21.90 + 23.90 + 42.50 = 217.86
    assertEquals(217.86, state.totalPrice, 0.001)

    // Filter: Só Alimentação
    val foodState = state.copy(selectedCategory = ProductCategory.ALIMENTACAO)
    assertEquals(3, foodState.filteredItems.size)
    assertEquals(115.78, foodState.filteredTotalPrice, 0.001)

    // Filter: Só Higiene Pessoal
    val hygieneState = state.copy(selectedCategory = ProductCategory.HIGIENE_PESSOAL)
    assertEquals(2, hygieneState.filteredItems.size)
    assertEquals(26.19, hygieneState.filteredTotalPrice, 0.001)

    // Filter: Só Limpeza
    val cleaningState = state.copy(selectedCategory = ProductCategory.LIMPEZA)
    assertEquals(1, cleaningState.filteredItems.size)
    assertEquals(23.90, cleaningState.filteredTotalPrice, 0.001)

    // Filter: Só Bebidas
    val drinksState = state.copy(selectedCategory = ProductCategory.BEBIDAS)
    assertEquals(1, drinksState.filteredItems.size)
    assertEquals(9.49, drinksState.filteredTotalPrice, 0.001)

    // Filter: Só Pet
    val petState = state.copy(selectedCategory = ProductCategory.PET)
    assertEquals(1, petState.filteredItems.size)
    assertEquals(42.50, petState.filteredTotalPrice, 0.001)

    // Simulate editing an item (changing soap quantity to 3 and adjusting price to 4.50)
    val soapItem = state.items.first { it.name.contains("Dove") }
    val editedItems = state.items.map {
      if (it.id == soapItem.id) it.copy(quantity = 3, price = 4.50) else it
    }
    val editedState = CartUiState(items = editedItems)
    assertEquals(10, editedState.totalUnits)
    // 217.86 - 4.29 + (3 * 4.50) = 227.07
    assertEquals(227.07, editedState.totalPrice, 0.001)

    // Simulate JSON persistence roundtrip (exact serializer used by CartRepository)
    val json = Json { ignoreUnknownKeys = true }
    val encoded = json.encodeToString(editedItems)
    val decoded = json.decodeFromString<List<CartItem>>(encoded)
    assertEquals(editedItems.size, decoded.size)
    assertEquals(editedState.totalPrice, CartUiState(items = decoded).totalPrice, 0.001)
    assertEquals(
      editedItems.map { it.category },
      decoded.map { it.category },
    )
  }

  @Test
  fun simulatesNoisyOcrSymbolsThousandsCloseUpAndGarbageFrames() {
    // OCR misreads "R$" as "RS" or "R5"
    val rsMisread = PriceTagParser.parse(
      listOf(
        OcrLine("LEITE INTEGRAL ITALAC 1L", top = 10, height = 24),
        OcrLine("RS 5,49", top = 50, height = 64),
      )
    )
    assertNotNull(rsMisread)
    assertEquals(5.49, rsMisread!!.price, 0.001)
    assertEquals(ProductCategory.ALIMENTACAO, rsMisread.category)

    val r5Misread = PriceTagParser.parse(
      listOf(
        OcrLine("ACUCAR REFINADO UNIAO 1KG", top = 10, height = 24),
        OcrLine("R5 4,79", top = 50, height = 64),
      )
    )
    assertNotNull(r5Misread)
    assertEquals(4.79, r5Misread!!.price, 0.001)

    // Price-only zoomed-in capture
    val priceOnly = PriceTagParser.parse(listOf(OcrLine("R$ 14,90", top = 20, height = 80)))
    assertNotNull(priceOnly)
    assertEquals(14.90, priceOnly!!.price, 0.001)
    assertEquals("Item escaneado", priceOnly.displayNameOrFallback())

    // High-value Brazilian thousands separator
    val thousands = PriceTagParser.parse(
      listOf(
        OcrLine("FRITADEIRA AIR FRYER PHILIPS", top = 10, height = 24),
        OcrLine("R$ 1.299,90", top = 50, height = 74),
      )
    )
    assertNotNull(thousands)
    assertEquals(1299.90, thousands!!.price, 0.001)

    // Garbage / barcode-only / date-only frames must return null
    assertNull(PriceTagParser.parse(listOf(OcrLine("7891000100103", top = 10, height = 24))))
    assertNull(PriceTagParser.parse(listOf(OcrLine("VAL 15/01/2027", top = 10, height = 24))))
    assertNull(PriceTagParser.parse(listOf(OcrLine("||| --- ***", top = 10, height = 24))))

    // Verify Brazilian Portuguese TTS & user price parsing helpers
    assertEquals("27 reais e 90 centavos", PriceFormatter.formatSpokenPrice(27.90))
    assertEquals("1 real e 50 centavos", PriceFormatter.formatSpokenPrice(1.50))
    assertEquals("5 quilos", PriceFormatter.formatSpokenMeasure("5 kg"))
    assertEquals("1 litro", PriceFormatter.formatSpokenMeasure("1 L"))
    assertEquals(1234.56, PriceFormatter.parseUserPrice("R$ 1.234,56")!!, 0.001)
  }
}
