package com.example.engine

import android.util.Base64
import com.example.data.model.ExactReplacement
import com.example.data.model.FieldCodec
import com.example.data.model.TemplateField
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class RichDocxResult(
    val bodyTemplate: String,
    val htmlContent: String,
    val fields: List<TemplateField>,
    val blueCount: Int,
    val exactReplacements: List<ExactReplacement>,
    val pageMarginCss: String
)

object DocxRichEngine {

    private val P_RE = Regex("""<w:p\b[^>]*>[\s\S]*?</w:p>""", RegexOption.IGNORE_CASE)
    private val R_RE = Regex("""<w:r\b[^>]*>([\s\S]*?)</w:r>""", RegexOption.IGNORE_CASE)
    private val TBL_RE = Regex("""<w:tbl\b[^>]*>[\s\S]*?</w:tbl>""", RegexOption.IGNORE_CASE)
    private val BLOCK_RE = Regex("""<w:tbl\b[^>]*>[\s\S]*?</w:tbl>|<w:p\b[^>]*>[\s\S]*?</w:p>""", RegexOption.IGNORE_CASE)
    private val TR_RE = Regex("""<w:tr\b[^>]*>([\s\S]*?)</w:tr>""", RegexOption.IGNORE_CASE)
    private val TC_RE = Regex("""<w:tc\b[^>]*>([\s\S]*?)</w:tc>""", RegexOption.IGNORE_CASE)
    private val T_NODE_RE = Regex("""(<w:t(?:\s[^>]*)?>)([\s\S]*?)(</w:t>)""", RegexOption.IGNORE_CASE)
    private val TOKEN_RE = Regex("""\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}|\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})|\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\]""")

