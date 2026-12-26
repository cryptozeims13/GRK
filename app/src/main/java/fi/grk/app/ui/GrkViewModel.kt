package fi.grk.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import fi.grk.app.core.ComparisonReport
import fi.grk.app.core.DecimalInput
import fi.grk.app.core.ExportFormatter
import fi.grk.app.core.GeometricStructure
import fi.grk.app.core.GeometryKind
import fi.grk.app.core.GrkLimits
import fi.grk.app.core.Presets
import fi.grk.app.core.ResonanceNode
import fi.grk.app.core.StructureAnalyzer
import fi.grk.app.core.StructureComparator
import fi.grk.app.core.StructureEvaluation
import fi.grk.app.core.StructureFactory
import fi.grk.app.core.StructureValidator
import fi.grk.app.core.ValidationReport
import fi.grk.app.data.StructureStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class GrkTab { STRUCTURES, COMPARE, ABOUT }

data class EditorDraft(
    val originalId: String?,
    val name: String,
    val notes: String,
    val frequencyText: String,
    val geometryKind: GeometryKind,
    val nodes: List<ResonanceNode>,
    val selectedNodeId: String?,
    val isPresetSource: Boolean,
)

data class GrkUiState(
    val tab: GrkTab = GrkTab.STRUCTURES,
    val query: String = "",
    val saved: List<GeometricStructure> = emptyList(),
    val compareIds: List<String> = emptyList(),
    val detailId: String? = null,
    val editor: EditorDraft? = null,
    val message: String? = null,
    val loadError: String? = null,
)

