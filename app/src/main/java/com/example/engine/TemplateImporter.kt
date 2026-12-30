package com.example.engine

import com.example.data.model.ExactReplacement
import com.example.data.model.FieldCodec
import com.example.data.model.TemplateField
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

data class ImportedTemplate(
    val title: String,
    val fileName: String,
    val bodyTemplate: String,
    val detectedFields: List<TemplateField>,
    val blueHighlightedCount: Int,
    val htmlContent: String = "",
    val originalDocxBytes: ByteArray? = null,
    val exactReplacements: List<ExactReplacement> = emptyList(),
    val pageMarginCss: String? = null
)

object TemplateImporter {

    fun importTemplate(fileName: String, input: InputStream): ImportedTemplate {
        val bytes = input.readBytes()
        val lower = fileName.lowercase()
        val cleanTitle = fileName
            .substringBeforeLast('.')
            .replace(Regex("[_\\-]+"), " ")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { "Template Surat Baru" }

        val isZipDocx = lower.endsWith(".docx") ||
            (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())

        return when {
            isZipDocx -> {
                val rich = DocxRichEngine.parseRich(bytes)
                ImportedTemplate(
                    title = cleanTitle,
                    fileName = fileName,
                    bodyTemplate = rich.bodyTemplate,
                    detectedFields = rich.fields,
                    blueHighlightedCount = rich.blueCount,
                    htmlContent = rich.htmlContent,
                    originalDocxBytes = bytes,
                    exactReplacements = rich.exactReplacements,
                    pageMarginCss = rich.pageMarginCss
                )
            }
            lower.endsWith(".html") || lower.endsWith(".htm") -> parseHtml(cleanTitle, fileName, String(bytes, StandardCharsets.UTF_8))
            else -> parsePlainText(cleanTitle, fileName, String(bytes, StandardCharsets.UTF_8))
        }
    }

    private fun parseDocx(title: String, fileName: String, bytes: ByteArray): ImportedTemplate {
        var docXml: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    docXml = String(out.toByteArray(), StandardCharsets.UTF_8)
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val xml = docXml ?: throw IllegalArgumentException("File DOCX tidak mengandung word/document.xml yang valid.")
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }

        val paragraphs = ArrayList<String>()
        val blueFields = LinkedHashMap<String, TemplateField>()
        var blueCount = 0

        var inParagraph = false
        var inRun = false
        var inText = false
        var runIsBlue = false
        val paraBuilder = StringBuilder()
        val runText = StringBuilder()

