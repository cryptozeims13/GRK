package fi.grk.app.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class ResonanceInput(
    val frequencyHz: Double,
    val symmetry: Double,
    val coherence: Double,
)

data class ResonanceResult(
    val score: Double,
    val phaseComponent: Double,
    val classification: String,
    val modelVersion: String = "GRK-CORE-α0.1",
)

object ResonanceEngine {
    private const val GOLDEN_RATIO_CONJUGATE = 0.6180339887498948

    fun evaluate(input: ResonanceInput): ResonanceResult {
        require(input.frequencyHz > 0.0) { "Frequency must be greater than zero." }
        require(input.symmetry in 0.0..1.0) { "Symmetry must be between 0 and 1." }
        require(input.coherence in 0.0..1.0) { "Coherence must be between 0 and 1." }

        val phase = abs(sin(input.frequencyHz * GOLDEN_RATIO_CONJUGATE * PI))
        val normalized = (
            0.40 * input.symmetry +
                0.40 * input.coherence +
                0.20 * phase
            ).coerceIn(0.0, 1.0)
        val score = normalized * 100.0

        return ResonanceResult(
            score = score,
            phaseComponent = phase,
            classification = when {
                score >= 80.0 -> "High modeled resonance"
                score >= 60.0 -> "Moderate modeled resonance"
                score >= 40.0 -> "Weak modeled resonance"
                else -> "Low modeled resonance"
            },
        )
    }
}
