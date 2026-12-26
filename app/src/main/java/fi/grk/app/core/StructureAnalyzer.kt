package fi.grk.app.core

import kotlin.math.PI
import kotlin.math.abs

object StructureAnalyzer {
    fun metrics(structure: GeometricStructure): StructureMetrics {
        val nodes = structure.nodes
        if (nodes.isEmpty()) {
            return StructureMetrics(
                nodeCount = 0,
                angularRegularity = 0.0,
                radialBalance = 0.0,
                weightBalance = 0.0,
                reflectionSymmetry = 0.0,
                derivedSymmetry = 0.0,
                derivedCoherence = 0.0,
                meanRadius = 0.0,
                meanWeight = 0.0,
            )
        }

        val angularRegularity = angularRegularity(nodes)
        val radialBalance = GeometryMath.balance(nodes.map { it.radius })
        val weightBalance = GeometryMath.balance(nodes.map { it.weight })
        val reflectionSymmetry = reflectionSymmetry(nodes)
        val derivedSymmetry = (
            0.50 * angularRegularity +
                0.25 * radialBalance +
                0.25 * reflectionSymmetry
            ).coerceIn(0.0, 1.0)
        val derivedCoherence = (
            0.45 * angularRegularity +
                0.30 * weightBalance +
                0.25 * radialBalance
            ).coerceIn(0.0, 1.0)

        return StructureMetrics(
            nodeCount = nodes.size,
            angularRegularity = angularRegularity,
            radialBalance = radialBalance,
            weightBalance = weightBalance,
            reflectionSymmetry = reflectionSymmetry,
            derivedSymmetry = derivedSymmetry,
            derivedCoherence = derivedCoherence,
            meanRadius = GeometryMath.mean(nodes.map { it.radius }),
            meanWeight = GeometryMath.mean(nodes.map { it.weight }),
        )
    }

    fun evaluate(structure: GeometricStructure): StructureEvaluation {
        StructureValidator.requireValid(structure)
        val metrics = metrics(structure)
        val result = ResonanceEngine.evaluate(
            ResonanceInput(
                frequencyHz = structure.frequencyHz,
                symmetry = metrics.derivedSymmetry,
                coherence = metrics.derivedCoherence,
            ),
        )
        return StructureEvaluation(structure = structure, metrics = metrics, result = result)
    }

    internal fun angularRegularity(nodes: List<ResonanceNode>): Double {
        if (nodes.size < 2) return 0.0
        val angles = nodes.map { GeometryMath.normalizeAngle(it.angleRad) }.sorted()
        val gaps = angles.indices.map { index ->
            val current = angles[index]
            val next = if (index == angles.lastIndex) angles.first() + GeometryMath.TWO_PI else angles[index + 1]
            next - current
        }
        val ideal = GeometryMath.TWO_PI / nodes.size
        val meanAbsDev = gaps.sumOf { abs(it - ideal) } / gaps.size
        return (1.0 - meanAbsDev / ideal).coerceIn(0.0, 1.0)
    }

    internal fun reflectionSymmetry(nodes: List<ResonanceNode>): Double {
        if (nodes.isEmpty()) return 0.0
        val meanNearest = nodes.map { node ->
            val mirroredAngle = GeometryMath.normalizeAngle(-node.angleRad)
            nodes.minOf { other ->
                GeometryMath.angularDistance(mirroredAngle, other.angleRad) / PI +
                    abs(node.radius - other.radius)
            }
        }.average()
        return (1.0 - meanNearest).coerceIn(0.0, 1.0)
    }
}
