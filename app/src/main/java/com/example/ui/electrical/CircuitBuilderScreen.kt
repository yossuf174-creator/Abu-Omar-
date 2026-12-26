package com.example.ui.electrical

import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

private suspend fun playContinuityBeep() {
    var tone: ToneGenerator? = null
    try {
        tone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
        delay(220)
    } catch (_: Throwable) {
        // Ignore on headless/muted devices
    } finally {
        try {
            tone?.release()
        } catch (_: Throwable) {
        }
    }
}

private fun toolModeIcon(mode: CircuitToolMode): ImageVector = when (mode) {
    CircuitToolMode.SELECT -> Icons.Default.PanTool
    CircuitToolMode.WIRE -> Icons.Default.Cable
    CircuitToolMode.PROBE -> Icons.Default.Sensors
    CircuitToolMode.DELETE -> Icons.Default.DeleteOutline
}

private fun componentIcon(type: CircuitComponentType): ImageVector = when (type) {
    CircuitComponentType.BATTERY -> Icons.Default.ElectricBolt
    CircuitComponentType.SWITCH -> Icons.Default.ToggleOn
    CircuitComponentType.BULB -> Icons.Default.Lightbulb
    CircuitComponentType.RESISTOR -> Icons.Default.Cable
    CircuitComponentType.BUZZER -> Icons.Default.VolumeUp
    CircuitComponentType.FUSE -> Icons.Default.PowerSettingsNew
}

