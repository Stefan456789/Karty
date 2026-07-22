package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import at.felicit.karty.data.LearnSetRepository
import at.felicit.karty.data.StudyPlanRepository
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyTextField
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyOutline
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch

private data class DurationOption(val label: String, val days: Int)

private val DURATION_OPTIONS = listOf(
    DurationOption("3 days", 3),
    DurationOption("1 week", 7),
    DurationOption("2 weeks", 14),
    DurationOption("1 month", 30),
    DurationOption("2 months", 60)
)

@OptIn(ExperimentalTime::class)
@Composable
fun CreateStudyPlanScreen(
    learnSetRepository: LearnSetRepository,
    studyPlanRepository: StudyPlanRepository,
    onCreated: () -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val learnSets by learnSetRepository.observeLearnSets().collectAsState(initial = emptyList())

    var name by remember { mutableStateOf("") }
    var durationDays by remember { mutableStateOf(7) }
    val selectedSetIds = remember { mutableStateOf(setOf<String>()) }

    val canCreate = name.isNotBlank() && selectedSetIds.value.isNotEmpty()

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = "New schedule", onBack = onCancel)

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                item {
                    KartyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            KartyTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = "Name, e.g. \"Finals week\"",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column {
                                Text(
                                    "Learn everything by",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DURATION_OPTIONS.forEach { option ->
                                        DurationChip(
                                            label = option.label,
                                            selected = option.days == durationDays,
                                            onClick = { durationDays = option.days }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Include learn sets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (learnSets.isEmpty()) {
                    item {
                        Text(
                            "Create a learn set first, then come back here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                items(learnSets, key = { it.id }) { learnSet ->
                    val isSelected = learnSet.id in selectedSetIds.value
                    KartyCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedSetIds.value = if (isSelected) {
                                    selectedSetIds.value - learnSet.id
                                } else {
                                    selectedSetIds.value + learnSet.id
                                }
                            }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SelectionDot(selected = isSelected)
                            Text(
                                learnSet.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(start = 12.dp)
                            )
                        }
                    }
                }
            }

            GradientButton(
                text = "Create schedule",
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val targetDate = Clock.System.now().plus(durationDays.days).toEpochMilliseconds()
                    scope.launch {
                        studyPlanRepository.createStudyPlan(name.trim(), targetDate, selectedSetIds.value.toList())
                        onCreated()
                    }
                }
            )
        }
    }
}

@Composable
private fun DurationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.primary else KartySurfaceVariant
    val border = if (selected) MaterialTheme.colorScheme.primary else KartyOutline
    val textColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .background(background, MaterialTheme.shapes.medium)
            .border(1.dp, border, MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, color = textColor, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SelectionDot(selected: Boolean) {
    val background = if (selected) MaterialTheme.colorScheme.primary else KartySurfaceVariant
    val border = if (selected) MaterialTheme.colorScheme.primary else KartyOutline
    Box(
        modifier = Modifier
            .background(background, CircleShape)
            .border(1.dp, border, CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(2.dp)
            )
        } else {
            Box(modifier = Modifier.padding(8.dp))
        }
    }
}
