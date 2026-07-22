package at.felicit.karty.model

/**
 * A lightweight Leitner-style review ladder. Multiple-choice answers only give a binary
 * correct/incorrect signal, so a full SM-2 ease-factor model would add complexity without
 * adding information — a fixed interval ladder captures the same "space out what you know,
 * repeat what you don't" behavior.
 */
object LeitnerBox {
    /** Days until the next review once a card has reached this box level. */
    val intervalDays = listOf(0, 1, 3, 7, 16, 35)
    val maxLevel = intervalDays.lastIndex

    fun nextLevel(currentLevel: Int, correct: Boolean): Int =
        if (correct) (currentLevel + 1).coerceAtMost(maxLevel) else 0
}
