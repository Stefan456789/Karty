package at.felicit.karty

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import at.felicit.karty.model.Flashcard
import at.felicit.karty.model.StudyPlan
import at.felicit.karty.ui.AddFlashcardScreen
import at.felicit.karty.ui.ApiKeySettingsScreen
import at.felicit.karty.ui.CreateStudyPlanScreen
import at.felicit.karty.ui.GenerateSetScreen
import at.felicit.karty.ui.QuizSession
import at.felicit.karty.ui.LearnScreen
import at.felicit.karty.ui.LearnSetDetailScreen
import at.felicit.karty.ui.LearnSetListScreen
import at.felicit.karty.ui.SchedulesScreen
import at.felicit.karty.ui.StudyPlanDetailScreen
import at.felicit.karty.ui.components.ScreenBackground
import at.felicit.karty.ui.theme.KartyTheme

private sealed interface Screen {
    data object LearnSetList : Screen
    data class LearnSetDetail(val learnSetId: String, val learnSetName: String) : Screen
    data class AddFlashcard(val learnSetId: String) : Screen
    data class Learn(val learnSetId: String, val learnSetName: String, val onlyReview: Boolean = false) : Screen
    data object GenerateSet : Screen
    data object ApiKeySettings : Screen
    data object Schedules : Screen
    data object CreateStudyPlan : Screen
    data class StudyPlanDetail(val plan: StudyPlan) : Screen
    data class PlanLearn(val title: String, val cards: List<Flashcard>) : Screen
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun App(container: AppContainer) {
    KartyTheme {
        var backStack by remember { mutableStateOf(listOf<Screen>(Screen.LearnSetList)) }

        fun push(screen: Screen) {
            backStack = backStack + screen
        }

        fun pop() {
            if (backStack.size > 1) backStack = backStack.dropLast(1)
        }

        fun replaceWithDetail(learnSetId: String, learnSetName: String) {
            backStack = listOf(Screen.LearnSetList, Screen.LearnSetDetail(learnSetId, learnSetName))
        }

        BackHandler(enabled = backStack.size > 1) { pop() }

        ScreenBackground {
            when (val screen = backStack.last()) {
                is Screen.LearnSetList -> LearnSetListScreen(
                    repository = container.learnSetRepository,
                    settingsRepository = container.settingsRepository,
                    onOpenLearnSet = { id, name -> push(Screen.LearnSetDetail(id, name)) },
                    onOpenSettings = { push(Screen.ApiKeySettings) },
                    onGenerateWithAi = { push(Screen.GenerateSet) },
                    onOpenSchedules = { push(Screen.Schedules) }
                )

                is Screen.LearnSetDetail -> LearnSetDetailScreen(
                    learnSetId = screen.learnSetId,
                    learnSetName = screen.learnSetName,
                    flashcardRepository = container.flashcardRepository,
                    onAddFlashcard = { push(Screen.AddFlashcard(screen.learnSetId)) },
                    onStartLearning = { push(Screen.Learn(screen.learnSetId, screen.learnSetName)) },
                    onPracticeMistakes = {
                        push(Screen.Learn(screen.learnSetId, screen.learnSetName, onlyReview = true))
                    },
                    onBack = { pop() }
                )

                is Screen.AddFlashcard -> AddFlashcardScreen(
                    learnSetId = screen.learnSetId,
                    flashcardRepository = container.flashcardRepository,
                    answerGenerator = container.answerGenerator,
                    settingsRepository = container.settingsRepository,
                    onDone = { pop() },
                    onCancel = { pop() },
                    onOpenSettings = { push(Screen.ApiKeySettings) }
                )

                is Screen.Learn -> LearnScreen(
                    learnSetId = screen.learnSetId,
                    learnSetName = screen.learnSetName,
                    flashcardRepository = container.flashcardRepository,
                    settingsRepository = container.settingsRepository,
                    onFinish = { pop() },
                    onlyReview = screen.onlyReview
                )

                is Screen.GenerateSet -> GenerateSetScreen(
                    learnSetRepository = container.learnSetRepository,
                    flashcardRepository = container.flashcardRepository,
                    flashcardSetGenerator = container.flashcardSetGenerator,
                    settingsRepository = container.settingsRepository,
                    onCreated = { id, name -> replaceWithDetail(id, name) },
                    onCancel = { pop() },
                    onOpenSettings = { push(Screen.ApiKeySettings) }
                )

                is Screen.ApiKeySettings -> ApiKeySettingsScreen(
                    settingsRepository = container.settingsRepository,
                    onBack = { pop() }
                )

                is Screen.Schedules -> SchedulesScreen(
                    studyPlanRepository = container.studyPlanRepository,
                    flashcardRepository = container.flashcardRepository,
                    settingsRepository = container.settingsRepository,
                    onOpenPlan = { plan -> push(Screen.StudyPlanDetail(plan)) },
                    onCreatePlan = { push(Screen.CreateStudyPlan) },
                    onBack = { pop() }
                )

                is Screen.CreateStudyPlan -> CreateStudyPlanScreen(
                    learnSetRepository = container.learnSetRepository,
                    studyPlanRepository = container.studyPlanRepository,
                    onCreated = { pop() },
                    onCancel = { pop() }
                )

                is Screen.StudyPlanDetail -> StudyPlanDetailScreen(
                    plan = screen.plan,
                    learnSetRepository = container.learnSetRepository,
                    flashcardRepository = container.flashcardRepository,
                    studyPlanRepository = container.studyPlanRepository,
                    settingsRepository = container.settingsRepository,
                    onStartSession = { title, cards -> push(Screen.PlanLearn(title, cards)) },
                    onDeleted = { pop() },
                    onBack = { pop() }
                )

                is Screen.PlanLearn -> QuizSession(
                    title = screen.title,
                    cards = screen.cards,
                    flashcardRepository = container.flashcardRepository,
                    settingsRepository = container.settingsRepository,
                    onFinish = { pop() }
                )
            }
        }
    }
}
