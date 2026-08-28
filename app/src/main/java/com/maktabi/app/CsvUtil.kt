package com.maktabi.app

/** Standalone CSV helpers: escaping values for export and parsing imported rows. */
object CsvUtil {

    /** Wraps a value in quotes, escaping embedded quotes by doubling them. */
    fun escape(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    /** Parses a single CSV line into its values, honoring quoted fields and escaped quotes. */
    fun parseRow(line: String): List<String> {
        val values = mutableListOf<String>()
        val value = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val character = line[index]
            if (character == '"') {
                if (quoted && index + 1 < line.length && line[index + 1] == '"') { value.append('"'); index++ } else quoted = !quoted
            } else if (character == ',' && !quoted) { values.add(value.toString()); value.clear() } else value.append(character)
            index++
        }
        values.add(value.toString())
        return values
    }
}
