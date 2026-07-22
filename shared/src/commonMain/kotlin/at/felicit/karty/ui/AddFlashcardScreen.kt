package at.felicit.karty.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.felicit.karty.ai.AiAnswerGenerator
import at.felicit.karty.data.FlashcardRepository
import kotlinx.coroutines.launch

private sealed interface SaveState {
    data object Idle : SaveState
    data object Generating : SaveState
    data class Error(val message: String) : SaveState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFlashcardScreen(
    learnSetId: String,
    flashcardRepository: FlashcardRepository,
    answerGenerator: AiAnswerGenerator,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var correctAnswer by remember { mutableStateOf("") }
    var saveState by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    val isGenerating = saveState is SaveState.Generating
    val canSave = question.isNotBlank() && correctAnswer.isNotBlank() && !isGenerating

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New flashcard") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Question") },
                enabled = !isGenerating,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = correctAnswer,
                onValueChange = { correctAnswer = it },
                label = { Text("Correct answer") },
                enabled = !isGenerating,
                modifier = Modifier.fillMaxWidth()
            )

            val currentState = saveState
            if (currentState is SaveState.Error) {
                Text(currentState.message, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    saveState = SaveState.Generating
                    scope.launch {
                        answerGenerator.generateFalseAnswers(question.trim(), correctAnswer.trim())
                            .onSuccess { falseAnswers ->
                                flashcardRepository.addFlashcard(
                                    learnSetId = learnSetId,
                                    question = question.trim(),
                                    correctAnswer = correctAnswer.trim(),
                                    falseAnswers = falseAnswers
                                )
                                saveState = SaveState.Idle
                                onDone()
                            }
                            .onFailure { error ->
                                saveState = SaveState.Error(error.message ?: "Failed to generate answers")
                            }
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating answers...")
                } else {
                    Text("Generate & save")
                }
            }
        }
    }
}