    fun parseRich(bytes: ByteArray): RichDocxResult {
        val entries = unzipEntries(bytes)
        val docBytes = entries["word/document.xml"]
            ?: throw IllegalArgumentException("File DOCX tidak mengandung word/document.xml yang valid.")
        val relsXml = entries["word/_rels/document.xml.rels"]?.let { String(it, StandardCharsets.UTF_8) }.orEmpty()
        val relsMap = parseRels(relsXml)

        val blueFields = LinkedHashMap<String, TemplateField>()
        var blueCount = 0

        fun onBlueDetected(field: TemplateField) {
            blueFields.putIfAbsent(field.key, field)
            blueCount++
        }

        val headerHtml = StringBuilder()
        entries.entries
            .filter { it.key.matches(Regex("""word/header\d*\.xml""", RegexOption.IGNORE_CASE)) }
            .forEach { (k, v) ->
                val relKey = k.replace(Regex("^word/", RegexOption.IGNORE_CASE), "word/_rels/") + ".rels"
                val hRels = entries[relKey]?.let { parseRels(String(it, StandardCharsets.UTF_8)) }.orEmpty()
                val (hHtml, hPlain) = convertSequence(String(v, StandardCharsets.UTF_8), entries, hRels, ::onBlueDetected)
                if (hPlain.isNotBlank() || hHtml.contains("<img")) {
                    headerHtml.append("""<div class="doc-header">$hHtml</div>""")
                }
            }

        val bodyXml = String(docBytes, StandardCharsets.UTF_8)
        val (bodyHtml, bodyPlain) = convertSequence(bodyXml, entries, relsMap, ::onBlueDetected)

        val footerHtml = StringBuilder()
        entries.entries
            .filter { it.key.matches(Regex("""word/footer\d*\.xml""", RegexOption.IGNORE_CASE)) }
            .forEach { (k, v) ->
                val relKey = k.replace(Regex("^word/", RegexOption.IGNORE_CASE), "word/_rels/") + ".rels"
                val fRels = entries[relKey]?.let { parseRels(String(it, StandardCharsets.UTF_8)) }.orEmpty()
                val (fHtml, fPlain) = convertSequence(String(v, StandardCharsets.UTF_8), entries, fRels, ::onBlueDetected)
                if (fPlain.isNotBlank() || fHtml.contains("<img")) {
                    footerHtml.append("""<div class="doc-footer">$fHtml</div>""")
                }
            }

        val (normalizedPlain, autoFields) = FieldCodec.autoDetectPlaceholders(bodyPlain)
        val mergedFields = LinkedHashMap<String, TemplateField>()
        blueFields.forEach { (k, v) -> mergedFields[k] = v }
        autoFields.forEach { f -> mergedFields.putIfAbsent(f.key, f) }

        val fullHtml = replaceTokensInHtml(
            headerHtml.toString() + bodyHtml + footerHtml.toString(),
            mergedFields
        )

        val pgMar = Regex("""<w:pgMar\b([^>]*)\/>""", RegexOption.IGNORE_CASE).find(bodyXml)?.groupValues?.get(1).orEmpty()
        val topPt = ((Regex("""w:top="(\d+)"""").find(pgMar)?.groupValues?.get(1)?.toIntOrNull() ?: 1080) / 20).coerceIn(24, 72)
        val leftPt = ((Regex("""w:left="(\d+)"""").find(pgMar)?.groupValues?.get(1)?.toIntOrNull() ?: 1080) / 20).coerceIn(24, 72)

        return RichDocxResult(
            bodyTemplate = normalizedPlain.trim(),
            htmlContent = fullHtml,
            fields = mergedFields.values.toList(),
            blueCount = blueCount,
            exactReplacements = blueFields.values.map { ExactReplacement(it.sampleValue, it.key) },
            pageMarginCss = "${topPt}pt ${leftPt}pt"
        )
    }

    /**
     * Clones the exact uploaded DOCX ZIP archive (keeping all images, headers, footers,
     * margins, fonts, styles, and tables intact) and replaces tokens across coalesced XML runs.
     */
    fun patchDocxBytes(
        originalBytes: ByteArray,
        row: Map<String, String>,
        fields: List<TemplateField>,
        exactReplacements: List<ExactReplacement>
    ): ByteArray {
        val labelMap = fields.associate { it.key to it.label }
        val sortedExact = exactReplacements
            .filter { it.originalText.isNotBlank() }
            .sortedByDescending { it.originalText.length }

        val out = ByteArrayOutputStream()
        ZipInputStream(ByteArrayInputStream(originalBytes)).use { zipIn ->
            ZipOutputStream(out).use { zipOut ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val data = zipIn.readBytes()
                    zipOut.putNextEntry(ZipEntry(entry.name))
                    if (entry.name.matches(Regex("""word/(document|header\d*|footer\d*)\.xml""", RegexOption.IGNORE_CASE))) {
                        val patched = patchXmlParagraphs(String(data, StandardCharsets.UTF_8), row, labelMap, sortedExact)
                        zipOut.write(patched.toByteArray(StandardCharsets.UTF_8))
                    } else {
                        zipOut.write(data)
                    }
                    zipOut.closeEntry()
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        }
        return out.toByteArray()
    }

    private fun patchXmlParagraphs(
        xml: String,
        row: Map<String, String>,
        labelMap: Map<String, String>,
        sortedExact: List<ExactReplacement>
    ): String {
        return P_RE.replace(xml) { pMatch ->
            val pXml = pMatch.value
            val slots = T_NODE_RE.findAll(pXml).toList()
            if (slots.isEmpty()) return@replace pXml

            val fullText = buildString {
                slots.forEach { append(decodeXml(it.groupValues[2])) }
            }

            var updated = fullText
            var changed = false

            for (ex in sortedExact) {
                if (updated.contains(ex.originalText)) {
                    val replacement = row[ex.fieldKey]?.takeIf { it.isNotBlank() }
                        ?: "[${labelMap[ex.fieldKey] ?: ex.fieldKey}]"
                    updated = updated.replace(ex.originalText, replacement)
                    changed = true
                }
            }

            updated = TOKEN_RE.replace(updated) { m ->
                val raw = (m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }).trim()
                if (raw.isBlank()) return@replace m.value
                val key = FieldCodec.sanitizeKey(raw)
                changed = true
                row[key]?.takeIf { it.isNotBlank() } ?: "[${labelMap[key] ?: raw}]"
            }

            if (!changed) return@replace pXml

            val sb = StringBuilder(pXml)
            for (i in slots.indices.reversed()) {
                val match = slots[i]
                val openRaw = match.groupValues[1]
                val openTag = if (openRaw.contains("xml:space")) openRaw else openRaw.dropLast(1) + """ xml:space="preserve">"""
                val chunk = if (i == 0) SpreadsheetEngine.escapeXml(updated) else ""
                sb.replace(match.range.first, match.range.last + 1, openTag + chunk + match.groupValues[3])
            }
            sb.toString()
        }
    }

    private fun convertSequence(
        xml: String,
        entries: Map<String, ByteArray>,
        relsMap: Map<String, String>,
        onBlue: (TemplateField) -> Unit
    ): Pair<String, String> {
        val htmlParts = ArrayList<String>()
        val plainParts = ArrayList<String>()
        BLOCK_RE.findAll(xml).forEach { m ->
            val chunk = m.value
            if (chunk.startsWith("<w:tbl", ignoreCase = true)) {
                val (th, tp) = convertTable(chunk, entries, relsMap, onBlue)
                htmlParts.add(th)
                plainParts.add(tp)
            } else {
                val (ph, pp) = convertParagraph(chunk, entries, relsMap, onBlue)
                htmlParts.add(ph)
                plainParts.add(pp)
            }
        }
        return htmlParts.joinToString("\n") to plainParts.joinToString("\n")
    }

    private fun convertTable(
        tblXml: String,
        entries: Map<String, ByteArray>,
        relsMap: Map<String, String>,
        onBlue: (TemplateField) -> Unit
    ): Pair<String, String> {
        val html = StringBuilder("""<table class="doc-table" style="width:100%;border-collapse:collapse;margin:8pt 0;">""")
        val plainRows = ArrayList<String>()
        val hasTblBorders = tblXml.contains("<w:tblBorders", ignoreCase = true)

        TR_RE.findAll(tblXml).forEach { tr ->
            html.append("<tr>")
            val cells = ArrayList<String>()
            TC_RE.findAll(tr.groupValues[1]).forEach { tc ->
                val tcXml = tc.groupValues[1]
                val tcPr = Regex("""<w:tcPr\b[^>]*>([\s\S]*?)</w:tcPr>""", RegexOption.IGNORE_CASE).find(tcXml)?.groupValues?.get(1).orEmpty()
                val span = Regex("""<w:gridSpan\b[^>]*w:val="(\d+)"""", RegexOption.IGNORE_CASE).find(tcPr)?.groupValues?.get(1)?.toIntOrNull()
                val fill = Regex("""<w:shd\b[^>]*w:fill="([0-9a-fA-F]{6})"""", RegexOption.IGNORE_CASE).find(tcPr)?.groupValues?.get(1)
                val border = if (hasTblBorders) "1px solid #cbd5e1" else "1px solid transparent"
                val bg = if (!fill.isNullOrBlank() && !fill.equals("AUTO", true)) ";background-color:#$fill" else ""
                val colspan = if (span != null && span > 1) """ colspan="$span"""" else ""

                val cellHtml = StringBuilder()
                val cellPlain = ArrayList<String>()
                P_RE.findAll(tcXml).forEach { pm ->
                    val (ph, pp) = convertParagraph(pm.value, entries, relsMap, onBlue)
                    cellHtml.append(ph)
                    if (pp.isNotBlank()) cellPlain.add(pp.trim())
                }
                html.append("""<td$colspan style="vertical-align:top;padding:4pt 6pt;border:$border$bg;">${cellHtml.ifEmpty { "<br/>" }}</td>""")
                cells.add(cellPlain.joinToString(" "))
            }
            html.append("</tr>")
            plainRows.add(cells.joinToString(" | "))
        }
        html.append("</table>")
        return html.toString() to plainRows.joinToString("\n")
    }

    private fun convertParagraph(
        pXml: String,
        entries: Map<String, ByteArray>,
        relsMap: Map<String, String>,
        onBlue: (TemplateField) -> Unit
    ): Pair<String, String> {
        val pPr = Regex("""<w:pPr\b[^>]*>([\s\S]*?)</w:pPr>""", RegexOption.IGNORE_CASE).find(pXml)?.groupValues?.get(1).orEmpty()
        val pCss = ArrayList<String>()
        when (Regex("""<w:jc\b[^>]*w:val="([^"]+)"""", RegexOption.IGNORE_CASE).find(pPr)?.groupValues?.get(1)?.lowercase()) {
            "center" -> pCss.add("text-align:center")
            "right", "end" -> pCss.add("text-align:right")
            "both", "distribute" -> pCss.add("text-align:justify")
        }
        val spacing = Regex("""<w:spacing\b([^>]*)\/>""", RegexOption.IGNORE_CASE).find(pPr)?.groupValues?.get(1).orEmpty()
        val before = Regex("""w:before="(\d+)"""").find(spacing)?.groupValues?.get(1)?.toIntOrNull()?.div(20) ?: 0
        val after = Regex("""w:after="(\d+)"""").find(spacing)?.groupValues?.get(1)?.toIntOrNull()?.div(20) ?: 4
        val line = Regex("""w:line="(\d+)"""").find(spacing)?.groupValues?.get(1)?.toIntOrNull()
        pCss.add("margin-top:${before}pt")
        pCss.add("margin-bottom:${after}pt")
        if (line != null && line >= 180) {
            pCss.add("line-height:${String.format("%.2f", (line / 240.0).coerceIn(1.05, 2.5))}")
        }
        if (Regex("""<w:pBdr\b[^>]*>[\s\S]*?<w:bottom\b[^>]*w:val="(?!none)[^"]+"""", RegexOption.IGNORE_CASE).containsMatchIn(pPr)) {
            pCss.add("border-bottom:2px solid #0f172a;padding-bottom:6pt")
        }

        val inner = StringBuilder()
        val plain = StringBuilder()
        R_RE.findAll(pXml).forEach { rMatch ->
            val rBody = rMatch.groupValues[1]
            val rPr = Regex("""<w:rPr\b[^>]*>([\s\S]*?)</w:rPr>""", RegexOption.IGNORE_CASE).find(rBody)?.groupValues?.get(1).orEmpty()

            // Embedded logo / image
            val imgId = Regex("""<a:blip\b[^>]*r:embed="([^"]+)"""", RegexOption.IGNORE_CASE).find(rBody)?.groupValues?.get(1)
                ?: Regex("""<v:imagedata\b[^>]*r:id="([^"]+)"""", RegexOption.IGNORE_CASE).find(rBody)?.groupValues?.get(1)
            if (imgId != null) {
                val target = relsMap[imgId]?.lowercase()
                val mediaBytes = target?.let { entries[it] }
                if (mediaBytes != null && target != null) {
                    val mime = guessMime(target)
                    val cx = Regex("""<wp:extent\b[^>]*cx="(\d+)"""", RegexOption.IGNORE_CASE).find(rBody)?.groupValues?.get(1)?.toLongOrNull()
                    val pxW = cx?.let { (it / 9525L).toInt().coerceIn(24, 520) } ?: 120
                    val b64 = Base64.encodeToString(mediaBytes, Base64.NO_WRAP)
                    inner.append("""<img src="data:$mime;base64,$b64" style="max-width:100%;width:${pxW}px;height:auto;vertical-align:middle;" alt="Gambar"/>""")
                    return@forEach
                }
            }

            // Text / tab / br
            val textBuf = StringBuilder()
            Regex("""<w:t(?:\s[^>]*)?>([\s\S]*?)</w:t>|<w:tab\s*/>|<w:br\s*/>""", RegexOption.IGNORE_CASE)
                .findAll(rBody)
                .forEach { tm ->
                    when {
                        tm.value.startsWith("<w:tab", true) -> textBuf.append("    ")
                        tm.value.startsWith("<w:br", true) -> textBuf.append("\n")
                        else -> textBuf.append(decodeXml(tm.groupValues[1]))
                    }
                }
            val txt = textBuf.toString()
            if (txt.isEmpty()) return@forEach

            val isBold = Regex("""<w:b(?:\s+w:val="(?!0|false)[^"]*"|\s*/>|>)""", RegexOption.IGNORE_CASE).containsMatchIn(rPr)
            val isItalic = Regex("""<w:i(?:\s+w:val="(?!0|false)[^"]*"|\s*/>|>)""", RegexOption.IGNORE_CASE).containsMatchIn(rPr)
            val isUnderline = Regex("""<w:u\b[^>]*w:val="(?!none)[^"]+"""", RegexOption.IGNORE_CASE).containsMatchIn(rPr)
            val isStrike = Regex("""<w:strike(?:\s+w:val="(?!0|false)[^"]*"|\s*/>|>)""", RegexOption.IGNORE_CASE).containsMatchIn(rPr)
            val colorHex = Regex("""<w:color\b[^>]*w:val="([0-9a-fA-F]{6})"""", RegexOption.IGNORE_CASE).find(rPr)?.groupValues?.get(1)
            val hlVal = Regex("""<w:highlight\b[^>]*w:val="([^"]+)"""", RegexOption.IGNORE_CASE).find(rPr)?.groupValues?.get(1)
            val shdHex = Regex("""<w:shd\b[^>]*w:fill="([0-9a-fA-F]{6})"""", RegexOption.IGNORE_CASE).find(rPr)?.groupValues?.get(1)
            val fontName = Regex("""<w:rFonts\b[^>]*w:(?:ascii|hAnsi)="([^"]+)"""", RegexOption.IGNORE_CASE).find(rPr)?.groupValues?.get(1)
            val szHalf = Regex("""<w:sz\b[^>]*w:val="(\d+)"""", RegexOption.IGNORE_CASE).find(rPr)?.groupValues?.get(1)?.toIntOrNull()

            val isBlue = (colorHex != null && isBlueHex(colorHex)) ||
                (shdHex != null && isBlueHex(shdHex)) ||
                (hlVal != null && hlVal.lowercase() in setOf("blue", "darkblue", "cyan", "darkcyan"))

            if (isBlue && txt.trim().length in 2..60 && !txt.contains("{{")) {
                val trimmed = txt.trim()
                val lead = txt.takeWhile { it.isWhitespace() }
                val trail = txt.takeLastWhile { it.isWhitespace() }
                val key = FieldCodec.sanitizeKey(trimmed)
                onBlue(TemplateField(key, trimmed, trimmed))
                inner.append(escHtml(lead))
                inner.append("""<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(trimmed)}</span>""")
                inner.append(escHtml(trail))
                plain.append(lead).append("{{").append(key).append("}}").append(trail)
            } else {
                val styleCss = buildList {
                    if (!fontName.isNullOrBlank()) add("font-family:'${escHtml(fontName)}',sans-serif")
                    if (szHalf != null) add("font-size:${szHalf / 2.0}pt")
                    if (!colorHex.isNullOrBlank()) add("color:#$colorHex")
                    if (!hlVal.isNullOrBlank()) highlightBg(hlVal)?.let { add("background-color:$it") }
                    if (!shdHex.isNullOrBlank() && !shdHex.equals("FFFFFF", true) && !shdHex.equals("AUTO", true)) {
                        add("background-color:#$shdHex")
                    }
                }.joinToString(";")

                var seg = escHtml(txt).replace("\n", "<br/>")
                if (styleCss.isNotEmpty()) seg = """<span style="$styleCss">$seg</span>"""
                if (isBold) seg = "<strong>$seg</strong>"
                if (isItalic) seg = "<em>$seg</em>"
                if (isUnderline) seg = "<u>$seg</u>"
                if (isStrike) seg = "<s>$seg</s>"
                inner.append(seg)
                plain.append(txt)
            }
        }

        val body = if (inner.isEmpty()) "<br/>" else inner.toString()
        return """<p style="${pCss.joinToString(";")}">$body</p>""" to plain.toString()
    }

    private fun replaceTokensInHtml(html: String, fields: MutableMap<String, TemplateField>): String {
        val re = Regex("""(<span class="var-pill"[\s\S]*?</span>|<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}|\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})|\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\])""")
        return re.replace(html) { m ->
            if (m.groupValues[1].isNotEmpty()) return@replace m.value
            val raw = (m.groupValues[3].ifBlank { m.groupValues[4] }.ifBlank { m.groupValues[5] }).trim()
            if (raw.isBlank()) return@replace m.value
            val key = FieldCodec.sanitizeKey(raw)
            val field = fields.getOrPut(key) { TemplateField(key, raw, raw) }
            """<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(field.label)}</span>"""
        }
    }

    private fun unzipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) map[entry.name.lowercase()] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return map
    }

    private fun parseRels(xml: String): Map<String, String> {
        val map = HashMap<String, String>()
        Regex("""<Relationship\b([^>]*)/?>""", RegexOption.IGNORE_CASE).findAll(xml).forEach { m ->
            val attrs = m.groupValues[1]
            val id = Regex("""\bId="([^"]+)"""", RegexOption.IGNORE_CASE).find(attrs)?.groupValues?.get(1)
            val target = Regex("""\bTarget="([^"]+)"""", RegexOption.IGNORE_CASE).find(attrs)?.groupValues?.get(1)
            if (id != null && target != null) {
                val clean = target.replace(Regex("^/?word/", RegexOption.IGNORE_CASE), "").removePrefix("./")
                map[id] = "word/" + clean.trimStart('/')
            }
        }
        return map
    }

    private fun highlightBg(name: String): String? = when (name.lowercase()) {
        "yellow" -> "#fef08a"
        "green" -> "#bbf7d0"
        "cyan" -> "#a5f3fc"
        "magenta" -> "#f5d0fe"
        "blue" -> "#dbeafe"
        "red" -> "#fecaca"
        "darkblue" -> "#bfdbfe"
        "lightgray" -> "#e2e8f0"
        "darkgray" -> "#cbd5e1"
        else -> null
    }

    private fun guessMime(path: String): String = when {
        path.endsWith(".png") -> "image/png"
        path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
        path.endsWith(".gif") -> "image/gif"
        path.endsWith(".webp") -> "image/webp"
        else -> "application/octet-stream"
    }

    private fun isBlueHex(raw: String): Boolean {
        val hex = raw.trim().removePrefix("#").uppercase()
        if (hex.length != 6 || hex == "AUTO" || hex == "FFFFFF" || hex == "000000") return false
        val r = hex.substring(0, 2).toIntOrNull(16) ?: return false
        val g = hex.substring(2, 4).toIntOrNull(16) ?: return false
        val b = hex.substring(4, 6).toIntOrNull(16) ?: return false
        return b >= 140 && (b - r) >= 25
    }

    private fun escHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun decodeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
