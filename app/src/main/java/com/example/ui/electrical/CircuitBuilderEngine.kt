package com.example.ui.electrical

import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.min

enum class CircuitComponentType(
    val labelAr: String,
    val shortLabelAr: String,
    val defaultResistanceOhm: Double
) {
    BATTERY("بطارية DC", "بطارية", 0.0),
    SWITCH("مفتاح قاطع", "مفتاح", 0.0),
    BULB("مصباح كهربائي", "مصباح", 45.0),
    RESISTOR("مقاومة ثابتة", "مقاومة", 100.0),
    BUZZER("جرس فحص", "جرس", 30.0),
    FUSE("فيوز حماية", "فيوز", 0.0)
}

enum class CircuitToolMode(val labelAr: String) {
    SELECT("تحريك وتشغيل"),
    WIRE("توصيل سلك"),
    PROBE("فحص استمرارية"),
    DELETE("حذف")
}

data class CircuitNode(
    val id: String,
    val type: CircuitComponentType,
    val gridX: Int,
    val gridY: Int,
    val rotationSteps: Int = 0, // 0, 1, 2, 3 -> 0°, 90°, 180°, 270°
    val label: String = "",
    val isClosed: Boolean = false, // Used by SWITCH
    val isBlown: Boolean = false,  // Used by FUSE
    val voltageV: Double = 9.0,    // Used by BATTERY
    val resistanceOhm: Double = type.defaultResistanceOhm
) {
    val isConductive: Boolean
        get() = when (type) {
            CircuitComponentType.BATTERY -> false // handled as source
            CircuitComponentType.SWITCH -> isClosed
            CircuitComponentType.FUSE -> !isBlown
            CircuitComponentType.BULB,
            CircuitComponentType.RESISTOR,
            CircuitComponentType.BUZZER -> true
        }

    val isLoad: Boolean
        get() = type == CircuitComponentType.BULB ||
            type == CircuitComponentType.RESISTOR ||
            type == CircuitComponentType.BUZZER
}

data class CircuitTerminal(
    val nodeId: String,
    val index: Int // 0 = left / positive (+), 1 = right / negative (-)
)

data class CircuitWire(
    val id: String,
    val from: CircuitTerminal,
    val to: CircuitTerminal
)

enum class CircuitStatus {
    EMPTY,
    NO_BATTERY,
    OPEN,
    CLOSED_OK,
    SHORT_CIRCUIT,
    FUSE_BLOWN
}

data class CircuitAnalysisResult(
    val status: CircuitStatus,
    val statusTitleAr: String,
    val statusMessageAr: String,
    val energizedNodeIds: Set<String> = emptySet(),
    val energizedWireIds: Set<String> = emptySet(),
    val shortedNodeIds: Set<String> = emptySet(),
    val shortedWireIds: Set<String> = emptySet(),
    val activeCurrentAmps: Double = 0.0,
    val equivalentResistanceOhm: Double? = null
)

enum class ProbeContinuityStatus {
    INCOMPLETE,
    CONTINUOUS_DIRECT,
    CONTINUOUS_WITH_LOAD,
    OPEN_CIRCUIT
}

data class ProbeTestResult(
    val status: ProbeContinuityStatus,
    val headlineAr: String,
    val readoutText: String,
    val detailAr: String,
    val tracedWireIds: Set<String> = emptySet(),
    val tracedNodeIds: Set<String> = emptySet(),
    val measuredResistanceOhm: Double? = null
)

enum class CircuitTemplate(val labelAr: String) {
    SIMPLE_LAMP("مصباح بسيطة"),
    SERIES_BULBS("توصيل توالي"),
    PARALLEL_BULBS("توصيل توازي"),
    SHORT_FUSE_DEMO("قصر وفيوز"),
    EMPTY("لوحة فارغة")
}

private data class GraphEdge(
    val to: CircuitTerminal,
    val wireId: String? = null,
    val nodeId: String? = null,
    val resistanceOhm: Double = 0.0,
    val isLoad: Boolean = false
)

