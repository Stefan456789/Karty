package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.model.Flashcard
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyError
import at.felicit.karty.ui.theme.KartyOutline
import at.felicit.karty.ui.theme.KartySuccess
import at.felicit.karty.ui.theme.KartySurface
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class QuizCard(val flashcard: Flashcard, val options: List<String>)

@Composable
fun LearnScreen(
    learnSetId: String,
    learnSetName: String,
    flashcardRepository: FlashcardRepository,
    onFinish: () -> Unit,
    onlyReview: Boolean = false
) {
    val scope = rememberCoroutineScope()

    // Snapshot the quiz once at start: answering a card writes its mastered state to the
    // database, and re-observing the live query here would reshuffle the in-progress quiz
    // out from under the user on every answer.
    var quizCards by remember { mutableStateOf<List<QuizCard>?>(null) }
    LaunchedEffect(learnSetId, onlyReview) {
        quizCards = flashcardRepository.observeFlashcards(learnSetId).first()
            .filter { !onlyReview || it.mastered != true }
            .shuffled()
            .map { card -> QuizCard(card, (card.falseAnswers + card.correctAnswer).shuffled()) }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().safeContentPadding().padding(20.dp)) {
        val cards = quizCards
        when {
            cards == null -> CircularProgressIndicator(
                Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )

            currentIndex >= cards.size -> LearnResult(
                correctCount = correctCount,
                total = cards.size,
                onDone = onFinish
            )

            else -> {
                val quizCard = cards[currentIndex]
                Column(Modifier.fillMaxSize()) {
                    KartyTopBar(title = learnSetName)
                    QuizCardView(
                        quizCard = quizCard,
                        selectedAnswer = selectedAnswer,
                        progressLabel = "${currentIndex + 1} / ${cards.size}",
                        onSelectAnswer = { answer ->
                            if (selectedAnswer == null) {
                                selectedAnswer = answer
                                val isCorrect = answer == quizCard.flashcard.correctAnswer
                                if (isCorrect) correctCount++
                                scope.launch {
                                    flashcardRepository.setMastered(quizCard.flashcard.id, isCorrect)
                                }
                            }
                        },
                        onNext = {
                            selectedAnswer = null
                            currentIndex++
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizCardView(
    quizCard: QuizCard,
    selectedAnswer: String?,
    progressLabel: String,
    onSelectAnswer: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            progressLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            quizCard.flashcard.question,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        quizCard.options.forEach { option ->
            AnswerOption(
                text = option,
                isSelected = option == selectedAnswer,
                isCorrect = option == quizCard.flashcard.correctAnswer,
                answered = selectedAnswer != null,
                onClick = { onSelectAnswer(option) }
            )
        }
        Spacer(Modifier.weight(1f))
        if (selectedAnswer != null) {
            GradientButton(text = "Next", onClick = onNext, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AnswerOption(
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    answered: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        answered && isCorrect -> KartySuccess.copy(alpha = 0.18f)
        answered && isSelected -> KartyError.copy(alpha = 0.18f)
        else -> KartySurface
    }
    val borderColor = when {
        answered && isCorrect -> KartySuccess
        answered && isSelected -> KartyError
        else -> KartyOutline
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, MaterialTheme.shapes.large)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.large)
            .clickable(enabled = !answered) { onClick() }
            .padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (answered && isCorrect) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KartySuccess)
            } else if (answered && isSelected) {
                Icon(Icons.Default.Cancel, contentDescription = null, tint = KartyError)
            }
        }
    }
}

@Composable
private fun LearnResult(correctCount: Int, total: Int, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(KartySurfaceVariant, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(44.dp)
            )
        }
        Text(
            "Nice work!",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp)
        )
        Text(
            "$correctCount / $total correct",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        GradientButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        )
    }
}
