package fi.grk.app.core

object Presets {
    private const val PRESET_EPOCH = 1_704_067_200_000L // 2024-01-01T00:00:00Z, stable for determinism

    val all: List<GeometricStructure> = listOf(
        preset(
            id = "preset-schumann-hexagon",
            name = "Schumann hexagon",
            notes = "Six equally spaced nodes at 7.83 Hz, a common exploratory reference frequency.",
            frequencyHz = 7.83,
            kind = GeometryKind.POLYGON,
            nodes = StructureFactory.ringNodes(6),
        ),
        preset(
            id = "preset-pentagon-ring",
            name = "Pentagon ring",
            notes = "Five-fold ring with uniform radius and weight.",
            frequencyHz = 5.00,
            kind = GeometryKind.RING,
            nodes = StructureFactory.ringNodes(5),
        ),
        preset(
            id = "preset-dodecagon",
            name = "Dodecagon",
            notes = "Twelve-node high-symmetry ring.",
            frequencyHz = 12.00,
            kind = GeometryKind.POLYGON,
            nodes = StructureFactory.ringNodes(12),
        ),
        preset(
            id = "preset-five-star",
            name = "Five-point star",
            notes = "Alternating inner and outer radii on a ten-node star.",
            frequencyHz = 8.00,
            kind = GeometryKind.STAR,
            nodes = StructureFactory.starNodes(10),
        ),
        preset(
            id = "preset-golden-spiral",
            name = "Golden spiral",
            notes = "Eight nodes placed by the golden angle with increasing radius.",
            frequencyHz = 1.618,
            kind = GeometryKind.SPIRAL,
            nodes = StructureFactory.spiralNodes(8),
        ),
        preset(
            id = "preset-square-lattice",
            name = "Square lattice",
            notes = "Nine nodes sampled from a centered square lattice.",
            frequencyHz = 9.00,
            kind = GeometryKind.LATTICE,
            nodes = StructureFactory.latticeNodes(9),
        ),
        preset(
            id = "preset-irregular-cluster",
            name = "Irregular cluster",
            notes = "Uneven angles, radii and weights used as a low-regularity control example.",
            frequencyHz = 3.30,
            kind = GeometryKind.CUSTOM,
            nodes = StructureFactory.irregularCluster(),
        ),
        preset(
            id = "preset-alpha-observation",
            name = "Alpha observation",
            notes = "Original α0.1 default frequency of 7.83 Hz on a regular octagon.",
            frequencyHz = 7.83,
            kind = GeometryKind.RING,
            nodes = StructureFactory.ringNodes(8),
        ),
    )

    fun find(id: String): GeometricStructure? = all.firstOrNull { it.id == id }

    private fun preset(
        id: String,
        name: String,
        notes: String,
        frequencyHz: Double,
        kind: GeometryKind,
        nodes: List<ResonanceNode>,
    ): GeometricStructure = GeometricStructure(
        id = id,
        name = name,
        notes = notes,
        frequencyHz = frequencyHz,
        geometryKind = kind,
        nodes = nodes,
        createdAtEpochMs = PRESET_EPOCH,
        updatedAtEpochMs = PRESET_EPOCH,
        isPreset = true,
    )
}
