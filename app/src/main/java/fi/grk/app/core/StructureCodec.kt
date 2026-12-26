package fi.grk.app.core

object StructureCodec {
    fun encodeLibrary(structures: List<GeometricStructure>): String {
        val body = structures.joinToString(separator = ",\n") { encodeStructure(it, indent = "    ") }
        return buildString {
            appendLine("{")
            appendLine("  \"schemaVersion\": ${GrkLimits.SCHEMA_VERSION},")
            appendLine("  \"structures\": [")
            if (body.isNotEmpty()) {
                appendLine(body)
            }
            appendLine("  ]")
            append("}")
        }
    }

    fun decodeLibrary(raw: String): List<GeometricStructure> {
        val parser = JsonParser(raw)
        val root = parser.parseValue()
        parser.skipWhitespace()
        require(parser.isAtEnd()) { "Unexpected trailing JSON content." }
        val obj = root as? JsonValue.Obj ?: error("Library JSON must be an object.")
        val version = (obj.fields["schemaVersion"] as? JsonValue.Num)?.value?.toInt()
            ?: error("Missing schemaVersion.")
        require(version == GrkLimits.SCHEMA_VERSION) { "Unsupported schemaVersion $version." }
        val array = obj.fields["structures"] as? JsonValue.Arr ?: error("Missing structures array.")
        return array.items.map { decodeStructure(it) }
    }

    private fun encodeStructure(structure: GeometricStructure, indent: String): String {
        val inner = "$indent  "
        val nodes = structure.nodes.joinToString(",\n") { node ->
            buildString {
                append("$inner  {")
                append("\"id\": ${quote(node.id)}, ")
                append("\"angleRad\": ${formatNumber(node.angleRad)}, ")
                append("\"radius\": ${formatNumber(node.radius)}, ")
                append("\"weight\": ${formatNumber(node.weight)}, ")
                append("\"label\": ${quote(node.label)}")
                append("}")
            }
        }
        return buildString {
            appendLine("$indent{")
            appendLine("$inner\"id\": ${quote(structure.id)},")
            appendLine("$inner\"name\": ${quote(structure.name)},")
            appendLine("$inner\"notes\": ${quote(structure.notes)},")
            appendLine("$inner\"frequencyHz\": ${formatNumber(structure.frequencyHz)},")
            appendLine("$inner\"geometryKind\": ${quote(structure.geometryKind.name)},")
            appendLine("$inner\"createdAtEpochMs\": ${structure.createdAtEpochMs},")
            appendLine("$inner\"updatedAtEpochMs\": ${structure.updatedAtEpochMs},")
            appendLine("$inner\"nodes\": [")
            if (nodes.isNotEmpty()) appendLine(nodes)
            appendLine("$inner]")
            append("$indent}")
        }
    }

    private fun decodeStructure(value: JsonValue): GeometricStructure {
        val obj = value as? JsonValue.Obj ?: error("Structure must be an object.")
        val kindName = obj.string("geometryKind")
        val kind = GeometryKind.entries.firstOrNull { it.name == kindName }
            ?: error("Unknown geometryKind $kindName.")
        val nodes = (obj.fields["nodes"] as? JsonValue.Arr)?.items?.map { decodeNode(it) }
            ?: error("Structure is missing nodes.")
        return GeometricStructure(
            id = obj.string("id"),
            name = obj.string("name"),
            notes = obj.optionalString("notes"),
            frequencyHz = obj.number("frequencyHz"),
            geometryKind = kind,
            nodes = nodes,
            createdAtEpochMs = obj.number("createdAtEpochMs").toLong(),
            updatedAtEpochMs = obj.number("updatedAtEpochMs").toLong(),
            isPreset = false,
        )
    }

