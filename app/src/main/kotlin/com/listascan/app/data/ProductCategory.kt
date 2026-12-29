package com.listascan.app.data

import kotlinx.serialization.Serializable
import java.text.Normalizer

@Serializable
enum class ProductCategory(val displayName: String) {
  ALIMENTACAO("Alimentação"),
  BEBIDAS("Bebidas"),
  HIGIENE_PESSOAL("Higiene Pessoal"),
  LIMPEZA("Limpeza"),
  PET("Pet"),
  OUTROS("Outros"),
}

/**
 * Classifies Brazilian supermarket shelf tag text into shopping list categories
 * (Alimentação, Bebidas, Higiene Pessoal, Limpeza, Pet, Outros).
 */
object CategoryClassifier {

  private val PET_KEYWORDS = listOf(
    "racao", "petisco", "pedigree", "whiskas", "friskies", "royal canin",
    "dog chow", "cat chow", "areia higienica", "areia sanitaria", "areia gato",
    "tapete higienico", "caes", "gatos", "cachorro", "filhote cao", "sache gato",
    "sache cao", "golden formula", "premier pet", "magnus", "special dog", "granplus",
  )

  private val HIGIENE_KEYWORDS = listOf(
    "sabonete", "shampoo", "xampu", "condicionador", "creme dental", "pasta de dente",
    "escova dental", "escova de dente", "fio dental", "enxaguante bucal", "antisseptico bucal",
    "desodorante", "antitranspirante", "papel higienico", "absorvente", "protetor diario",
    "fralda", "lenco umedecido", "lencos umedecidos", "hidratante", "locao corporal",
    "protetor solar", "bloqueador solar", "perfume", "colonia", "barbeador",
    "aparelho de barbear", "espuma de barbear", "gel de barbear", "pos barba",
    "algodao", "cotonete", "haste flexivel", "hastes flexiveis", "acetona", "esmalte",
    "creme de pentear", "creme para pentear", "mascara capilar", "tintura", "tinta cabelo",
    "talco", "oleo corporal", "sabonete liquido", "sabonete intimo", "gel dental",
    "dove", "colgate", "oral-b", "oral b", "sorriso", "close up", "sensodyne", "listerine",
    "rexona", "nivea", "pantene", "seda", "elseve", "head shoulders", "clear men",
    "tresemme", "salon line", "skala", "palmolive", "lux", "protex", "phebo", "granado",
    "gillette", "prestobarba", "bic soleil", "neve", "personal vip", "dualette",
    "always", "intimus", "carefree", "pampers", "huggies", "babysec", "pompom",
    "johnson", "johnsons", "bepantol", "hipoglos", "neutrogena", "cerave", "garnier",
  )

  private val LIMPEZA_KEYWORDS = listOf(
    "detergente", "sabao em po", "sabao po", "lava roupas", "lava-roupas", "sabao liquido",
    "sabao barra", "sabao em barra", "amaciante", "agua sanitaria", "alvejante",
    "desinfetante", "multiuso", "limpador", "limpa vidro", "limpa vidros", "limpa forno",
    "limpa piso", "limpa banheiro", "esponja", "palha de aco", "la de aco", "bombril",
    "assolan", "pano de chao", "pano multiuso", "flanela", "saco de lixo", "saco lixo",
    "papel toalha", "toalha de papel", "guardanapo", "papel aluminio", "filme pvc",
    "inseticida", "repelente", "odorizador", "aromatizador", "bom ar", "glade",
    "lustra moveis", "cera liquida", "tira manchas", "sapólio", "sapolio", "cloro",
    "desengordurante", "alcool 70", "alcool gel", "alcool liquido", "vassoura", "rodo",
    "balde", "prendedor", "luva latex", "scotch-brite", "scotch brite",
    "ype", "omo", "ariel", "tixan", "brilhante", "ace", "surf", "downy", "comfort",
    "fofo", "mon bijou", "veja", "pinho sol", "lysoform", "qboa", "candida", "vanish",
    "cif", "pato purific", "harpic", "mr musculo", "raid", "baygon", "sbp", "minuano",
    "limpol", "brilux", "uau", "casa km", "coala", "santher", "snob", "scott",
  )

  private val BEBIDAS_KEYWORDS = listOf(
    "refrigerante", "coca-cola", "coca cola", "guarana", "pepsi", "fanta", "sprite",
    "sukita", "kuwait", "kuat", "schweppes", "h2oh", "tonica", "agua mineral",
    "agua com gas", "agua sem gas", "agua de coco", "suco", "nectar", "refresco",
    "cerveja", "chopp", "heineken", "brahma", "skol", "antarctica", "amstel",
    "budweiser", "stella artois", "corona", "spaten", "original", "bohemia",
    "itaipava", "imperio", "eisenbahn", "petra", "devassa", "becks", "michelob",
    "vinho", "espumante", "champagne", "vodka", "whisky", "whiskey", "gin", "cachaca",
    "rum", "tequila", "licor", "aperitivo", "campari", "energetico", "red bull",
    "monster", "tnt energy", "bally", "isotonico", "gatorade", "powerade",
    "cha gelado", "ice tea", "matte leao", "mate leao", "del valle", "ades",
    "tang", "clight", "mid", "toddynho", "nescau pronto", "kombucha", "soda limonada",
    "long neck", "latao",
  )

