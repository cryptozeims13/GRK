package fi.grk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fi.grk.app.core.ResonanceEngine
import fi.grk.app.core.ResonanceInput
import fi.grk.app.core.ResonanceResult
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GrkTheme {
                GrkScreen()
            }
        }
    }
}

@Composable
private fun GrkTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme()
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrkScreen() {
    var frequency by remember { mutableStateOf("7.83") }
    var symmetry by remember { mutableStateOf("0.80") }
    var coherence by remember { mutableStateOf("0.75") }
    var result by remember { mutableStateOf<ResonanceResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "GRK",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "Geometrinen Resonanssi Kone · α0.1",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Havainto → rakenne → laskenta → validointi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            InputCard(
                frequency = frequency,
                onFrequencyChange = { frequency = sanitizeDecimal(it) },
                symmetry = symmetry,
                onSymmetryChange = { symmetry = sanitizeDecimal(it) },
                coherence = coherence,
                onCoherenceChange = { coherence = sanitizeDecimal(it) },
            )

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val parsedFrequency = frequency.toDoubleOrNull()
                    val parsedSymmetry = symmetry.toDoubleOrNull()
                    val parsedCoherence = coherence.toDoubleOrNull()

                    if (parsedFrequency == null || parsedSymmetry == null || parsedCoherence == null) {
                        error = "Enter valid decimal values."
                        result = null
                    } else {
                        runCatching {
                            ResonanceEngine.evaluate(
                                ResonanceInput(
                                    frequencyHz = parsedFrequency,
                                    symmetry = parsedSymmetry,
                                    coherence = parsedCoherence,
                                )
                            )
                        }.onSuccess {
                            result = it
                            error = null
                        }.onFailure {
                            result = null
                            error = it.message ?: "Calculation failed."
                        }
                    }
                },
            ) {
                Text("CALCULATE RESONANCE")
            }

            error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }

            result?.let { ResultCard(it) }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Scientific boundary", fontWeight = FontWeight.Bold)
                    Text(
                        "This score is produced by an explicit exploratory model. " +
                            "It is not empirical proof of a physical resonance phenomenon.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun InputCard(
    frequency: String,
    onFrequencyChange: (String) -> Unit,
    symmetry: String,
    onSymmetryChange: (String) -> Unit,
    coherence: String,
    onCoherenceChange: (String) -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Observation parameters", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = frequency,
                onValueChange = onFrequencyChange,
                label = { Text("Frequency (Hz)") },
                supportingText = { Text("Must be greater than 0") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = symmetry,
                onValueChange = onSymmetryChange,
                label = { Text("Symmetry") },
                supportingText = { Text("Normalized range 0…1") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = coherence,
                onValueChange = onCoherenceChange,
                label = { Text("Coherence") },
                supportingText = { Text("Normalized range 0…1") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ResultCard(result: ResonanceResult) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("MODEL OUTPUT", style = MaterialTheme.typography.labelLarge)
            Text(
                text = String.format(Locale.US, "%.2f / 100", result.score),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
            )
            Text(result.classification, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Phase component")
                Text(String.format(Locale.US, "%.4f", result.phaseComponent))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Model")
                Text(result.modelVersion)
            }
        }
    }
}

private fun sanitizeDecimal(value: String): String =
    value.replace(',', '.').filter { it.isDigit() || it == '.' || it == '-' }
