package com.palnote.poc

import java.text.Normalizer

/** Splits text into words for the search index. The default setting would cut Hindi words at vowel signs. */
const val SEARCH_TOKENIZER = "unicode61 remove_diacritics 0 categories 'L* N* Co Mn Mc'"

private val JOINERS = Regex("[\u200C\u200D]")
private val NUKTA = Regex("\u093C")
private val LATIN_ACCENTS = Regex("[\u0300-\u036F]")
private const val CHANDRABINDU = '\u0901'
private const val ANUSVARA = '\u0902'

/** ङ, ञ, ण, न or म without its vowel, before another consonant. */
private val HALF_NASAL = Regex("[\u0919\u091E\u0923\u0928\u092E]\u094D(?=[\u0915-\u0939])")

/** Gives spelling variants the same form. Used for the search index and the query, never for the stored note. */
fun normalizeForSearch(text: String): String {
    val simplified = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(JOINERS, "")
        .replace(NUKTA, "")
        .replace(CHANDRABINDU, ANUSVARA)
        .replace(HALF_NASAL, ANUSVARA.toString())
        .replace(LATIN_ACCENTS, "")
    return Normalizer.normalize(simplified, Normalizer.Form.NFC)
}

/** Finds notes that contain every word of [input]. Returns null when there is no word to search for. */
fun searchQuery(input: String): String? =
    normalizeForSearch(input).split(Regex("\\s+"))
        .filter { word -> word.any { it.isLetterOrDigit() } }
        .joinToString(" ") { "\"${it.replace("\"", "\"\"")}\"" }
        .ifEmpty { null }
