package at.felicit.karty.ai

interface AiAnswerGenerator {
    suspend fun generateFalseAnswers(question: String, correctAnswer: String): Result<List<String>>
}

class MissingApiKeyException : Exception("No Gemini API key configured. Add one in Settings.")
