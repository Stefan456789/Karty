package at.felicit.karty.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import at.felicit.karty.data.SettingsRepository
import at.felicit.karty.ui.components.GradientButton
import at.felicit.karty.ui.components.KartyCard
import at.felicit.karty.ui.components.KartyTextField
import at.felicit.karty.ui.components.KartyTopBar
import at.felicit.karty.ui.theme.KartySuccess

@Composable
fun ApiKeySettingsScreen(settingsRepository: SettingsRepository, onBack: () -> Unit) {
    var apiKey by remember { mutableStateOf(settingsRepository.getGeminiApiKey().orEmpty()) }
    var saved by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().safeContentPadding()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            KartyTopBar(title = "Gemini API key", onBack = onBack)

            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                KartyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            "Karty uses Google Gemini to generate the wrong quiz answers and whole flashcard sets. Create a free key at aistudio.google.com and paste it below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        KartyTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it; saved = false },
                            label = "API key",
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                GradientButton(
                    text = "Save",
                    onClick = {
                        settingsRepository.setGeminiApiKey(apiKey.trim())
                        saved = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (saved) {
                    Text("Saved.", color = KartySuccess)
                }
            }
        }
    }
}
