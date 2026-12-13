package com.example.util

import com.example.domain.NewProductDraft

object CsvImportHelper {

    data class ImeiImportResult(
        val validImeis: List<String>,
        val invalidCount: Int
    )

    fun parseProductCsv(csvText: String): List<NewProductDraft> {
        val lines = csvText.lineSequence()
            .map { it.trim().trimStart('\uFEFF') }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val firstCells = parseCsvRow(lines.first()).map { it.lowercase().trim() }
        val hasHeader = firstCells.any {
            it.contains("name") || it.contains("product") || it.contains("price") || it.contains("মডেল")
        }
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val drafts = mutableListOf<NewProductDraft>()
        for (line in dataLines) {
            val cols = parseCsvRow(line)
            if (cols.isEmpty()) continue
            val name = cols.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) continue
            val model = cols.getOrNull(1)?.trim()?.ifBlank { null }
            val priceRaw = cols.getOrNull(2)?.replace(Regex("[^0-9.]"), "") ?: "0"
            val price = priceRaw.toDoubleOrNull()?.takeIf { it >= 0.0 } ?: 0.0
            val typeRaw = cols.getOrNull(3)?.trim()?.lowercase().orEmpty()
            val isSmart = when {
                typeRaw.isEmpty() -> true
                typeRaw.contains("button") || typeRaw.contains("feature") || typeRaw == "false" || typeRaw == "0" || typeRaw == "no" -> false
                else -> true
            }
            val threshold = cols.getOrNull(4)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            drafts.add(
                NewProductDraft(
                    name = name,
                    model = model,
                    sellingPrice = price,
                    isSmartphone = isSmart,
                    lowStockThreshold = threshold
                )
            )
        }
        return drafts
    }

    fun parseImeiList(text: String): ImeiImportResult {
        val valid = linkedSetOf<String>()
        var invalid = 0
        val tokens = text.split(Regex("[\\r\\n,;\\t ]+"))
            .map { it.trim().trimStart('\uFEFF').trim('"') }
            .filter { it.isNotBlank() }

        for (token in tokens) {
            // Skip common CSV headers like "imei", "serial", etc.
            if (token.none { it.isDigit() }) continue
            val extracted = Formatters.extractAllValidImeis(token)
            if (extracted.isNotEmpty()) {
                valid.addAll(extracted)
            } else {
                val clean = Formatters.extractImei(token)
                if (Formatters.isValidImeiFormat(clean)) {
                    valid.add(clean)
                } else {
                    invalid++
                }
            }
        }
        return ImeiImportResult(valid.toList(), invalid)
    }

    internal fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}
