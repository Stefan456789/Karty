package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.LearnSetRepository
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.IconCircleButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyFab
import at.felicit.karty.ui.components.KartyTextField
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlinx.coroutines.launch

@Composable
fun LearnSetListScreen(
    repository: LearnSetRepository,
    settingsRepository: SettingsRepository,
    onOpenLearnSet: (id: String, name: String) -> Unit,
    onOpenSettings: () -> Unit,
    onGenerateWithAi: () -> Unit,
    onOpenSchedules: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val learnSets by repository.observeLearnSets().collectAsState(initial = emptyList())
    var showChooserDialog by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val hasApiKey = remember { !settingsRepository.getGeminiApiKey().isNullOrBlank() }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(
                title = "Karty",
                trailing = {
                    IconCircleButton(
                        icon = Icons.Default.CalendarMonth,
                        contentDescription = "Schedules",
                        onClick = onOpenSchedules
                    )
                    Box(Modifier.size(10.dp))
                    IconCircleButton(
                        icon = Icons.Default.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings
                    )
                }
            )

            Column(Modifier.padding(top = 12.dp)) {
                if (!hasApiKey) {
                    ApiKeyReminderBanner(onOpenSettings)
                }

                if (learnSets.isEmpty()) {
                    EmptyState()
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                    ) {
                        items(learnSets, key = { it.id }) { learnSet ->
                            KartyCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenLearnSet(learnSet.id, learnSet.name) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(KartySurfaceVariant, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Style,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = learnSet.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).padding(horizontal = 14.dp)
                                    )
                                    IconButton(onClick = { scope.launch { repository.deleteLearnSet(learnSet.id) } }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        KartyFab(
            icon = Icons.Default.Add,
            contentDescription = "New learn set",
            onClick = { showChooserDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
        )
    }

    if (showChooserDialog) {
        NewLearnSetChooserDialog(
            onDismiss = { showChooserDialog = false },
            onCreateEmpty = {
                showChooserDialog = false
                showCreateDialog = true
            },
            onGenerateWithAi = {
                showChooserDialog = false
                onGenerateWithAi()
            }
        )
    }

    if (showCreateDialog) {
        CreateLearnSetDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                scope.launch { repository.createLearnSet(name) }
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun NewLearnSetChooserDialog(
    onDismiss: () -> Unit,
    onCreateEmpty: () -> Unit,
    onGenerateWithAi: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text("New learn set", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton(
                    text = "Generate with AI",
                    icon = Icons.Default.AutoAwesome,
                    onClick = onGenerateWithAi,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onCreateEmpty,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Text(" Create empty set", modifier = Modifier.padding(start = 4.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun ApiKeyReminderBanner(onOpenSettings: () -> Unit) {
    KartyCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .clickable { onOpenSettings() }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(
                    "Add your Gemini API key",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "You'll need one in Settings before adding flashcards, so Karty can invent the wrong answers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Style,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Text(
            "No learn sets yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            "Tap the + button to create your first one.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CreateLearnSetDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("New learn set", fontWeight = FontWeight.Bold) },
        text = {
            KartyTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            GradientButton(
                text = "Create",
                onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                enabled = name.isNotBlank()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
