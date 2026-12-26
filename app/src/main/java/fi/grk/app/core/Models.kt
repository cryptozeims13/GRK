package fi.grk.app.core

enum class GeometryKind {
    RING,
    POLYGON,
    STAR,
    SPIRAL,
    LATTICE,
    CUSTOM,
    ;

    val displayName: String
        get() = when (this) {
            RING -> "Ring"
            POLYGON -> "Polygon"
            STAR -> "Star"
            SPIRAL -> "Spiral"
            LATTICE -> "Lattice"
            CUSTOM -> "Custom"
        }
}

data class ResonanceNode(
    val id: String,
    val angleRad: Double,
    val radius: Double,
    val weight: Double,
    val label: String = "",
)

data class GeometricStructure(
    val id: String,
    val name: String,
    val notes: String = "",
    val frequencyHz: Double,
    val geometryKind: GeometryKind,
    val nodes: List<ResonanceNode>,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val isPreset: Boolean = false,
)

data class StructureMetrics(
    val nodeCount: Int,
    val angularRegularity: Double,
    val radialBalance: Double,
    val weightBalance: Double,
    val reflectionSymmetry: Double,
    val derivedSymmetry: Double,
    val derivedCoherence: Double,
    val meanRadius: Double,
    val meanWeight: Double,
)

data class StructureEvaluation(
    val structure: GeometricStructure,
    val metrics: StructureMetrics,
    val result: ResonanceResult,
)

data class ValidationIssue(
    val field: String,
    val message: String,
)

data class ValidationReport(
    val issues: List<ValidationIssue>,
) {
    val isValid: Boolean get() = issues.isEmpty()

    fun messageOrNull(): String? =
        issues.takeIf { it.isNotEmpty() }?.joinToString(separator = "\n") { it.message }
}

data class MetricDelta(
    val score: Double,
    val symmetry: Double,
    val coherence: Double,
    val phase: Double,
    val frequencyHz: Double,
)

data class RankedStructure(
    val rank: Int,
    val evaluation: StructureEvaluation,
)

data class PairwiseComparison(
    val leftId: String,
    val rightId: String,
    val leftName: String,
    val rightName: String,
    val delta: MetricDelta,
    val higherScoreName: String?,
)

data class ComparisonReport(
    val ranked: List<RankedStructure>,
    val pairwise: List<PairwiseComparison>,
    val baselineId: String?,
)

object GrkLimits {
    const val MIN_NODES = 3
    const val MAX_NODES = 24
    const val MAX_NAME_LENGTH = 80
    const val MAX_NOTES_LENGTH = 500
    const val MAX_FREQUENCY_HZ = 1_000_000.0
    const val MIN_COMPARE = 2
    const val MAX_COMPARE = 4
    const val SCHEMA_VERSION = 1
}

object GrkDisclaimer {
    const val TEXT =
        "GRK output is exploratory. It is not independently validated scientific evidence and must not be represented as such."
}
