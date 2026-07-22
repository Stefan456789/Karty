package at.felicit.karty.model

import kotlin.math.ceil
import kotlin.math.round

data class StudyPlanProgress(
    val totalCards: Int,
    val learnedCards: Int,
    val remainingCards: Int,
    /** Whole days until the target date. Zero or negative means due today or overdue. */
    val daysUntilTarget: Int,
    val recommendedToday: Int,
    val successRate: Double
) {
    val isOverdue: Boolean get() = daysUntilTarget < 0
    val isDueToday: Boolean get() = daysUntilTarget == 0
    val progressFraction: Float get() = if (totalCards == 0) 1f else learnedCards.toFloat() / totalCards
}

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Pacing heuristic: spread the remaining (not-yet-learned) cards evenly over the days left
 * until the target date, then scale that up when the recent success rate is low — struggling
 * cards need more repetitions, so the daily ask grows automatically instead of silently
 * falling behind schedule.
 */
fun computeStudyPlanProgress(targetDate: Long, now: Long, cards: List<Flashcard>): StudyPlanProgress {
    val totalCards = cards.size
    val learnedCards = cards.count { it.isLearned }
    val remainingCards = totalCards - learnedCards

    val daysUntilTarget = ((targetDate - now) / MILLIS_PER_DAY).toInt()
    val daysForPacing = daysUntilTarget.coerceAtLeast(1)

    val reviewed = cards.filter { it.dueAt != 0L }
    val successRate = if (reviewed.isEmpty()) {
        1.0
    } else {
        reviewed.count { it.boxLevel >= 1 }.toDouble() / reviewed.size
    }
    val urgencyFactor = if (successRate <= 0.0) 2.0 else (1.0 / successRate).coerceIn(1.0, 2.0)

    val baseRecommended = ceil(remainingCards / daysForPacing.toDouble())
    val recommendedToday = round(baseRecommended * urgencyFactor).toInt()
        .coerceIn(0, remainingCards)
        .let { if (remainingCards > 0) it.coerceAtLeast(1) else 0 }

    return StudyPlanProgress(
        totalCards = totalCards,
        learnedCards = learnedCards,
        remainingCards = remainingCards,
        daysUntilTarget = daysUntilTarget,
        recommendedToday = recommendedToday,
        successRate = successRate
    )
}
