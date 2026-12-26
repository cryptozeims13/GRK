package fi.grk.app.data

import fi.grk.app.core.GeometricStructure
import fi.grk.app.core.StructureCodec
import fi.grk.app.core.StructureValidator
import java.io.File

class StructureStore(
    private val file: File,
) {
    fun load(): List<GeometricStructure> {
        if (!file.exists()) return emptyList()
        val raw = file.readText()
        if (raw.isBlank()) return emptyList()
        return StructureCodec.decodeLibrary(raw)
            .filter { StructureValidator.validate(it).isValid }
            .sortedByDescending { it.updatedAtEpochMs }
    }

    fun save(structures: List<GeometricStructure>) {
        val valid = structures
            .filter { !it.isPreset }
            .onEach { StructureValidator.requireValid(it) }
            .sortedByDescending { it.updatedAtEpochMs }
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(StructureCodec.encodeLibrary(valid))
        if (file.exists() && !file.delete()) {
            error("Unable to replace saved structure library.")
        }
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }
}