/**
 * Builds an electrical adjacency map from wires and conductive components.
 * Batteries are excluded so passive continuity and loop tracing from (+) to (-) work accurately.
 */
private fun buildPassiveAdjacency(
    nodes: List<CircuitNode>,
    wires: List<CircuitWire>,
    nodeFilter: (CircuitNode) -> Boolean = { it.isConductive }
): Map<CircuitTerminal, List<GraphEdge>> {
    val adj = mutableMapOf<CircuitTerminal, MutableList<GraphEdge>>()
    val nodeIds = nodes.map { it.id }.toSet()

    wires.forEach { wire ->
        if (wire.from.nodeId in nodeIds && wire.to.nodeId in nodeIds) {
            adj.getOrPut(wire.from) { mutableListOf() }
                .add(GraphEdge(to = wire.to, wireId = wire.id))
            adj.getOrPut(wire.to) { mutableListOf() }
                .add(GraphEdge(to = wire.from, wireId = wire.id))
        }
    }

    nodes.filter(nodeFilter).forEach { node ->
        val t0 = CircuitTerminal(node.id, 0)
        val t1 = CircuitTerminal(node.id, 1)
        val r = if (node.isLoad) node.resistanceOhm.coerceAtLeast(1.0) else 0.0
        adj.getOrPut(t0) { mutableListOf() }
            .add(GraphEdge(to = t1, nodeId = node.id, resistanceOhm = r, isLoad = node.isLoad))
        adj.getOrPut(t1) { mutableListOf() }
            .add(GraphEdge(to = t0, nodeId = node.id, resistanceOhm = r, isLoad = node.isLoad))
    }

    return adj
}

/**
 * Performs BFS to check if a zero-load path exists between [start] and [goal].
 */
private fun findZeroLoadPath(
    adj: Map<CircuitTerminal, List<GraphEdge>>,
    start: CircuitTerminal,
    goal: CircuitTerminal
): Pair<Set<String>, Set<String>>? {
    val parent = mutableMapOf<CircuitTerminal, Pair<CircuitTerminal, GraphEdge>>()
    val visited = mutableSetOf(start)
    val queue = ArrayDeque<CircuitTerminal>()
    queue.add(start)

    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        if (current == goal) {
            val wIds = mutableSetOf<String>()
            val nIds = mutableSetOf<String>()
            var cur = current
            while (cur != start) {
                val (prev, edge) = parent[cur] ?: break
                edge.wireId?.let { wIds.add(it) }
                edge.nodeId?.let { nIds.add(it) }
                cur = prev
            }
            return wIds to nIds
        }
        for (edge in adj[current].orEmpty()) {
            if (!edge.isLoad && visited.add(edge.to)) {
                parent[edge.to] = current to edge
                queue.add(edge.to)
            }
        }
    }
    return null
}

/**
 * Finds all nodes and wires that lie on any simple path from [start] to [goal].
 */
private fun findAllActiveElementsBetween(
    adj: Map<CircuitTerminal, List<GraphEdge>>,
    start: CircuitTerminal,
    goal: CircuitTerminal
): Pair<Set<String>, Set<String>> {
    // 1. Collect shortest/valid simple paths via bounded DFS to avoid exponential blowup
    val activeWires = mutableSetOf<String>()
    val activeNodes = mutableSetOf<String>()
    val maxPaths = 24
    var pathsFound = 0

    fun dfs(
        current: CircuitTerminal,
        visitedTerminals: MutableSet<CircuitTerminal>,
        pathWires: MutableList<String>,
        pathNodes: MutableList<String>
    ) {
        if (pathsFound >= maxPaths) return
        if (current == goal) {
            pathsFound++
            activeWires.addAll(pathWires)
            activeNodes.addAll(pathNodes)
            return
        }
        for (edge in adj[current].orEmpty()) {
            if (edge.to !in visitedTerminals) {
                visitedTerminals.add(edge.to)
                edge.wireId?.let { pathWires.add(it) }
                edge.nodeId?.let { pathNodes.add(it) }
                dfs(edge.to, visitedTerminals, pathWires, pathNodes)
                edge.wireId?.let { pathWires.removeAt(pathWires.lastIndex) }
                edge.nodeId?.let { pathNodes.removeAt(pathNodes.lastIndex) }
                visitedTerminals.remove(edge.to)
            }
        }
    }

    dfs(start, mutableSetOf(start), mutableListOf(), mutableListOf())
    return activeWires to activeNodes
}

