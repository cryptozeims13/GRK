package fi.grk.app.core

object DecimalInput {
    fun sanitize(value: String): String =
        value.replace(',', '.').filter { it.isDigit() || it == '.' || it == '-' }

    fun parse(value: String): Double? {
        val sanitized = sanitize(value).trim()
        if (sanitized.isEmpty() || sanitized == "-" || sanitized == "." || sanitized == "-.") {
            return null
        }
        return sanitized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
