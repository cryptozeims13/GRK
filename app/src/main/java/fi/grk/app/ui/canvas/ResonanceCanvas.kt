package fi.grk.app.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import fi.grk.app.core.GeometricStructure
import fi.grk.app.core.GeometryKind
import fi.grk.app.core.GeometryMath
import fi.grk.app.core.ResonanceNode
import fi.grk.app.ui.theme.GrkGold
import fi.grk.app.ui.theme.GrkTeal
import kotlin.math.hypot
import kotlin.math.min

private val OverlayPalette = listOf(
    Color(0xFF4FD2C8),
    Color(0xFFE0B15A),
    Color(0xFF8AB4FF),
    Color(0xFFFF8A80),
)

@Composable
fun ResonanceCanvas(
    structure: GeometricStructure,
    modifier: Modifier = Modifier,
    score: Double? = null,
    interactive: Boolean = false,
    selectedNodeId: String? = null,
    onNodeMoved: ((nodeId: String, angleRad: Double, radius: Double) -> Unit)? = null,
    onNodeSelected: ((String) -> Unit)? = null,
) {
    ResonanceOverlayCanvas(
        structures = listOf(structure),
        scores = listOf(score),
        modifier = modifier,
        interactive = interactive,
        selectedNodeId = selectedNodeId,
        onNodeMoved = onNodeMoved,
        onNodeSelected = onNodeSelected,
    )
}

@Composable
fun ResonanceOverlayCanvas(
    structures: List<GeometricStructure>,
    modifier: Modifier = Modifier,
    scores: List<Double?> = emptyList(),
    interactive: Boolean = false,
    selectedNodeId: String? = null,
    onNodeMoved: ((nodeId: String, angleRad: Double, radius: Double) -> Unit)? = null,
    onNodeSelected: ((String) -> Unit)? = null,
) {
    var activeNodeId by remember { mutableStateOf<String?>(null) }
    val primary = structures.firstOrNull()

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .then(
                if (interactive && primary != null && onNodeMoved != null) {
                    Modifier.pointerInput(primary.id, primary.nodes) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val hit = hitNode(primary.nodes, offset, size.width.toFloat(), size.height.toFloat())
                                activeNodeId = hit?.id
                                hit?.id?.let { onNodeSelected?.invoke(it) }
                            },
                            onDragEnd = { activeNodeId = null },
                            onDragCancel = { activeNodeId = null },
                            onDrag = { change, _ ->
                                val nodeId = activeNodeId ?: return@detectDragGestures
                                change.consume()
                                val polar = toPolar(change.position, size.width.toFloat(), size.height.toFloat())
                                onNodeMoved(nodeId, polar.first, polar.second)
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val radius = min(size.width, size.height) * 0.42f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = Color(0xFF0A1620), radius = radius * 1.12f, center = center)
        listOf(0.25f, 0.50f, 0.75f, 1.00f).forEach { ring ->
            drawCircle(
                color = Color(0xFF2A4150),
                radius = radius * ring,
                center = center,
                style = Stroke(width = 2f),
            )
        }
        drawLine(
            color = Color(0xFF2A4150),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 2f,
        )
        drawLine(
            color = Color(0xFF2A4150),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 2f,
        )

        structures.forEachIndexed { index, structure ->
            val color = OverlayPalette[index % OverlayPalette.size]
            val scoreValue = scores.getOrNull(index)
            drawStructure(
                structure = structure,
                center = center,
                radius = radius,
                color = color,
                selectedNodeId = if (index == 0) selectedNodeId else null,
                showPolygon = structure.geometryKind != GeometryKind.CUSTOM || structures.size == 1,
                chordAlpha = if (scoreValue == null) 0.35f else (0.20f + 0.55f * (scoreValue / 100.0).toFloat()),
            )
        }

        val phaseScore = scores.firstOrNull()
        if (phaseScore != null && structures.size == 1) {
            drawCircle(
                color = GrkGold.copy(alpha = 0.90f),
                radius = 8f + 10f * (phaseScore / 100.0).toFloat(),
                center = center,
            )
        } else {
            drawCircle(color = GrkTeal, radius = 6f, center = center)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStructure(
    structure: GeometricStructure,
    center: Offset,
    radius: Float,
    color: Color,
    selectedNodeId: String?,
    showPolygon: Boolean,
    chordAlpha: Float,
) {
    val points = structure.nodes.map { node -> nodeOffset(node, center, radius) }
    if (points.size >= 2) {
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val weight = ((structure.nodes[i].weight + structure.nodes[j].weight) / 2.0).toFloat()
                drawLine(
                    color = color.copy(alpha = chordAlpha * weight.coerceIn(0.15f, 1f)),
                    start = points[i],
                    end = points[j],
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    if (showPolygon && points.size >= 3 && structure.geometryKind != GeometryKind.SPIRAL) {
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(path = path, color = color.copy(alpha = 0.85f), style = Stroke(width = 3.5f))
    } else if (structure.geometryKind == GeometryKind.SPIRAL && points.size >= 2) {
        val ordered = structure.nodes
            .mapIndexed { index, node -> index to node }
            .sortedBy { it.second.radius }
        val path = Path().apply {
            val first = nodeOffset(ordered.first().second, center, radius)
            moveTo(first.x, first.y)
            ordered.drop(1).forEach { (_, node) ->
                val point = nodeOffset(node, center, radius)
                lineTo(point.x, point.y)
            }
        }
        drawPath(path = path, color = color.copy(alpha = 0.90f), style = Stroke(width = 3.5f))
    }

    structure.nodes.forEachIndexed { index, node ->
        val point = points[index]
        val nodeRadius = 8f + 10f * node.weight.toFloat()
        val selected = node.id == selectedNodeId
        drawCircle(
            color = color.copy(alpha = 0.22f),
            radius = nodeRadius * 1.8f,
            center = point,
        )
        drawCircle(color = color, radius = nodeRadius, center = point)
        if (selected) {
            drawCircle(
                color = Color.White,
                radius = nodeRadius + 5f,
                center = point,
                style = Stroke(width = 3f),
            )
        }
    }
}

private fun nodeOffset(node: ResonanceNode, center: Offset, radius: Float): Offset {
    val x = center.x + (GeometryMath.cartesianX(node) * radius).toFloat()
    val y = center.y + (GeometryMath.cartesianY(node) * radius).toFloat()
    return Offset(x, y)
}

private fun hitNode(
    nodes: List<ResonanceNode>,
    offset: Offset,
    width: Float,
    height: Float,
): ResonanceNode? {
    val radius = min(width, height) * 0.42f
    val center = Offset(width / 2f, height / 2f)
    return nodes.minByOrNull { node ->
        val point = nodeOffset(node, center, radius)
        hypot(offset.x - point.x, offset.y - point.y)
    }?.takeIf { node ->
        val point = nodeOffset(node, center, radius)
        hypot(offset.x - point.x, offset.y - point.y) <= 48f
    }
}

private fun toPolar(offset: Offset, width: Float, height: Float): Pair<Double, Double> {
    val radius = min(width, height) * 0.42f
    val centerX = width / 2f
    val centerY = height / 2f
    val x = ((offset.x - centerX) / radius).toDouble()
    val y = ((offset.y - centerY) / radius).toDouble()
    return GeometryMath.polarAngle(x, y) to GeometryMath.polarRadius(x, y)
}
