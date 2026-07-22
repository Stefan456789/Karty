package at.felicit.karty.model

data class StudyPlan(
    val id: String,
    val name: String,
    val targetDate: Long,
    val createdAt: Long,
    val learnSetIds: List<String>
)
