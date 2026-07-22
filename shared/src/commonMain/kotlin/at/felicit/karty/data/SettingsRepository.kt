package at.felicit.karty.data

import com.russhwolf.settings.Settings
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val MILLIS_PER_DAY = 86_400_000L

interface SettingsRepository {
    fun getGeminiApiKey(): String?
    fun setGeminiApiKey(key: String)

    fun getStudyStreak(): Int

    /** Call once when a study session is completed. Returns the streak after this session. */
    fun recordStudySessionCompleted(): Int
}

class SettingsRepositoryImpl(
    private val settings: Settings
) : SettingsRepository {

    override fun getGeminiApiKey(): String? = settings.getStringOrNull(KEY_API_KEY)

    override fun setGeminiApiKey(key: String) {
        settings.putString(KEY_API_KEY, key)
    }

    override fun getStudyStreak(): Int = settings.getInt(KEY_STREAK, 0)

    @OptIn(ExperimentalTime::class)
    override fun recordStudySessionCompleted(): Int {
        val today = Clock.System.now().toEpochMilliseconds() / MILLIS_PER_DAY
        val lastDay = settings.getLongOrNull(KEY_LAST_STUDY_DAY)
        val newStreak = when (lastDay) {
            today -> settings.getInt(KEY_STREAK, 1).coerceAtLeast(1)
            today - 1 -> settings.getInt(KEY_STREAK, 0) + 1
            else -> 1
        }
        settings.putLong(KEY_LAST_STUDY_DAY, today)
        settings.putInt(KEY_STREAK, newStreak)
        return newStreak
    }

    private companion object {
        const val KEY_API_KEY = "gemini_api_key"
        const val KEY_STREAK = "study_streak"
        const val KEY_LAST_STUDY_DAY = "last_study_epoch_day"
    }
}
