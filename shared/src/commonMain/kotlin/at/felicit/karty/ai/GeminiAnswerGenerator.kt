package at.felicit.karty.ai

import at.felicit.karty.data.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val MODEL = "gemini-2.5-flash"
private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

class GeminiAnswerGenerator(
    private val httpClient: HttpClient,
    private val settingsRepository: SettingsRepository
) : AiAnswerGenerator, AiFlashcardSetGenerator {

    override suspend fun generateFalseAnswers(question: String, correctAnswer: String): Result<List<String>> {
        val apiKey = settingsRepository.getGeminiApiKey()?.takeIf { it.isNotBlank() }
            ?: return Result.failure(MissingApiKeyException())

        return runCatching {
            val response = httpClient.post(ENDPOINT) {
                url { parameters.append("key", apiKey) }
                contentType(ContentType.Application.Json)
                setBody(buildFalseAnswersRequest(question, correctAnswer))
            }.body<GeminiGenerateContentResponse>()

            val payloadText = response.candidates.firstOrNull()
                ?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Gemini returned no content")

            val falseAnswers = Json.decodeFromString<FalseAnswersPayload>(payloadText).falseAnswers
            require(falseAnswers.size == 3) { "Expected 3 false answers, got ${falseAnswers.size}" }
            falseAnswers
        }
    }

    override suspend fun generateFlashcardSet(topic: String, count: Int): Result<List<GeneratedFlashcard>> {
        val apiKey = settingsRepository.getGeminiApiKey()?.takeIf { it.isNotBlank() }
            ?: return Result.failure(MissingApiKeyException())

        return runCatching {
            val response = httpClient.post(ENDPOINT) {
                url { parameters.append("key", apiKey) }
                contentType(ContentType.Application.Json)
                setBody(buildFlashcardSetRequest(topic, count))
            }.body<GeminiGenerateContentResponse>()

            val payloadText = response.candidates.firstOrNull()
                ?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Gemini returned no content")

            val flashcards = Json.decodeFromString<FlashcardSetPayload>(payloadText).flashcards
            require(flashcards.isNotEmpty()) { "Gemini returned no flashcards" }
            flashcards.map {
                require(it.falseAnswers.size == 3) { "Expected 3 false answers per card" }
                GeneratedFlashcard(it.question, it.correctAnswer, it.falseAnswers)
            }
        }
    }

    private fun buildFalseAnswersRequest(question: String, correctAnswer: String): GeminiGenerateContentRequest {
        val prompt = """
            You are creating a multiple-choice quiz. For the flashcard below, invent exactly
            three incorrect but plausible answers. They must clearly differ from the correct
            answer, be similar in length and style to it, and must not be synonyms of it.
            Respond in the same language as the question.

            Question: $question
            Correct answer: $correctAnswer
        """.trimIndent()

        return GeminiGenerateContentRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                responseSchema = FALSE_ANSWERS_SCHEMA
            )
        )
    }

    private fun buildFlashcardSetRequest(topic: String, count: Int): GeminiGenerateContentRequest {
        val prompt = """
            Create exactly $count flashcards to help someone learn about: $topic.
            For each flashcard, provide a concise question, the correct answer, and exactly
            three incorrect but plausible answers of similar length and style (not synonyms
            of the correct answer). Cover a good spread of distinct facts or sub-topics, avoid
            duplicate questions, and respond in the same language as the topic.
        """.trimIndent()

        return GeminiGenerateContentRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                responseSchema = FLASHCARD_SET_SCHEMA
            )
        )
    }

    private companion object {
        val FALSE_ANSWERS_SCHEMA = GeminiSchema(
            type = "OBJECT",
            properties = mapOf(
                "falseAnswers" to GeminiSchema(
                    type = "ARRAY",
                    items = GeminiSchema(type = "STRING")
                )
            ),
            required = listOf("falseAnswers")
        )

        val FLASHCARD_SET_SCHEMA = GeminiSchema(
            type = "OBJECT",
            properties = mapOf(
                "flashcards" to GeminiSchema(
                    type = "ARRAY",
                    items = GeminiSchema(
                        type = "OBJECT",
                        properties = mapOf(
                            "question" to GeminiSchema(type = "STRING"),
                            "correctAnswer" to GeminiSchema(type = "STRING"),
                            "falseAnswers" to GeminiSchema(
                                type = "ARRAY",
                                items = GeminiSchema(type = "STRING")
                            )
                        ),
                        required = listOf("question", "correctAnswer", "falseAnswers")
                    )
                )
            ),
            required = listOf("flashcards")
        )
    }
}

@Serializable
private data class FalseAnswersPayload(val falseAnswers: List<String>)

@Serializable
private data class GeneratedFlashcardPayload(
    val question: String,
    val correctAnswer: String,
    val falseAnswers: List<String>
)

@Serializable
private data class FlashcardSetPayload(val flashcards: List<GeneratedFlashcardPayload>)

@Serializable
private data class GeminiGenerateContentRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig
)

@Serializable
private data class GeminiContent(val parts: List<GeminiPart>)

@Serializable
private data class GeminiPart(val text: String)

@Serializable
private data class GeminiGenerationConfig(
    val responseMimeType: String,
    val responseSchema: GeminiSchema
)

@Serializable
private data class GeminiSchema(
    val type: String,
    val properties: Map<String, GeminiSchema>? = null,
    val items: GeminiSchema? = null,
    val required: List<String>? = null
)

@Serializable
private data class GeminiGenerateContentResponse(val candidates: List<GeminiCandidate> = emptyList())

@Serializable
private data class GeminiCandidate(val content: GeminiContent)
