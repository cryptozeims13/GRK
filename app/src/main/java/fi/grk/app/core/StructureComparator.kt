package fi.grk.app.core

object StructureComparator {
    fun compare(structures: List<GeometricStructure>): ComparisonReport {
        require(structures.size >= GrkLimits.MIN_COMPARE) {
            "Select at least ${GrkLimits.MIN_COMPARE} structures to compare."
        }
        require(structures.size <= GrkLimits.MAX_COMPARE) {
            "Compare at most ${GrkLimits.MAX_COMPARE} structures at a time."
        }
        val ids = structures.map { it.id }
        require(ids.toSet().size == ids.size) { "Comparison requires distinct structures." }

        val evaluations = structures.map { StructureAnalyzer.evaluate(it) }
        val ranked = evaluations
            .sortedWith(
                compareByDescending<StructureEvaluation> { it.result.score }
                    .thenBy { it.structure.name.lowercase() }
                    .thenBy { it.structure.id },
            )
            .mapIndexed { index, evaluation -> RankedStructure(rank = index + 1, evaluation = evaluation) }

        val pairwise = mutableListOf<PairwiseComparison>()
        for (i in evaluations.indices) {
            for (j in i + 1 until evaluations.size) {
                pairwise += pairwise(evaluations[i], evaluations[j])
            }
        }

        return ComparisonReport(
            ranked = ranked,
            pairwise = pairwise,
            baselineId = ranked.firstOrNull()?.evaluation?.structure?.id,
        )
    }

    fun pairwise(left: StructureEvaluation, right: StructureEvaluation): PairwiseComparison {
        val delta = MetricDelta(
            score = right.result.score - left.result.score,
            symmetry = right.metrics.derivedSymmetry - left.metrics.derivedSymmetry,
            coherence = right.metrics.derivedCoherence - left.metrics.derivedCoherence,
            phase = right.result.phaseComponent - left.result.phaseComponent,
            frequencyHz = right.structure.frequencyHz - left.structure.frequencyHz,
        )
        val higher = when {
            right.result.score > left.result.score -> right.structure.name
            left.result.score > right.result.score -> left.structure.name
            else -> null
        }
        return PairwiseComparison(
            leftId = left.structure.id,
            rightId = right.structure.id,
            leftName = left.structure.name,
            rightName = right.structure.name,
            delta = delta,
            higherScoreName = higher,
        )
    }
}
