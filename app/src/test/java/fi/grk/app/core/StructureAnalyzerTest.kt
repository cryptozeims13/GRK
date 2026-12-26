package fi.grk.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StructureAnalyzerTest {
    @Test
    fun regularRingHasHighSymmetryAndCoherence() {
        val structure = sample(StructureFactory.ringNodes(8), GeometryKind.RING)
        val metrics = StructureAnalyzer.metrics(structure)
        assertEquals(1.0, metrics.angularRegularity, 1e-9)
        assertEquals(1.0, metrics.radialBalance, 1e-9)
        assertEquals(1.0, metrics.weightBalance, 1e-9)
        assertTrue(metrics.derivedSymmetry > 0.95)
        assertTrue(metrics.derivedCoherence > 0.95)
    }

    @Test
    fun irregularClusterScoresLowerThanRegularRing() {
        val regular = StructureAnalyzer.evaluate(sample(StructureFactory.ringNodes(6), GeometryKind.RING))
        val irregular = StructureAnalyzer.evaluate(
            sample(StructureFactory.irregularCluster(), GeometryKind.CUSTOM),
        )
        assertTrue(irregular.metrics.derivedSymmetry < regular.metrics.derivedSymmetry)
        assertTrue(irregular.result.score < regular.result.score)
    }

    @Test
    fun evaluationIsDeterministic() {
        val structure = sample(StructureFactory.spiralNodes(8), GeometryKind.SPIRAL)
        assertEquals(StructureAnalyzer.evaluate(structure), StructureAnalyzer.evaluate(structure))
    }

    @Test
    fun presetsAreEvaluableAndNormalized() {
        Presets.all.forEach { preset ->
            val evaluation = StructureAnalyzer.evaluate(preset)
            assertTrue(evaluation.result.score in 0.0..100.0)
            assertEquals(preset.id, evaluation.structure.id)
        }
    }

    @Test
    fun factoryProducesRequestedNodeCounts() {
        GeometryKind.entries.filter { it != GeometryKind.CUSTOM }.forEach { kind ->
            val nodes = StructureFactory.nodesFor(kind, 7)
            assertEquals(kind.name, 7, nodes.size)
            nodes.forEach { node ->
                assertTrue(node.radius in 0.0..1.0)
                assertTrue(node.weight in 0.0..1.0)
                assertTrue(node.angleRad.isFinite())
            }
        }
    }

    private fun sample(nodes: List<ResonanceNode>, kind: GeometryKind) = GeometricStructure(
        id = "sample",
        name = "Sample",
        frequencyHz = 7.83,
        geometryKind = kind,
        nodes = nodes,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L,
    )
}
