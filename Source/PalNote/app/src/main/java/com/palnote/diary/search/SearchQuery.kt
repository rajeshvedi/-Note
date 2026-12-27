package com.palnote.diary.search

/** Finds notes that contain every word of [input]. Returns null when there is no word to search for. */
fun searchQuery(input: String): String? =
    normalizeForSearch(input).split(Regex("\\s+"))
        .filter { word -> word.any { it.isLetterOrDigit() } }
        .joinToString(" ") { "\"${it.replace("\"", "\"\"")}\"" }
        .ifEmpty { null }

/** Letters, numbers and the signs above and below them, as the search index divides text into words. */
private val WORD = Regex("[\\p{L}\\p{N}\\p{Co}\\p{Mn}\\p{Mc}\u200C\u200D]+")
private const val WORDS_BEFORE = 4

/** Where the words of [input] are in [text], in any of their spellings. */
fun foundWords(text: String, input: String): List<IntRange> {
    val wanted = WORD.findAll(normalizeForSearch(input)).map { it.value.lowercase() }.toSet()
    if (wanted.isEmpty()) return emptyList()
    return WORD.findAll(text).filter { normalizeForSearch(it.value).lowercase() in wanted }.map { it.range }.toList()
}

/** The part of [note] that starts a few words before the first word that was found. */
fun partAroundFound(note: String, input: String): String {
    val text = note.trim().replace(Regex("\\s+"), " ")
    val found = foundWords(text, input).firstOrNull() ?: return text
    val before = text.substring(0, found.first).split(" ")
    if (before.size <= WORDS_BEFORE + 1) return text
    return "… " + before.takeLast(WORDS_BEFORE + 1).joinToString(" ") + text.substring(found.first)
}
