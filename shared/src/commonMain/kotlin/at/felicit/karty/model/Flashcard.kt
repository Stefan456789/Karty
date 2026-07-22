package at.felicit.karty.model

data class Flashcard(
    val id: String,
    val learnSetId: String,
    val question: String,
    val correctAnswer: String,
    val falseAnswers: List<String>,
    val createdAt: Long,
    val mastered: Boolean? = null
) {
    init {
        require(falseAnswers.size == 3) { "Flashcard requires exactly 3 false answers" }
    }
}
