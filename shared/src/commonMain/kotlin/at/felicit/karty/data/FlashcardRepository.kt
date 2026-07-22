package at.felicit.karty.data

import at.felicit.karty.db.KartyDatabase
import at.felicit.karty.model.Flashcard
import at.felicit.karty.model.LeitnerBox
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface FlashcardRepository {
    fun observeFlashcards(learnSetId: String): Flow<List<Flashcard>>
    suspend fun addFlashcard(
        learnSetId: String,
        question: String,
        correctAnswer: String,
        falseAnswers: List<String>
    ): Flashcard
    suspend fun deleteFlashcard(id: String)

    /** Records the outcome of showing this card during a quiz and advances/resets its review box. */
    suspend fun recordReview(id: String, correct: Boolean, currentBoxLevel: Int)
}

class FlashcardRepositoryImpl(
    private val database: KartyDatabase
) : FlashcardRepository {

    override fun observeFlashcards(learnSetId: String): Flow<List<Flashcard>> =
        database.flashcardQueries.selectFlashcardsForSet(learnSetId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map {
                    Flashcard(
                        id = it.id,
                        learnSetId = it.learnSetId,
                        question = it.question,
                        correctAnswer = it.correctAnswer,
                        falseAnswers = listOf(it.falseAnswer1, it.falseAnswer2, it.falseAnswer3),
                        createdAt = it.createdAt,
                        boxLevel = it.boxLevel.toInt(),
                        dueAt = it.dueAt
                    )
                }
            }

    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    override suspend fun addFlashcard(
        learnSetId: String,
        question: String,
        correctAnswer: String,
        falseAnswers: List<String>
    ): Flashcard {
        require(falseAnswers.size == 3) { "Exactly 3 false answers are required" }
        val flashcard = Flashcard(
            id = Uuid.random().toString(),
            learnSetId = learnSetId,
            question = question,
            correctAnswer = correctAnswer,
            falseAnswers = falseAnswers,
            createdAt = Clock.System.now().toEpochMilliseconds()
        )
        database.flashcardQueries.insertFlashcard(
            flashcard.id,
            flashcard.learnSetId,
            flashcard.question,
            flashcard.correctAnswer,
            falseAnswers[0],
            falseAnswers[1],
            falseAnswers[2],
            flashcard.createdAt
        )
        return flashcard
    }

    override suspend fun deleteFlashcard(id: String) {
        database.flashcardQueries.deleteFlashcard(id)
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun recordReview(id: String, correct: Boolean, currentBoxLevel: Int) {
        val newLevel = LeitnerBox.nextLevel(currentBoxLevel, correct)
        val dueAt = Clock.System.now().plus(LeitnerBox.intervalDays[newLevel].days).toEpochMilliseconds()
        database.flashcardQueries.recordReview(newLevel.toLong(), dueAt, id)
    }
}
