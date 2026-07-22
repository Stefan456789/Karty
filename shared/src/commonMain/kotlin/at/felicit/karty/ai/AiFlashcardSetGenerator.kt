package at.felicit.karty.ai

data class GeneratedFlashcard(
    val question: String,
    val correctAnswer: String,
    val falseAnswers: List<String>
)

interface AiFlashcardSetGenerator {
    suspend fun generateFlashcardSet(topic: String, count: Int): Result<List<GeneratedFlashcard>>
}
