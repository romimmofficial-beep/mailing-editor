package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class TemplateField(
    val key: String,
    val label: String,
    val sampleValue: String = ""
)

data class ExactReplacement(
    val originalText: String,
    val fieldKey: String
)

data class LetterProject(
    val id: Long = 0L,
    val title: String,
    val category: String = "Surat Resmi",
    val letterheadTitle: String = "",
    val letterheadSubtitle: String = "",
    val letterheadAddress: String = "",
    val bodyTemplate: String = "",
    val htmlContent: String = "",
    val originalDocxPath: String? = null,
    val exactReplacements: List<ExactReplacement> = emptyList(),
    val pageMarginCss: String? = null,
    val fontStyle: String = FONT_SERIF,
    val fields: List<TemplateField> = emptyList(),
    val rows: List<Map<String, String>> = emptyList(),
    val sourceFileName: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val activeFieldKeys: List<String>
        get() = fields.map { it.key }

    val hasExactDocx: Boolean
        get() = !originalDocxPath.isNullOrBlank()

    fun missingCellsCount(): Int {
        if (fields.isEmpty() || rows.isEmpty()) return 0
        return rows.sumOf { row -> fields.count { row[it.key].isNullOrBlank() } }
    }

    fun missingFieldsForRow(index: Int): List<TemplateField> {
        val row = rows.getOrNull(index) ?: return fields
        return fields.filter { row[it.key].isNullOrBlank() }
    }

    companion object {
        const val FONT_SERIF = "serif"
        const val FONT_SANS = "sans"
    }
}

object FieldCodec {
    private val TAG_REGEX = Regex("\\{\\{\\s*([a-zA-Z0-9_\\- ]+?)\\s*\\}\\}")
    private val SINGLE_TAG_REGEX = Regex("\\{(?!\\{)\\s*([a-zA-Z0-9_\\- ]+?)\\s*\\}(?!\\})")
    private val BRACKET_TAG_REGEX = Regex("\\[\\s*([a-zA-Z0-9_\\- ]{2,40}?)\\s*\\]")

    fun sanitizeKey(raw: String): String {
        val normalized = raw
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return if (normalized.isBlank()) "kolom_${System.currentTimeMillis() % 1000}" else normalized
    }

    fun keyToLabel(key: String): String {
        return key.split('_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            .ifBlank { "Kolom" }
    }

    fun extractTagKeys(text: String): List<String> {
        val ordered = LinkedHashSet<String>()
        TAG_REGEX.findAll(text).forEach { match ->
            ordered.add(sanitizeKey(match.groupValues[1]))
        }
        return ordered.toList()
    }

    /**
     * Converts single-brace `{nama}` and bracket `[Nama Penerima]` tokens into canonical `{{nama}}`
     * tags and returns the updated text plus newly discovered TemplateFields.
     */
    fun autoDetectPlaceholders(text: String): Pair<String, List<TemplateField>> {
        val discovered = LinkedHashMap<String, TemplateField>()
        var updated = text

        // Normalize existing {{...}}
        updated = TAG_REGEX.replace(updated) { match ->
            val raw = match.groupValues[1].trim()
            val key = sanitizeKey(raw)
            discovered.putIfAbsent(key, TemplateField(key = key, label = keyToLabel(key), sampleValue = raw))
            "{{$key}}"
        }

        // Convert {...}
        updated = SINGLE_TAG_REGEX.replace(updated) { match ->
            val raw = match.groupValues[1].trim()
            val key = sanitizeKey(raw)
            discovered.putIfAbsent(key, TemplateField(key = key, label = keyToLabel(raw), sampleValue = raw))
            "{{$key}}"
        }

        // Convert [...]
        updated = BRACKET_TAG_REGEX.replace(updated) { match ->
            val raw = match.groupValues[1].trim()
            val key = sanitizeKey(raw)
            discovered.putIfAbsent(key, TemplateField(key = key, label = keyToLabel(raw), sampleValue = raw))
            "{{$key}}"
        }

        // Convert blank underscores (____) into numbered tags
        var blankIdx = 1
        updated = Regex("_{3,}").replace(updated) {
            val key = "isian_$blankIdx"
            blankIdx++
            discovered.putIfAbsent(key, TemplateField(key = key, label = "Isian ${blankIdx - 1}", sampleValue = ""))
            "{{$key}}"
        }

        return updated to discovered.values.toList()
    }

    fun mergeText(
        template: String,
        row: Map<String, String>,
        fields: List<TemplateField>,
        fallbackToTag: Boolean = true
    ): String {
        val labelMap = fields.associate { it.key to it.label }
        return TAG_REGEX.replace(template) { match ->
            val key = sanitizeKey(match.groupValues[1])
            val value = row[key]?.trim()
            when {
                !value.isNullOrEmpty() -> value
                fallbackToTag -> "[${labelMap[key] ?: keyToLabel(key)}]"
                else -> ""
            }
        }
    }

    fun encodeFields(fields: List<TemplateField>): String {
        val arr = JSONArray()
        fields.forEach { field ->
            arr.put(
                JSONObject().apply {
                    put("key", field.key)
                    put("label", field.label)
                    put("sampleValue", field.sampleValue)
                }
            )
        }
        return arr.toString()
    }

    fun decodeFields(json: String): List<TemplateField> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TemplateField(
                    key = obj.optString("key"),
                    label = obj.optString("label"),
                    sampleValue = obj.optString("sampleValue")
                )
            }.filter { it.key.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encodeRows(rows: List<Map<String, String>>): String {
        val arr = JSONArray()
        rows.forEach { row ->
            val obj = JSONObject()
            row.forEach { (k, v) -> obj.put(k, v) }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeRows(json: String): List<Map<String, String>> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val map = LinkedHashMap<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = obj.optString(k, "")
                }
                map
            }
        }.getOrDefault(emptyList())
    }

    fun encodeExactReplacements(list: List<ExactReplacement>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("originalText", item.originalText)
                    put("fieldKey", item.fieldKey)
                }
            )
        }
        return arr.toString()
    }

    fun decodeExactReplacements(json: String): List<ExactReplacement> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ExactReplacement(
                    originalText = obj.optString("originalText"),
                    fieldKey = obj.optString("fieldKey")
                )
            }.filter { it.originalText.isNotBlank() && it.fieldKey.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
