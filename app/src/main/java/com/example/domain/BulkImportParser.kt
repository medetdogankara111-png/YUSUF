package com.example.domain

sealed interface ParsedLineStatus {
    data object Valid : ParsedLineStatus
    data object DuplicateInDatabase : ParsedLineStatus
    data object DuplicateInBatch : ParsedLineStatus
    data class Invalid(val reason: String) : ParsedLineStatus
}

data class BulkPreviewItem(
    val rawLine: String,
    val english: String,
    val turkish: String,
    val exampleSentence: String = "",
    val category: String = "Genel",
    val status: ParsedLineStatus
)

object BulkImportParser {
    private val separators = listOf(" - ", " – ", " — ", " : ", ": ", " ; ", "; ", " = ", "\t")

    fun parse(
        rawText: String,
        existingEnglishNormalized: Set<String>,
        defaultCategory: String = "Genel"
    ): List<BulkPreviewItem> {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val seenInBatch = mutableSetOf<String>()
        val results = mutableListOf<BulkPreviewItem>()

        for (line in lines) {
            val parsed = parseSingleLine(line, defaultCategory)
            if (parsed == null) {
                results.add(
                    BulkPreviewItem(
                        rawLine = line,
                        english = "",
                        turkish = "",
                        status = ParsedLineStatus.Invalid("Geçersiz biçim. Örnek: Abandon - Terk etmek")
                    )
                )
                continue
            }

            val (eng, tr, ex, cat) = parsed
            val norm = eng.trim().lowercase()
            val status = when {
                norm.isEmpty() || tr.trim().isEmpty() ->
                    ParsedLineStatus.Invalid("İngilizce ve Türkçe alanları boş olamaz")
                existingEnglishNormalized.contains(norm) ->
                    ParsedLineStatus.DuplicateInDatabase
                !seenInBatch.add(norm) ->
                    ParsedLineStatus.DuplicateInBatch
                else -> ParsedLineStatus.Valid
            }

            results.add(
                BulkPreviewItem(
                    rawLine = line,
                    english = eng.trim(),
                    turkish = tr.trim(),
                    exampleSentence = ex.trim(),
                    category = cat.trim().ifEmpty { defaultCategory },
                    status = status
                )
            )
        }
        return results
    }

    private data class Quad(
        val english: String,
        val turkish: String,
        val example: String,
        val category: String
    )

    private fun parseSingleLine(line: String, defaultCategory: String): Quad? {
        // Skip CSV header if pasted
        val lower = line.lowercase()
        if (lower.startsWith("english,turkish") || lower.startsWith("kelime,anlam")) {
            return null
        }

        for (sep in separators) {
            val idx = line.indexOf(sep)
            if (idx > 0) {
                val left = line.substring(0, idx).trim()
                val right = line.substring(idx + sep.length).trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    // Check optional | or // for example sentence
                    val pipeParts = right.split("|").map { it.trim() }
                    return if (pipeParts.size >= 2) {
                        Quad(
                            english = left,
                            turkish = pipeParts[0],
                            example = pipeParts.getOrNull(1).orEmpty(),
                            category = pipeParts.getOrNull(2).orEmpty().ifEmpty { defaultCategory }
                        )
                    } else {
                        Quad(left, right, "", defaultCategory)
                    }
                }
            }
        }

        // Fallback: hyphen without spaces if single hyphen exists
        val hyphenCount = line.count { it == '-' }
        if (hyphenCount == 1) {
            val idx = line.indexOf('-')
            val left = line.substring(0, idx).trim()
            val right = line.substring(idx + 1).trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                return Quad(left, right, "", defaultCategory)
            }
        }

        // Fallback: CSV line with commas (outside quotes)
        val csvCols = parseCsvRow(line)
        if (csvCols.size >= 2 && csvCols[0].isNotBlank() && csvCols[1].isNotBlank()) {
            return Quad(
                english = csvCols[0].trim(),
                turkish = csvCols[1].trim(),
                example = csvCols.getOrNull(2)?.trim().orEmpty(),
                category = csvCols.getOrNull(3)?.trim()?.ifEmpty { defaultCategory } ?: defaultCategory
            )
        }

        return null
    }

    fun parseCsvRow(line: String): List<String> {
        val cols = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    cols.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        cols.add(current.toString())
        return cols
    }
}
