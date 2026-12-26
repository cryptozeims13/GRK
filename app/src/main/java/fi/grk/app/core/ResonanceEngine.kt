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
    val modelVersion: String = ResonanceEngine.MODEL_VERSION,
)

/**
 * Deterministic local resonance model used by GRK.
 *
 * The score is an explicit exploratory combination of symmetry, coherence and a
 * golden-ratio phase component. It is not empirical proof of a physical
 * resonance phenomenon.
 */
object ResonanceEngine {
    const val MODEL_VERSION = "GRK-CORE-1.0.0"
    const val GOLDEN_RATIO_CONJUGATE = 0.6180339887498948

    const val SYMMETRY_WEIGHT = 0.40
    const val COHERENCE_WEIGHT = 0.40
    const val PHASE_WEIGHT = 0.20

    fun evaluate(input: ResonanceInput): ResonanceResult {
        require(input.frequencyHz.isFinite() && input.frequencyHz > 0.0) {
            "Frequency must be greater than zero."
        }
        require(input.symmetry.isFinite() && input.symmetry in 0.0..1.0) {
            "Symmetry must be between 0 and 1."
        }
        require(input.coherence.isFinite() && input.coherence in 0.0..1.0) {
            "Coherence must be between 0 and 1."
        }

        val phase = abs(sin(input.frequencyHz * GOLDEN_RATIO_CONJUGATE * PI))
        val normalized = (
            SYMMETRY_WEIGHT * input.symmetry +
                COHERENCE_WEIGHT * input.coherence +
                PHASE_WEIGHT * phase
            ).coerceIn(0.0, 1.0)
        val score = normalized * 100.0

        return ResonanceResult(
            score = score,
            phaseComponent = phase,
            classification = classify(score),
        )
    }

    fun classify(score: Double): String = when {
        score >= 80.0 -> "High modeled resonance"
        score >= 60.0 -> "Moderate modeled resonance"
        score >= 40.0 -> "Weak modeled resonance"
        else -> "Low modeled resonance"
    }
}
