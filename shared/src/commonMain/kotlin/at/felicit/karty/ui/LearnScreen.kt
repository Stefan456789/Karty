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
import androidx.compose.material.icons.filled.Replay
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
import at.felicit.karty.data.SettingsRepository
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
    settingsRepository: SettingsRepository,
    onFinish: () -> Unit,
    onlyReview: Boolean = false
) {
    var cards by remember { mutableStateOf<List<Flashcard>?>(null) }
    LaunchedEffect(learnSetId, onlyReview) {
        cards = flashcardRepository.observeFlashcards(learnSetId).first()
            .filter { !onlyReview || it.needsReview }
    }

    QuizSession(
        title = learnSetName,
        cards = cards,
        flashcardRepository = flashcardRepository,
        settingsRepository = settingsRepository,
        onFinish = onFinish
    )
}

/**
 * A quiz session over an explicit, already-loaded list of cards (possibly spanning several
 * learn sets, as with a study plan's daily session). Reviewing a card writes to the database,
 * so — like [LearnScreen] — the queue below is snapshotted once and never re-derived from a
 * live query, or every answer would reshuffle the in-progress round.
 */
@Composable
fun QuizSession(
    title: String,
    cards: List<Flashcard>?,
    flashcardRepository: FlashcardRepository,
    settingsRepository: SettingsRepository,
    onFinish: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var totalUnique by remember { mutableIntStateOf(-1) }
    var queue by remember { mutableStateOf(listOf<QuizCard>()) }
    LaunchedEffect(cards) {
        val loaded = cards ?: return@LaunchedEffect
        totalUnique = loaded.size
        queue = loaded.shuffled().map { card -> QuizCard(card, (card.falseAnswers + card.correctAnswer).shuffled()) }
    }

    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var clearedCount by remember { mutableIntStateOf(0) }
    val missedIds = remember { mutableSetOf<String>() }
    val reviewedIds = remember { mutableSetOf<String>() }
    var streakAfterSession by remember { mutableStateOf<Int?>(null) }

    val sessionFinished = totalUnique > 0 && queue.isEmpty()
    LaunchedEffect(sessionFinished) {
        if (sessionFinished && streakAfterSession == null) {
            streakAfterSession = settingsRepository.recordStudySessionCompleted()
        }
    }

    Box(Modifier.fillMaxSize().safeContentPadding().padding(20.dp)) {
        when {
            totalUnique < 0 -> CircularProgressIndicator(
                Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )

            totalUnique == 0 -> NothingToReview(onDone = onFinish)

            sessionFinished -> {
                LearnResult(
                    clearedCount = clearedCount,
                    total = totalUnique,
                    missedCount = missedIds.size,
                    streak = streakAfterSession ?: settingsRepository.getStudyStreak(),
                    onDone = onFinish
                )
            }

            else -> {
                val quizCard = queue.first()
                Column(Modifier.fillMaxSize()) {
                    KartyTopBar(title = title)
                    QuizCardView(
                        quizCard = quizCard,
                        selectedAnswer = selectedAnswer,
                        progressLabel = "$clearedCount / $totalUnique",
                        onSelectAnswer = { answer ->
                            if (selectedAnswer == null) {
                                selectedAnswer = answer
                                val isCorrect = answer == quizCard.flashcard.correctAnswer
                                if (!isCorrect) missedIds += quizCard.flashcard.id
                                if (reviewedIds.add(quizCard.flashcard.id)) {
                                    scope.launch {
                                        flashcardRepository.recordReview(
                                            id = quizCard.flashcard.id,
                                            correct = isCorrect,
                                            currentBoxLevel = quizCard.flashcard.boxLevel
                                        )
                                    }
                                }
                            }
                        },
                        onNext = {
                            val wasCorrect = selectedAnswer == quizCard.flashcard.correctAnswer
                            val rest = queue.drop(1)
                            queue = if (wasCorrect) {
                                clearedCount++
                                rest
                            } else {
                                // Send it to the back of this round instead of dropping it —
                                // mistakes get another shot before the session ends.
                                rest + quizCard
                            }
                            selectedAnswer = null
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
            val wasCorrect = selectedAnswer == quizCard.flashcard.correctAnswer
            GradientButton(
                text = if (wasCorrect) "Next" else "Try again later",
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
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
private fun NothingToReview(onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = KartySuccess,
            modifier = Modifier.size(56.dp)
        )
        Text(
            "Nothing to review right now",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 16.dp)
        )
        GradientButton(text = "Done", onClick = onDone, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
    }
}

@Composable
private fun LearnResult(clearedCount: Int, total: Int, missedCount: Int, streak: Int, onDone: () -> Unit) {
    val (headline, message) = when {
        missedCount == 0 -> "Perfect run!" to "You nailed every card on the first try."
        missedCount <= (total / 4).coerceAtLeast(1) -> "Great job!" to "Just $missedCount card${if (missedCount == 1) "" else "s"} needed a second try."
        else -> "Nice work!" to "$missedCount card${if (missedCount == 1) "" else "s"} needed a retry — they'll come up sooner next time."
    }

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
                if (missedCount == 0) Icons.Default.EmojiEvents else Icons.Default.Replay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(44.dp)
            )
        }
        Text(
            headline,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp)
        )
        Text(
            "$clearedCount / $total cards cleared",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (streak > 1) {
            Text(
                "🔥 $streak day streak",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        GradientButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
        )
    }
}
