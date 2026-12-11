package com.wearcast.app

internal enum class ScanKind(val label: String) { LABEL("Clothing labels"), RECEIPT("Receipts") }

private val garmentWords = Regex(
    """\b(shirts?|tees?|tops?|jackets?|coats?|shells?|fleeces?|sweaters?|hoodies?|pants|trousers|jeans|shorts|leggings|dresses|skirts|socks|boots|shoes|gloves|hats?|helmets?|vests?|vestes?|manteaux?|chemises?|pantalons?|robes?|jupes?|chaussettes?|chaussures?|bottes?|gants?|camisetas?|camisas?|chaquetas?|abrigos?|pantalones?|vestidos?|faldas?|calcetines?|botas?|zapatos?|guantes?)\b""",
    RegexOption.IGNORE_CASE
)
private val receiptSensitive = Regex(
    """\b(total|subtotal|tax|vat|cash|change|credit|debit|visa|mastercard|amex|approval|transaction|terminal|loyalty|account|tel|phone|email|card|refund|balance|voucher|paid|tva|tél|téléphone|carte|fidélité|paiement|remboursement|iva|impuesto|teléfono|tarjeta|crédito|débito|efectivo|pago|devolución|fidelidad)\b|@|\*{3,}""",
    RegexOption.IGNORE_CASE
)
private val priceSuffix = Regex("""\s+[$€£]?\s*\d{1,6}[.,]\d{2}\s*[$€£]?(?:\s+[A-Z])?\s*$""")
private val longIdentifier = Regex("""(?:\d[ -]?){10,}""")
private val labelField = Regex(
    """^\s*(brand|model|size|materials?|composition|care|marque|modèle|taille|matière|entretien|marca|modelo|talla|composición|cuidado)\s*[:|-]\s*(.{1,120})$""",
    RegexOption.IGNORE_CASE
)

internal fun scanTextDrafts(text: String, kind: ScanKind, catalog: ClothingCatalog, identifier: String? = null): List<WardrobeDraft> {
    val lines = text.take(6000).lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    if (kind == ScanKind.RECEIPT) {
        return lines.filterNot { receiptSensitive.containsMatchIn(it) || longIdentifier.containsMatchIn(it) }
            .map { it.replace(priceSuffix, "").trim() }
            .filter { garmentWords.containsMatchIn(it) }.take(20)
            .map { line ->
                val normalized = wardrobeDrafts(line, catalog).firstOrNull()
                WardrobeDraft(normalized?.name ?: line.take(120), normalized?.quantity ?: 1, normalized?.template,
                    mapOf("name_source" to "receipt_ocr"))
            }
    }

    val fields = mutableMapOf("name_source" to "label_ocr")
    val ambiguous = mutableSetOf<String>()
    for (line in lines) {
        val match = labelField.matchEntire(line) ?: continue
        val key = when (val field = match.groupValues[1].lowercase(java.util.Locale.ROOT)) {
            "marque", "marca" -> "brand"
            "modèle", "modelo" -> "model"
            "taille", "talla" -> "size"
            "materials", "composition", "matière", "composición" -> "material"
            "entretien", "cuidado" -> "care"
            else -> field
        }
        val value = match.groupValues[2].trim()
        if (value.isEmpty() || key in ambiguous) continue
        val previous = fields.putIfAbsent(key, value)
        if (previous != null && !previous.equals(value, ignoreCase = true)) {
            ambiguous += key
            fields.remove(key)
            fields.remove("${key}_source")
        } else {
            fields.putIfAbsent("${key}_source", "label_ocr")
        }
    }
    if (!identifier.isNullOrBlank()) {
        fields["barcode"] = identifier.take(500)
        fields["barcode_source"] = "photo_barcode"
    }
    val candidate = lines.firstOrNull { garmentWords.containsMatchIn(it) && labelField.matchEntire(it) == null && !receiptSensitive.containsMatchIn(it) }
    if (candidate == null && fields.size == 1 && ambiguous.isEmpty()) return emptyList()
    val name = candidate?.take(120) ?: listOfNotNull(fields["brand"], fields["model"]).joinToString(" ").take(120)
        .ifBlank { "Unidentified garment" }
    val template = catalog.items.firstOrNull { it.name.equals(name, ignoreCase = true) }
    return listOf(WardrobeDraft(name, 1, template, fields, ambiguous))
}
