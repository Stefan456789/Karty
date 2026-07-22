package at.felicit.karty.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.ai.AiAnswerGenerator
import at.felicit.karty.data.FlashcardRepository
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyTextField
import at.felicit.karty.ui.components.KartyTopBar
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private data class DraftCard(
    val key: Long,
    val question: String,
    val answer: String,
    val error: String? = null
)

private sealed interface SaveState {
    data object Idle : SaveState
    data object Generating : SaveState
    data class Error(val message: String) : SaveState
}

@Composable
fun AddFlashcardScreen(
    learnSetId: String,
    flashcardRepository: FlashcardRepository,
    answerGenerator: AiAnswerGenerator,
    settingsRepository: SettingsRepository,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hasApiKey = remember { !settingsRepository.getGeminiApiKey().isNullOrBlank() }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = "New flashcards", onBack = onCancel)

            if (!hasApiKey) {
                MissingApiKeyState(onOpenSettings)
            } else {
                FlashcardForm(
                    learnSetId = learnSetId,
                    flashcardRepository = flashcardRepository,
                    answerGenerator = answerGenerator,
                    onDone = onDone
                )
            }
        }
    }
}

@Composable
private fun MissingApiKeyState(onOpenSettings: () -> Unit) {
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
            "Karty needs a Gemini API key to invent the three wrong answers for each card. Add one in Settings, then come back here.",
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
}

@Composable
private fun FlashcardForm(
    learnSetId: String,
    flashcardRepository: FlashcardRepository,
    answerGenerator: AiAnswerGenerator,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(listOf<DraftCard>()) }
    var nextKey by remember { mutableStateOf(0L) }
    var saveState by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    val isGenerating = saveState is SaveState.Generating
    val canAddDraft = question.isNotBlank() && answer.isNotBlank() && !isGenerating

    fun addDraft() {
        if (!canAddDraft) return
        pending = pending + DraftCard(nextKey, question.trim(), answer.trim())
        nextKey++
        question = ""
        answer = ""
    }

    val totalCount = pending.size + if (question.isNotBlank() && answer.isNotBlank()) 1 else 0

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        KartyCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                KartyTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = "Question",
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                )
                KartyTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = "Correct answer",
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { addDraft() },
                    enabled = canAddDraft,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Text(" Add another card", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }

        if (pending.isNotEmpty()) {
            Text(
                "${pending.size} card${if (pending.size == 1) "" else "s"} ready",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(pending, key = { it.key }) { draft ->
                    DraftRow(
                        draft = draft,
                        onRemove = { pending = pending.filterNot { it.key == draft.key } }
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        val currentState = saveState
        if (currentState is SaveState.Error) {
            Text(
                currentState.message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        GradientButton(
            text = if (totalCount <= 1) "Generate & save" else "Generate & save $totalCount cards",
            icon = Icons.Default.AutoAwesome,
            loading = isGenerating,
            enabled = totalCount > 0 && !isGenerating,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            onClick = {
                val draftsToSave = pending + if (question.isNotBlank() && answer.isNotBlank()) {
                    listOf(DraftCard(nextKey, question.trim(), answer.trim()))
                } else {
                    emptyList()
                }
                if (draftsToSave.isEmpty()) return@GradientButton

                saveState = SaveState.Generating
                scope.launch {
                    val results = coroutineScope {
                        draftsToSave.map { draft ->
                            async {
                                draft to answerGenerator.generateFalseAnswers(draft.question, draft.answer)
                            }
                        }.awaitAll()
                    }

                    val failed = mutableListOf<DraftCard>()
                    for ((draft, result) in results) {
                        result
                            .onSuccess { falseAnswers ->
                                flashcardRepository.addFlashcard(
                                    learnSetId = learnSetId,
                                    question = draft.question,
                                    correctAnswer = draft.answer,
                                    falseAnswers = falseAnswers
                                )
                            }
                            .onFailure { error ->
                                failed += draft.copy(error = error.message ?: "Generation failed")
                            }
                    }

                    pending = failed
                    if (failed.isEmpty()) {
                        question = ""
                        answer = ""
                        saveState = SaveState.Idle
                        onDone()
                    } else {
                        question = ""
                        answer = ""
                        saveState = SaveState.Error(
                            "${failed.size} card${if (failed.size == 1) "" else "s"} failed to generate. Fix or remove them and try again."
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun DraftRow(draft: DraftCard, onRemove: () -> Unit) {
    KartyCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    draft.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    draft.answer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (draft.error != null) {
                    Text(
                        draft.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
