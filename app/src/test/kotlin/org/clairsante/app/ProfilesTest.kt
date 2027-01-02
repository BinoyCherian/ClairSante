package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ProfilesTest {
    private val profiles = Profiles.parse(File("src/main/assets/profiles.json").readText())
    private val general = profiles.first { it.id == "general" }

    private fun section(sentence: String, language: String) = NoteSorter.sectionFor(sentence, general, language)

    @Test fun everyHeadingHasKeyWordsForEveryLanguage() {
        // English and French are in the main list.
        val others = (APP_LANGUAGES - listOf("en", "fr")).sorted()
        profiles.flatMap { it.sections }.forEach { assertEquals(it.id, others, it.more.keys.sorted()) }
    }

    @Test fun sentencesAreSortedInTheLanguageSpoken() {
        assertEquals("REASON", section("Tiene fiebre desde ayer.", "es"))
        assertEquals("HISTORY", section("Keine Allergie bekannt.", "de"))
        assertEquals("REASON", section("Пацієнта турбує кашель.", "uk"))
        assertEquals("REASON", section("患者发烧两天。", "zh"))
        assertEquals("REASON", section("രോഗിക്ക് പനിയുണ്ട്.", "ml"))
    }

    @Test fun anotherLanguagesWordsAreNotUsed() {
        assertEquals(Section.UNSORTED, section("Husten.", "es"))
    }
}
