package at.felicit.karty

import app.cash.sqldelight.db.SqlDriver
import at.felicit.karty.ai.AiAnswerGenerator
import at.felicit.karty.ai.AiFlashcardSetGenerator
import at.felicit.karty.ai.GeminiAnswerGenerator
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.data.FlashcardRepositoryImpl
import at.felicit.karty.data.LearnSetRepository
import at.felicit.karty.data.LearnSetRepositoryImpl
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.data.SettingsRepositoryImpl
import at.felicit.karty.data.StudyPlanRepository
import at.felicit.karty.data.StudyPlanRepositoryImpl
import at.felicit.karty.db.KartyDatabase
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient

class AppContainer(
    sqlDriver: SqlDriver,
    settings: Settings,
    httpClient: HttpClient
) {
    private val database = KartyDatabase(sqlDriver)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(settings)
    val learnSetRepository: LearnSetRepository = LearnSetRepositoryImpl(database)
    val flashcardRepository: FlashcardRepository = FlashcardRepositoryImpl(database)
    val studyPlanRepository: StudyPlanRepository = StudyPlanRepositoryImpl(database)

    private val geminiGenerator = GeminiAnswerGenerator(httpClient, settingsRepository)
    val answerGenerator: AiAnswerGenerator = geminiGenerator
    val flashcardSetGenerator: AiFlashcardSetGenerator = geminiGenerator
}
