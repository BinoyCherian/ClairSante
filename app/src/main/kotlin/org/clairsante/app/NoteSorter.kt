package org.clairsante.app

import java.text.Normalizer

enum class Section(val title: String) {
    REASON("Reason for visit"),
    HISTORY("History and allergies"),
    MEDICATION("Current medication"),
    EXAM("Examination"),
    ASSESSMENT("Assessment"),
    PLAN("Plan and follow-up"),
    UNSORTED("To sort"),
}

/**
 * Puts each sentence under a heading by looking for key words (English and French).
 * It never rewrites the sentence. This is a simple rule for the demo, not AI.
 */
object NoteSorter {
    // Checked in this order: the first heading with a matching word wins.
    private val keywords = listOf(
        Section.PLAN to listOf(
            "follow up", "come back", "i will prescribe", "prescribe", "refer", "we will", "plan",
            "revenir", "je prescris", "prescrire", "controle", "revoir", "on va", "ordonnance",
        ),
        Section.HISTORY to listOf(
            "allergic", "allergy", "history", "years ago", "surgery",
            "allergique", "allergie", "antecedent", "il y a des annees", "opere",
        ),
        Section.MEDICATION to listOf(
            "takes", "taking", "i take", "tablet", "mg", "medication",
            "je prends", "prend", "comprime", "traitement", "medicament",
        ),
        Section.EXAM to listOf(
            "blood pressure", "temperature", "pulse", "examination", "lungs", "heart sounds",
            "tension", "pouls", "examen", "auscultation", "poumons",
        ),
        Section.ASSESSMENT to listOf(
            "diagnosis", "likely", "consistent with", "assessment",
            "diagnostic", "probable", "evoque", "en faveur",
        ),
        Section.REASON to listOf(
            "pain", "cough", "fever", "complains", "since", "came", "tired",
            "douleur", "toux", "fievre", "consulte", "depuis", "mal a", "fatigue",
        ),
    )

    fun sectionFor(sentence: String): Section {
        val text = " " + normalise(sentence) + " "
        return keywords.firstOrNull { (_, words) -> words.any { " $it " in text } }?.first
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

    private val sentenceEnd = Regex("(?<=[.!?])\\s+")
    private val accents = Regex("\\p{M}")
    private val gluedUnit = Regex("(\\d)mg\\b")
    private val separators = Regex("[^a-z0-9]+")
}
