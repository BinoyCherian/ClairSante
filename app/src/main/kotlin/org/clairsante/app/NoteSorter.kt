package org.clairsante.app

import java.text.Normalizer

/**
 * Puts each sentence under a heading of the profile by looking for its key words.
 * It never rewrites the sentence. This is a simple rule, not AI.
 */
object NoteSorter {
    fun sectionFor(sentence: String, profile: Profile, language: String = "en"): String {
        val text = " " + normalise(sentence) + " "
        // Chinese and Japanese have no spaces; Malayalam and Tamil add endings to words.
        fun found(word: String) = when (language) {
            "zh", "ja" -> word in text
            "ml", "ta" -> " $word" in text
            else -> " $word " in text
        }
        return profile.sections.sortedBy { it.priority }
            .firstOrNull { section ->
                section.keywords.any(::found) || section.more[language].orEmpty().any { found(normalise(it)) }
            }?.id
            ?: Section.UNSORTED
    }

    fun sentences(text: String): List<String> =
        text.split(sentenceEnd).map { it.trim() }.filter { it.isNotEmpty() }

    fun normalise(value: String): String =
        Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(accents, "")
            .replace(gluedUnit, "$1 mg")
            .replace(separators, " ")
            .trim()

    private val sentenceEnd = Regex("(?<=[.!?])\\s+|(?<=[。！？।])\\s*")
    private val accents = Regex("[\\u0300-\\u036f]")
    private val gluedUnit = Regex("(\\d)mg\\b")
    private val separators = Regex("[^\\p{L}\\p{M}\\p{N}]+")
}
