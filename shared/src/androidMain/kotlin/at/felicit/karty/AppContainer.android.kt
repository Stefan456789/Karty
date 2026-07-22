package at.felicit.karty

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import at.felicit.karty.db.KartyDatabase
import com.russhwolf.settings.SharedPreferencesSettings
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

fun createAppContainer(context: Context): AppContainer {
    val driver: SqlDriver = AndroidSqliteDriver(KartyDatabase.Schema, context, "karty.db")
    val settings: Settings = SharedPreferencesSettings(
        context.getSharedPreferences("karty_settings", Context.MODE_PRIVATE)
    )
    val httpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
    return AppContainer(driver, settings, httpClient)
}
