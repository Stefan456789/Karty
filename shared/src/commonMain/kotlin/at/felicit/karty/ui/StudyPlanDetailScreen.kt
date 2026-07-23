package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.data.LearnSetRepository
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.data.StudyPlanRepository
import at.felicit.karty.model.Flashcard
import at.felicit.karty.model.LeitnerBox
import at.felicit.karty.model.StudyPlan
import at.felicit.karty.model.computeStudyPlanProgress
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.IconCircleButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyError
import at.felicit.karty.ui.theme.KartySuccess
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalTime::class)
@Composable
fun StudyPlanDetailScreen(
    plan: StudyPlan,
    learnSetRepository: LearnSetRepository,
    flashcardRepository: FlashcardRepository,
    studyPlanRepository: StudyPlanRepository,
    settingsRepository: SettingsRepository,
    onStartSession: (title: String, cards: List<Flashcard>) -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val now = remember { Clock.System.now().toEpochMilliseconds() }
    val cards = rememberCombinedFlashcards(plan.learnSetIds, flashcardRepository)
    val progress = cards?.let { computeStudyPlanProgress(plan.targetDate, now, it) }
    val streak = remember { settingsRepository.getStudyStreak() }

    val allLearnSets by learnSetRepository.observeLearnSets().collectAsState(initial = emptyList())
    val includedSets = allLearnSets.filter { it.id in plan.learnSetIds }

    var confirmDelete by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(
                title = plan.name,
                onBack = onBack,
                trailing = {
                    IconCircleButton(
                        icon = Icons.Default.Delete,
                        contentDescription = "Delete schedule",
                        onClick = { confirmDelete = true }
                    )
                }
            )

            if (cards == null || progress == null) {
                Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                val deadlineLabel = when {
                    progress.isOverdue -> "${-progress.daysUntilTarget} day${if (-progress.daysUntilTarget == 1) "" else "s"} overdue"
                    progress.isDueToday -> "Due today"
                    else -> "${progress.daysUntilTarget} day${if (progress.daysUntilTarget == 1) "" else "s"} left"
                }

                KartyCard(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(
                        deadlineLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (progress.isOverdue) KartyError else MaterialTheme.colorScheme.onSurface
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .height(10.dp)
                            .background(KartySurfaceVariant, RoundedCornerShape(5.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.progressFraction.coerceIn(0f, 1f))
                                .height(10.dp)
                                .background(KartySuccess, RoundedCornerShape(5.dp))
                        )
                    }
                    Text(
                        "${progress.learnedCards} / ${progress.totalCards} cards learned",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    if (streak > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 12.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                " $streak day streak",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }

                if (progress.recommendedToday > 0) {
                    KartyCard(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column(Modifier.padding(start = 10.dp)) {
                                Text(
                                    "${progress.recommendedToday} card${if (progress.recommendedToday == 1) "" else "s"} suggested today",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (progress.successRate < 0.6) {
                                    Text(
                                        "A bit more than the flat pace — recent reviews suggest extra practice helps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    GradientButton(
                        text = "Start today's session",
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        onClick = {
                            val sessionCards = cards
                                .filter { it.boxLevel < LeitnerBox.maxLevel }
                                .sortedBy { it.dueAt }
                                .take(progress.recommendedToday)
                            onStartSession(plan.name, sessionCards)
                        }
                    )
                } else {
                    Text(
                        "All caught up for today 🎉",
                        style = MaterialTheme.typography.titleMedium,
                        color = KartySuccess,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }

                if (includedSets.isNotEmpty()) {
                    Text(
                        "Included sets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                    )
                    includedSets.forEach { set ->
                        Text(
                            "• ${set.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete this schedule?") },
            text = { Text("This won't delete the learn sets themselves, just the schedule and its deadline.") },
            confirmButton = {
                GradientButton(
                    text = "Delete",
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            studyPlanRepository.deleteStudyPlan(plan.id)
                            onDeleted()
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}
