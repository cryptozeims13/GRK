package fi.grk.app.core

import java.util.Locale

object ExportFormatter {
    fun structureReport(evaluation: StructureEvaluation): String {
        val structure = evaluation.structure
        val metrics = evaluation.metrics
        val result = evaluation.result
        return buildString {
            appendLine("GRK — Geometrinen Resonanssi Kone")
            appendLine("Structure: ${structure.name}")
            appendLine("Geometry: ${structure.geometryKind.displayName}")
            appendLine("Nodes: ${metrics.nodeCount}")
            appendLine(String.format(Locale.US, "Frequency: %.4f Hz", structure.frequencyHz))
            appendLine(String.format(Locale.US, "Score: %.2f / 100", result.score))
            appendLine("Classification: ${result.classification}")
            appendLine(String.format(Locale.US, "Derived symmetry: %.4f", metrics.derivedSymmetry))
            appendLine(String.format(Locale.US, "Derived coherence: %.4f", metrics.derivedCoherence))
            appendLine(String.format(Locale.US, "Phase component: %.4f", result.phaseComponent))
            appendLine(String.format(Locale.US, "Angular regularity: %.4f", metrics.angularRegularity))
            appendLine(String.format(Locale.US, "Radial balance: %.4f", metrics.radialBalance))
            appendLine(String.format(Locale.US, "Weight balance: %.4f", metrics.weightBalance))
            appendLine(String.format(Locale.US, "Reflection symmetry: %.4f", metrics.reflectionSymmetry))
            appendLine("Model: ${result.modelVersion}")
            if (structure.notes.isNotBlank()) {
                appendLine("Notes: ${structure.notes}")
            }
            appendLine()
            appendLine(GrkDisclaimer.TEXT)
        }.trimEnd()
    }

    fun comparisonReport(report: ComparisonReport): String = buildString {
        appendLine("GRK comparison")
        appendLine("Ranking")
        report.ranked.forEach { ranked ->
            val evaluation = ranked.evaluation
            appendLine(
                String.format(
                    Locale.US,
                    "%d. %s — %.2f / 100 (%s)",
                    ranked.rank,
                    evaluation.structure.name,
                    evaluation.result.score,
                    evaluation.result.classification,
                ),
            )
        }
        appendLine()
        appendLine("Pairwise deltas (right − left)")
        report.pairwise.forEach { pair ->
            appendLine(
                String.format(
                    Locale.US,
                    "%s vs %s: Δscore %.2f, Δsymmetry %.4f, Δcoherence %.4f, Δphase %.4f",
                    pair.leftName,
                    pair.rightName,
                    pair.delta.score,
                    pair.delta.symmetry,
                    pair.delta.coherence,
                    pair.delta.phase,
                ),
            )
        }
        appendLine()
        appendLine(GrkDisclaimer.TEXT)
    }.trimEnd()

    fun structureJson(structure: GeometricStructure): String =
        StructureCodec.encodeLibrary(listOf(structure.copy(isPreset = false)))
}