  private val ALIMENTACAO_KEYWORDS = listOf(
    "arroz", "feijao", "macarrao", "espaguete", "penne", "parafuso", "lasanha", "miojo",
    "farinha", "fuba", "polvilho", "amido", "maizena", "acucar", "adocante", "sal refinado",
    "sal grosso", "oleo", "azeite", "vinagre", "molho", "extrato de tomate", "polpa de tomate",
    "ketchup", "catchup", "mostarda", "maionese", "shoyu", "tempero", "caldo", "sazon",
    "cafe", "cha", "achocolatado", "nescau", "toddy", "leite", "creme de leite",
    "leite condensado", "iogurte", "bebida lactea", "requeijao", "manteiga", "margarina",
    "queijo", "mussarela", "mucarela", "prato", "parmesao", "provolone", "ricota", "cottage",
    "presunto", "mortadela", "peito de peru", "salame", "salsicha", "linguica", "calabresa",
    "bacon", "carne", "bovino", "bovina", "picanha", "alcatra", "contra file", "contrafile",
    "patinho", "acem", "coxao", "costela", "maminha", "fraldinha", "cupim", "file mignon",
    "frango", "peito de frango", "coxa", "sobrecoxa", "asa", "filezinho", "sassami",
    "suino", "lombo", "bisteca", "pernil", "peixe", "tilapia", "salmao", "bacalhau",
    "merluza", "camarao", "atum", "sardinha", "ovo", "ovos",
    "pao", "bisnaguinha", "torrada", "bolo", "bolinho", "biscoito", "bolacha", "cookie",
    "wafer", "rosquinha", "salgadinho", "chips", "batata palha", "amendoim", "castanha",
    "pipoca", "cereal", "aveia", "granola", "barra de cereal", "chocolate", "bombom",
    "bala", "chiclete", "paçoca", "pacoca", "goiabada", "geleia", "doce de leite",
    "mel", "sorvete", "acai", "pizza", "hamburguer", "nuggets", "empanado", "batata frita",
    "banana", "maca", "laranja", "limao", "uva", "mamao", "melancia", "melao", "abacaxi",
    "manga", "morango", "pera", "abacate", "kiwi", "maracuja", "goiaba", "tangerina", "mexerica",
    "tomate", "batata", "cebola", "alho", "cenoura", "beterraba", "abobrinha", "chuchu",
    "pepino", "pimentao", "alface", "couve", "brocolis", "repolho", "rucula", "espinafre",
    "mandioca", "aipim", "inhame", "milho", "ervilha", "azeitona", "palmito", "grao de bico",
    "lentilha", "soja", "tapioca", "cuscuz", "fermento", "gelatina", "pudim", "panetone",
    "tio joao", "camil", "kicaldo", "pilao", "melitta", "3 coracoes", "tres coracoes",
    "piracanjuba", "italac", "parmalat", "elegê", "elege", "ninho", "nestle", "danone",
    "vigor", "itambé", "itambe", "tirol", "qualy", "doriana", "delicia", "sadia", "perdigao",
    "seara", "friboi", "aurora", "swift", "barilla", "renata", "adria", "galo", "bauducco",
    "marilan", "piraque", "trakinas", "oreo", "passatempo", "club social", "ruffles",
    "doritos", "cheetos", "pringles", "lacta", "garoto", "hersheys", "nutella", "heinz",
    "hellmanns", "liza", "soya", "andorinha", "gallo", "uniao", "caravelas", "dona benta",
    "hortifruti", "acougue", "padaria", "frios", "laticinios",
  )

  fun classify(productName: String, rawTagText: String = ""): ProductCategory {
    val combined = normalize("$productName $rawTagText")
    if (combined.isBlank()) return ProductCategory.OUTROS

    // Check most specific non-food categories first so e.g. "sabão em pó" or "sabonete" never misclassifies
    val petScore = matchScore(combined, PET_KEYWORDS)
    val higieneScore = matchScore(combined, HIGIENE_KEYWORDS)
    val limpezaScore = matchScore(combined, LIMPEZA_KEYWORDS)
    val bebidasScore = matchScore(combined, BEBIDAS_KEYWORDS)
    val alimentacaoScore = matchScore(combined, ALIMENTACAO_KEYWORDS)

    val scored = listOf(
      ProductCategory.PET to petScore,
      ProductCategory.HIGIENE_PESSOAL to higieneScore,
      ProductCategory.LIMPEZA to limpezaScore,
      ProductCategory.BEBIDAS to bebidasScore,
      ProductCategory.ALIMENTACAO to alimentacaoScore,
    )

    val best = scored.maxByOrNull { it.second } ?: return ProductCategory.OUTROS
    return if (best.second > 0) best.first else ProductCategory.OUTROS
  }

  private fun matchScore(normalizedText: String, keywords: List<String>): Int {
    var score = 0
    for (keyword in keywords) {
      val pattern = Regex("""(?<![a-z0-9])${Regex.escape(keyword)}(?![a-z0-9])""")
      if (pattern.containsMatchIn(normalizedText)) {
        // Multi-word matches carry higher specificity weight
        score += if (keyword.contains(" ")) 3 else 2
      }
    }
    return score
  }

  private fun normalize(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    return decomposed
      .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
      .replace(Regex("""[^a-z0-9\s-]"""), " ")
      .replace(Regex("""\s+"""), " ")
      .trim()
  }
}
