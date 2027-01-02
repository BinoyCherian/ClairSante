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

    @Test fun anEditedDepartmentIsKept() {
        val section = Section("CUSTOM_1", mapOf("en" to "Diet"), emptyList(), 0)
        val edited = CustomProfiles.edited(section, "fr", "Régime", "Diète, salt ,, diète")
        assertEquals(listOf("diete", "salt"), edited.keywords)
        assertEquals("Régime", edited.name("fr"))
        val profile = Profile("general", mapOf("en" to "General"), listOf(Kind.ALLERGY), listOf(edited))
        assertEquals(listOf(profile), Profiles.parse(CustomProfiles.toJson(listOf(profile))))
    }

    @Test fun followUpsAreFoundOnlyWhenClear() {
        assertEquals(14, FollowUps.planned("Come back in two weeks.").single().days)
        assertEquals(3, FollowUps.planned("Contrôle dans 3 jours.").single().days)
        assertEquals(emptyList<Planned>(), FollowUps.planned("Cough for two weeks."))
        assertEquals(emptyList<Planned>(), FollowUps.planned("If not better in 3 days."))
    }

    @Test fun aBackupOpensOnlyWithItsPassword() {
        val file = Backup.lock("records", "long password")
        assertEquals("records", Backup.open(file, "long password"))
        org.junit.Assert.assertThrows(Exception::class.java) { Backup.open(file, "wrong password") }
    }

    @Test fun disagreeingEntriesArePointedOut() {
        val yes = Item(Kind.ALLERGY, listOf("Latex", "present"), "")
        val no = Item(Kind.ALLERGY, listOf("latex", "none"), "")
        assertEquals(listOf("Latex"), Checks.conflictingAllergies(listOf(yes, no)))
        assertEquals(emptyList<String>(), Checks.conflictingAllergies(listOf(yes, yes)))
        val noneKnown = Item(Kind.ALLERGY, listOf("any known", "none"), "")
        assertEquals(listOf("Latex"), Checks.conflictingAllergies(listOf(noneKnown, yes)))
        assertEquals(emptyList<String>(), Checks.conflictingAllergies(listOf(noneKnown, no)))
        val first = Patient(1, "Hélène Demo", "")
        val others = listOf(first, Patient(2, "helene demo", ""), Patient(3, "Other", ""))
        assertEquals(listOf(2L), Checks.duplicates(first, others).map { it.id })
    }

    @Test fun anUnfinishedVisitRemembersDictation() {
        val draft = Draft("general", false, null, emptyList(), emptyList(), emptySet(), dictated = true)
        assertEquals(true, Draft.fromJson(draft.toJson()).dictated)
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
