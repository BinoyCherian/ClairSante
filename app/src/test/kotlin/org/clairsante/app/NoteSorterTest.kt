package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class NoteSorterTest {
    private val profiles = Profiles.parse(File("src/main/assets/profiles.json").readText())

    private fun check(expected: String, sentence: String, profile: String = "general") =
        assertEquals(sentence, expected, NoteSorter.sectionFor(sentence, profiles.first { it.id == profile }))

    @Test fun sortsEnglish() {
        check("REASON", "She has had a cough since Monday.")
        check("HISTORY", "He is allergic to penicillin.")
        check("MEDICATION", "She takes metformin 500mg twice a day.")
        check("EXAM", "Blood pressure is 130 over 80.")
        check("PLAN", "Come back in two weeks.")
    }

    @Test fun sortsFrenchWithAccents() {
        check("REASON", "Il consulte pour une fièvre.")
        check("HISTORY", "Antécédent d'asthme.")
        check("PLAN", "À revoir dans une semaine.")
    }

    @Test fun eachProfileHasItsOwnHeadings() {
        check("TEETH", "Carie sur la molaire.", "dentistry")
        check(Section.UNSORTED, "Carie sur la molaire.")
    }

    @Test fun matchesWholeWordsOnly() = check(Section.UNSORTED, "The painting is blue.")

    @Test fun splitsSentencesWithoutChangingThem() {
        assertEquals(listOf("No fever.", "Temperature 37.2."), NoteSorter.sentences(" No fever. Temperature 37.2. "))
    }

    @Test fun profilesAreWellFormed() {
        assertEquals(profiles.size, profiles.map { it.id }.toSet().size)
        profiles.forEach { profile ->
            assertEquals(profile.sections.size, profile.sections.map { it.id }.toSet().size)
            profile.sections.forEach { section ->
                assertEquals(APP_LANGUAGES.toSet(), section.names.keys)
                // Key words are compared without accents or capitals.
                section.keywords.forEach { assertEquals(it, NoteSorter.normalise(it)) }
            }
        }
    }

    @Test fun namesInOtherScriptsAreKept() {
        assertEquals("john коваль", NoteSorter.normalise("John, Коваль!"))
        assertEquals("अनिता शर्मा", NoteSorter.normalise("अनिता, शर्मा"))
        assertEquals("helene", NoteSorter.normalise("Hélène"))
        assertEquals(listOf("बुखार है।", "खांसी है।"), NoteSorter.sentences("बुखार है। खांसी है।"))
    }

    @Test fun anUnfinishedVisitSurvivesSaving() {
        val draft = Draft(
            "dentistry", true, 4L, listOf(Entry(0, "Carie.", "TEETH")),
            listOf(Item(Kind.ALLERGY, listOf("latex", "present"), "", true)), setOf("Carie."),
        )
        assertEquals(draft, Draft.fromJson(draft.toJson()))
        assertEquals(null, Draft.fromJson(draft.copy(patientId = null).toJson()).patientId)
    }
}
