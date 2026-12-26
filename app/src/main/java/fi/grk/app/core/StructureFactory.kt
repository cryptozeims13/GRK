package fi.grk.app.core

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

object StructureFactory {
    fun nodesFor(
        kind: GeometryKind,
        count: Int,
        existing: List<ResonanceNode> = emptyList(),
    ): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        return when (kind) {
            GeometryKind.RING, GeometryKind.POLYGON -> ringNodes(n, radius = 0.82)
            GeometryKind.STAR -> starNodes(n)
            GeometryKind.SPIRAL -> spiralNodes(n)
            GeometryKind.LATTICE -> latticeNodes(n)
            GeometryKind.CUSTOM -> customNodes(n, existing)
        }
    }

    fun ringNodes(count: Int, radius: Double = 0.82, weight: Double = 1.0): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        return List(n) { index ->
            ResonanceNode(
                id = "n$index",
                angleRad = GeometryMath.normalizeAngle(-PI / 2.0 + index * GeometryMath.TWO_PI / n),
                radius = radius,
                weight = weight,
                label = GeometryMath.nodeLabel(index),
            )
        }
    }

    fun starNodes(count: Int): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        return List(n) { index ->
            ResonanceNode(
                id = "n$index",
                angleRad = GeometryMath.normalizeAngle(-PI / 2.0 + index * GeometryMath.TWO_PI / n),
                radius = if (index % 2 == 0) 0.92 else 0.48,
                weight = if (index % 2 == 0) 1.0 else 0.72,
                label = GeometryMath.nodeLabel(index),
            )
        }
    }

    fun spiralNodes(count: Int): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        return List(n) { index ->
            val t = (index + 1).toDouble() / n.toDouble()
            ResonanceNode(
                id = "n$index",
                angleRad = GeometryMath.normalizeAngle(index * goldenAngle),
                radius = 0.22 + 0.72 * t,
                weight = 0.55 + 0.45 * t,
                label = GeometryMath.nodeLabel(index),
            )
        }
    }

    fun latticeNodes(count: Int): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        val side = max(2, ceil(sqrt(n.toDouble())).toInt())
        val candidates = mutableListOf<Pair<Double, Double>>()
        val step = if (side == 1) 0.0 else 1.6 / (side - 1)
        val origin = -0.8
        for (row in 0 until side) {
            for (col in 0 until side) {
                val x = origin + col * step
                val y = origin + row * step
                if (x * x + y * y <= 1.0) {
                    candidates += x to y
                }
            }
        }
        val chosen = candidates
            .sortedWith(compareBy({ it.first * it.first + it.second * it.second }, { it.first }, { it.second }))
            .let { points ->
                if (points.size >= n) points.take(n) else points + ringFallback(n - points.size)
            }
            .take(n)

        return chosen.mapIndexed { index, (x, y) ->
            ResonanceNode(
                id = "n$index",
                angleRad = GeometryMath.polarAngle(x, y),
                radius = GeometryMath.polarRadius(x, y).coerceAtLeast(0.08),
                weight = 1.0,
                label = GeometryMath.nodeLabel(index),
            )
        }
    }

    fun customNodes(count: Int, existing: List<ResonanceNode>): List<ResonanceNode> {
        val n = count.coerceIn(GrkLimits.MIN_NODES, GrkLimits.MAX_NODES)
        if (existing.size == n) {
            return existing.mapIndexed { index, node ->
                node.copy(
                    id = node.id.ifBlank { "n$index" },
                    label = node.label.ifBlank { GeometryMath.nodeLabel(index) },
                )
            }
        }
        if (existing.size > n) {
            return existing.take(n)
        }
        val generated = ringNodes(n)
        return generated.mapIndexed { index, node ->
            existing.getOrNull(index) ?: node
        }
    }

    fun irregularCluster(): List<ResonanceNode> = listOf(
        ResonanceNode("n0", 0.18, 0.34, 0.42, "A"),
        ResonanceNode("n1", 0.91, 0.77, 0.95, "B"),
        ResonanceNode("n2", 2.40, 0.51, 0.38, "C"),
        ResonanceNode("n3", 3.05, 0.88, 0.61, "D"),
        ResonanceNode("n4", 4.62, 0.29, 0.84, "E"),
        ResonanceNode("n5", 5.70, 0.63, 0.47, "F"),
    )

    private fun ringFallback(count: Int): List<Pair<Double, Double>> =
        ringNodes(count.coerceAtLeast(GrkLimits.MIN_NODES)).take(count).map {
            GeometryMath.cartesianX(it) to GeometryMath.cartesianY(it)
        }
}