@Composable
fun CircuitBuilderScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val terminalHitPx = with(density) { 28.dp.toPx() }
    val nodeHitPx = with(density) { 38.dp.toPx() }
    val wireHitPx = with(density) { 18.dp.toPx() }

    val initialTemplate = remember { createCircuitTemplate(CircuitTemplate.SIMPLE_LAMP) }
    val nodes = remember { mutableStateListOf<CircuitNode>().apply { addAll(initialTemplate.first) } }
    val wires = remember { mutableStateListOf<CircuitWire>().apply { addAll(initialTemplate.second) } }

    var nextNodeSeq by remember { mutableIntStateOf(10) }
    var nextWireSeq by remember { mutableIntStateOf(10) }
    var activeTemplate by remember { mutableStateOf(CircuitTemplate.SIMPLE_LAMP) }
    var toolMode by remember { mutableStateOf(CircuitToolMode.SELECT) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var pendingWireStart by remember { mutableStateOf<CircuitTerminal?>(null) }

    // Multimeter continuity probes
    var probeRed by remember { mutableStateOf<CircuitTerminal?>(null) }
    var probeBlack by remember { mutableStateOf<CircuitTerminal?>(null) }
    var beepEnabled by remember { mutableStateOf(true) }

    var canvasSizePx by remember { mutableStateOf(Size.Zero) }
    var dragNodeId by remember { mutableStateOf<String?>(null) }

    // Compute live circuit & continuity probe states
    val analysis = remember(nodes.toList(), wires.toList()) {
        analyzeCircuit(nodes, wires)
    }
    val probeResult = remember(nodes.toList(), wires.toList(), probeRed, probeBlack, toolMode) {
        if (toolMode == CircuitToolMode.PROBE) {
            runContinuityProbeTest(nodes, wires, probeRed, probeBlack)
        } else {
            null
        }
    }

    // Auto-trip intact fuses if a short circuit passes through them!
    LaunchedEffect(analysis.status, analysis.shortedNodeIds) {
        if (analysis.status == CircuitStatus.SHORT_CIRCUIT) {
            val fuseInShort = nodes.indexOfFirst {
                it.id in analysis.shortedNodeIds && it.type == CircuitComponentType.FUSE && !it.isBlown
            }
            if (fuseInShort >= 0) {
                delay(420)
                val target = nodes[fuseInShort]
                if (!target.isBlown) {
                    nodes[fuseInShort] = target.copy(isBlown = true)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    Toast.makeText(context, R.string.cb_fuse_blown_toast, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Play continuity beep + haptic when multimeter probes confirm continuity
    LaunchedEffect(probeResult?.status, probeRed, probeBlack) {
        if (toolMode == CircuitToolMode.PROBE &&
            probeRed != null &&
            probeBlack != null &&
            probeResult?.status == ProbeContinuityStatus.CONTINUOUS_DIRECT
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (beepEnabled) {
                playContinuityBeep()
            }
        }
    }

    // Continuous smooth flow animation for energized & shorted wires
    val infiniteTransition = rememberInfiniteTransition(label = "circuit_flow")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "circuit_flow_phase"
    )

    val loadTemplate: (CircuitTemplate) -> Unit = { template ->
        val (newNodes, newWires) = createCircuitTemplate(template)
        nodes.clear()
        nodes.addAll(newNodes)
        wires.clear()
        wires.addAll(newWires)
        activeTemplate = template
        selectedNodeId = null
        pendingWireStart = null
        probeRed = null
        probeBlack = null
    }

    val addComponent: (CircuitComponentType) -> Unit = { type ->
        val id = "${type.name.lowercase()}_${nextNodeSeq++}"
        val slot = (nodes.size) % 5
        val gx = (2 + slot * 2).coerceIn(1, 9)
        val gy = if (nodes.size % 2 == 0) 3 else 2
        val shortName = when (type) {
            CircuitComponentType.BATTERY -> "9V"
            CircuitComponentType.SWITCH -> "S$nextNodeSeq"
            CircuitComponentType.BULB -> "L$nextNodeSeq"
            CircuitComponentType.RESISTOR -> "100Ω"
            CircuitComponentType.BUZZER -> "BZ"
            CircuitComponentType.FUSE -> "F$nextNodeSeq"
        }
        nodes.add(
            CircuitNode(
                id = id,
                type = type,
                gridX = gx,
                gridY = gy,
                label = shortName,
                isClosed = false
            )
        )
        selectedNodeId = id
        toolMode = CircuitToolMode.SELECT
        Toast.makeText(context, context.getString(R.string.cb_added_toast, type.labelAr), Toast.LENGTH_SHORT).show()
    }

    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId }

    val statusColor = when (analysis.status) {
        CircuitStatus.CLOSED_OK -> SafetyGreen
        CircuitStatus.SHORT_CIRCUIT, CircuitStatus.FUSE_BLOWN -> MaterialTheme.colorScheme.error
        CircuitStatus.OPEN, CircuitStatus.NO_BATTERY -> SafetyOrange
        CircuitStatus.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Read latest state inside pointerInput without resetting gesture detectors
    val currentToolMode by rememberUpdatedState(toolMode)
    val currentNodesList by rememberUpdatedState(nodes.toList())
    val currentWiresList by rememberUpdatedState(wires.toList())
    val currentPendingWire by rememberUpdatedState(pendingWireStart)
    val currentProbeRed by rememberUpdatedState(probeRed)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 720.dp)
            .testTag("circuit_builder_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cb_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.cb_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Live Status & Current Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = statusColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("circuit_status_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (analysis.status) {
                        CircuitStatus.CLOSED_OK -> Icons.Default.CheckCircle
                        CircuitStatus.SHORT_CIRCUIT, CircuitStatus.FUSE_BLOWN -> Icons.Default.Warning
                        else -> Icons.Default.ElectricBolt
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = analysis.statusTitleAr,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor
                    )
                    Text(
                        text = analysis.statusMessageAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (analysis.status == CircuitStatus.CLOSED_OK) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusColor.copy(alpha = 0.2f)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatCircuitCurrent(analysis.activeCurrentAmps),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Tool Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CircuitToolMode.entries.forEach { mode ->
                val selected = toolMode == mode
                val activeBg = when (mode) {
                    CircuitToolMode.PROBE -> SafetyGreen
                    CircuitToolMode.DELETE -> MaterialTheme.colorScheme.error
                    CircuitToolMode.WIRE -> ElectricBlue
                    CircuitToolMode.SELECT -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) activeBg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clickable {
                            toolMode = mode
                            pendingWireStart = null
                            if (mode != CircuitToolMode.PROBE) {
                                probeRed = null
                                probeBlack = null
                            }
                        }
                        .testTag("cb_mode_${mode.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = toolModeIcon(mode),
                            contentDescription = mode.labelAr,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mode.labelAr,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Multimeter Continuity Readout (visible in PROBE mode)
        AnimatedVisibility(
            visible = toolMode == CircuitToolMode.PROBE && probeResult != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            probeResult?.let { pr ->
                val pColor = when (pr.status) {
                    ProbeContinuityStatus.CONTINUOUS_DIRECT -> SafetyGreen
                    ProbeContinuityStatus.CONTINUOUS_WITH_LOAD -> ElectricAmber
                    ProbeContinuityStatus.OPEN_CIRCUIT -> MaterialTheme.colorScheme.error
                    ProbeContinuityStatus.INCOMPLETE -> ElectricBlue
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.5.dp, pColor.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continuity_probe_panel")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0E1B18),
                            border = BorderStroke(1.dp, pColor.copy(alpha = 0.5f))
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = pr.readoutText,
                                    color = if (pr.status == ProbeContinuityStatus.OPEN_CIRCUIT) {
                                        Color(0xFFFF8A80)
                                    } else {
                                        Color(0xFF69F0AE)
                                    },
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .widthIn(min = 78.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pr.headlineAr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = pColor
                            )
                            Text(
                                text = pr.detailAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { beepEnabled = !beepEnabled },
                            modifier = Modifier.testTag("cb_beep_toggle")
                        ) {
                            Icon(
                                imageVector = if (beepEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = stringResource(R.string.cb_beep_toggle),
                                tint = if (beepEnabled) SafetyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Mode Helper Hint
        val hintText = when (toolMode) {
            CircuitToolMode.SELECT -> stringResource(R.string.cb_hint_select)
            CircuitToolMode.WIRE -> if (pendingWireStart == null) {
                stringResource(R.string.cb_hint_wire_start)
            } else {
                stringResource(R.string.cb_hint_wire_end)
            }
            CircuitToolMode.PROBE -> stringResource(R.string.cb_hint_probe)
            CircuitToolMode.DELETE -> stringResource(R.string.cb_hint_delete)
        }
        Text(
            text = hintText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // 5. Interactive Dot-Grid Drafting Canvas
        val gridBg = MaterialTheme.colorScheme.surfaceContainerLowest
        val gridDotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        val inkColor = MaterialTheme.colorScheme.onSurface
        val primaryColor = MaterialTheme.colorScheme.primary
        val nodeSurfaceColor = MaterialTheme.colorScheme.surface

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = gridBg,
            border = BorderStroke(
                width = 1.5.dp,
                color = when (toolMode) {
                    CircuitToolMode.WIRE -> ElectricBlue.copy(alpha = 0.65f)
                    CircuitToolMode.PROBE -> SafetyGreen.copy(alpha = 0.65f)
                    CircuitToolMode.DELETE -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                    CircuitToolMode.SELECT -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                }
            ),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.42f)
                .clip(RoundedCornerShape(20.dp))
                .testTag("circuit_canvas")
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { sz ->
                            canvasSizePx = Size(sz.width.toFloat(), sz.height.toFloat())
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { tapOffset ->
                                val sz = Size(size.width.toFloat(), size.height.toFloat())
                                val mode = currentToolMode
                                val snapshotNodes = currentNodesList
                                val snapshotWires = currentWiresList

                                fun findHitTerminal(): CircuitTerminal? {
                                    var best: CircuitTerminal? = null
                                    var bestDist = terminalHitPx
                                    for (n in snapshotNodes) {
                                        for (tIdx in 0..1) {
                                            val pos = terminalOffset(n, tIdx, sz)
                                            val d = hypot(tapOffset.x - pos.x, tapOffset.y - pos.y)
                                            if (d < bestDist) {
                                                bestDist = d
                                                best = CircuitTerminal(n.id, tIdx)
                                            }
                                        }
                                    }
                                    return best
                                }

                                fun findHitNode(): CircuitNode? {
                                    var best: CircuitNode? = null
                                    var bestDist = nodeHitPx
                                    for (n in snapshotNodes) {
                                        val c = nodeCenterOffset(n, sz)
                                        val d = hypot(tapOffset.x - c.x, tapOffset.y - c.y)
                                        if (d < bestDist) {
                                            bestDist = d
                                            best = n
                                        }
                                    }
                                    return best
                                }

                                fun findHitWire(): CircuitWire? {
                                    val nodesById = snapshotNodes.associateBy { it.id }
                                    var best: CircuitWire? = null
                                    var bestDist = wireHitPx
                                    for (w in snapshotWires) {
                                        val nA = nodesById[w.from.nodeId] ?: continue
                                        val nB = nodesById[w.to.nodeId] ?: continue
                                        val pA = terminalOffset(nA, w.from.index, sz)
                                        val pB = terminalOffset(nB, w.to.index, sz)
                                        val midX = (pA.x + pB.x) * 0.5f
                                        val d = minOf(
                                            distanceToSegment(tapOffset, pA, Offset(midX, pA.y)),
                                            distanceToSegment(tapOffset, Offset(midX, pA.y), Offset(midX, pB.y)),
                                            distanceToSegment(tapOffset, Offset(midX, pB.y), pB)
                                        )
                                        if (d < bestDist) {
                                            bestDist = d
                                            best = w
                                        }
                                    }
                                    return best
                                }

                                when (mode) {
                                    CircuitToolMode.SELECT -> {
                                        val hit = findHitNode()
                                        selectedNodeId = hit?.id
                                        if (hit != null) {
                                            val idx = nodes.indexOfFirst { it.id == hit.id }
                                            if (idx >= 0) {
                                                if (hit.type == CircuitComponentType.SWITCH) {
                                                    nodes[idx] = hit.copy(isClosed = !hit.isClosed)
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else if (hit.type == CircuitComponentType.FUSE && hit.isBlown) {
                                                    nodes[idx] = hit.copy(isBlown = false)
                                                    Toast.makeText(context, R.string.cb_fuse_replaced_toast, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }

                                    CircuitToolMode.WIRE -> {
                                        val hitTerm = findHitTerminal()
                                        if (hitTerm != null) {
                                            val start = currentPendingWire
                                            if (start == null) {
                                                pendingWireStart = hitTerm
                                            } else if (start == hitTerm) {
                                                pendingWireStart = null
                                            } else {
                                                val exists = wires.any {
                                                    (it.from == start && it.to == hitTerm) ||
                                                        (it.from == hitTerm && it.to == start)
                                                }
                                                if (!exists) {
                                                    wires.add(
                                                        CircuitWire(
                                                            id = "wire_${nextWireSeq++}",
                                                            from = start,
                                                            to = hitTerm
                                                        )
                                                    )
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                pendingWireStart = null
                                            }
                                        } else {
                                            pendingWireStart = null
                                        }
                                    }

                                    CircuitToolMode.PROBE -> {
                                        val hitTerm = findHitTerminal()
                                        if (hitTerm != null) {
                                            when {
                                                currentProbeRed == null -> probeRed = hitTerm
                                                probeBlack == null -> probeBlack = hitTerm
                                                else -> {
                                                    probeRed = hitTerm
                                                    probeBlack = null
                                                }
                                            }
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }

                                    CircuitToolMode.DELETE -> {
                                        val hitNode = findHitNode()
                                        if (hitNode != null) {
                                            nodes.removeAll { it.id == hitNode.id }
                                            wires.removeAll { it.from.nodeId == hitNode.id || it.to.nodeId == hitNode.id }
                                            if (selectedNodeId == hitNode.id) selectedNodeId = null
                                        } else {
                                            val hitWire = findHitWire()
                                            if (hitWire != null) {
                                                wires.removeAll { it.id == hitWire.id }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    if (currentToolMode != CircuitToolMode.SELECT) return@detectDragGestures
                                    val sz = Size(size.width.toFloat(), size.height.toFloat())
                                    val hit = currentNodesList.minByOrNull {
                                        val c = nodeCenterOffset(it, sz)
                                        hypot(startOffset.x - c.x, startOffset.y - c.y)
                                    }
                                    if (hit != null) {
                                        val c = nodeCenterOffset(hit, sz)
                                        if (hypot(startOffset.x - c.x, startOffset.y - c.y) < nodeHitPx) {
                                            dragNodeId = hit.id
                                            selectedNodeId = hit.id
                                        }
                                    }
                                },
                                onDragEnd = { dragNodeId = null },
                                onDragCancel = { dragNodeId = null },
                                onDrag = { change, _ ->
                                    val targetId = dragNodeId ?: return@detectDragGestures
                                    if (currentToolMode != CircuitToolMode.SELECT) return@detectDragGestures
                                    change.consume()
                                    val sz = Size(size.width.toFloat(), size.height.toFloat())
                                    val cellW = sz.width / CIRCUIT_GRID_COLS.toFloat()
                                    val cellH = sz.height / CIRCUIT_GRID_ROWS.toFloat()
                                    val (gx, gy) = clampGridCoords(
                                        (change.position.x / cellW).roundToInt(),
                                        (change.position.y / cellH).roundToInt()
                                    )
                                    val idx = nodes.indexOfFirst { it.id == targetId }
                                    if (idx >= 0) {
                                        val existing = nodes[idx]
                                        if (existing.gridX != gx || existing.gridY != gy) {
                                            nodes[idx] = existing.copy(gridX = gx, gridY = gy)
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val cellW = size.width / CIRCUIT_GRID_COLS.toFloat()
                    val cellH = size.height / CIRCUIT_GRID_ROWS.toFloat()

                    // Dot grid background
                    for (cx in 1 until CIRCUIT_GRID_COLS) {
                        for (cy in 1 until CIRCUIT_GRID_ROWS) {
                            drawCircle(
                                color = gridDotColor,
                                radius = 2.6f,
                                center = Offset(cx * cellW, cy * cellH)
                            )
                        }
                    }

                    val nodesById = nodes.associateBy { it.id }

                    // Wires layer
                    wires.forEach { wire ->
                        val nA = nodesById[wire.from.nodeId] ?: return@forEach
                        val nB = nodesById[wire.to.nodeId] ?: return@forEach
                        val pA = terminalOffset(nA, wire.from.index, size)
                        val pB = terminalOffset(nB, wire.to.index, size)
                        val isShorted = wire.id in analysis.shortedWireIds
                        val isEnergized = wire.id in analysis.energizedWireIds
                        val isTraced = probeResult?.tracedWireIds?.contains(wire.id) == true

                        val wireColor = when {
                            isShorted -> Color(0xFFFF1744)
                            isTraced -> Color(0xFF00C853)
                            isEnergized -> Color(0xFFFFA000)
                            else -> Color(0xFF546E7A)
                        }
                        drawCircuitWire(
                            start = pA,
                            end = pB,
                            color = wireColor,
                            strokeWidth = if (isShorted || isTraced || isEnergized) 7.5f else 6f,
                            isEnergized = isEnergized,
                            isShorted = isShorted,
                            isTracedByProbe = isTraced,
                            flowPhase = flowPhase
                        )
                    }

                    // Components layer
                    nodes.forEach { node ->
                        drawCircuitNode(
                            node = node,
                            isSelected = node.id == selectedNodeId,
                            isEnergized = node.id in analysis.energizedNodeIds,
                            isShorted = node.id in analysis.shortedNodeIds,
                            isTracedByProbe = probeResult?.tracedNodeIds?.contains(node.id) == true,
                            surfaceColor = nodeSurfaceColor,
                            inkColor = inkColor,
                            primaryColor = primaryColor,
                            flowPhase = flowPhase
                        )
                    }

                    // Terminal pins & probes layer
                    val highlightPins = toolMode == CircuitToolMode.WIRE || toolMode == CircuitToolMode.PROBE
                    nodes.forEach { node ->
                        for (tIdx in 0..1) {
                            val term = CircuitTerminal(node.id, tIdx)
                            val pos = terminalOffset(node, tIdx, size)
                            drawTerminalPin(
                                pos = pos,
                                isPendingWireStart = pendingWireStart == term,
                                isProbeRed = probeRed == term,
                                isProbeBlack = probeBlack == term,
                                interactiveHighlight = highlightPins,
                                surfaceColor = nodeSurfaceColor,
                                inkColor = inkColor
                            )
                        }
                    }
                }
            }
        }

        // 6. Selected Component Quick Actions
        AnimatedVisibility(
            visible = selectedNode != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            selectedNode?.let { node ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = node.type.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (node.type == CircuitComponentType.SWITCH) {
                            OutlinedButton(
                                onClick = {
                                    val idx = nodes.indexOfFirst { it.id == node.id }
                                    if (idx >= 0) nodes[idx] = node.copy(isClosed = !node.isClosed)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(if (node.isClosed) "فتح" else "إغلاق", fontSize = 12.sp)
                            }
                        }
                        if (node.type == CircuitComponentType.FUSE && node.isBlown) {
                            Button(
                                onClick = {
                                    val idx = nodes.indexOfFirst { it.id == node.id }
                                    if (idx >= 0) nodes[idx] = node.copy(isBlown = false)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("استبدال", fontSize = 12.sp)
                            }
                        }
                        IconButton(
                            onClick = {
                                val idx = nodes.indexOfFirst { it.id == node.id }
                                if (idx >= 0) nodes[idx] = node.copy(rotationSteps = (node.rotationSteps + 1) % 4)
                            },
                            modifier = Modifier.testTag("cb_rotate_button")
                        ) {
                            Icon(
                                Icons.Default.RotateRight,
                                contentDescription = stringResource(R.string.cb_rotate_action)
                            )
                        }
                        IconButton(
                            onClick = {
                                nodes.removeAll { it.id == node.id }
                                wires.removeAll { it.from.nodeId == node.id || it.to.nodeId == node.id }
                                selectedNodeId = null
                            },
                            modifier = Modifier.testTag("cb_delete_selected_button")
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.cb_delete_action),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // 7. Add Component Palette
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.cb_palette_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(CircuitComponentType.entries) { type ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { addComponent(type) }
                            .testTag("cb_add_${type.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = componentIcon(type),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "+ ${type.shortLabelAr}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 8. Starter Templates Strip
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.cb_templates_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { loadTemplate(CircuitTemplate.EMPTY) }
                        .testTag("cb_clear_canvas_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.cb_clear_button),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CircuitTemplate.entries.filter { it != CircuitTemplate.EMPTY }) { template ->
                    val selected = activeTemplate == template
                    FilterChip(
                        selected = selected,
                        onClick = { loadTemplate(template) },
                        label = {
                            Text(
                                text = template.labelAr,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cb_template_${template.name.lowercase()}")
                    )
                }
            }
        }
    }
}
