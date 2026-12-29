package com.listascan.app.scanner

import com.listascan.app.data.OcrLine
import com.listascan.app.data.ProductCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceTagParserTest {

  @Test
  fun parsesStandardBrazilianRiceTagWithWeightUnitPriceAndCategory() {
    val lines = listOf(
      OcrLine("ARROZ BRANCO TIPO 1", top = 10, height = 26),
      OcrLine("TIO JOAO 5KG", top = 40, height = 26),
      OcrLine("R$ 27,90", top = 80, height = 74),
      OcrLine("PREÇO POR KG: R$ 5,58", top = 165, height = 18),
      OcrLine("7891234567890", top = 190, height = 14),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(27.90, parsed!!.price, 0.001)
    assertEquals("Arroz Branco Tipo 1 Tio Joao 5kg", parsed.name)
    assertEquals(ProductCategory.ALIMENTACAO, parsed.category)
    assertEquals("5 kg", parsed.measure)
    assertEquals("R$ 5,58/kg", parsed.unitPriceInfo)
    assertEquals("7891234567890", parsed.barcode)
  }

  @Test
  fun parsesOfferTagIgnoringOldDePriceAndCapturingExtras() {
    val lines = listOf(
      OcrLine("OFERTA", top = 5, height = 22),
      OcrLine("CAFE PILAO TRADICIONAL 500G", top = 32, height = 24),
      OcrLine("DE R$ 22,90", top = 65, height = 20),
      OcrLine("POR R$ 17,98", top = 95, height = 68),
      OcrLine("R$ 35,96 / KG", top = 175, height = 16),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(17.98, parsed!!.price, 0.001)
    assertEquals(ProductCategory.ALIMENTACAO, parsed.category)
    assertEquals("500 g", parsed.measure)
    assertEquals("R$ 35,96/kg", parsed.unitPriceInfo)
    assertTrue(parsed.extraDetails.contains("Oferta"))
    assertTrue(parsed.extraDetails.any { it.contains("De R$ 22,90") })
  }

  @Test
  fun parsesBulkProduceSoldByKg() {
    val lines = listOf(
      OcrLine("BANANA PRATA KG", top = 10, height = 28),
      OcrLine("KG R$ 7,99", top = 50, height = 64),
      OcrLine("ORIGEM: SP", top = 130, height = 16),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(7.99, parsed!!.price, 0.001)
    assertEquals(ProductCategory.ALIMENTACAO, parsed.category)
    assertEquals("1 kg", parsed.measure)
    assertEquals("R$ 7,99/kg", parsed.unitPriceInfo)
    assertTrue(parsed.name.contains("Banana Prata"))
  }

  @Test
  fun mergesSplitSuperscriptCentsAndComputesPerLiter() {
    val lines = listOf(
      OcrLine("REFRIGERANTE COCA-COLA ORIGINAL", top = 10, height = 24),
      OcrLine("PET 2L", top = 38, height = 22),
      OcrLine("R$ 9", top = 75, height = 72),
      OcrLine(",49", top = 78, height = 34),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(9.49, parsed!!.price, 0.001)
    assertEquals(ProductCategory.BEBIDAS, parsed.category)
    assertEquals("2 L", parsed.measure)
    assertEquals("R$ 4,75/L", parsed.unitPriceInfo)
    assertTrue(parsed.name.contains("Coca-Cola"))
  }

  @Test
  fun parsesPackWithMultipleUnitsAndVolume() {
    val lines = listOf(
      OcrLine("CERVEJA HEINEKEN LONG NECK 330ML", top = 10, height = 24),
      OcrLine("PACK C/ 6 UN", top = 38, height = 22),
      OcrLine("R$ 38,94", top = 75, height = 66),
      OcrLine("UNID. R$ 6,49", top = 150, height = 18),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(38.94, parsed!!.price, 0.001)
    assertEquals(ProductCategory.BEBIDAS, parsed.category)
    assertEquals("6 un • 330 ml", parsed.measure)
    assertEquals("R$ 6,49/un", parsed.unitPriceInfo)
  }

  @Test
  fun parsesPersonalHygieneAndCleaningTagsWithCategories() {
    val soap = PriceTagParser.parse(
      listOf(
        OcrLine("SABONETE DOVE ORIGINAL 90G", top = 10, height = 24),
        OcrLine("R$ 4,29", top = 50, height = 60),
      )
    )
    assertNotNull(soap)
    assertEquals(ProductCategory.HIGIENE_PESSOAL, soap!!.category)
    assertEquals("90 g", soap.measure)
    assertEquals(4.29, soap.price, 0.001)

    val detergent = PriceTagParser.parse(
      listOf(
        OcrLine("DETERGENTE YPE NEUTRO 500ML", top = 10, height = 24),
        OcrLine("R$ 2,69", top = 50, height = 60),
      )
    )
    assertNotNull(detergent)
    assertEquals(ProductCategory.LIMPEZA, detergent!!.category)
    assertEquals("500 ml", detergent.measure)
  }

  @Test
  fun parsesAtacarejoVarejoAndAtacadoPrices() {
    val lines = listOf(
      OcrLine("LEITE INTEGRAL PIRACANJUBA 1L", top = 10, height = 26),
      OcrLine("VAREJO R$ 4,89", top = 50, height = 56),
      OcrLine("ATACADO R$ 4,49", top = 115, height = 38),
      OcrLine("A PARTIR DE 12 UN", top = 160, height = 18),
    )

    val parsed = PriceTagParser.parse(lines)
    assertNotNull(parsed)
    assertEquals(4.89, parsed!!.price, 0.001)
    assertEquals(ProductCategory.ALIMENTACAO, parsed.category)
    assertEquals("1 L", parsed.measure)
    assertTrue(parsed.extraDetails.any { it.contains("Atacado R$ 4,49") })
    assertTrue(parsed.extraDetails.any { it.contains("12 un") })
  }

  @Test
  fun ignoresWeightsAndDatesWhenNoPriceExists() {
    val lines = listOf(
      OcrLine("VALIDADE 23/12/2026", top = 10, height = 20),
      OcrLine("PESO 1,5 KG", top = 40, height = 20),
    )
    assertNull(PriceTagParser.parse(lines))
  }
}
