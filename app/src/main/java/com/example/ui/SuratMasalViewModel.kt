package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SuratMasalDatabase
import com.example.data.model.FieldCodec
import com.example.data.model.LetterProject
import com.example.data.model.TemplateField
import com.example.data.repository.LetterRepository
import com.example.engine.ImportedSpreadsheet
import com.example.engine.LetterExportEngine
import com.example.engine.SpreadsheetEngine
import com.example.engine.TemplateImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

enum class AppTab(val label: String) {
    TEMPLATES("Template"),
    EDITOR("Editor"),
    DATA("Data Massal"),
    PREVIEW("Pratinjau")
}

enum class DataInputMode { MANUAL, IMPORT }

data class PendingImportState(
    val spreadsheet: ImportedSpreadsheet,
    /** Maps template field key -> selected column index in imported spreadsheet (null = skip) */
    val columnMapping: Map<String, Int?>
)

data class MainUiState(
    val isLoading: Boolean = true,
    val currentTab: AppTab = AppTab.TEMPLATES,
    val projects: List<LetterProject> = emptyList(),
    val activeProjectId: Long? = null,
    val searchQuery: String = "",
    val dataInputMode: DataInputMode = DataInputMode.MANUAL,
    val previewRowIndex: Int = 0,
    val highlightPreviewValues: Boolean = true,
    val pendingImport: PendingImportState? = null,
    val isExporting: Boolean = false
) {
    val activeProject: LetterProject?
        get() = projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
}

class SuratMasalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LetterRepository(
        SuratMasalDatabase.getInstance(application).letterProjectDao()
    )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.seedIfEmpty()
            }
            repository.projects.collect { list ->
                _uiState.update { current ->
                    val resolvedActive = current.activeProjectId
                        ?.takeIf { id -> list.any { it.id == id } }
                        ?: list.firstOrNull()?.id
                    val maxRow = (list.firstOrNull { it.id == resolvedActive }?.rows?.size ?: 1) - 1
                    current.copy(
                        isLoading = false,
                        projects = list,
                        activeProjectId = resolvedActive,
                        previewRowIndex = current.previewRowIndex.coerceIn(0, maxRow.coerceAtLeast(0))
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setDataInputMode(mode: DataInputMode) {
        _uiState.update { it.copy(dataInputMode = mode) }
    }

    fun toggleHighlightPreview() {
        _uiState.update { it.copy(highlightPreviewValues = !it.highlightPreviewValues) }
    }

    fun setPreviewRowIndex(index: Int) {
        val maxIdx = ((_uiState.value.activeProject?.rows?.size ?: 1) - 1).coerceAtLeast(0)
        _uiState.update { it.copy(previewRowIndex = index.coerceIn(0, maxIdx)) }
    }

    fun openProject(projectId: Long, goToTab: AppTab = AppTab.EDITOR) {
        _uiState.update {
            it.copy(
                activeProjectId = projectId,
                currentTab = goToTab,
                previewRowIndex = 0,
                pendingImport = null
            )
        }
    }

    fun createBlankProject() {
        viewModelScope.launch {
            val newProject = LetterProject(
                title = "Template Surat Baru",
                category = "Umum",
                letterheadTitle = "NAMA INSTANSI / PERUSAHAAN",
                letterheadSubtitle = "Divisi Administrasi",
                letterheadAddress = "Alamat Lengkap • Telepon • Email",
                bodyTemplate = """Nomor   : {{nomor_surat}}
Perihal : Pemberitahuan

Kepada Yth.
{{nama_penerima}}
Di tempat

Dengan hormat,

Melalui surat ini kami sampaikan informasi kepada {{nama_penerima}} terkait {{perihal_surat}} pada tanggal {{tanggal}}.

Demikian disampaikan, atas perhatian Bapak/Ibu kami ucapkan terima kasih.

Hormat kami,
Pengirim""".trimIndent(),
                fields = listOf(
                    TemplateField("nomor_surat", "Nomor Surat", "001/SRT/2026"),
                    TemplateField("nama_penerima", "Nama Penerima", "Nama Contoh"),
                    TemplateField("perihal_surat", "Perihal Surat", "Koordinasi Proyek"),
                    TemplateField("tanggal", "Tanggal", "30 Desember 2026")
                ),
                rows = listOf(
                    mapOf(
                        "nomor_surat" to "001/SRT/2026",
                        "nama_penerima" to "Ahmad Fauzi",
                        "perihal_surat" to "Koordinasi Proyek",
                        "tanggal" to "30 Desember 2026"
                    )
                ),
                sourceFileName = "template_baru.txt"
            )
            val id = withContext(Dispatchers.IO) { repository.saveProject(newProject) }
            _uiState.update { it.copy(activeProjectId = id, currentTab = AppTab.EDITOR, previewRowIndex = 0) }
            _events.emit("Template baru dibuat. Blok teks lalu tekan Tandai Biru.")
        }
    }

    fun duplicateProject(project: LetterProject) {
        viewModelScope.launch {
            val copy = project.copy(
                id = 0L,
                title = "${project.title} (Salinan)",
                updatedAt = System.currentTimeMillis()
            )
            val id = withContext(Dispatchers.IO) { repository.saveProject(copy) }
            _uiState.update { it.copy(activeProjectId = id) }
            _events.emit("Template berhasil diduplikasi")
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteProject(projectId) }
            _events.emit("Template dihapus")
        }
    }

    fun importTemplateFile(context: Context, uri: Uri) {
        viewModelScope.launch {
            val fileName = resolveFileName(context, uri) ?: "template_import.docx"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        TemplateImporter.importTemplate(fileName, stream)
                    } ?: error("Tidak dapat membuka file.")
                }
            }
            result.onSuccess { imported ->
                val savedDocxPath = imported.originalDocxBytes?.let { rawBytes ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val dir = java.io.File(context.filesDir, "templates").apply { mkdirs() }
                            val file = java.io.File(dir, "tpl_${System.currentTimeMillis()}.docx")
                            file.writeBytes(rawBytes)
                            file.absolutePath
                        }.getOrNull()
                    }
                }
                val project = LetterProject(
                    title = imported.title,
                    category = "Import",
                    letterheadTitle = "",
                    letterheadSubtitle = "",
                    letterheadAddress = "",
                    bodyTemplate = imported.bodyTemplate,
                    htmlContent = imported.htmlContent,
                    originalDocxPath = savedDocxPath,
                    exactReplacements = imported.exactReplacements,
                    pageMarginCss = imported.pageMarginCss,
                    fields = imported.detectedFields.ifEmpty {
                        listOf(TemplateField("nama_penerima", "Nama Penerima", ""))
                    },
                    rows = emptyList(),
                    sourceFileName = imported.fileName
                )
                val id = withContext(Dispatchers.IO) { repository.saveProject(project) }
                _uiState.update {
                    it.copy(
                        activeProjectId = id,
                        currentTab = AppTab.EDITOR,
                        previewRowIndex = 0
                    )
                }
                val detectedMsg = if (imported.blueHighlightedCount > 0) {
                    "${imported.blueHighlightedCount} blok biru & ${imported.detectedFields.size} kolom terdeteksi"
                } else {
                    "${imported.detectedFields.size} kolom otomatis terdeteksi"
                }
                _events.emit("Berhasil memuat $fileName ($detectedMsg)")
            }.onFailure { err ->
                _events.emit("Gagal membaca template: ${err.message ?: "format tidak didukung"}")
            }
        }
    }

    private fun updateActiveProject(immediate: Boolean = false, transform: (LetterProject) -> LetterProject) {
        val current = _uiState.value.activeProject ?: return
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        _uiState.update { state ->
            state.copy(
                projects = state.projects.map { if (it.id == updated.id) updated else it }
            )
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            if (!immediate) delay(250)
            withContext(Dispatchers.IO) {
                repository.saveProject(updated)
            }
        }
    }

    fun updateMeta(
        title: String? = null,
        category: String? = null,
        letterheadTitle: String? = null,
        letterheadSubtitle: String? = null,
        letterheadAddress: String? = null,
        fontStyle: String? = null
    ) {
        updateActiveProject { p ->
            p.copy(
                title = title ?: p.title,
                category = category ?: p.category,
                letterheadTitle = letterheadTitle ?: p.letterheadTitle,
                letterheadSubtitle = letterheadSubtitle ?: p.letterheadSubtitle,
                letterheadAddress = letterheadAddress ?: p.letterheadAddress,
                fontStyle = fontStyle ?: p.fontStyle
            )
        }
    }

    fun updateBodyTemplate(newBody: String) {
        updateActiveProject { p ->
            // Keep existing fields plus auto-include any newly typed {{key}} tags
            val existingByKey = p.fields.associateBy { it.key }
            val keysInText = FieldCodec.extractTagKeys(newBody)
            val merged = LinkedHashMap<String, TemplateField>()
            p.fields.forEach { merged[it.key] = it }
            keysInText.forEach { k ->
                if (!existingByKey.containsKey(k)) {
                    merged[k] = TemplateField(k, FieldCodec.keyToLabel(k), "")
                }
            }
            p.copy(bodyTemplate = newBody, fields = merged.values.toList())
        }
    }

    fun updateRichContent(newPlainBody: String, newHtmlContent: String) {
        updateActiveProject { p ->
            val existingByKey = p.fields.associateBy { it.key }
            val keysInText = FieldCodec.extractTagKeys(newPlainBody)
            val merged = LinkedHashMap<String, TemplateField>()
            p.fields.forEach { merged[it.key] = it }
            keysInText.forEach { k ->
                if (!existingByKey.containsKey(k)) {
                    merged[k] = TemplateField(k, FieldCodec.keyToLabel(k), "")
                }
            }
            p.copy(
                bodyTemplate = newPlainBody,
                htmlContent = newHtmlContent,
                fields = merged.values.toList()
            )
        }
    }

    fun registerBlueFieldFromOffice(originalText: String, label: String, sampleValue: String): TemplateField {
        val cleanLabel = label.trim().ifBlank { originalText.trim() }
        val key = FieldCodec.sanitizeKey(cleanLabel)
        val field = TemplateField(key = key, label = cleanLabel, sampleValue = sampleValue.trim())
        updateActiveProject(immediate = true) { p ->
            val fields = p.fields.toMutableList()
            val idx = fields.indexOfFirst { it.key == key }
            if (idx >= 0) fields[idx] = field else fields.add(field)

            val reps = p.exactReplacements.toMutableList()
            val orig = originalText.trim()
            if (orig.isNotBlank() && reps.none { it.originalText == orig }) {
                reps.add(com.example.data.model.ExactReplacement(orig, key))
            }

            val rows = if (sampleValue.isNotBlank() && p.rows.isNotEmpty() && p.rows.first()[key].isNullOrBlank()) {
                p.rows.mapIndexed { rIdx, r -> if (rIdx == 0) r + (key to sampleValue.trim()) else r }
            } else p.rows

            p.copy(fields = fields, exactReplacements = reps, rows = rows)
        }
        viewModelScope.launch {
            _events.emit("Kolom \"$cleanLabel\" ditandai biru & ditambahkan ke Excel")
        }
        return field
    }

    fun autoDetectTagsInEditor() {
        val project = _uiState.value.activeProject ?: return
        val (updatedBody, discovered) = FieldCodec.autoDetectPlaceholders(project.bodyTemplate)
        val updatedHtml = if (project.htmlContent.isNotBlank()) {
            val tagOrPlaceholder = Regex("""(<[^>]+>)|(\{\{([a-zA-Z0-9_\- ]+)\}\}|\{([a-zA-Z][a-zA-Z0-9_\- ]{1,32})\}|\[([a-zA-Z][a-zA-Z0-9_\- ]{1,32})\])""")
            tagOrPlaceholder.replace(project.htmlContent) { m ->
                if (m.groupValues[1].isNotEmpty()) return@replace m.value
                val raw = m.groupValues[3].ifBlank { m.groupValues[4] }.ifBlank { m.groupValues[5] }
                if (raw.isBlank()) m.value else "{{${FieldCodec.sanitizeKey(raw)}}}"
            }
        } else {
            ""
        }
        val merged = LinkedHashMap<String, TemplateField>()
        project.fields.forEach { merged[it.key] = it }
        discovered.forEach { f -> merged.putIfAbsent(f.key, f) }
        val addedCount = (merged.size - project.fields.size).coerceAtLeast(0)
        updateActiveProject(immediate = true) {
            it.copy(bodyTemplate = updatedBody, htmlContent = updatedHtml, fields = merged.values.toList())
        }
        viewModelScope.launch {
            _events.emit(
                if (addedCount > 0) "$addedCount redaksi otomatis ditandai biru!"
                else "Semua placeholder (${merged.size}) sudah ditandai biru."
            )
        }
    }

    fun markSelectionAsField(
        bodyText: String,
        selStart: Int,
        selEnd: Int,
        columnLabel: String,
        sampleValue: String
    ): Pair<String, Int> {
        val safeStart = selStart.coerceIn(0, bodyText.length)
        val safeEnd = selEnd.coerceIn(safeStart, bodyText.length)
        val key = FieldCodec.sanitizeKey(columnLabel.ifBlank { bodyText.substring(safeStart, safeEnd) })
        val tag = "{{$key}}"
        val newText = bodyText.replaceRange(safeStart, safeEnd, tag)
        val newCursor = safeStart + tag.length

        updateActiveProject(immediate = true) { p ->
            val fields = p.fields.toMutableList()
            val idx = fields.indexOfFirst { it.key == key }
            val fieldObj = TemplateField(
                key = key,
                label = columnLabel.trim().ifBlank { FieldCodec.keyToLabel(key) },
                sampleValue = sampleValue.trim()
            )
            if (idx >= 0) fields[idx] = fieldObj else fields.add(fieldObj)

            // Seed sampleValue into first empty row if user marked real text
            val rows = if (sampleValue.isNotBlank() && p.rows.isNotEmpty() && p.rows.first()[key].isNullOrBlank()) {
                p.rows.mapIndexed { rIdx, r ->
                    if (rIdx == 0) r + (key to sampleValue.trim()) else r
                }
            } else {
                p.rows
            }
            p.copy(bodyTemplate = newText, fields = fields, rows = rows)
        }
        viewModelScope.launch {
            _events.emit("Kolom \"${columnLabel.ifBlank { FieldCodec.keyToLabel(key) }}\" ditambahkan ke Excel")
        }
        return newText to newCursor
    }

    fun addManualField(label: String, sampleValue: String = "") {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank()) return
        val key = FieldCodec.sanitizeKey(cleanLabel)
        updateActiveProject(immediate = true) { p ->
            if (p.fields.any { it.key == key }) return@updateActiveProject p
            p.copy(fields = p.fields + TemplateField(key, cleanLabel, sampleValue.trim()))
        }
        viewModelScope.launch { _events.emit("Kolom \"$cleanLabel\" siap digunakan") }
    }

    fun renameField(oldKey: String, newLabel: String) {
        val cleanLabel = newLabel.trim()
        if (cleanLabel.isBlank()) return
        val newKey = FieldCodec.sanitizeKey(cleanLabel)
        updateActiveProject(immediate = true) { p ->
            val updatedFields = p.fields.map { f ->
                if (f.key == oldKey) f.copy(key = newKey, label = cleanLabel) else f
            }.distinctBy { it.key }

            val updatedBody = if (newKey != oldKey) {
                p.bodyTemplate.replace("{{$oldKey}}", "{{$newKey}}")
            } else p.bodyTemplate

            val updatedHtml = if (newKey != oldKey && p.htmlContent.isNotBlank()) {
                p.htmlContent.replace("{{$oldKey}}", "{{$newKey}}")
            } else p.htmlContent

            val updatedReps = if (newKey != oldKey) {
                p.exactReplacements.map { r ->
                    if (r.fieldKey == oldKey) r.copy(fieldKey = newKey) else r
                }
            } else p.exactReplacements

            val updatedRows = if (newKey != oldKey) {
                p.rows.map { row ->
                    val copy = LinkedHashMap(row)
                    val valOld = copy.remove(oldKey)
                    if (valOld != null && copy[newKey].isNullOrBlank()) {
                        copy[newKey] = valOld
                    }
                    copy
                }
            } else p.rows

            p.copy(
                bodyTemplate = updatedBody,
                htmlContent = updatedHtml,
                exactReplacements = updatedReps,
                fields = updatedFields,
                rows = updatedRows
            )
        }
        viewModelScope.launch { _events.emit("Kolom diperbarui menjadi \"$cleanLabel\"") }
    }

    fun removeField(key: String, stripFromBody: Boolean) {
        updateActiveProject(immediate = true) { p ->
            val field = p.fields.firstOrNull { it.key == key }
            val updatedFields = p.fields.filterNot { it.key == key }
            val updatedBody = if (stripFromBody) {
                p.bodyTemplate.replace("{{$key}}", field?.sampleValue.orEmpty())
            } else p.bodyTemplate
            val updatedHtml = if (stripFromBody && p.htmlContent.isNotBlank()) {
                p.htmlContent.replace("{{$key}}", field?.sampleValue.orEmpty())
            } else p.htmlContent
            val updatedReps = p.exactReplacements.filterNot { it.fieldKey == key }
            p.copy(
                bodyTemplate = updatedBody,
                htmlContent = updatedHtml,
                exactReplacements = updatedReps,
                fields = updatedFields
            )
        }
        viewModelScope.launch { _events.emit("Kolom dihapus dari daftar") }
    }

    // ---------- Data Massal Actions ----------

    fun addEmptyRow() {
        updateActiveProject(immediate = true) { p ->
            val emptyRow = p.fields.associate { it.key to "" }
            p.copy(rows = p.rows + emptyRow)
        }
        val newSize = (_uiState.value.activeProject?.rows?.size ?: 1)
        _uiState.update { it.copy(previewRowIndex = (newSize - 1).coerceAtLeast(0)) }
    }

    fun updateCell(rowIndex: Int, fieldKey: String, value: String) {
        updateActiveProject { p ->
            val updatedRows = p.rows.mapIndexed { idx, row ->
                if (idx == rowIndex) row + (fieldKey to value) else row
            }
            p.copy(rows = updatedRows)
        }
    }

    fun updateWholeRow(rowIndex: Int, newValues: Map<String, String>) {
        updateActiveProject(immediate = true) { p ->
            val updatedRows = p.rows.mapIndexed { idx, row ->
                if (idx == rowIndex) row + newValues else row
            }
            p.copy(rows = updatedRows)
        }
    }

    fun duplicateRow(rowIndex: Int) {
        updateActiveProject(immediate = true) { p ->
            val target = p.rows.getOrNull(rowIndex) ?: return@updateActiveProject p
            val list = p.rows.toMutableList()
            list.add(rowIndex + 1, LinkedHashMap(target))
            p.copy(rows = list)
        }
        viewModelScope.launch { _events.emit("Baris diduplikasi") }
    }

    fun deleteRow(rowIndex: Int) {
        updateActiveProject(immediate = true) { p ->
            val updated = p.rows.filterIndexed { idx, _ -> idx != rowIndex }
            p.copy(rows = updated)
        }
        val maxIdx = ((_uiState.value.activeProject?.rows?.size ?: 1) - 1).coerceAtLeast(0)
        _uiState.update { it.copy(previewRowIndex = it.previewRowIndex.coerceIn(0, maxIdx)) }
    }

    fun clearAllRows() {
        updateActiveProject(immediate = true) { it.copy(rows = emptyList()) }
        _uiState.update { it.copy(previewRowIndex = 0) }
        viewModelScope.launch { _events.emit("Semua baris data dikosongkan") }
    }

    fun importSpreadsheetFile(context: Context, uri: Uri) {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val fileName = resolveFileName(context, uri) ?: "data.xlsx"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        SpreadsheetEngine.readSpreadsheet(fileName, stream)
                    } ?: error("Tidak dapat membaca file.")
                }
            }
            result.onSuccess { sheet ->
                if (sheet.headers.isEmpty()) {
                    _events.emit("File Excel kosong atau header tidak ditemukan")
                    return@onSuccess
                }
                // Auto-match spreadsheet headers to template blue fields
                val mapping = LinkedHashMap<String, Int?>()
                project.fields.forEach { field ->
                    val fKey = FieldCodec.sanitizeKey(field.key)
                    val fLabel = FieldCodec.sanitizeKey(field.label)
                    val exactIdx = sheet.headers.indexOfFirst { h ->
                        val hk = FieldCodec.sanitizeKey(h)
                        hk == fKey || hk == fLabel
                    }
                    val fuzzyIdx = if (exactIdx >= 0) exactIdx else sheet.headers.indexOfFirst { h ->
                        val hk = FieldCodec.sanitizeKey(h)
                        hk.contains(fKey) || fKey.contains(hk) || hk.contains(fLabel) || fLabel.contains(hk)
                    }
                    mapping[field.key] = fuzzyIdx.takeIf { it >= 0 }
                }
                _uiState.update {
                    it.copy(
                        pendingImport = PendingImportState(sheet, mapping),
                        dataInputMode = DataInputMode.IMPORT
                    )
                }
                val matched = mapping.values.count { it != null }
                _events.emit("File dibaca: ${sheet.rows.size} baris, $matched/${project.fields.size} kolom cocok otomatis")
            }.onFailure { err ->
                _events.emit("Gagal membaca Excel/CSV: ${err.message ?: "format tidak didukung"}")
            }
        }
    }

    fun updateImportMapping(fieldKey: String, columnIndex: Int?) {
        _uiState.update { state ->
            val pending = state.pendingImport ?: return@update state
            state.copy(
                pendingImport = pending.copy(
                    columnMapping = pending.columnMapping + (fieldKey to columnIndex)
                )
            )
        }
    }

    fun cancelPendingImport() {
        _uiState.update { it.copy(pendingImport = null) }
    }

    fun applyPendingImport(replaceExisting: Boolean) {
        val pending = _uiState.value.pendingImport ?: return
        val newRows = pending.spreadsheet.rows.map { rawRow ->
            val mapped = LinkedHashMap<String, String>()
            pending.columnMapping.forEach { (fieldKey, colIdx) ->
                mapped[fieldKey] = if (colIdx != null) rawRow.getOrNull(colIdx).orEmpty() else ""
            }
            mapped
        }
        updateActiveProject(immediate = true) { p ->
            val combined = if (replaceExisting) newRows else p.rows + newRows
            p.copy(rows = combined)
        }
        _uiState.update {
            it.copy(
                pendingImport = null,
                dataInputMode = DataInputMode.MANUAL,
                previewRowIndex = 0
            )
        }
        viewModelScope.launch {
            _events.emit("${newRows.size} baris data berhasil diimpor dari ${pending.spreadsheet.fileName}")
        }
    }

    // ---------- Export & Share ----------

    fun exportToUri(context: Context, uri: Uri, successMsg: String, writer: (OutputStream) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use(writer)
                        ?: error("Tidak dapat menulis file tujuan")
                }
            }
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess {
                _events.emit(successMsg)
            }.onFailure { err ->
                _events.emit("Gagal menyimpan: ${err.message}")
            }
        }
    }

    fun shareFile(context: Context, fileName: String, mimeType: String, writer: (OutputStream) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    LetterExportEngine.shareExportFile(context, fileName, mimeType, writer)
                }
            }
            _uiState.update { it.copy(isExporting = false) }
            result.onFailure { err ->
                _events.emit("Gagal membagikan file: ${err.message}")
            }
        }
    }

    fun safeFileSlug(title: String): String =
        title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "surat_masal" }
            .take(36)

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