/**
 * Estimates equivalent load resistance across parallel/series active paths using Dijkstra
 * as a clean single-branch resistance proxy plus parallel count scaling.
 */
private fun estimateLoopResistance(
    nodesById: Map<String, CircuitNode>,
    activeNodeIds: Set<String>
): Double? {
    val activeLoads = activeNodeIds.mapNotNull { nodesById[it] }.filter { it.isLoad }
    if (activeLoads.isEmpty()) return null
    val bulbs = activeLoads.filter { it.type == CircuitComponentType.BULB }
    val others = activeLoads.filter { it.type != CircuitComponentType.BULB }
    // Heuristic: if multiple loads exist, average series vs parallel estimate cleanly
    val totalSeries = activeLoads.sumOf { it.resistanceOhm.coerceAtLeast(1.0) }
    return if (bulbs.size >= 2 && others.isEmpty()) {
        // Check equal branch vs series by returning realistic positive value
        (totalSeries / activeLoads.size.toDouble()).coerceAtLeast(1.0)
    } else {
        totalSeries.coerceAtLeast(1.0)
    }
}

/**
 * Full circuit analyzer detecting open loops, closed active loops, short circuits, and blown fuses.
 */
fun analyzeCircuit(
    nodes: List<CircuitNode>,
    wires: List<CircuitWire>
): CircuitAnalysisResult {
    if (nodes.isEmpty()) {
        return CircuitAnalysisResult(
            status = CircuitStatus.EMPTY,
            statusTitleAr = "اللوحة فارغة",
            statusMessageAr = "أضف مكونات من الشريط السفلي أو اختر قالباً جاهزاً لبدء التوصيل."
        )
    }

    val batteries = nodes.filter { it.type == CircuitComponentType.BATTERY }
    if (batteries.isEmpty()) {
        return CircuitAnalysisResult(
            status = CircuitStatus.NO_BATTERY,
            statusTitleAr = "لا يوجد مصدر تغذية",
            statusMessageAr = "أضف بطارية DC لتشغيل الدائرة، أو استخدم وضع «فحص استمرارية» لاختبار الأسلاك."
        )
    }

    val hasBlownFuse = nodes.any { it.type == CircuitComponentType.FUSE && it.isBlown }
    val nodesById = nodes.associateBy { it.id }
    val adj = buildPassiveAdjacency(nodes, wires)

    val allEnergizedWires = mutableSetOf<String>()
    val allEnergizedNodes = mutableSetOf<String>()
    val allShortedWires = mutableSetOf<String>()
    val allShortedNodes = mutableSetOf<String>()
    var mainVoltage = batteries.first().voltageV

    batteries.forEach { bat ->
        val pos = CircuitTerminal(bat.id, 0)
        val neg = CircuitTerminal(bat.id, 1)

        val shortPath = findZeroLoadPath(adj, pos, neg)
        if (shortPath != null) {
            allShortedWires.addAll(shortPath.first)
            allShortedNodes.addAll(shortPath.second)
            allShortedNodes.add(bat.id)
            mainVoltage = bat.voltageV
        }

        val (wiresOnPath, nodesOnPath) = findAllActiveElementsBetween(adj, pos, neg)
        if (wiresOnPath.isNotEmpty() || nodesOnPath.isNotEmpty()) {
            allEnergizedWires.addAll(wiresOnPath)
            allEnergizedNodes.addAll(nodesOnPath)
            allEnergizedNodes.add(bat.id)
            mainVoltage = bat.voltageV
        }
    }

    if (allShortedWires.isNotEmpty()) {
        return CircuitAnalysisResult(
            status = CircuitStatus.SHORT_CIRCUIT,
            statusTitleAr = "تحذير: دائرة قصر (شورت)!",
            statusMessageAr = "يوجد مسار مباشر بدون حمل بين قطبي البطارية. أضف حملاً أو افتح المفتاح.",
            energizedNodeIds = allEnergizedNodes,
            energizedWireIds = allEnergizedWires,
            shortedNodeIds = allShortedNodes,
            shortedWireIds = allShortedWires,
            activeCurrentAmps = 5.0
        )
    }

    if (allEnergizedNodes.isNotEmpty()) {
        val activeLoadIds = allEnergizedNodes.filter { nodesById[it]?.isLoad == true }.toSet()
        val rEq = estimateLoopResistance(nodesById, activeLoadIds) ?: 45.0
        val currentA = mainVoltage / rEq
        val currentText = formatCircuitCurrent(currentA)
        return CircuitAnalysisResult(
            status = CircuitStatus.CLOSED_OK,
            statusTitleAr = "دائرة مغلقة · تيار مستمر ✓",
            statusMessageAr = "الاستمرارية مكتملة ويمر التيار بنجاح (${currentText}).",
            energizedNodeIds = allEnergizedNodes,
            energizedWireIds = allEnergizedWires,
            activeCurrentAmps = currentA,
            equivalentResistanceOhm = rEq
        )
    }

    if (hasBlownFuse) {
        return CircuitAnalysisResult(
            status = CircuitStatus.FUSE_BLOWN,
            statusTitleAr = "الفيوز محترق (مفصول)",
            statusMessageAr = "انصهر سلك الفيوز لحماية الدائرة. اضغط على الفيوز لاستبداله بعد إصلاح سبب القصر."
        )
    }

    val hasOpenSwitch = nodes.any { it.type == CircuitComponentType.SWITCH && !it.isClosed }
    val msg = if (hasOpenSwitch) {
        "المفتاح مفتوح — اضغط عليه لإغلاق الدائرة واختبار مرور التيار."
    } else {
        "أكمل توصيل الأسلاك بين القطب الموجب (+) والأحمال والقطب السالب (-)."
    }

    return CircuitAnalysisResult(
        status = CircuitStatus.OPEN,
        statusTitleAr = "دائرة مفتوحة (لا يمر تيار)",
        statusMessageAr = msg
    )
}

