package com.listascan.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryClassifierTest {

  @Test
  fun classifiesAlimentacaoItems() {
    assertEquals(ProductCategory.ALIMENTACAO, CategoryClassifier.classify("Arroz Branco Tipo 1 Tio Joao 5kg"))
    assertEquals(ProductCategory.ALIMENTACAO, CategoryClassifier.classify("Café Pilão Tradicional 500g"))
    assertEquals(ProductCategory.ALIMENTACAO, CategoryClassifier.classify("Banana Prata kg"))
    assertEquals(ProductCategory.ALIMENTACAO, CategoryClassifier.classify("Leite Integral Piracanjuba 1L"))
    assertEquals(ProductCategory.ALIMENTACAO, CategoryClassifier.classify("Contra Filé Bovino Resfriado"))
  }

  @Test
  fun classifiesHigienePessoalItems() {
    assertEquals(ProductCategory.HIGIENE_PESSOAL, CategoryClassifier.classify("Sabonete Dove Original 90g"))
    assertEquals(ProductCategory.HIGIENE_PESSOAL, CategoryClassifier.classify("Creme Dental Colgate Total 12"))
    assertEquals(ProductCategory.HIGIENE_PESSOAL, CategoryClassifier.classify("Shampoo Pantene Restauração 400ml"))
    assertEquals(ProductCategory.HIGIENE_PESSOAL, CategoryClassifier.classify("Papel Higiênico Neve Folha Dupla 12 rolos"))
    assertEquals(ProductCategory.HIGIENE_PESSOAL, CategoryClassifier.classify("Desodorante Aerosol Rexona 150ml"))
  }

  @Test
  fun classifiesLimpezaItems() {
    assertEquals(ProductCategory.LIMPEZA, CategoryClassifier.classify("Detergente Líquido Ypê Neutro 500ml"))
    assertEquals(ProductCategory.LIMPEZA, CategoryClassifier.classify("Sabão em Pó Omo Lavagem Perfeita 1,6kg"))
    assertEquals(ProductCategory.LIMPEZA, CategoryClassifier.classify("Água Sanitária Qboa 2L"))
    assertEquals(ProductCategory.LIMPEZA, CategoryClassifier.classify("Amaciante Concentrado Downy 1L"))
  }

  @Test
  fun classifiesBebidasItems() {
    assertEquals(ProductCategory.BEBIDAS, CategoryClassifier.classify("Refrigerante Coca-Cola Original PET 2L"))
    assertEquals(ProductCategory.BEBIDAS, CategoryClassifier.classify("Cerveja Heineken Long Neck 330ml"))
    assertEquals(ProductCategory.BEBIDAS, CategoryClassifier.classify("Suco Del Valle Laranja 1L"))
  }

  @Test
  fun classifiesPetAndUnknownItems() {
    assertEquals(ProductCategory.PET, CategoryClassifier.classify("Ração Pedigree Adulto Carne 3kg"))
    assertEquals(ProductCategory.OUTROS, CategoryClassifier.classify("Item escaneado"))
  }
}
