package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lecture
import com.example.data.MindMapNode
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MindMapBranchColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PositionedNode(
    val node: MindMapNode,
    val center: Offset,
    val width: Float,
    val height: Float,
    val depth: Int,
    val color: Color
) {
    val rect: Rect
        get() = Rect(
            left = center.x - width / 2f,
            top = center.y - height / 2f,
            right = center.x + width / 2f,
            bottom = center.y + height / 2f
        )
}

@Composable
fun StudioMindMapTab(
    lecture: Lecture
) {
    val nodes = remember(lecture.mindMapNodes, lecture.title) {
        if (lecture.mindMapNodes.isNotEmpty()) {
            lecture.mindMapNodes
        } else {
            listOf(
                MindMapNode(
                    nodeId = "root",
                    parentId = "",
                    label = lecture.title.take(36),
                    detail = lecture.summary,
                    branchIndex = 0L
                )
            )
        }
    }

    var scale by remember { mutableFloatStateOf(0.88f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedNode by remember { mutableStateOf<MindMapNode?>(null) }
    var canvasCenter by remember { mutableStateOf(Offset.Zero) }

    val positionedNodes = remember(nodes) { computeRadialMindMapLayout(nodes) }
    val nodeById = remember(positionedNodes) { positionedNodes.associateBy { it.node.nodeId } }
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateAbyss)
            .testTag("mind_map_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.45f, 2.2f)
                        panOffset += pan
                    }
                }
                .pointerInput(positionedNodes, scale, panOffset, canvasCenter) {
                    detectTapGestures { tapPos ->
                        val worldPoint = Offset(
                            x = (tapPos.x - canvasCenter.x - panOffset.x) / scale,
                            y = (tapPos.y - canvasCenter.y - panOffset.y) / scale
                        )
                        val hit = positionedNodes.lastOrNull { it.rect.inflate(14f).contains(worldPoint) }
                        selectedNode = hit?.node
                    }
                }
        ) {
            canvasCenter = Offset(size.width / 2f, size.height / 2f)

            // Subtle dot grid background
            val gridStep = 48f * scale
            if (gridStep > 16f) {
                val startX = (panOffset.x % gridStep + gridStep) % gridStep
                val startY = (panOffset.y % gridStep + gridStep) % gridStep
                var gx = startX
                while (gx < size.width) {
                    var gy = startY
                    while (gy < size.height) {
                        drawCircle(
                            color = Color(0xFF1F2B47),
                            radius = 1.6f,
                            center = Offset(gx, gy)
                        )
                        gy += gridStep
                    }
                    gx += gridStep
                }
            }

            fun toScreen(world: Offset): Offset = Offset(
                x = canvasCenter.x + panOffset.x + world.x * scale,
                y = canvasCenter.y + panOffset.y + world.y * scale
            )

            // Draw smooth cubic bezier connectors first
            positionedNodes.forEach { child ->
                val parent = nodeById[child.node.parentId] ?: return@forEach
                val pStart = toScreen(parent.center)
                val pEnd = toScreen(child.center)
                val midX = (pStart.x + pEnd.x) / 2f
                val path = Path().apply {
                    moveTo(pStart.x, pStart.y)
                    cubicTo(midX, pStart.y, midX, pEnd.y, pEnd.x, pEnd.y)
                }
                drawPath(
                    path = path,
                    color = child.color.copy(alpha = if (child.depth == 1) 0.72f else 0.45f),
                    style = Stroke(width = (if (child.depth == 1) 4.5f else 2.8f) * scale)
                )
            }

            // Draw nodes
            positionedNodes.forEach { pNode ->
                val screenCenter = toScreen(pNode.center)
                val w = pNode.width * scale
                val h = pNode.height * scale
                val topLeft = Offset(screenCenter.x - w / 2f, screenCenter.y - h / 2f)
                val corner = CornerRadius(18f * scale, 18f * scale)
                val isSelected = selectedNode?.nodeId == pNode.node.nodeId

                val fillColor = when (pNode.depth) {
                    0 -> ElectricIndigo
                    1 -> SlateSurface
                    else -> Color(0xFF11192C)
                }

                // Glow halo when selected or root
                if (isSelected || pNode.depth == 0) {
                    drawRoundRect(
                        color = pNode.color.copy(alpha = if (isSelected) 0.35f else 0.22f),
                        topLeft = Offset(topLeft.x - 6f * scale, topLeft.y - 6f * scale),
                        size = Size(w + 12f * scale, h + 12f * scale),
                        cornerRadius = CornerRadius(22f * scale, 22f * scale)
                    )
                }

                drawRoundRect(
                    color = fillColor,
                    topLeft = topLeft,
                    size = Size(w, h),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = if (isSelected) Color.White else pNode.color,
                    topLeft = topLeft,
                    size = Size(w, h),
                    cornerRadius = corner,
                    style = Stroke(width = (if (isSelected) 3.5f else 2f) * scale)
                )

                val fontSizeSp = (when (pNode.depth) {
                    0 -> 14f
                    1 -> 12.5f
                    else -> 11f
                } * scale).coerceIn(7f, 22f)

                val style = TextStyle(
                    fontFamily = if (pNode.depth <= 1) SpaceGroteskFontFamily else PlusJakartaSansFontFamily,
                    fontWeight = if (pNode.depth <= 1) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = fontSizeSp.sp,
                    color = ChalkWhite
                )

                val padX = (14f * scale).toInt().coerceAtLeast(4)
                val maxTextW = (w - padX * 2).toInt().coerceAtLeast(16)
                val maxTextH = (h - 8f * scale).toInt().coerceAtLeast(12)

                val layoutResult = textMeasurer.measure(
                    text = pNode.node.label,
                    style = style,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = maxTextW, maxHeight = maxTextH)
                )

                drawText(
                    textLayoutResult = layoutResult,
                    topLeft = Offset(
                        x = screenCenter.x - layoutResult.size.width / 2f,
                        y = screenCenter.y - layoutResult.size.height / 2f
                    )
                )
            }
        }

        // Top-left interactive hint badge
        Surface(
            shape = CircleShape,
            color = SlateSurface.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hub,
                    contentDescription = null,
                    tint = LuminousCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pinch, drag & tap nodes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Zoom & Reset Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapControlButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom in",
                onClick = { scale = (scale * 1.2f).coerceAtMost(2.2f) }
            )
            MapControlButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom out",
                onClick = { scale = (scale / 1.2f).coerceAtLeast(0.45f) }
            )
            MapControlButton(
                icon = Icons.Rounded.CenterFocusStrong,
                contentDescription = "Reset mind map view",
                onClick = {
                    scale = 0.88f
                    panOffset = Offset.Zero
                }
            )
        }

        // Tapped Node Detail Card
        selectedNode?.let { node ->
            val accent = MindMapBranchColors[(node.branchIndex.toInt().coerceAtLeast(0)) % MindMapBranchColors.size]
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { selectedNode = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss node details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = node.detail.ifBlank { "Tap connected nodes to explore relationships across this lecture." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = SlateSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(44.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = ChalkWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun computeRadialMindMapLayout(nodes: List<MindMapNode>): List<PositionedNode> {
    if (nodes.isEmpty()) return emptyList()

    val root = nodes.firstOrNull { it.parentId.isBlank() || it.nodeId == "root" } ?: nodes.first()
    val childrenMap = nodes.groupBy { it.parentId }
    val result = mutableListOf<PositionedNode>()

    result.add(
        PositionedNode(
            node = root,
            center = Offset.Zero,
            width = 230f,
            height = 76f,
            depth = 0,
            color = ElectricIndigo
        )
    )

    val branches = (childrenMap[root.nodeId].orEmpty()).filterNot { it.nodeId == root.nodeId }
    val branchCount = branches.size.coerceAtLeast(1)
    val branchRadius = 310f

    branches.forEachIndexed { idx, branch ->
        val angle = (2.0 * PI * idx / branchCount) - (PI / 2.0)
        val bColor = MindMapBranchColors[idx % MindMapBranchColors.size]
        val bCenter = Offset(
            x = (cos(angle) * branchRadius).toFloat(),
            y = (sin(angle) * branchRadius).toFloat()
        )
        result.add(
            PositionedNode(
                node = branch,
                center = bCenter,
                width = 196f,
                height = 64f,
                depth = 1,
                color = bColor
            )
        )

        val leaves = childrenMap[branch.nodeId].orEmpty()
        val spread = (PI / 3.4).coerceAtMost(2.0 * PI / (branchCount * 1.15))
        val leafRadius = 240f
        leaves.forEachIndexed { leafIdx, leaf ->
            val offsetAngle = if (leaves.size == 1) 0.0
            else -spread / 2.0 + (spread * leafIdx / (leaves.size - 1))
            val leafAngle = angle + offsetAngle
            val lCenter = Offset(
                x = bCenter.x + (cos(leafAngle) * leafRadius).toFloat(),
                y = bCenter.y + (sin(leafAngle) * leafRadius).toFloat()
            )
            result.add(
                PositionedNode(
                    node = leaf,
                    center = lCenter,
                    width = 176f,
                    height = 56f,
                    depth = 2,
                    color = bColor
                )
            )
        }
    }

    return result
}
