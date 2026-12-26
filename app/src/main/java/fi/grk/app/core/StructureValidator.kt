package fi.grk.app.core

object StructureValidator {
    fun validate(structure: GeometricStructure): ValidationReport {
        val issues = mutableListOf<ValidationIssue>()
        val name = structure.name.trim()

        if (structure.id.isBlank()) {
            issues += ValidationIssue("id", "Structure id is required.")
        }
        if (name.isEmpty()) {
            issues += ValidationIssue("name", "Name is required.")
        } else if (name.length > GrkLimits.MAX_NAME_LENGTH) {
            issues += ValidationIssue("name", "Name must be at most ${GrkLimits.MAX_NAME_LENGTH} characters.")
        }
        if (structure.notes.length > GrkLimits.MAX_NOTES_LENGTH) {
            issues += ValidationIssue("notes", "Notes must be at most ${GrkLimits.MAX_NOTES_LENGTH} characters.")
        }
        if (!structure.frequencyHz.isFinite() || structure.frequencyHz <= 0.0) {
            issues += ValidationIssue("frequencyHz", "Frequency must be greater than 0.")
        } else if (structure.frequencyHz > GrkLimits.MAX_FREQUENCY_HZ) {
            issues += ValidationIssue(
                "frequencyHz",
                "Frequency must be at most ${GrkLimits.MAX_FREQUENCY_HZ.toInt()} Hz.",
            )
        }
        if (structure.nodes.size !in GrkLimits.MIN_NODES..GrkLimits.MAX_NODES) {
            issues += ValidationIssue(
                "nodes",
                "A structure must contain ${GrkLimits.MIN_NODES} to ${GrkLimits.MAX_NODES} nodes.",
            )
        }

        val seenIds = mutableSetOf<String>()
        structure.nodes.forEachIndexed { index, node ->
            val prefix = "nodes[$index]"
            if (node.id.isBlank()) {
                issues += ValidationIssue("$prefix.id", "Node ${index + 1} is missing an id.")
            } else if (!seenIds.add(node.id)) {
                issues += ValidationIssue("$prefix.id", "Node ids must be unique.")
            }
            if (!node.angleRad.isFinite()) {
                issues += ValidationIssue("$prefix.angleRad", "Node ${index + 1} angle must be a finite number.")
            }
            if (!node.radius.isFinite() || node.radius !in 0.0..1.0) {
                issues += ValidationIssue("$prefix.radius", "Node ${index + 1} radius must be between 0 and 1.")
            }
            if (!node.weight.isFinite() || node.weight !in 0.0..1.0) {
                issues += ValidationIssue("$prefix.weight", "Node ${index + 1} weight must be between 0 and 1.")
            }
        }

        return ValidationReport(issues)
    }

    fun requireValid(structure: GeometricStructure): GeometricStructure {
        val report = validate(structure)
        require(report.isValid) { report.messageOrNull() ?: "Structure is invalid." }
        return structure
    }

    fun validateFrequencyText(raw: String): String? {
        val parsed = DecimalInput.parse(raw) ?: return "Enter a valid frequency in hertz."
        return when {
            parsed <= 0.0 -> "Frequency must be greater than 0."
            parsed > GrkLimits.MAX_FREQUENCY_HZ ->
                "Frequency must be at most ${GrkLimits.MAX_FREQUENCY_HZ.toInt()} Hz."
            else -> null
        }
    }

    fun validateName(raw: String): String? {
        val name = raw.trim()
        return when {
            name.isEmpty() -> "Name is required."
            name.length > GrkLimits.MAX_NAME_LENGTH ->
                "Name must be at most ${GrkLimits.MAX_NAME_LENGTH} characters."
            else -> null
        }
    }
}
