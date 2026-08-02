package fi.grk.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResonanceEngineTest {
    @Test
    fun scoreIsAlwaysNormalized() {
        val result = ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 7.83, symmetry = 1.0, coherence = 1.0)
        )

        assertTrue(result.score in 0.0..100.0)
    }

    @Test
    fun calculationIsDeterministic() {
        val input = ResonanceInput(frequencyHz = 7.83, symmetry = 0.8, coherence = 0.75)

        assertEquals(
            ResonanceEngine.evaluate(input),
            ResonanceEngine.evaluate(input),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeSymmetry() {
        ResonanceEngine.evaluate(
            ResonanceInput(frequencyHz = 1.0, symmetry = 1.1, coherence = 0.5)
        )
    }
}