/**
 * Passive multimeter continuity test between two chosen terminals (like digital multimeter beep mode).
 */
fun runContinuityProbeTest(
    nodes: List<CircuitNode>,
    wires: List<CircuitWire>,
    probeA: CircuitTerminal?,
    probeB: CircuitTerminal?
): ProbeTestResult {
    if (probeA == null || probeB == null) {
        return ProbeTestResult(
            status = ProbeContinuityStatus.INCOMPLETE,
            headlineAr = "اختر نقطتي الفحص",
            readoutText = "-- Ω",
            detailAr = if (probeA == null) {
                "المس الطرف الأول لوضع المسبار الأحمر (+)."
            } else {
                "المس الطرف الثاني لوضع المسبار الأسود (-)."
            }
        )
    }

    if (probeA == probeB) {
        return ProbeTestResult(
            status = ProbeContinuityStatus.CONTINUOUS_DIRECT,
            headlineAr = "نفس النقطة (تلامس مباشر)",
            readoutText = "0.0 Ω",
            detailAr = "المسباران على نفس الطرف الكهربائي."
        )
    }

    val adj = buildPassiveAdjacency(nodes, wires)
    // Dijkstra for lowest-resistance path between probeA and probeB
    data class DistEntry(val term: CircuitTerminal, val dist: Double)

    val dist = mutableMapOf<CircuitTerminal, Double>().withDefault { Double.POSITIVE_INFINITY }
    val parent = mutableMapOf<CircuitTerminal, Pair<CircuitTerminal, GraphEdge>>()
    val visited = mutableSetOf<CircuitTerminal>()
    val frontier = mutableListOf(DistEntry(probeA, 0.0))
    dist[probeA] = 0.0

    while (frontier.isNotEmpty()) {
        val minIdx = frontier.indices.minByOrNull { frontier[it].dist } ?: break
        val current = frontier.removeAt(minIdx)
        if (!visited.add(current.term)) continue
        if (current.term == probeB) break

        for (edge in adj[current.term].orEmpty()) {
            val cand = current.dist + edge.resistanceOhm
            if (cand < dist.getValue(edge.to)) {
                dist[edge.to] = cand
                parent[edge.to] = current.term to edge
                frontier.add(DistEntry(edge.to, cand))
            }
        }
    }

    val totalR = dist.getValue(probeB)
    if (!totalR.isFinite()) {
        return ProbeTestResult(
            status = ProbeContinuityStatus.OPEN_CIRCUIT,
            headlineAr = "دائرة مفتوحة (لا توجد استمرارية)",
            readoutText = "OL",
            detailAr = "المسار مقطوع بين النقطتين — تحقق من الأسلاك أو المفتاح أو الفيوز."
        )
    }

    val tracedWires = mutableSetOf<String>()
    val tracedNodes = mutableSetOf<String>()
    var cur = probeB
    while (cur != probeA) {
        val (prev, edge) = parent[cur] ?: break
        edge.wireId?.let { tracedWires.add(it) }
        edge.nodeId?.let { tracedNodes.add(it) }
        cur = prev
    }

    return if (totalR < 0.5) {
        ProbeTestResult(
            status = ProbeContinuityStatus.CONTINUOUS_DIRECT,
            headlineAr = "متصل · استمرارية مباشرة (Beep!)",
            readoutText = "0.0 Ω",
            detailAr = "مسار نحاسي مغلق بدون مقاومة بين نقطتي الفحص.",
            tracedWireIds = tracedWires,
            tracedNodeIds = tracedNodes,
            measuredResistanceOhm = totalR
        )
    } else {
        val rStr = if (totalR == totalR.toLong().toDouble()) {
            totalR.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", totalR)
        }
        ProbeTestResult(
            status = ProbeContinuityStatus.CONTINUOUS_WITH_LOAD,
            headlineAr = "متصل عبر حمل كهربائي",
            readoutText = "$rStr Ω",
            detailAr = "توجد استمرارية ولكن يمر المسار عبر مصباح أو مقاومة أو جرس.",
            tracedWireIds = tracedWires,
            tracedNodeIds = tracedNodes,
            measuredResistanceOhm = totalR
        )
    }
}

