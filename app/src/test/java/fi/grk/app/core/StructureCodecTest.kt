package fi.grk.app.core

import fi.grk.app.data.StructureStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StructureCodecTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun roundTripPreservesStructure() {
        val original = Presets.find("preset-golden-spiral")!!.copy(
            id = "saved-1",
            name = "Spiral \"copy\"",
            notes = "Line one\nLine two",
            isPreset = false,
        )
        val decoded = StructureCodec.decodeLibrary(StructureCodec.encodeLibrary(listOf(original)))
        assertEquals(1, decoded.size)
        assertEquals(original.id, decoded[0].id)
        assertEquals(original.name, decoded[0].name)
        assertEquals(original.notes, decoded[0].notes)
        assertEquals(original.frequencyHz, decoded[0].frequencyHz, 0.0)
        assertEquals(original.geometryKind, decoded[0].geometryKind)
        assertEquals(original.nodes.size, decoded[0].nodes.size)
        original.nodes.zip(decoded[0].nodes).forEach { (left, right) ->
            assertEquals(left.id, right.id)
            assertEquals(left.angleRad, right.angleRad, 1e-12)
            assertEquals(left.radius, right.radius, 1e-12)
            assertEquals(left.weight, right.weight, 1e-12)
            assertEquals(left.label, right.label)
        }
    }

    @Test
    fun storePersistsAndReloads() {
        val file = folder.newFile("grk-library.json")
        val store = StructureStore(file)
        val structure = Presets.find("preset-pentagon-ring")!!.copy(id = "local-1", isPreset = false)
        store.save(listOf(structure))
        val loaded = store.load()
        assertEquals(1, loaded.size)
        assertEquals("local-1", loaded[0].id)
        assertEquals(structure.nodes.size, loaded[0].nodes.size)
    }

    @Test
    fun storeIgnoresPresetsOnSave() {
        val file = folder.newFile("library.json")
        val store = StructureStore(file)
        store.save(Presets.all)
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun exportIncludesDisclaimerAndScore() {
        val evaluation = StructureAnalyzer.evaluate(Presets.find("preset-schumann-hexagon")!!)
        val report = ExportFormatter.structureReport(evaluation)
        assertTrue(report.contains(GrkDisclaimer.TEXT))
        assertTrue(report.contains("Schumann hexagon"))
        assertTrue(report.contains("Score:"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchema() {
        StructureCodec.decodeLibrary("""{"schemaVersion": 99, "structures": []}""")
    }
}
