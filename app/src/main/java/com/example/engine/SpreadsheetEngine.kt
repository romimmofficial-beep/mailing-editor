package com.example.engine

import com.example.data.model.TemplateField
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportedSpreadsheet(
    val fileName: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

object SpreadsheetEngine {

    /**
     * Generates a valid Office Open XML (.xlsx) workbook with royal-blue styled headers,
     * thin cell borders, generous column widths, and optional sample/existing rows.
     */
    fun writeXlsx(
        fields: List<TemplateField>,
        rows: List<Map<String, String>>,
        includeSampleIfEmpty: Boolean,
        output: OutputStream
    ) {
        val headers = fields.map { it.label.ifBlank { it.key } }
        val dataRows: List<List<String>> = when {
            rows.isNotEmpty() -> rows.map { row -> fields.map { f -> row[f.key].orEmpty() } }
            includeSampleIfEmpty -> listOf(fields.map { f -> f.sampleValue.ifBlank { "Contoh ${f.label}" } })
            else -> emptyList()
        }

        // Collect all shared strings
        val stringList = ArrayList<String>()
        val stringIndex = HashMap<String, Int>()
        fun intern(value: String): Int {
            return stringIndex.getOrPut(value) {
                val idx = stringList.size
                stringList.add(value)
                idx
            }
        }

        headers.forEach { intern(it) }
        dataRows.forEach { row -> row.forEach { intern(it) } }

        val maxCols = headers.size.coerceAtLeast(1)
        val lastColRef = colIndexToLetter(maxCols - 1)
        val lastRowNum = (dataRows.size + 1).coerceAtLeast(1)

        val colWidthsXml = buildString {
            append("<cols>")
            headers.forEachIndexed { idx, h ->
                val maxLen = maxOf(
                    h.length,
                    dataRows.maxOfOrNull { it.getOrNull(idx)?.length ?: 0 } ?: 12
                )
                val width = (maxLen + 6).coerceIn(14, 48)
                val colNum = idx + 1
                append("""<col min="$colNum" max="$colNum" width="$width" customWidth="1"/>""")
            }
            append("</cols>")
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<dimension ref="A1:$lastColRef$lastRowNum"/>""")
            append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
            append("""<sheetFormatPr defaultRowHeight="20"/>""")
            if (headers.isNotEmpty()) append(colWidthsXml)
            append("<sheetData>")

            // Header row (style s="1" = royal blue bold white text)
            append("""<row r="1" ht="26" customHeight="1">""")
            headers.forEachIndexed { cIdx, h ->
                val ref = "${colIndexToLetter(cIdx)}1"
                append("""<c r="$ref" t="s" s="1"><v>${intern(h)}</v></c>""")
            }
            append("</row>")

            // Data rows (style s="2" = regular bordered cell)
            dataRows.forEachIndexed { rIdx, row ->
                val rowNum = rIdx + 2
                append("""<row r="$rowNum" ht="21" customHeight="1">""")
                row.forEachIndexed { cIdx, cellVal ->
                    val ref = "${colIndexToLetter(cIdx)}$rowNum"
                    append("""<c r="$ref" t="s" s="2"><v>${intern(cellVal)}</v></c>""")
                }
                append("</row>")
            }

            append("</sheetData>")
            append("""<autoFilter ref="A1:$lastColRef$lastRowNum"/>""")
            append("</worksheet>")
        }

        val sharedStringsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${stringList.size}" uniqueCount="${stringList.size}">""")
            stringList.forEach { s ->
                append("""<si><t xml:space="preserve">${escapeXml(s)}</t></si>""")
            }
            append("</sst>")
        }

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
      <alignment horizontal="left" vertical="center" wrapText="1"/>
    </xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1">
      <alignment horizontal="left" vertical="center" wrapText="1"/>
    </xf>
  </cellXfs>
</styleSheet>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Data Surat" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
</Types>"""

        ZipOutputStream(output).use { zip ->
            fun put(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypesXml)
            put("_rels/.rels", rootRelsXml)
            put("xl/workbook.xml", workbookXml)
            put("xl/_rels/workbook.xml.rels", workbookRelsXml)
            put("xl/styles.xml", stylesXml)
            put("xl/sharedStrings.xml", sharedStringsXml)
            put("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    /**
     * Generates a UTF-8 BOM CSV file compatible with Microsoft Excel (Windows/macOS) and Google Sheets.
     */
    fun writeCsv(
        fields: List<TemplateField>,
        rows: List<Map<String, String>>,
        includeSampleIfEmpty: Boolean,
        output: OutputStream,
        delimiter: Char = ';'
    ) {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel Indonesia compatibility
        sb.appendLine(fields.joinToString(delimiter.toString()) { escapeCsv(it.label.ifBlank { it.key }, delimiter) })
        val dataRows = when {
            rows.isNotEmpty() -> rows.map { row -> fields.map { row[it.key].orEmpty() } }
            includeSampleIfEmpty -> listOf(fields.map { it.sampleValue.ifBlank { "Contoh ${it.label}" } })
            else -> emptyList()
        }
        dataRows.forEach { row ->
            sb.appendLine(row.joinToString(delimiter.toString()) { escapeCsv(it, delimiter) })
        }
        output.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
    }

    /**
     * Reads either .xlsx or .csv/.tsv spreadsheet files into headers + rows.
     */
    fun readSpreadsheet(fileName: String, input: InputStream): ImportedSpreadsheet {
        val bytes = input.readBytes()
        val lower = fileName.lowercase()
        val isZipXlsx = lower.endsWith(".xlsx") ||
            (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())

        return if (isZipXlsx) {
            parseXlsx(fileName, bytes)
        } else {
            val content = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
            parseCsv(fileName, content)
        }
    }

    private fun parseXlsx(fileName: String, bytes: ByteArray): ImportedSpreadsheet {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    entries[entry.name.lowercase()] = out.toByteArray()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedstrings.xml"]?.let { parseSharedStrings(String(it, StandardCharsets.UTF_8)) }
            ?: emptyList()

        // Find first worksheet path
        val sheetEntry = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }?.value
            ?: throw IllegalArgumentException("File Excel tidak memiliki lembar kerja (sheet) yang valid.")

        val grid = parseSheetRows(String(sheetEntry, StandardCharsets.UTF_8), sharedStrings)
            .filter { row -> row.any { it.isNotBlank() } }

        if (grid.isEmpty()) {
            return ImportedSpreadsheet(fileName, emptyList(), emptyList())
        }

        val maxCols = grid.maxOf { it.size }
        val normalized = grid.map { row ->
            if (row.size < maxCols) row + List(maxCols - row.size) { "" } else row
        }
        val headers = normalized.first().mapIndexed { idx, h -> h.trim().ifBlank { "Kolom ${idx + 1}" } }
        val rows = normalized.drop(1)
        return ImportedSpreadsheet(fileName, headers, rows)
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val result = ArrayList<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }
        var inSi = false
        var inT = false
        var current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "si" -> {
                        inSi = true
                        current = StringBuilder()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text)
                XmlPullParser.END_TAG -> when (tag) {
                    "t" -> inT = false
                    "si" -> {
                        result.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheetRows(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }

        var currentRow = LinkedHashMap<Int, String>()
        var currentColIdx = -1
        var cellType: String? = null
        var inValue = false
        var inInlineT = false
        var cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "row" -> {
                        currentRow = LinkedHashMap()
                        currentColIdx = -1
                    }
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r")
                        currentColIdx = if (!ref.isNullOrBlank()) colRefToIndex(ref) else currentColIdx + 1
                        cellType = parser.getAttributeValue(null, "t")
                        cellText = StringBuilder()
                    }
                    "v" -> inValue = true
                    "t" -> if (cellType == "inlineStr") inInlineT = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineT) {
                    cellText.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "v" -> inValue = false
                    "t" -> inInlineT = false
                    "c" -> {
                        val raw = cellText.toString()
                        val resolved = when (cellType) {
                            "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                            else -> raw
                        }
                        if (currentColIdx >= 0) {
                            currentRow[currentColIdx] = resolved.trim()
                        }
                        cellType = null
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val maxIdx = currentRow.keys.maxOrNull() ?: 0
                            rows.add(List(maxIdx + 1) { i -> currentRow[i].orEmpty() })
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseCsv(fileName: String, content: String): ImportedSpreadsheet {
        val lines = content.replace("\r\n", "\n").replace("\r", "\n")
        val firstLine = lines.lineSequence().firstOrNull { it.isNotBlank() } ?: return ImportedSpreadsheet(fileName, emptyList(), emptyList())
        val delimiter = when {
            fileName.lowercase().endsWith(".tsv") -> '\t'
            firstLine.count { it == ';' } >= firstLine.count { it == ',' } && firstLine.contains(';') -> ';'
            firstLine.count { it == '\t' } > firstLine.count { it == ',' } -> '\t'
            else -> ','
        }

        val parsedRows = ArrayList<List<String>>()
        val currentRow = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < lines.length) {
            val ch = lines[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < lines.length && lines[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(field.toString().trim())
                    field.setLength(0)
                }
                ch == '\n' -> {
                    currentRow.add(field.toString().trim())
                    field.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) {
                        parsedRows.add(ArrayList(currentRow))
                    }
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotBlank() }) {
                parsedRows.add(ArrayList(currentRow))
            }
        }

        if (parsedRows.isEmpty()) return ImportedSpreadsheet(fileName, emptyList(), emptyList())
        val maxCols = parsedRows.maxOf { it.size }
        val normalized = parsedRows.map { row ->
            if (row.size < maxCols) row + List(maxCols - row.size) { "" } else row
        }
        val headers = normalized.first().mapIndexed { idx, h -> h.ifBlank { "Kolom ${idx + 1}" } }
        return ImportedSpreadsheet(fileName, headers, normalized.drop(1))
    }

    private fun escapeCsv(value: String, delimiter: Char): String {
        val needsQuote = value.contains(delimiter) || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun colIndexToLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun colRefToIndex(ref: String): Int {
        var result = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                result = result * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) append(ch)
            }
        }
    }
}
