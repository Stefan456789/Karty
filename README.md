# Karty

A Kotlin Multiplatform + Compose Multiplatform app for building flashcard learn sets. For every
flashcard you enter a question and the correct answer; Karty calls Google Gemini to generate three
plausible-but-wrong answers, then quizzes you with all four options shuffled together.

Targets: **Android** (buildable now) and **iOS** (source set scaffolded, needs a Mac + Xcode to run).

## Project layout

- [`shared`](./shared/src) — all app logic and UI, shared across targets:
  - `model` — `LearnSet`, `Flashcard`
  - `data` — SQLDelight-backed repositories (`LearnSetRepository`, `FlashcardRepository`) and
    `SettingsRepository` (stores the Gemini API key via `multiplatform-settings`)
  - `ai` — `AiAnswerGenerator` interface and the `GeminiAnswerGenerator` implementation (Ktor client
    calling the Gemini `generateContent` REST API with a structured JSON response schema)
  - `ui` — Compose Multiplatform screens: learn set list, learn set detail, add-flashcard, the quiz
    (`LearnScreen`), and the API key settings screen
  - `commonMain/sqldelight/.../db` — the SQLDelight `.sq` schema files
  - `AppContainer` — manual dependency wiring; `AppContainer.android.kt` / `AppContainer.ios.kt`
    provide the platform SQLite driver, `Settings`, and Ktor `HttpClient` engine
- [`androidApp`](./androidApp/src/main/kotlin) — the Android entry point (`MainActivity`)
- [`iosApp`](./iosApp) — the iOS entry point (SwiftUI `ContentView` embeds the shared Compose UI via
  `ComposeUIViewController`)

## Setting up the Gemini API key

Karty needs a Gemini API key to generate false answers. Get a free one at
https://aistudio.google.com/apikey, then paste it into the app: tap the gear icon on the learn set
list screen. The key is stored locally on-device (`SharedPreferences` on Android, `NSUserDefaults`
on iOS) — it is never bundled into the app or committed to source control.

## Running the apps

- Android app: `./gradlew :androidApp:assembleDebug`, or use the run configuration in Android Studio.
- iOS app: open [`/iosApp`](./iosApp) in Xcode on a Mac and run it from there. The shared module
  already declares `iosArm64` / `iosSimulatorArm64` targets and builds a `Shared.framework`; no
  further KMP setup should be needed, just an Apple toolchain.

## Running tests

- Android: `./gradlew :shared:testAndroidHostTest`
- iOS: `./gradlew :shared:iosSimulatorArm64Test` (requires a Mac)

---

Bootstrapped with the [Kotlin Multiplatform wizard](https://kmp.jetbrains.com/).
