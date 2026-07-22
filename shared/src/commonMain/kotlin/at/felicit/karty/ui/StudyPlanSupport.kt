package at.felicit.karty.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.model.Flashcard
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** Live-combines the flashcards of every learn set in [learnSetIds] into one flat list. */
@Composable
fun rememberCombinedFlashcards(learnSetIds: List<String>, flashcardRepository: FlashcardRepository): List<Flashcard>? {
    val flow = remember(learnSetIds) {
        if (learnSetIds.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(learnSetIds.map { flashcardRepository.observeFlashcards(it) }) { lists ->
                lists.toList().flatten()
            }
        }
    }
    val cards by flow.collectAsState(initial = null)
    return cards
}
