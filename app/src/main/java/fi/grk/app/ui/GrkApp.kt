package fi.grk.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.grk.app.core.ComparisonReport
import fi.grk.app.core.DecimalInput
import fi.grk.app.core.GeometricStructure
import fi.grk.app.core.GeometryKind
import fi.grk.app.core.GrkDisclaimer
import fi.grk.app.core.GrkLimits
import fi.grk.app.core.ResonanceEngine
import fi.grk.app.core.StructureEvaluation
import fi.grk.app.ui.canvas.ResonanceCanvas
import fi.grk.app.ui.canvas.ResonanceOverlayCanvas
import java.util.Locale

@Composable
fun GrkApp(viewModel: GrkViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    val editor = state.editor
    val detail = state.detailId?.let { viewModel.findStructure(it) }

    Box(Modifier.fillMaxSize()) {
        when {
            editor != null -> EditorScreen(viewModel = viewModel, draft = editor)
            detail != null -> DetailScreen(viewModel = viewModel, structure = detail)
            else -> HomeScaffold(
                viewModel = viewModel,
                state = state,
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScaffold(
    viewModel: GrkViewModel,
    state: GrkUiState,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("GRK", fontWeight = FontWeight.Black)
                        Text(
                            "Geometrinen Resonanssi Kone · 1.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (state.tab == GrkTab.STRUCTURES) {
                FloatingActionButton(onClick = viewModel::startCreate) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create structure")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.tab == GrkTab.STRUCTURES,
                    onClick = { viewModel.selectTab(GrkTab.STRUCTURES) },
                    icon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
                    label = { Text("Structures") },
                )
                NavigationBarItem(
                    selected = state.tab == GrkTab.COMPARE,
                    onClick = { viewModel.selectTab(GrkTab.COMPARE) },
                    icon = { Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null) },
                    label = { Text("Compare") },
                )
                NavigationBarItem(
                    selected = state.tab == GrkTab.ABOUT,
                    onClick = { viewModel.selectTab(GrkTab.ABOUT) },
                    icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    label = { Text("About") },
                )
            }
        },
    ) { padding ->
        when (state.tab) {
            GrkTab.STRUCTURES -> LibraryScreen(viewModel, state, padding)
            GrkTab.COMPARE -> CompareScreen(viewModel, state, padding)
            GrkTab.ABOUT -> AboutScreen(padding)
        }
    }
}

