package at.felicit.karty.data

import com.russhwolf.settings.Settings

interface SettingsRepository {
    fun getGeminiApiKey(): String?
    fun setGeminiApiKey(key: String)
}

class SettingsRepositoryImpl(
    private val settings: Settings
) : SettingsRepository {

    override fun getGeminiApiKey(): String? = settings.getStringOrNull(KEY_API_KEY)

    override fun setGeminiApiKey(key: String) {
        settings.putString(KEY_API_KEY, key)
    }

    private companion object {
        const val KEY_API_KEY = "gemini_api_key"
    }
}
