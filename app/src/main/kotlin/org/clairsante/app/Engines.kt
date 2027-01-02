package org.clairsante.app

/**
 * The two jobs an AI model can do here, each behind its own small contract, so that a phone model
 * or a server can replace the built-in one without changing the screens. See
 * docs/architecture/AI_PROVIDER_ARCHITECTURE.md.
 */
interface SpeechEngine {
    val listening: Boolean
    /** Words heard but not final yet. */
    val partial: String
    /** True after Stop until the last words have arrived. */
    val finishing: Boolean
    /** A message to show, with an error code if there is one. */
    val problem: Pair<Int, Int>?

    fun start(languageTag: String)
    fun stop()
    fun release()
}

/** Turns sentences into a draft. Everything it returns is checked by a person before saving. */
interface NoteWriter {
    /** Recorded with each visit, to say how its draft was made. */
    val id: String
    val title: Int

    fun section(sentence: String, profile: Profile, language: String): String
    fun items(sentence: String): List<Item>
    fun followUps(sentence: String): List<Planned>
}

object RuleNoteWriter : NoteWriter {
    override val id = "word-rules-1"
    override val title = R.string.engine_rules

    override fun section(sentence: String, profile: Profile, language: String) =
        NoteSorter.sectionFor(sentence, profile, language)
    override fun items(sentence: String) = Extractor.items(sentence)
    override fun followUps(sentence: String) = FollowUps.planned(sentence)
}

object Engines {
    const val SPEECH_ID = "phone-speech"
    val writers: List<NoteWriter> = listOf(RuleNoteWriter)

    fun writer(id: String) = writers.find { it.id == id } ?: writers.first()
}
