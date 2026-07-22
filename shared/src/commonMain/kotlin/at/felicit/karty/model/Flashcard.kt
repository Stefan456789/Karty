package at.felicit.karty.model

data class Flashcard(
    val id: String,
    val learnSetId: String,
    val question: String,
    val correctAnswer: String,
    val falseAnswers: List<String>,
    val createdAt: Long,
    val boxLevel: Int = 0,
    val dueAt: Long = 0
) {
    init {
        require(falseAnswers.size == 3) { "Flashcard requires exactly 3 false answers" }
    }

    val isLearned: Boolean get() = boxLevel >= LeitnerBox.maxLevel
    val needsReview: Boolean get() = boxLevel == 0
}
