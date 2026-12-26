package fi.grk.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StructureValidatorTest {
    @Test
    fun acceptsWellFormedPreset() {
        Presets.all.forEach { preset ->
            val report = StructureValidator.validate(preset)
            assertTrue("${preset.name}: ${report.messageOrNull()}", report.isValid)
        }
    }

    @Test
    fun rejectsBlankName() {
        val report = StructureValidator.validate(sample(name = "  "))
        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.field == "name" })
    }

    @Test
    fun rejectsTooFewNodes() {
        val report = StructureValidator.validate(sample(nodes = StructureFactory.ringNodes(3).take(2)))
        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.field == "nodes" })
    }

    @Test
    fun rejectsOutOfRangeRadius() {
        val nodes = StructureFactory.ringNodes(4).mapIndexed { index, node ->
            if (index == 0) node.copy(radius = 1.2) else node
        }
        val report = StructureValidator.validate(sample(nodes = nodes))
        assertFalse(report.isValid)
    }

    @Test
    fun rejectsDuplicateNodeIds() {
        val nodes = StructureFactory.ringNodes(4).map { it.copy(id = "same") }
        val report = StructureValidator.validate(sample(nodes = nodes))
        assertFalse(report.isValid)
    }

    @Test
    fun rejectsNonPositiveFrequency() {
        val report = StructureValidator.validate(sample(frequencyHz = 0.0))
        assertFalse(report.isValid)
    }

    @Test
    fun rejectsFrequencyAboveLimit() {
        val report = StructureValidator.validate(sample(frequencyHz = GrkLimits.MAX_FREQUENCY_HZ + 1.0))
        assertFalse(report.isValid)
    }

    @Test
    fun decimalParserAcceptsCommaAndRejectsJunk() {
        assertTrue(DecimalInput.parse("7,83") == 7.83)
        assertTrue(DecimalInput.parse("abc") == null)
        assertTrue(DecimalInput.parse("") == null)
    }

    private fun sample(
        name: String = "Sample",
        frequencyHz: Double = 7.83,
        nodes: List<ResonanceNode> = StructureFactory.ringNodes(6),
    ) = GeometricStructure(
        id = "sample",
        name = name,
        frequencyHz = frequencyHz,
        geometryKind = GeometryKind.RING,
        nodes = nodes,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L,
    )
}
