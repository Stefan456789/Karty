package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.model.Flashcard

private data class QuizCard(val flashcard: Flashcard, val options: List<String>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    learnSetId: String,
    learnSetName: String,
    flashcardRepository: FlashcardRepository,
    onFinish: () -> Unit
) {
    val flashcards by flashcardRepository.observeFlashcards(learnSetId).collectAsState(initial = null)

    val quizCards = remember(flashcards) {
        flashcards?.shuffled()?.map { card ->
            QuizCard(card, (card.falseAnswers + card.correctAnswer).shuffled())
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }

    Scaffold(topBar = { TopAppBar(title = { Text(learnSetName) }) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val cards = quizCards
            when {
                cards == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                currentIndex >= cards.size -> LearnResult(
                    correctCount = correctCount,
                    total = cards.size,
                    onDone = onFinish
                )
                else -> {
                    val quizCard = cards[currentIndex]
                    QuizCardView(
                        quizCard = quizCard,
                        selectedAnswer = selectedAnswer,
                        progressLabel = "${currentIndex + 1} / ${cards.size}",
                        onSelectAnswer = { answer ->
                            if (selectedAnswer == null) {
                                selectedAnswer = answer
                                if (answer == quizCard.flashcard.correctAnswer) correctCount++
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
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(progressLabel, style = MaterialTheme.typography.labelLarge)
        Text(
            quizCard.flashcard.question,
            style = MaterialTheme.typography.headlineSmall,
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
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                Text("Next")
            }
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
        !answered -> MaterialTheme.colorScheme.surfaceVariant
        isCorrect -> Color(0xFF9CCC65)
        isSelected -> Color(0xFFEF9A9A)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clickable(enabled = !answered) { onClick() }
            .padding(16.dp)
    ) {
        Text(text)
    }
}

@Composable
private fun LearnResult(correctCount: Int, total: Int, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Result", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("$correctCount / $total correct", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onDone) { Text("Done") }
    }
}
