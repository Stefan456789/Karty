package at.felicit.karty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.ai.AiFlashcardSetGenerator
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.data.LearnSetRepository
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyTextField
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartyOutline
import at.felicit.karty.ui.theme.KartySurfaceVariant
import kotlinx.coroutines.launch

private sealed interface GenerateState {
    data object Idle : GenerateState
    data object Generating : GenerateState
    data class Error(val message: String) : GenerateState
}

@Composable
fun GenerateSetScreen(
    learnSetRepository: LearnSetRepository,
    flashcardRepository: FlashcardRepository,
    flashcardSetGenerator: AiFlashcardSetGenerator,
    settingsRepository: SettingsRepository,
    onCreated: (learnSetId: String, learnSetName: String) -> Unit,
    onCancel: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hasApiKey = remember { !settingsRepository.getGeminiApiKey().isNullOrBlank() }
    val scope = rememberCoroutineScope()

    var topic by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(10) }
    var state by remember { mutableStateOf<GenerateState>(GenerateState.Idle) }
    val isGenerating = state is GenerateState.Generating

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = "Generate with AI", onBack = onCancel)

            if (!hasApiKey) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.VpnKey,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        "Add a Gemini API key first",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        "Karty needs a Gemini API key to generate a whole set of flashcards for you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    GradientButton(
                        text = "Open Settings",
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    KartyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            KartyTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = "Topic, e.g. \"World capitals\"",
                                enabled = !isGenerating,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column {
                                Text(
                                    "Number of cards",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf(5, 10, 15, 20).forEach { option ->
                                        CountChip(
                                            count = option,
                                            selected = option == count,
                                            enabled = !isGenerating,
                                            onClick = { count = option }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val currentState = state
                    if (currentState is GenerateState.Error) {
                        Text(currentState.message, color = MaterialTheme.colorScheme.error)
                    }

                    GradientButton(
                        text = "Generate $count cards",
                        icon = Icons.Default.AutoAwesome,
                        loading = isGenerating,
                        enabled = topic.isNotBlank() && !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            state = GenerateState.Generating
                            scope.launch {
                                flashcardSetGenerator.generateFlashcardSet(topic.trim(), count)
                                    .onSuccess { generated ->
                                        val learnSet = learnSetRepository.createLearnSet(topic.trim())
                                        generated.forEach { card ->
                                            flashcardRepository.addFlashcard(
                                                learnSetId = learnSet.id,
                                                question = card.question,
                                                correctAnswer = card.correctAnswer,
                                                falseAnswers = card.falseAnswers
                                            )
                                        }
                                        state = GenerateState.Idle
                                        onCreated(learnSet.id, learnSet.name)
                                    }
                                    .onFailure { error ->
                                        state = GenerateState.Error(error.message ?: "Failed to generate flashcards")
                                    }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CountChip(count: Int, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.primary else KartySurfaceVariant
    val border = if (selected) MaterialTheme.colorScheme.primary else KartyOutline
    val textColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .background(background, MaterialTheme.shapes.medium)
            .border(1.dp, border, MaterialTheme.shapes.medium)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(count.toString(), color = textColor)
    }
}
