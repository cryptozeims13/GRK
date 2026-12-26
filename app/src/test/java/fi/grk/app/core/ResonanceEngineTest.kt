package fi.grk.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class ResonanceEngineTest {
    @Test
    fun scoreIsAlwaysNormalized() {
        val result = ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 7.83, symmetry = 1.0, coherence = 1.0),
        )
        assertTrue(result.score in 0.0..100.0)
    }

    @Test
    fun calculationIsDeterministic() {
        val input = ResonanceInput(frequencyHz = 7.83, symmetry = 0.8, coherence = 0.75)
        assertEquals(ResonanceEngine.evaluate(input), ResonanceEngine.evaluate(input))
    }

    @Test
    fun formulaMatchesExplicitModel() {
        val input = ResonanceInput(frequencyHz = 7.83, symmetry = 0.8, coherence = 0.75)
        val phase = abs(sin(input.frequencyHz * ResonanceEngine.GOLDEN_RATIO_CONJUGATE * PI))
        val expected = 100.0 * (0.40 * input.symmetry + 0.40 * input.coherence + 0.20 * phase)
        val result = ResonanceEngine.evaluate(input)
        assertEquals(expected, result.score, 1e-12)
        assertEquals(phase, result.phaseComponent, 1e-12)
        assertEquals(ResonanceEngine.MODEL_VERSION, result.modelVersion)
    }

    @Test
    fun classificationThresholdsAreStable() {
        assertEquals("High modeled resonance", ResonanceEngine.classify(80.0))
        assertEquals("Moderate modeled resonance", ResonanceEngine.classify(60.0))
        assertEquals("Weak modeled resonance", ResonanceEngine.classify(40.0))
        assertEquals("Low modeled resonance", ResonanceEngine.classify(39.999))
    }

    @Test
    fun zeroSymmetryAndCoherenceStillUsesPhase() {
        val result = ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 1.0, symmetry = 0.0, coherence = 0.0),
        )
        assertEquals(result.phaseComponent * 20.0, result.score, 1e-12)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeSymmetry() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 1.0, symmetry = 1.1, coherence = 0.5),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeCoherence() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 1.0, symmetry = 0.5, coherence = -0.01),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveFrequency() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 0.0, symmetry = 0.5, coherence = 0.5),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteFrequency() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = Double.POSITIVE_INFINITY, symmetry = 0.5, coherence = 0.5),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNaNSymmetry() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 1.0, symmetry = Double.NaN, coherence = 0.5),
        )
    }
}
