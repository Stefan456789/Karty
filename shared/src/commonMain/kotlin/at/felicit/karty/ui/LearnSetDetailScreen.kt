package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.model.LeitnerBox
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyFab
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyError
import at.felicit.karty.ui.theme.KartySuccess
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlinx.coroutines.launch

@Composable
fun LearnSetDetailScreen(
    learnSetId: String,
    learnSetName: String,
    flashcardRepository: FlashcardRepository,
    onAddFlashcard: () -> Unit,
    onStartLearning: () -> Unit,
    onPracticeMistakes: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val flashcards by flashcardRepository.observeFlashcards(learnSetId).collectAsState(initial = emptyList())
    val needsReviewCount = flashcards.count { it.needsReview }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = learnSetName, onBack = onBack)

            GradientButton(
                text = "Start learning · ${flashcards.size} cards",
                onClick = onStartLearning,
                enabled = flashcards.isNotEmpty(),
                icon = Icons.Default.PlayArrow,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )

            if (needsReviewCount > 0 && needsReviewCount < flashcards.size) {
                OutlinedButton(
                    onClick = onPracticeMistakes,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, KartyError.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KartyError),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = null)
                    Text(" Practice $needsReviewCount mistake${if (needsReviewCount == 1) "" else "s"}", modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (flashcards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.QuestionAnswer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        "No flashcards yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        "Tap the + button to add one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    items(flashcards, key = { it.id }) { card ->
                        KartyCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MasteryDot(boxLevel = card.boxLevel)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(
                                        card.question,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        card.correctAnswer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                IconButton(onClick = { scope.launch { flashcardRepository.deleteFlashcard(card.id) } }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        KartyFab(
            icon = Icons.Default.Add,
            contentDescription = "Add flashcard",
            onClick = onAddFlashcard,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
        )
    }
}

@Composable
private fun MasteryDot(boxLevel: Int) {
    val color = when {
        boxLevel == 0 -> KartyError
        boxLevel >= LeitnerBox.maxLevel -> KartySuccess
        else -> KartySurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape)
    )
}