        fun flushRun() {
            val txt = runText.toString()
            if (txt.isEmpty()) return
            if (runIsBlue && txt.trim().length in 2..60 && !txt.contains("{{")) {
                val trimmed = txt.trim()
                val leading = txt.takeWhile { it.isWhitespace() }
                val trailing = txt.takeLastWhile { it.isWhitespace() }
                val key = FieldCodec.sanitizeKey(trimmed)
                blueFields.putIfAbsent(key, TemplateField(key = key, label = trimmed, sampleValue = trimmed))
                paraBuilder.append(leading).append("{{").append(key).append("}}").append(trailing)
                blueCount++
            } else {
                paraBuilder.append(txt)
            }
            runText.setLength(0)
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "p" -> {
                        inParagraph = true
                        paraBuilder.setLength(0)
                    }
                    "r" -> if (inParagraph) {
                        inRun = true
                        runIsBlue = false
                        runText.setLength(0)
                    }
                    "highlight" -> if (inRun) {
                        val valAttr = parser.getAttributeValue(null, "w:val")
                            ?: parser.getAttributeValue(null, "val")
                            ?: ""
                        if (valAttr.lowercase() in setOf("blue", "darkblue", "cyan", "darkcyan")) {
                            runIsBlue = true
                        }
                    }
                    "shd" -> if (inRun) {
                        val fill = parser.getAttributeValue(null, "w:fill")
                            ?: parser.getAttributeValue(null, "fill")
                            ?: ""
                        if (isBlueHex(fill)) runIsBlue = true
                    }
                    "color" -> if (inRun) {
                        val colorVal = parser.getAttributeValue(null, "w:val")
                            ?: parser.getAttributeValue(null, "val")
                            ?: ""
                        if (isBlueHex(colorVal)) runIsBlue = true
                    }
                    "t" -> if (inRun) inText = true
                    "tab" -> if (inRun) runText.append("\t")
                    "br" -> if (inRun) runText.append("\n")
                }
                XmlPullParser.TEXT -> if (inText) {
                    runText.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "t" -> inText = false
                    "r" -> if (inRun) {
                        flushRun()
                        inRun = false
                    }
                    "p" -> if (inParagraph) {
                        paragraphs.add(paraBuilder.toString())
                        inParagraph = false
                    }
                }
            }
            event = parser.next()
        }

        val rawBody = paragraphs.joinToString("\n").trim()
        val (normalizedBody, autoFields) = FieldCodec.autoDetectPlaceholders(rawBody)
        val mergedFields = LinkedHashMap<String, TemplateField>()
        blueFields.forEach { (k, v) -> mergedFields[k] = v }
        autoFields.forEach { f -> mergedFields.putIfAbsent(f.key, f) }

        return ImportedTemplate(
            title = title,
            fileName = fileName,
            bodyTemplate = normalizedBody,
            detectedFields = mergedFields.values.toList(),
            blueHighlightedCount = blueCount
        )
    }

    private fun parseHtml(title: String, fileName: String, html: String): ImportedTemplate {
        val blueFields = LinkedHashMap<String, TemplateField>()
        var blueCount = 0

        // Convert blue-highlighted spans or <mark> tags into {{field}}
        val spanRegex = Regex(
            """<(span|mark)[^>]*?(?:blue|#[0-9a-fA-F]{6})[^>]*?>(.*?)</\1>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val markRegex = Regex("""<mark[^>]*>(.*?)</mark>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

        var text = html
            .replace(Regex("""<style.*?</style>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("""<script.*?</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")

        text = spanRegex.replace(text) { m ->
            val inner = m.groupValues[2].replace(Regex("<[^>]+>"), "").trim()
            if (inner.length in 2..60 && !inner.contains("{{")) {
                val key = FieldCodec.sanitizeKey(inner)
                blueFields.putIfAbsent(key, TemplateField(key, inner, inner))
                blueCount++
                "{{$key}}"
            } else inner
        }
        text = markRegex.replace(text) { m ->
            val inner = m.groupValues[1].replace(Regex("<[^>]+>"), "").trim()
            if (inner.length in 2..60 && !inner.contains("{{")) {
                val key = FieldCodec.sanitizeKey(inner)
                blueFields.putIfAbsent(key, TemplateField(key, inner, inner))
                blueCount++
                "{{$key}}"
            } else inner
        }

        val plain = text
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p>|</div>|</tr>|</li>|</h[1-6]>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

        val (normalized, autoFields) = FieldCodec.autoDetectPlaceholders(plain)
        val merged = LinkedHashMap<String, TemplateField>()
        blueFields.forEach { (k, v) -> merged[k] = v }
        autoFields.forEach { f -> merged.putIfAbsent(f.key, f) }

        return ImportedTemplate(title, fileName, normalized, merged.values.toList(), blueCount)
    }

    private fun parsePlainText(title: String, fileName: String, content: String): ImportedTemplate {
        val cleaned = content.removePrefix("\uFEFF").replace("\r\n", "\n").trim()
        val (normalized, fields) = FieldCodec.autoDetectPlaceholders(cleaned)
        return ImportedTemplate(
            title = title,
            fileName = fileName,
            bodyTemplate = normalized,
            detectedFields = fields,
            blueHighlightedCount = 0
        )
    }

    private fun isBlueHex(raw: String): Boolean {
        val hex = raw.trim().removePrefix("#").uppercase()
        if (hex.length != 6 || hex == "AUTO" || hex == "FFFFFF" || hex == "000000") return false
        val r = hex.substring(0, 2).toIntOrNull(16) ?: return false
        val g = hex.substring(2, 4).toIntOrNull(16) ?: return false
        val b = hex.substring(4, 6).toIntOrNull(16) ?: return false
        // Noticeably blue-dominant (covers royal blue, cobalt, sky highlight, light blue shading)
        return b >= 140 && (b - r) >= 25
    }
}
