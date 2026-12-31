package org.clairsante.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class Entry(val id: Int, val text: String, val section: Section)

/** Held in memory only: closing the app erases the visit. */
class VisitViewModel : ViewModel() {
    val entries = mutableStateListOf<Entry>()
    var agreed by mutableStateOf(false)
    var approved by mutableStateOf(false)
        private set
    private var nextId = 0

    fun add(text: String) {
        if (approved) return
        NoteSorter.sentences(text).forEach {
            entries.add(Entry(nextId++, it, NoteSorter.sectionFor(it)))
        }
    }

    fun move(entry: Entry, section: Section) {
        val index = entries.indexOf(entry)
        if (!approved && index >= 0) entries[index] = entry.copy(section = section)
    }

    fun delete(entry: Entry) {
        if (!approved) entries.remove(entry)
    }

    fun approve() {
        approved = entries.isNotEmpty()
    }

    fun newVisit() {
        entries.clear()
        agreed = false
        approved = false
    }
}
