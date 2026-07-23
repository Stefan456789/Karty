package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.data.StudyPlanRepository
import at.felicit.karty.model.StudyPlan
import at.felicit.karty.model.computeStudyPlanProgress
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyFab
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyError
import at.felicit.karty.ui.theme.KartySuccess
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@Composable
fun SchedulesScreen(
    studyPlanRepository: StudyPlanRepository,
    flashcardRepository: FlashcardRepository,
    settingsRepository: SettingsRepository,
    onOpenPlan: (StudyPlan) -> Unit,
    onCreatePlan: () -> Unit,
    onBack: () -> Unit
) {
    val plans by studyPlanRepository.observeStudyPlans().collectAsState(initial = emptyList())
    val streak = remember { settingsRepository.getStudyStreak() }
    val now = remember { Clock.System.now().toEpochMilliseconds() }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = "Schedules", onBack = onBack)

            if (streak > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        " $streak day streak",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            if (plans.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        "No schedules yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        "Group learn sets under a deadline and Karty will suggest how much to study each day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
                ) {
                    items(plans, key = { it.id }) { plan ->
                        StudyPlanRow(
                            plan = plan,
                            now = now,
                            flashcardRepository = flashcardRepository,
                            onClick = { onOpenPlan(plan) }
                        )
                    }
                }
            }
        }

        KartyFab(
            icon = Icons.Default.Add,
            contentDescription = "New schedule",
            onClick = onCreatePlan,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
        )
    }
}

@Composable
private fun StudyPlanRow(
    plan: StudyPlan,
    now: Long,
    flashcardRepository: FlashcardRepository,
    onClick: () -> Unit
) {
    val cards = rememberCombinedFlashcards(plan.learnSetIds, flashcardRepository)
    val progress = cards?.let { computeStudyPlanProgress(plan.targetDate, now, it) }

    KartyCard(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Text(plan.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)

        if (progress != null) {
            val deadlineLabel = when {
                progress.isOverdue -> "${-progress.daysUntilTarget} day${if (-progress.daysUntilTarget == 1) "" else "s"} overdue"
                progress.isDueToday -> "Due today"
                else -> "${progress.daysUntilTarget} day${if (progress.daysUntilTarget == 1) "" else "s"} left"
            }
            val deadlineColor = if (progress.isOverdue) KartyError else MaterialTheme.colorScheme.onSurfaceVariant

            Text(
                deadlineLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = deadlineColor,
                modifier = Modifier.padding(top = 4.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(8.dp)
                    .background(KartySurfaceVariant, RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.progressFraction.coerceIn(0f, 1f))
                        .height(8.dp)
                        .background(KartySuccess, RoundedCornerShape(4.dp))
                )
            }

            Text(
                "${progress.learnedCards} / ${progress.totalCards} learned" +
                    if (progress.recommendedToday > 0) {
                        " · ${progress.recommendedToday} card${if (progress.recommendedToday == 1) "" else "s"} suggested today"
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
