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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
    val defaultTargetDate = remember { Clock.System.now().plus(7.days).toEpochMilliseconds() }
    var targetDate by remember { mutableStateOf(defaultTargetDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = defaultTargetDate)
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .background(KartySurfaceVariant, MaterialTheme.shapes.medium)
                                        .border(1.dp, KartyOutline, MaterialTheme.shapes.medium)
                                        .clickable { showDatePicker = true }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        formatDate(targetDate),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(start = 10.dp)
                                    )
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
                    scope.launch {
                        studyPlanRepository.createStudyPlan(name.trim(), targetDate, selectedSetIds.value.toList())
                        onCreated()
                    }
                }
            )
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { targetDate = it }
                    showDatePicker = false
                }) {
                    Text("OK", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                headlineContentColor = MaterialTheme.colorScheme.onSurface,
                selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                todayDateBorderColor = MaterialTheme.colorScheme.primary,
                todayContentColor = MaterialTheme.colorScheme.primary,
                selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                selectedYearContentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            DatePicker(state = datePickerState)
        }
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
