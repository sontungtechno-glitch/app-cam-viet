package vn.camviet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.camviet.domain.learning.DialogueLine
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.VocabCard
import java.text.Normalizer

/** A dictionary entry: one word and the lesson that teaches it. */
data class DictionaryEntry(val card: VocabCard, val lessonTitleVi: String)

/** Dialogue lines of one lesson, for the "Câu giao tiếp" page. */
data class PhraseGroup(val lessonTitleVi: String, val lessonTitleKm: String, val lines: List<DialogueLine>)

data class LibraryUi(
    val loading: Boolean = true,
    val words: List<DictionaryEntry> = emptyList(),
    val phrases: List<PhraseGroup> = emptyList(),
)

/** Every word and dialogue of the installed course, read once from the local content database. */
class LibraryViewModel(private val repo: LearningRepository) : ViewModel() {
    private val _ui = MutableStateFlow(LibraryUi())
    val ui: StateFlow<LibraryUi> = _ui.asStateFlow()
    private var started = false

    /** Loads on first use only (the home hub does not need it). */
    fun load() {
        if (started) return
        started = true
        viewModelScope.launch {
            val words = mutableListOf<DictionaryEntry>()
            val phrases = mutableListOf<PhraseGroup>()
            val seen = mutableSetOf<String>()
            runCatching {
                for (lesson in repo.catalog().flatMap { l -> l.units.flatMap { it.lessons } }) {
                    val content = repo.lesson(lesson.lessonId) ?: continue
                    content.cards.forEach { if (seen.add(fold(it.wordVi))) words += DictionaryEntry(it, lesson.titleVi) }
                    val lines = content.dialogues.flatMap { it.lines }
                    if (lines.isNotEmpty()) phrases += PhraseGroup(lesson.titleVi, lesson.titleKm, lines)
                }
            }
            _ui.value = LibraryUi(false, words.sortedBy { fold(it.card.wordVi) }, phrases)
        }
    }

    companion object {
        /** Lower case without Vietnamese tone marks, so "xoai" finds "xoài" and "đ" matches "d". */
        fun fold(s: String): String =
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

        fun matches(e: DictionaryEntry, query: String): Boolean {
            val q = query.trim()
            if (q.isEmpty()) return true
            return fold(e.card.wordVi).contains(fold(q)) || e.card.meaningKm.contains(q)
        }
    }
}