class GrkViewModel(
    private val store: StructureStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {
    private val _state = MutableStateFlow(GrkUiState())
    val state: StateFlow<GrkUiState> = _state.asStateFlow()

    val presets: List<GeometricStructure> = Presets.all

    init {
        reload()
    }

    fun reload() {
        runCatching { store.load() }
            .onSuccess { loaded ->
                _state.update { it.copy(saved = loaded, loadError = null) }
            }
            .onFailure { error ->
                _state.update {
                    it.copy(
                        saved = emptyList(),
                        loadError = error.message ?: "Unable to load saved structures.",
                    )
                }
            }
    }

    fun selectTab(tab: GrkTab) {
        _state.update { it.copy(tab = tab, detailId = null, editor = null) }
    }

    fun updateQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun openDetail(id: String) {
        _state.update { it.copy(detailId = id, editor = null) }
    }

    fun closeDetail() {
        _state.update { it.copy(detailId = null) }
    }

    fun startCreate() {
        val nodes = StructureFactory.ringNodes(6)
        _state.update {
            it.copy(
                detailId = null,
                editor = EditorDraft(
                    originalId = null,
                    name = "Untitled structure",
                    notes = "",
                    frequencyText = "7.83",
                    geometryKind = GeometryKind.POLYGON,
                    nodes = nodes,
                    selectedNodeId = nodes.firstOrNull()?.id,
                    isPresetSource = false,
                ),
            )
        }
    }

    fun startEdit(structure: GeometricStructure) {
        _state.update {
            it.copy(
                detailId = null,
                editor = EditorDraft(
                    originalId = if (structure.isPreset) null else structure.id,
                    name = if (structure.isPreset) "${structure.name} copy" else structure.name,
                    notes = structure.notes,
                    frequencyText = structure.frequencyHz.toString(),
                    geometryKind = structure.geometryKind,
                    nodes = structure.nodes,
                    selectedNodeId = structure.nodes.firstOrNull()?.id,
                    isPresetSource = structure.isPreset,
                ),
            )
        }
    }

    fun closeEditor() {
        _state.update { it.copy(editor = null) }
    }

    fun updateEditor(transform: (EditorDraft) -> EditorDraft) {
        _state.update { current ->
            current.editor?.let { current.copy(editor = transform(it)) } ?: current
        }
    }

    fun setGeometryKind(kind: GeometryKind) {
        updateEditor { draft ->
            val nodes = if (kind == GeometryKind.CUSTOM) {
                draft.nodes
            } else {
                StructureFactory.nodesFor(kind, draft.nodes.size)
            }
            draft.copy(
                geometryKind = kind,
                nodes = nodes,
                selectedNodeId = nodes.firstOrNull()?.id,
            )
        }
    }

    fun setNodeCount(count: Int) {
        updateEditor { draft ->
            val nodes = StructureFactory.nodesFor(draft.geometryKind, count, draft.nodes)
            draft.copy(nodes = nodes, selectedNodeId = nodes.firstOrNull()?.id)
        }
    }

    fun moveNode(nodeId: String, angleRad: Double, radius: Double) {
        updateEditor { draft ->
            draft.copy(
                geometryKind = GeometryKind.CUSTOM,
                selectedNodeId = nodeId,
                nodes = draft.nodes.map { node ->
                    if (node.id == nodeId) node.copy(angleRad = angleRad, radius = radius) else node
                },
            )
        }
    }

    fun updateSelectedNode(weight: Double? = null, radius: Double? = null) {
        updateEditor { draft ->
            val selected = draft.selectedNodeId ?: return@updateEditor draft
            draft.copy(
                geometryKind = GeometryKind.CUSTOM,
                nodes = draft.nodes.map { node ->
                    if (node.id != selected) {
                        node
                    } else {
                        node.copy(
                            weight = weight ?: node.weight,
                            radius = radius ?: node.radius,
                        )
                    }
                },
            )
        }
    }

    fun saveEditor(): Boolean {
        val draft = _state.value.editor ?: return false
        val structure = draft.toStructure(clock(), idFactory()) ?: run {
            _state.update { it.copy(message = editorValidation(draft).messageOrNull() ?: "Structure is invalid.") }
            return false
        }
        val report = StructureValidator.validate(structure)
        if (!report.isValid) {
            _state.update { it.copy(message = report.messageOrNull()) }
            return false
        }
        val next = _state.value.saved.filterNot { it.id == structure.id } + structure
        return persist(next, "Saved ${structure.name}.") {
            it.copy(saved = next.sortedByDescending { item -> item.updatedAtEpochMs }, editor = null, detailId = structure.id)
        }
    }

    fun duplicate(structure: GeometricStructure) {
        val now = clock()
        val copy = structure.copy(
            id = idFactory(),
            name = uniqueName("${structure.name} copy"),
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            isPreset = false,
        )
        val next = _state.value.saved + copy
        persist(next, "Duplicated ${structure.name}.") {
            it.copy(saved = next.sortedByDescending { item -> item.updatedAtEpochMs }, detailId = copy.id)
        }
    }

    fun delete(structure: GeometricStructure) {
        if (structure.isPreset) return
        val next = _state.value.saved.filterNot { it.id == structure.id }
        persist(next, "Deleted ${structure.name}.") {
            it.copy(
                saved = next,
                detailId = if (it.detailId == structure.id) null else it.detailId,
                compareIds = it.compareIds.filterNot { id -> id == structure.id },
            )
        }
    }

    fun toggleCompare(id: String) {
        _state.update { current ->
            val selected = current.compareIds.toMutableList()
            if (id in selected) {
                selected.remove(id)
            } else if (selected.size < GrkLimits.MAX_COMPARE) {
                selected.add(id)
            } else {
                return@update current.copy(message = "Compare at most ${GrkLimits.MAX_COMPARE} structures.")
            }
            current.copy(compareIds = selected)
        }
    }

    fun clearCompare() {
        _state.update { it.copy(compareIds = emptyList()) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun findStructure(id: String): GeometricStructure? =
        _state.value.saved.firstOrNull { it.id == id } ?: presets.firstOrNull { it.id == id }

    fun evaluate(structure: GeometricStructure): StructureEvaluation? =
        runCatching { StructureAnalyzer.evaluate(structure) }.getOrNull()

    fun editorEvaluation(draft: EditorDraft): StructureEvaluation? {
        val structure = draft.toStructure(clock(), draft.originalId ?: "draft") ?: return null
        return evaluate(structure)
    }

    fun editorValidation(draft: EditorDraft): ValidationReport {
        val structure = draft.toStructure(clock(), draft.originalId ?: "draft")
            ?: return ValidationReport(
                listOfNotNull(
                    StructureValidator.validateName(draft.name)?.let { fi.grk.app.core.ValidationIssue("name", it) },
                    StructureValidator.validateFrequencyText(draft.frequencyText)?.let {
                        fi.grk.app.core.ValidationIssue("frequencyHz", it)
                    },
                ),
            )
        return StructureValidator.validate(structure)
    }

    fun comparison(): ComparisonReport? {
        val structures = _state.value.compareIds.mapNotNull { findStructure(it) }
        if (structures.size < GrkLimits.MIN_COMPARE) return null
        return runCatching { StructureComparator.compare(structures) }.getOrNull()
    }

    fun exportStructure(structure: GeometricStructure): String? {
        val evaluation = evaluate(structure) ?: return null
        return ExportFormatter.structureReport(evaluation)
    }

    fun exportComparison(): String? = comparison()?.let { ExportFormatter.comparisonReport(it) }

    fun visibleSaved(): List<GeometricStructure> = filter(_state.value.saved)

    fun visiblePresets(): List<GeometricStructure> = filter(presets)

    private fun filter(items: List<GeometricStructure>): List<GeometricStructure> {
        val query = _state.value.query.trim()
        if (query.isEmpty()) return items
        return items.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.notes.contains(query, ignoreCase = true) ||
                it.geometryKind.displayName.contains(query, ignoreCase = true)
        }
    }

    private fun persist(
        structures: List<GeometricStructure>,
        successMessage: String,
        reducer: (GrkUiState) -> GrkUiState,
    ): Boolean = runCatching { store.save(structures) }
        .onSuccess { _state.update { reducer(it).copy(message = successMessage) } }
        .onFailure { error ->
            _state.update { it.copy(message = error.message ?: "Unable to save structures.") }
        }
        .isSuccess

    private fun uniqueName(base: String): String {
        val existing = (_state.value.saved + presets).map { it.name.lowercase() }.toSet()
        if (base.lowercase() !in existing) return base
        var index = 2
        while ("$base $index".lowercase() in existing) index++
        return "$base $index"
    }

    private fun EditorDraft.toStructure(now: Long, fallbackId: String): GeometricStructure? {
        val frequency = DecimalInput.parse(frequencyText) ?: return null
        val existing = originalId?.let { id -> _state.value.saved.firstOrNull { it.id == id } }
        return GeometricStructure(
            id = originalId ?: fallbackId,
            name = name.trim(),
            notes = notes.trim(),
            frequencyHz = frequency,
            geometryKind = geometryKind,
            nodes = nodes,
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
            isPreset = false,
        )
    }

    class Factory(private val store: StructureStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = GrkViewModel(store) as T
    }
}
