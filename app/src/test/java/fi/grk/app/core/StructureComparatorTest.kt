package fi.grk.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StructureComparatorTest {
    @Test
    fun ranksHigherScoreFirst() {
        val high = preset("preset-dodecagon")
        val low = preset("preset-irregular-cluster")
        val report = StructureComparator.compare(listOf(low, high))
        assertEquals(high.id, report.ranked.first().evaluation.structure.id)
        assertEquals(1, report.ranked.first().rank)
        assertEquals(2, report.ranked.last().rank)
    }

    @Test
    fun pairwiseDeltaIsAntisymmetricForScore() {
        val left = StructureAnalyzer.evaluate(preset("preset-pentagon-ring"))
        val right = StructureAnalyzer.evaluate(preset("preset-golden-spiral"))
        val forward = StructureComparator.pairwise(left, right)
        val reverse = StructureComparator.pairwise(right, left)
        assertEquals(forward.delta.score, -reverse.delta.score, 1e-12)
        assertEquals(forward.delta.symmetry, -reverse.delta.symmetry, 1e-12)
    }

    @Test
    fun equalStructuresHaveNoHigherScoreName() {
        val evaluation = StructureAnalyzer.evaluate(preset("preset-schumann-hexagon"))
        val pair = StructureComparator.pairwise(evaluation, evaluation)
        assertEquals(0.0, pair.delta.score, 0.0)
        assertNull(pair.higherScoreName)
    }

    @Test
    fun comparisonIsDeterministic() {
        val structures = listOf(
            preset("preset-square-lattice"),
            preset("preset-five-star"),
            preset("preset-alpha-observation"),
        )
        assertEquals(StructureComparator.compare(structures), StructureComparator.compare(structures))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSingleStructure() {
        StructureComparator.compare(listOf(preset("preset-schumann-hexagon")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMoreThanFourStructures() {
        StructureComparator.compare(Presets.all.take(5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateIds() {
        val structure = preset("preset-schumann-hexagon")
        StructureComparator.compare(listOf(structure, structure))
    }

    @Test
    fun fourWayComparisonProducesAllPairs() {
        val report = StructureComparator.compare(Presets.all.take(4))
        assertEquals(4, report.ranked.size)
        assertEquals(6, report.pairwise.size)
        assertTrue(report.ranked.zipWithNext().all { (a, b) -> a.evaluation.result.score >= b.evaluation.result.score })
    }

    private fun preset(id: String): GeometricStructure = Presets.find(id) ?: error("Missing preset $id")
}
