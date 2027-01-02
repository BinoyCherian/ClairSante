package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class TranslationsTest {
    /** Every text of a language file, with the values that are filled in, such as %1$s. */
    private fun texts(folder: String): Map<String, List<String>> =
        Regex("<string name=\"(\\w+)\">(.*)</string>").findAll(File("src/main/res/$folder/strings.xml").readText())
            .associate { match ->
                match.groupValues[1] to Regex("""%\d\$[sd]""").findAll(match.groupValues[2]).map { it.value }.sorted().toList()
            }

    private val translated = File("src/main/res").list()!!.filter { it.startsWith("values-") && File("src/main/res/$it/strings.xml").exists() }

    @Test fun everyLanguageHasEveryTextWithTheSameValues() =
        translated.forEach { assertEquals(it, texts("values"), texts(it)) }

    @Test fun theSettingsOfferExactlyTheTranslatedLanguages() {
        val folders = translated.map { it.removePrefix("values-") } + "en"
        assertEquals(folders.sorted(), APP_LANGUAGES.sorted())
        val listed = Regex("android:name=\"([a-z]+)\"")
            .findAll(File("src/main/res/xml/locales_config.xml").readText()).map { it.groupValues[1] }.toList()
        assertEquals(APP_LANGUAGES.sorted(), listed.sorted())
    }

    @Test fun everyLanguageHasItsOwnQuickPhrases() =
        assertEquals(APP_LANGUAGES.sorted(), DEFAULT_PHRASES.keys.sorted())
}