@Composable
private fun LibraryScreen(
    viewModel: GrkViewModel,
    state: GrkUiState,
    padding: PaddingValues,
) {
    val saved = viewModel.visibleSaved()
    val presets = viewModel.visiblePresets()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Havainto → rakenne → laskenta → validointi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search structures") },
                singleLine = true,
            )
        }
        state.loadError?.let { error ->
            item {
                Text(error, color = MaterialTheme.colorScheme.error)
            }
        }
        item { SectionTitle("Saved structures") }
        if (saved.isEmpty()) {
            item {
                EmptyCard(
                    title = if (state.query.isBlank()) "No saved structures yet" else "No matching saved structures",
                    body = "Create a structure or save a copy of a preset to keep it on this device.",
                )
            }
        } else {
            items(saved, key = { it.id }) { structure ->
                StructureCard(
                    structure = structure,
                    evaluation = viewModel.evaluate(structure),
                    onOpen = { viewModel.openDetail(structure.id) },
                )
            }
        }
        item { SectionTitle("Presets") }
        items(presets, key = { it.id }) { structure ->
            StructureCard(
                structure = structure,
                evaluation = viewModel.evaluate(structure),
                onOpen = { viewModel.openDetail(structure.id) },
            )
        }
        item { DisclaimerCard() }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(
    viewModel: GrkViewModel,
    structure: GeometricStructure,
) {
    val evaluation = viewModel.evaluate(structure)
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(structure.name) },
                navigationIcon = {
                    IconButton(onClick = viewModel::closeDetail) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val text = viewModel.exportStructure(structure) ?: return@IconButton
                            shareText(context, "GRK · ${structure.name}", text)
                        },
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share result")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ResonanceCanvas(
                structure = structure,
                score = evaluation?.result?.score,
                modifier = Modifier.fillMaxWidth(),
            )
            evaluation?.let { ResultBlock(it) }
            MetricsBlock(evaluation)
            if (structure.notes.isNotBlank()) {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Notes", fontWeight = FontWeight.Bold)
                        Text(structure.notes)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.startEdit(structure) }, modifier = Modifier.weight(1f)) {
                    Text(if (structure.isPreset) "Save a copy" else "Edit")
                }
                OutlinedButton(onClick = { viewModel.duplicate(structure) }, modifier = Modifier.weight(1f)) {
                    Text("Duplicate")
                }
            }
            if (!structure.isPreset) {
                OutlinedButton(
                    onClick = { viewModel.delete(structure) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete")
                }
            }
            DisclaimerCard()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditorScreen(
    viewModel: GrkViewModel,
    draft: EditorDraft,
) {
    val validation = viewModel.editorValidation(draft)
    val evaluation = viewModel.editorEvaluation(draft)
    val selected = draft.nodes.firstOrNull { it.id == draft.selectedNodeId }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (draft.originalId == null) "New structure" else "Edit structure") },
                navigationIcon = {
                    IconButton(onClick = viewModel::closeEditor) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.saveEditor() }, enabled = validation.isValid) {
                        Text("Save")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { value -> viewModel.updateEditor { it.copy(name = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name") },
                isError = validation.issues.any { it.field == "name" },
                supportingText = {
                    Text(validation.issues.firstOrNull { it.field == "name" }?.message ?: "Required")
                },
                singleLine = true,
            )
            OutlinedTextField(
                value = draft.frequencyText,
                onValueChange = { value ->
                    viewModel.updateEditor { it.copy(frequencyText = DecimalInput.sanitize(value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Frequency (Hz)") },
                isError = DecimalInput.parse(draft.frequencyText) == null ||
                    (DecimalInput.parse(draft.frequencyText) ?: 0.0) <= 0.0,
                supportingText = {
                    Text(
                        validation.issues.firstOrNull { it.field == "frequencyHz" }?.message
                            ?: "Must be greater than 0",
                    )
                },
                singleLine = true,
            )
            Text("Geometry", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GeometryKind.entries.forEach { kind ->
                    FilterChip(
                        selected = draft.geometryKind == kind,
                        onClick = { viewModel.setGeometryKind(kind) },
                        label = { Text(kind.displayName) },
                    )
                }
            }
            Text("Nodes: ${draft.nodes.size}")
            Slider(
                value = draft.nodes.size.toFloat(),
                onValueChange = { viewModel.setNodeCount(it.toInt()) },
                valueRange = GrkLimits.MIN_NODES.toFloat()..GrkLimits.MAX_NODES.toFloat(),
                steps = GrkLimits.MAX_NODES - GrkLimits.MIN_NODES - 1,
            )
            Text(
                "Drag a node on the canvas to reshape the structure. Custom edits switch the geometry to Custom.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ResonanceCanvas(
                structure = draft.asPreviewStructure(),
                score = evaluation?.result?.score,
                modifier = Modifier.fillMaxWidth(),
                interactive = true,
                selectedNodeId = draft.selectedNodeId,
                onNodeSelected = { id -> viewModel.updateEditor { it.copy(selectedNodeId = id) } },
                onNodeMoved = viewModel::moveNode,
            )
            selected?.let { node ->
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Node ${node.label.ifBlank { node.id }}", fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "Radius %.2f", node.radius))
                        Slider(
                            value = node.radius.toFloat(),
                            onValueChange = { viewModel.updateSelectedNode(radius = it.toDouble()) },
                            valueRange = 0f..1f,
                        )
                        Text(String.format(Locale.US, "Weight %.2f", node.weight))
                        Slider(
                            value = node.weight.toFloat(),
                            onValueChange = { viewModel.updateSelectedNode(weight = it.toDouble()) },
                            valueRange = 0f..1f,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = draft.notes,
                onValueChange = { value -> viewModel.updateEditor { it.copy(notes = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Notes") },
                minLines = 3,
            )
            if (!validation.isValid) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Validation", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        validation.issues.forEach { issue ->
                            Text(issue.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            evaluation?.let { ResultBlock(it) }
            Button(
                onClick = { viewModel.saveEditor() },
                enabled = validation.isValid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save structure")
            }
            DisclaimerCard()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompareScreen(
    viewModel: GrkViewModel,
    state: GrkUiState,
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val candidates = viewModel.visibleSaved() + viewModel.visiblePresets()
    val selected = state.compareIds.mapNotNull { viewModel.findStructure(it) }
    val report = viewModel.comparison()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Select 2 to 4 structures to compare modeled scores, derived metrics and geometry.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                candidates.forEach { structure ->
                    FilterChip(
                        selected = structure.id in state.compareIds,
                        onClick = { viewModel.toggleCompare(structure.id) },
                        label = { Text(structure.name) },
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::clearCompare) { Text("Clear") }
                Button(
                    onClick = {
                        val text = viewModel.exportComparison() ?: return@Button
                        shareText(context, "GRK comparison", text)
                    },
                    enabled = report != null,
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Share comparison")
                }
            }
        }
        if (selected.size < GrkLimits.MIN_COMPARE) {
            item {
                EmptyCard(
                    title = "Choose structures to compare",
                    body = "Pick at least two saved structures or presets.",
                )
            }
        } else {
            item {
                ResonanceOverlayCanvas(
                    structures = selected,
                    scores = selected.map { viewModel.evaluate(it)?.result?.score },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            report?.let { comparison ->
                item { RankingBlock(comparison) }
                items(comparison.ranked, key = { it.evaluation.structure.id }) { ranked ->
                    StructureCard(
                        structure = ranked.evaluation.structure,
                        evaluation = ranked.evaluation,
                        rank = ranked.rank,
                        onOpen = { viewModel.openDetail(ranked.evaluation.structure.id) },
                    )
                }
                item { PairwiseBlock(comparison) }
            }
        }
        item { DisclaimerCard() }
    }
}

@Composable
private fun AboutScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("GRK", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
        Text("Geometrinen Resonanssi Kone", style = MaterialTheme.typography.titleMedium)
        Text("Havainto → rakenne → laskenta → validointi")
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Local model", fontWeight = FontWeight.Bold)
                Text(
                    "Each structure is a named set of nodes with frequency, radius, angle and weight. " +
                        "GRK derives symmetry and coherence from angular regularity, radial balance, " +
                        "weight balance and reflection symmetry, then scores the structure with ${ResonanceEngine.MODEL_VERSION}.",
                )
                Text(
                    "Score = 100 × (0.40 × symmetry + 0.40 × coherence + 0.20 × |sin(frequency × φ⁻¹ × π)|), " +
                        "where φ⁻¹ is the golden-ratio conjugate.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What you can do", fontWeight = FontWeight.Bold)
                Text("Create and edit geometric structures on an interactive canvas.")
                Text("Save structures locally and reopen them later.")
                Text("Start from built-in presets and examples.")
                Text("Compare two to four structures with ranking and pairwise deltas.")
                Text("Share a text report of a result or comparison.")
            }
        }
        DisclaimerCard()
        Text(
            "Version 1.0.0 · ${ResonanceEngine.MODEL_VERSION}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StructureCard(
    structure: GeometricStructure,
    evaluation: StructureEvaluation?,
    onOpen: () -> Unit,
    rank: Int? = null,
) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ResonanceCanvas(
                structure = structure,
                score = evaluation?.result?.score,
                modifier = Modifier.width(92.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (rank != null) "#$rank  ${structure.name}" else structure.name,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${structure.geometryKind.displayName} · ${structure.nodes.size} nodes · " +
                        String.format(Locale.US, "%.2f Hz", structure.frequencyHz),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                evaluation?.let {
                    Text(
                        String.format(Locale.US, "%.2f / 100 · %s", it.result.score, it.result.classification),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (structure.isPreset) {
                    Text("Preset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
private fun ResultBlock(evaluation: StructureEvaluation) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("MODEL OUTPUT", style = MaterialTheme.typography.labelLarge)
            Text(
                String.format(Locale.US, "%.2f / 100", evaluation.result.score),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
            )
            Text(evaluation.result.classification, fontWeight = FontWeight.Bold)
            MetricRow("Phase component", String.format(Locale.US, "%.4f", evaluation.result.phaseComponent))
            MetricRow("Derived symmetry", String.format(Locale.US, "%.4f", evaluation.metrics.derivedSymmetry))
            MetricRow("Derived coherence", String.format(Locale.US, "%.4f", evaluation.metrics.derivedCoherence))
            MetricRow("Model", evaluation.result.modelVersion)
        }
    }
}

@Composable
private fun MetricsBlock(evaluation: StructureEvaluation?) {
    if (evaluation == null) return
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Geometry metrics", fontWeight = FontWeight.Bold)
            MetricRow("Angular regularity", String.format(Locale.US, "%.4f", evaluation.metrics.angularRegularity))
            MetricRow("Radial balance", String.format(Locale.US, "%.4f", evaluation.metrics.radialBalance))
            MetricRow("Weight balance", String.format(Locale.US, "%.4f", evaluation.metrics.weightBalance))
            MetricRow("Reflection symmetry", String.format(Locale.US, "%.4f", evaluation.metrics.reflectionSymmetry))
            MetricRow("Mean radius", String.format(Locale.US, "%.4f", evaluation.metrics.meanRadius))
            MetricRow("Mean weight", String.format(Locale.US, "%.4f", evaluation.metrics.meanWeight))
        }
    }
}

@Composable
private fun RankingBlock(report: ComparisonReport) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ranking", fontWeight = FontWeight.Bold)
            report.ranked.forEach { ranked ->
                MetricRow(
                    "#${ranked.rank} ${ranked.evaluation.structure.name}",
                    String.format(Locale.US, "%.2f", ranked.evaluation.result.score),
                )
            }
        }
    }
}

@Composable
private fun PairwiseBlock(report: ComparisonReport) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Pairwise comparison", fontWeight = FontWeight.Bold)
            report.pairwise.forEach { pair ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${pair.leftName} vs ${pair.rightName}", fontWeight = FontWeight.SemiBold)
                    Text(
                        pair.higherScoreName?.let { "$it has the higher modeled score." }
                            ?: "The modeled scores are equal.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    MetricRow("Δ score", String.format(Locale.US, "%+.2f", pair.delta.score))
                    MetricRow("Δ symmetry", String.format(Locale.US, "%+.4f", pair.delta.symmetry))
                    MetricRow("Δ coherence", String.format(Locale.US, "%+.4f", pair.delta.coherence))
                    MetricRow("Δ phase", String.format(Locale.US, "%+.4f", pair.delta.phase))
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DisclaimerCard() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Scientific boundary", fontWeight = FontWeight.Bold)
            Text(GrkDisclaimer.TEXT, style = MaterialTheme.typography.bodySmall)
            Text(
                "This score is produced by an explicit exploratory model. It is not empirical proof of a physical resonance phenomenon.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun EmptyCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

private fun EditorDraft.asPreviewStructure(): GeometricStructure = GeometricStructure(
    id = originalId ?: "draft",
    name = name.ifBlank { "Draft" },
    notes = notes,
    frequencyHz = DecimalInput.parse(frequencyText) ?: 1.0,
    geometryKind = geometryKind,
    nodes = nodes,
    createdAtEpochMs = 0L,
    updatedAtEpochMs = 0L,
)

private fun shareText(context: android.content.Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share GRK result"))
}
