package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExtractorTest {
    private fun values(sentence: String) = Extractor.items(sentence).map { it.values }

    @Test fun allergyKeepsNegation() {
        assertEquals(listOf(listOf("amoxicilline", "none")), values("Pas d'allergie à l'amoxicilline."))
        assertEquals(listOf(listOf("amoxicilline", "none")), values("Pas d’allergie à l’amoxicilline."))
        assertEquals(listOf(listOf("penicillin", "present")), values("He is allergic to penicillin."))
        assertEquals(listOf(listOf("any known", "none")), values("No known allergies."))
    }

    @Test fun medicationKeepsDoseAndDetails() {
        val expected = listOf(listOf("Metformine", "1000", "mg", "deux fois par jour"))
        assertEquals(expected, values("Metformine 1000 mg deux fois par jour."))
        assertEquals("1 000", values("Metformine 1 000 mg.")[0][1])
        assertEquals("2,5", values("Je prends du bisoprolol 2,5 mg.")[0][1])
    }

    @Test fun observationsAreKeptAsSaid() {
        assertEquals(listOf(listOf("Blood pressure", "14/9", "")), values("Tension 14/9."))
        assertEquals(listOf(listOf("Temperature", "38,5", "")), values("Température à 38,5."))
    }

    @Test fun frenchSonIsNotAFamilyMember() {
        assertEquals(listOf(listOf("Pulse", "80", "")), values("Son pouls à 80."))
    }

    @Test fun unclearSentencesSuggestNothing() {
        listOf(
            "Je ne prends plus de metformine 500 mg.",
            "Stopped aspirin 75 mg.",
            "Discontinued metformin 500 mg.",
            "Metformine 500 mg interrompue.",
            "Grandmother is allergic to penicillin.",
            "His wife takes aspirin 75 mg.",
            "Her son is allergic to penicillin.",
            "Son has an allergy to penicillin.",
            "I will prescribe amoxicillin 500 mg.",
            "Peut-être allergique à l'aspirine.",
            "Sa mère est allergique à la pénicilline.",
            "Allergic to penicillin and aspirin.",
            "Paracetamol 500 mg then ibuprofen 200 mg.",
            "Is he allergic to aspirin?",
        ).forEach { assertEquals(it, emptyList<List<String>>(), values(it)) }
    }
}
