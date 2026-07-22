package at.felicit.karty

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import at.felicit.karty.ui.AddFlashcardScreen
import at.felicit.karty.ui.ApiKeySettingsScreen
import at.felicit.karty.ui.LearnScreen
import at.felicit.karty.ui.LearnSetDetailScreen
import at.felicit.karty.ui.LearnSetListScreen

private sealed interface Screen {
    data object LearnSetList : Screen
    data class LearnSetDetail(val learnSetId: String, val learnSetName: String) : Screen
    data class AddFlashcard(val learnSetId: String) : Screen
    data class Learn(val learnSetId: String, val learnSetName: String) : Screen
    data object ApiKeySettings : Screen
}

@Composable
fun App(container: AppContainer) {
    MaterialTheme {
        Surface {
            var backStack by remember { mutableStateOf(listOf<Screen>(Screen.LearnSetList)) }

            fun push(screen: Screen) {
                backStack = backStack + screen
            }

            fun pop() {
                if (backStack.size > 1) backStack = backStack.dropLast(1)
            }

            when (val screen = backStack.last()) {
                is Screen.LearnSetList -> LearnSetListScreen(
                    repository = container.learnSetRepository,
                    onOpenLearnSet = { id, name -> push(Screen.LearnSetDetail(id, name)) },
                    onOpenSettings = { push(Screen.ApiKeySettings) }
                )

                is Screen.LearnSetDetail -> LearnSetDetailScreen(
                    learnSetId = screen.learnSetId,
                    learnSetName = screen.learnSetName,
                    flashcardRepository = container.flashcardRepository,
                    onAddFlashcard = { push(Screen.AddFlashcard(screen.learnSetId)) },
                    onStartLearning = { push(Screen.Learn(screen.learnSetId, screen.learnSetName)) },
                    onBack = { pop() }
                )

                is Screen.AddFlashcard -> AddFlashcardScreen(
                    learnSetId = screen.learnSetId,
                    flashcardRepository = container.flashcardRepository,
                    answerGenerator = container.answerGenerator,
                    onDone = { pop() },
                    onCancel = { pop() }
                )

                is Screen.Learn -> LearnScreen(
                    learnSetId = screen.learnSetId,
                    learnSetName = screen.learnSetName,
                    flashcardRepository = container.flashcardRepository,
                    onFinish = { pop() }
                )

                is Screen.ApiKeySettings -> ApiKeySettingsScreen(
                    settingsRepository = container.settingsRepository,
                    onBack = { pop() }
                )
            }
        }
    }
}
