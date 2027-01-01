package org.clairsante.app

/** A reminder suggested from the note, or typed in. Saved only once ticked. */
data class Planned(val days: Int, val text: String, val source: String = "", val confirmed: Boolean = false)

/** A saved reminder. [due] counts days since 1 January 1970. */
data class FollowUp(val id: Long, val patientId: Long, val due: Long, val text: String)

/** Finds "in two weeks" or "dans 3 jours". A simple rule for English and French, not AI. */
object FollowUps {
    private val numbers = listOf(
        "one un une", "two deux", "three trois", "four quatre", "five cinq", "six", "seven sept",
        "eight huit", "nine neuf", "ten dix", "eleven onze", "twelve douze",
    ).flatMapIndexed { index, words -> words.split(" ").map { it to index + 1 } }.toMap()

    private val pattern = Regex(
        "(?<![a-z])(?:in|dans) (\\d{1,3}|${numbers.keys.joinToString("|")}) " +
            "(days?|jours?|weeks?|semaines?|months?|mois|years?|ans?)(?![a-z])",
    )
    private val unsure = Regex("(?<![a-z])(?:not|no|pas|ne|if|si|maybe|might|peut etre)(?![a-z])")

    fun planned(sentence: String): List<Planned> {
        val text = NoteSorter.normalise(sentence)
        if (unsure.containsMatchIn(text) || sentence.trim().endsWith("?")) return emptyList()
        val match = pattern.find(text) ?: return emptyList()
        val (count, unit) = match.destructured
        val each = when (unit.first()) {
            'd', 'j' -> 1
            'w', 's' -> 7
            'm' -> 30
            else -> 365
        }
        val days = (count.toIntOrNull() ?: numbers.getValue(count)) * each
        return listOf(Planned(days, sentence, sentence))
    }
}
