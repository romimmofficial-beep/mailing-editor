package com.example

import com.example.data.local.SampleTemplates
import com.example.data.model.FieldCodec
import com.example.data.model.TemplateField
import com.example.engine.LetterExportEngine
import com.example.engine.SpreadsheetEngine
import com.example.engine.TemplateImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuratMasalEngineTest {

    @Test
    fun autoDetectPlaceholdersConvertsCurlyBracketAndUnderscores() {
        val raw = "Kepada {Nama Penerima} di [Nama Instansi], nomor ____."
        val (converted, fields) = FieldCodec.autoDetectPlaceholders(raw)

        assertTrue(converted.contains("{{nama_penerima}}"))
        assertTrue(converted.contains("{{nama_instansi}}"))
        assertTrue(converted.contains("{{isian_1}}"))
        assertEquals(3, fields.size)
    }

    @Test
    fun xlsxWriteAndReadRoundTripPreservesHeadersAndIndonesianValues() {
        val fields = listOf(
            TemplateField("nama_penerima", "Nama Penerima", "Budi Santoso"),
            TemplateField("instansi", "Instansi", "CV Maju Bersama"),
            TemplateField("nilai", "Nilai Kontrak", "Rp 15.000.000")
        )
        val rows = listOf(
            mapOf(
                "nama_penerima" to "Siti Rahmawati",
                "instansi" to "PT Sinar & Abadi",
                "nilai" to "Rp 24.500.000"
            ),
            mapOf(
                "nama_penerima" to "Hendra Wijaya",
                "instansi" to "Koperasi Sejahtera",
                "nilai" to "Rp 8.750.000"
            )
        )

        val baos = ByteArrayOutputStream()
        SpreadsheetEngine.writeXlsx(fields, rows, includeSampleIfEmpty = false, output = baos)
        val bytes = baos.toByteArray()
        assertTrue("Expected non-empty XLSX bytes", bytes.size > 500)

        val imported = SpreadsheetEngine.readSpreadsheet("data_uji.xlsx", ByteArrayInputStream(bytes))
        assertEquals(listOf("Nama Penerima", "Instansi", "Nilai Kontrak"), imported.headers)
        assertEquals(2, imported.rows.size)
        assertEquals("Siti Rahmawati", imported.rows[0][0])
        assertEquals("PT Sinar & Abadi", imported.rows[0][1])
        assertEquals("Rp 8.750.000", imported.rows[1][2])
    }

    @Test
    fun csvSemicolonRoundTripHandlesQuotedValues() {
        val fields = listOf(
            TemplateField("nama", "Nama Lengkap"),
            TemplateField("catatan", "Catatan")
        )
        val rows = listOf(
            mapOf("nama" to "Rina Kartika", "catatan" to "Hadir; bawa \"dokumen\"")
        )
        val baos = ByteArrayOutputStream()
        SpreadsheetEngine.writeCsv(fields, rows, includeSampleIfEmpty = false, output = baos)

        val imported = SpreadsheetEngine.readSpreadsheet("uji.csv", ByteArrayInputStream(baos.toByteArray()))
        assertEquals(listOf("Nama Lengkap", "Catatan"), imported.headers)
        assertEquals("Hadir; bawa \"dokumen\"", imported.rows[0][1])
    }

    @Test
    fun docxImporterDetectsBlueHighlightedAndBlueColoredRuns() {
        val docXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    <w:p>
      <w:r><w:t>Kepada Yth. </w:t></w:r>
      <w:r><w:rPr><w:highlight w:val="blue"/></w:rPr><w:t>Nama Penerima</w:t></w:r>
    </w:p>
    <w:p>
      <w:r><w:t>Acara di </w:t></w:r>
      <w:r><w:rPr><w:color w:val="1D4ED8"/></w:rPr><w:t>Kota Tujuan</w:t></w:r>
    </w:p>
  </w:body>
</w:document>"""

        val docxBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zip ->
                zip.putNextEntry(ZipEntry("word/document.xml"))
                zip.write(docXml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }.toByteArray()

        val imported = TemplateImporter.importTemplate("undangan_biru.docx", ByteArrayInputStream(docxBytes))
        assertEquals(2, imported.blueHighlightedCount)
        assertTrue(imported.bodyTemplate.contains("{{nama_penerima}}"))
        assertTrue(imported.bodyTemplate.contains("{{kota_tujuan}}"))
        assertEquals(2, imported.detectedFields.size)
    }

    @Test
    fun bulkDocxZipExportsOneValidDocxPerRecipient() {
        val project = SampleTemplates.initialProjects().first()
        val zipBytes = ByteArrayOutputStream().apply {
            LetterExportEngine.writeBulkDocxZip(project, this)
        }.toByteArray()

        val entries = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                val inner = zip.readBytes()
                assertTrue("DOCX entry ${entry.name} should be valid zip", inner.size > 200)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        assertEquals(project.rows.size, entries.size)
        assertTrue(entries.all { it.endsWith(".docx") })
    }

    @Test
    fun docxRichEnginePreservesExactFormattingAndPatchesSplitRunsAndHeaders() {
        val docXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    <w:p>
      <w:pPr><w:jc w:val="center"/></w:pPr>
      <w:r><w:rPr><w:b/></w:rPr><w:t>UNDANGAN RESMI</w:t></w:r>
    </w:p>
    <w:p>
      <w:r><w:t>Kepada Yth. </w:t></w:r>
      <w:r><w:t>{na</w:t></w:r>
      <w:r><w:t>ma}</w:t></w:r>
      <w:r><w:t> di Jakarta</w:t></w:r>
    </w:p>
    <w:tbl><w:tr><w:tc><w:p><w:r><w:t>Agenda</w:t></w:r></w:p></w:tc></w:tr></w:tbl>
  </w:body>
</w:document>"""
        val hdrXml = """<?xml version="1.0" encoding="UTF-8"?><w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:p><w:r><w:t>KOP {instansi}</w:t></w:r></w:p></w:hdr>"""
        val ftrXml = """<?xml version="1.0" encoding="UTF-8"?><w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:p><w:r><w:t>Footer {instansi}</w:t></w:r></w:p></w:ftr>"""

        val docxBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zip ->
                zip.putNextEntry(ZipEntry("word/document.xml"))
                zip.write(docXml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("word/header1.xml"))
                zip.write(hdrXml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("word/footer1.xml"))
                zip.write(ftrXml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }.toByteArray()

        val patched = com.example.engine.DocxRichEngine.patchDocxBytes(
            originalBytes = docxBytes,
            fields = listOf(
                TemplateField("nama", "Nama", ""),
                TemplateField("instansi", "Instansi", ""),
                TemplateField("kota", "Kota", "")
            ),
            row = mapOf(
                "nama" to "Dewi Lestari",
                "instansi" to "PT Karya Mandiri",
                "kota" to "Yogyakarta"
            ),
            exactReplacements = listOf(
                com.example.data.model.ExactReplacement("Jakarta", "kota")
            )
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(patched)).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                entries[e.name] = String(zip.readBytes(), StandardCharsets.UTF_8)
                zip.closeEntry()
                e = zip.nextEntry
            }
        }

        val outDoc = entries["word/document.xml"].orEmpty()
        assertTrue(outDoc.contains("Dewi Lestari"))
        assertTrue(outDoc.contains("Yogyakarta"))
        assertTrue(outDoc.contains("""w:val="center""""))
        assertTrue(outDoc.contains("<w:b/>"))
        assertTrue(outDoc.contains("<w:tbl>"))
        assertTrue(entries["word/header1.xml"].orEmpty().contains("PT Karya Mandiri"))
        assertTrue(entries["word/footer1.xml"].orEmpty().contains("PT Karya Mandiri"))
    }
}
