package at.felicit.karty

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import at.felicit.karty.db.KartyDatabase
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import platform.Foundation.NSUserDefaults

fun createAppContainer(): AppContainer {
    val driver: SqlDriver = NativeSqliteDriver(KartyDatabase.Schema, "karty.db")
    val settings: Settings = NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
    val httpClient = HttpClient(Darwin) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
    return AppContainer(driver, settings, httpClient)
}