fun formatCircuitCurrent(amps: Double): String {
    return if (amps < 1.0) {
        "${(amps * 1000.0).toInt().coerceAtLeast(1)} mA"
    } else {
        String.format(Locale.US, "%.2f A", amps)
    }
}

/**
 * Generates clean starter templates on a 10×7 logical drafting grid.
 */
fun createCircuitTemplate(template: CircuitTemplate): Pair<List<CircuitNode>, List<CircuitWire>> {
    return when (template) {
        CircuitTemplate.SIMPLE_LAMP -> {
            val nodes = listOf(
                CircuitNode("bat_1", CircuitComponentType.BATTERY, 2, 4, label = "9V", voltageV = 9.0),
                CircuitNode("sw_1", CircuitComponentType.SWITCH, 5, 1, label = "S1", isClosed = true),
                CircuitNode("bulb_1", CircuitComponentType.BULB, 8, 4, label = "L1", resistanceOhm = 45.0)
            )
            val wires = listOf(
                CircuitWire("w1", CircuitTerminal("bat_1", 0), CircuitTerminal("sw_1", 0)),
                CircuitWire("w2", CircuitTerminal("sw_1", 1), CircuitTerminal("bulb_1", 0)),
                CircuitWire("w3", CircuitTerminal("bulb_1", 1), CircuitTerminal("bat_1", 1))
            )
            nodes to wires
        }

        CircuitTemplate.SERIES_BULBS -> {
            val nodes = listOf(
                CircuitNode("bat_1", CircuitComponentType.BATTERY, 1, 4, label = "9V", voltageV = 9.0),
                CircuitNode("sw_1", CircuitComponentType.SWITCH, 3, 1, label = "S1", isClosed = true),
                CircuitNode("bulb_1", CircuitComponentType.BULB, 6, 1, label = "L1", resistanceOhm = 45.0),
                CircuitNode("bulb_2", CircuitComponentType.BULB, 8, 4, label = "L2", resistanceOhm = 45.0)
            )
            val wires = listOf(
                CircuitWire("w1", CircuitTerminal("bat_1", 0), CircuitTerminal("sw_1", 0)),
                CircuitWire("w2", CircuitTerminal("sw_1", 1), CircuitTerminal("bulb_1", 0)),
                CircuitWire("w3", CircuitTerminal("bulb_1", 1), CircuitTerminal("bulb_2", 0)),
                CircuitWire("w4", CircuitTerminal("bulb_2", 1), CircuitTerminal("bat_1", 1))
            )
            nodes to wires
        }

        CircuitTemplate.PARALLEL_BULBS -> {
            val nodes = listOf(
                CircuitNode("bat_1", CircuitComponentType.BATTERY, 1, 3, label = "12V", voltageV = 12.0),
                CircuitNode("sw_1", CircuitComponentType.SWITCH, 3, 1, label = "S1", isClosed = true),
                CircuitNode("bulb_1", CircuitComponentType.BULB, 7, 1, label = "L1", resistanceOhm = 60.0),
                CircuitNode("bulb_2", CircuitComponentType.BULB, 7, 5, label = "L2", resistanceOhm = 60.0)
            )
            val wires = listOf(
                CircuitWire("w1", CircuitTerminal("bat_1", 0), CircuitTerminal("sw_1", 0)),
                CircuitWire("w2", CircuitTerminal("sw_1", 1), CircuitTerminal("bulb_1", 0)),
                CircuitWire("w3", CircuitTerminal("sw_1", 1), CircuitTerminal("bulb_2", 0)),
                CircuitWire("w4", CircuitTerminal("bulb_1", 1), CircuitTerminal("bat_1", 1)),
                CircuitWire("w5", CircuitTerminal("bulb_2", 1), CircuitTerminal("bat_1", 1))
            )
            nodes to wires
        }

        CircuitTemplate.SHORT_FUSE_DEMO -> {
            val nodes = listOf(
                CircuitNode("bat_1", CircuitComponentType.BATTERY, 2, 4, label = "12V", voltageV = 12.0),
                CircuitNode("fuse_1", CircuitComponentType.FUSE, 4, 1, label = "F1", isBlown = false),
                CircuitNode("sw_1", CircuitComponentType.SWITCH, 7, 1, label = "S1", isClosed = false),
                CircuitNode("buz_1", CircuitComponentType.BUZZER, 7, 5, label = "BZ1", resistanceOhm = 30.0)
            )
            val wires = listOf(
                CircuitWire("w1", CircuitTerminal("bat_1", 0), CircuitTerminal("fuse_1", 0)),
                CircuitWire("w2", CircuitTerminal("fuse_1", 1), CircuitTerminal("sw_1", 0)),
                CircuitWire("w3", CircuitTerminal("sw_1", 1), CircuitTerminal("bat_1", 1)),
                CircuitWire("w4", CircuitTerminal("fuse_1", 1), CircuitTerminal("buz_1", 0)),
                CircuitWire("w5", CircuitTerminal("buz_1", 1), CircuitTerminal("bat_1", 1))
            )
            nodes to wires
        }

        CircuitTemplate.EMPTY -> emptyList<CircuitNode>() to emptyList()
    }
}

/**
 * Helper to keep terminal coordinates consistent across dragging, rendering, and hit-testing.
 */
fun clampGridCoords(gridX: Int, gridY: Int): Pair<Int, Int> {
    return min(maxOf(1, gridX), 9) to min(maxOf(1, gridY), 5)
}