    private fun decodeNode(value: JsonValue): ResonanceNode {
        val obj = value as? JsonValue.Obj ?: error("Node must be an object.")
        return ResonanceNode(
            id = obj.string("id"),
            angleRad = obj.number("angleRad"),
            radius = obj.number("radius"),
            weight = obj.number("weight"),
            label = obj.optionalString("label"),
        )
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun formatNumber(value: Double): String {
        require(value.isFinite()) { "Cannot encode a non-finite number." }
        return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    }

    private sealed class JsonValue {
        data class Obj(val fields: Map<String, JsonValue>) : JsonValue() {
            fun string(key: String): String =
                (fields[key] as? Str)?.value ?: error("Missing string field $key.")

            fun optionalString(key: String): String =
                (fields[key] as? Str)?.value ?: ""

            fun number(key: String): Double =
                (fields[key] as? Num)?.value ?: error("Missing numeric field $key.")
        }

        data class Arr(val items: List<JsonValue>) : JsonValue()
        data class Str(val value: String) : JsonValue()
        data class Num(val value: Double) : JsonValue()
        data class Bool(val value: Boolean) : JsonValue()
        data object Null : JsonValue()
    }

    private class JsonParser(private val source: String) {
        private var index = 0

        fun isAtEnd(): Boolean = index >= source.length

        fun skipWhitespace() {
            while (index < source.length && source[index].isWhitespace()) index++
        }

        fun parseValue(): JsonValue {
            skipWhitespace()
            require(!isAtEnd()) { "Unexpected end of JSON." }
            return when (val ch = source[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.Str(parseString())
                't' -> parseLiteral("true", JsonValue.Bool(true))
                'f' -> parseLiteral("false", JsonValue.Bool(false))
                'n' -> parseLiteral("null", JsonValue.Null)
                '-', in '0'..'9' -> JsonValue.Num(parseNumber())
                else -> error("Unexpected JSON character '$ch'.")
            }
        }

        private fun parseObject(): JsonValue.Obj {
            expect('{')
            skipWhitespace()
            val fields = linkedMapOf<String, JsonValue>()
            if (peek('}')) {
                index++
                return JsonValue.Obj(fields)
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                fields[key] = parseValue()
                skipWhitespace()
                when {
                    peek(',') -> index++
                    peek('}') -> {
                        index++
                        return JsonValue.Obj(fields)
                    }
                    else -> error("Expected ',' or '}' in JSON object.")
                }
            }
        }

        private fun parseArray(): JsonValue.Arr {
            expect('[')
            skipWhitespace()
            val items = mutableListOf<JsonValue>()
            if (peek(']')) {
                index++
                return JsonValue.Arr(items)
            }
            while (true) {
                items += parseValue()
                skipWhitespace()
                when {
                    peek(',') -> index++
                    peek(']') -> {
                        index++
                        return JsonValue.Arr(items)
                    }
                    else -> error("Expected ',' or ']' in JSON array.")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (index < source.length) {
                val ch = source[index++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        require(index < source.length) { "Unterminated JSON escape." }
                        when (val escaped = source[index++]) {
                            '"', '\\', '/' -> out.append(escaped)
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                require(index + 4 <= source.length) { "Invalid unicode escape." }
                                val hex = source.substring(index, index + 4)
                                out.append(hex.toInt(16).toChar())
                                index += 4
                            }
                            else -> error("Invalid JSON escape '\\$escaped'.")
                        }
                    }
                    else -> out.append(ch)
                }
            }
            error("Unterminated JSON string.")
        }

        private fun parseNumber(): Double {
            val start = index
            if (peek('-')) index++
            require(index < source.length && source[index].isDigit()) { "Invalid JSON number." }
            while (index < source.length && source[index].isDigit()) index++
            if (peek('.')) {
                index++
                require(index < source.length && source[index].isDigit()) { "Invalid JSON number." }
                while (index < source.length && source[index].isDigit()) index++
            }
            if (peek('e') || peek('E')) {
                index++
                if (peek('+') || peek('-')) index++
                require(index < source.length && source[index].isDigit()) { "Invalid JSON number." }
                while (index < source.length && source[index].isDigit()) index++
            }
            return source.substring(start, index).toDouble()
        }

        private fun parseLiteral(literal: String, value: JsonValue): JsonValue {
            require(source.startsWith(literal, index)) { "Invalid JSON literal." }
            index += literal.length
            return value
        }

        private fun expect(ch: Char) {
            skipWhitespace()
            require(peek(ch)) { "Expected '$ch'." }
            index++
        }

        private fun peek(ch: Char): Boolean = index < source.length && source[index] == ch
    }
}
