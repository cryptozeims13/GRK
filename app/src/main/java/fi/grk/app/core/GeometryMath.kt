package fi.grk.app.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

internal object GeometryMath {
    const val TWO_PI = PI * 2.0

    fun normalizeAngle(angleRad: Double): Double {
        var angle = angleRad % TWO_PI
        if (angle < 0.0) angle += TWO_PI
        return angle
    }

    fun angularDistance(a: Double, b: Double): Double {
        val delta = abs(normalizeAngle(a) - normalizeAngle(b))
        return minOf(delta, TWO_PI - delta)
    }

    fun cartesianX(node: ResonanceNode): Double = node.radius * cos(node.angleRad)

    fun cartesianY(node: ResonanceNode): Double = node.radius * sin(node.angleRad)

    fun polarAngle(x: Double, y: Double): Double = normalizeAngle(atan2(y, x))

    fun polarRadius(x: Double, y: Double): Double = hypot(x, y).coerceIn(0.0, 1.0)

    fun mean(values: List<Double>): Double =
        if (values.isEmpty()) 0.0 else values.sum() / values.size

    fun populationStd(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val average = mean(values)
        val variance = values.sumOf { val d = it - average; d * d } / values.size
        return sqrt(variance)
    }

    fun balance(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val average = mean(values)
        if (average == 0.0) {
            return if (values.all { it == 0.0 }) 1.0 else 0.0
        }
        return (1.0 - populationStd(values) / average).coerceIn(0.0, 1.0)
    }

    fun nodeLabel(index: Int): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        return if (index < alphabet.length) {
            alphabet[index].toString()
        } else {
            "N${index + 1}"
        }
    }
}
