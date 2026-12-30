package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LetterProject
import com.example.data.model.TemplateField
import com.example.ui.DataInputMode
import com.example.ui.PendingImportState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.BlueHighlightBorder
import com.example.ui.theme.BlueSoftSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelGreenBorder
import com.example.ui.theme.ExcelGreenDark
import com.example.ui.theme.ExcelGreenSoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun DataMassalScreen(
    project: LetterProject,
    inputMode: DataInputMode,
    pendingImport: PendingImportState?,
    onModeChange: (DataInputMode) -> Unit,
    onExportXlsxTemplate: () -> Unit,
    onExportCsvTemplate: () -> Unit,
    onShareXlsxTemplate: () -> Unit,
    onPickSpreadsheetFile: () -> Unit,
    onUpdateImportMapping: (String, Int?) -> Unit,
    onCancelPendingImport: () -> Unit,
    onApplyPendingImport: (replaceExisting: Boolean) -> Unit,
    onAddRow: () -> Unit,
    onUpdateRow: (Int, Map<String, String>) -> Unit,
    onDuplicateRow: (Int) -> Unit,
    onDeleteRow: (Int) -> Unit,
    onClearAllRows: () -> Unit,
    onGoToPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingRowIndex by remember { mutableStateOf<Int?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val missingCount = remember(project.rows, project.fields) { project.missingCellsCount() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Auto Excel Format Export Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ExcelGreenSoft,
                    border = BorderStroke(1.dp, ExcelGreenBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ExcelGreen
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TableChart,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Format Excel Otomatis Siap Diunduh",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ExcelGreenDark
                                )
                                Text(
                                    text = "${project.fields.size} kolom disesuaikan otomatis dengan blok biru di template surat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }

                        if (project.fields.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                project.fields.forEachIndexed { idx, field ->
                                    val colLetter = ('A' + (idx % 26))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.White,
                                        border = BorderStroke(0.8.dp, ExcelGreenBorder)
                                    ) {
                                        Text(
                                            text = "$colLetter: ${field.label}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = ExcelGreenDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportXlsxTemplate,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                                    .testTag("export_xlsx_format_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Export .XLSX", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onExportCsvTemplate,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ExcelGreen),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = ExcelGreenDark
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("export_csv_format_button")
                            ) {
                                Text("CSV")
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, ExcelGreenBorder)
                            ) {
                                IconButton(
                                    onClick = onShareXlsxTemplate,
                                    modifier = Modifier.testTag("share_xlsx_format_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Bagikan format Excel",
                                        tint = ExcelGreenDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Toggle: Ketik Manual vs Import File
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeTabButton(
                            selected = inputMode == DataInputMode.MANUAL,
                            label = "Ketik Manual (${project.rows.size})",
                            icon = Icons.Rounded.ViewList,
                            onClick = { onModeChange(DataInputMode.MANUAL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_manual_tab")
                        )
                        ModeTabButton(
                            selected = inputMode == DataInputMode.IMPORT,
                            label = "Import File Excel/CSV",
                            icon = Icons.Outlined.UploadFile,
                            onClick = { onModeChange(DataInputMode.IMPORT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_import_tab")
                        )
                    }
                }
            }

            // Mode content
            if (inputMode == DataInputMode.IMPORT) {
                item {
                    if (pendingImport == null) {
                        ImportDropzoneCard(onPickFile = onPickSpreadsheetFile)
                    } else {
                        ColumnMappingPanel(
                            fields = project.fields,
                            pending = pendingImport,
                            onPickAnother = onPickSpreadsheetFile,
                            onChangeMapping = onUpdateImportMapping,
                            onCancel = onCancelPendingImport,
                            onApply = onApplyPendingImport
                        )
                    }
                }
            } else {
                // Manual Mode Header Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Tabel Data Penerima",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            if (missingCount > 0) {
                                StatusPill(
                                    text = "$missingCount kosong",
                                    containerColor = WarningAmberSoft,
                                    contentColor = WarningAmber,
                                    icon = Icons.Outlined.WarningAmber
                                )
                            }
                        }
                        if (project.rows.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearConfirm = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = ErrorCrimson)
                            ) {
                                Text("Kosongkan")
                            }
                        }
                    }
                }

                // Interactive Spreadsheet Grid
                item {
                    if (project.fields.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Belum Ada Kolom Dinamis",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Kembali ke tab Editor, blok kata di surat lalu tekan \"Tandai Biru\" agar kolom Excel muncul otomatis di sini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (project.rows.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Data masih kosong",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tambah baris secara manual atau import file .xlsx / .csv yang sudah Anda isi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            onAddRow()
                                            editingRowIndex = 0
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tambah Baris")
                                    }
                                    OutlinedButton(
                                        onClick = { onModeChange(DataInputMode.IMPORT) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Import Excel")
                                    }
                                }
                            }
                        }
                    } else {
                        SpreadsheetGrid(
                            fields = project.fields,
                            rows = project.rows,
                            onEditRow = { editingRowIndex = it },
                            onDuplicateRow = onDuplicateRow,
                            onDeleteRow = onDeleteRow
                        )
                    }
                }

                // Bottom add row + Go to Preview CTAs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nextIdx = project.rows.size
                                onAddRow()
                                editingRowIndex = nextIdx
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoyalBlue),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("add_data_row_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Tambah Baris")
                        }
                        Button(
                            onClick = onGoToPreview,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .testTag("go_to_preview_button")
                        ) {
                            Text("Pratinjau & Unduh", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editingRowIndex?.let { rowIdx ->
        val rowData = project.rows.getOrNull(rowIdx) ?: emptyMap()
        EditRowDialog(
            rowNumber = rowIdx + 1,
            fields = project.fields,
            initialValues = rowData,
            onDismiss = { editingRowIndex = null },
            onSave = { updated ->
                onUpdateRow(rowIdx, updated)
                editingRowIndex = null
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Kosongkan Semua Baris?") },
            text = { Text("Seluruh ${project.rows.size} baris data penerima akan dihapus. Template dan kolom Excel Anda tetap aman.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllRows()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCrimson)
                ) {
                    Text("Kosongkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ModeTabButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpreadsheetGrid(
    fields: List<TemplateField>,
    rows: List<Map<String, String>>,
    onEditRow: (Int) -> Unit,
    onDuplicateRow: (Int) -> Unit,
    onDeleteRow: (Int) -> Unit
) {
    val colWidth = 148.dp
    val hScroll = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            // Header row (royal blue accent matching Excel export)
            Row(
                modifier = Modifier
                    .background(RoyalBlue)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.width(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                fields.forEach { field ->
                    Box(
                        modifier = Modifier
                            .width(colWidth)
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(144.dp)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aksi",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            rows.forEachIndexed { rowIdx, row ->
                val bg = if (rowIdx % 2 == 0) Color.White else MaterialTheme.colorScheme.surfaceContainerLow
                Row(
                    modifier = Modifier
                        .background(bg)
                        .clickable { onEditRow(rowIdx) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${rowIdx + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoyalBlueDeep
                        )
                    }
                    fields.forEach { field ->
                        val cellVal = row[field.key].orEmpty()
                        Box(
                            modifier = Modifier
                                .width(colWidth)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (cellVal.isBlank()) WarningAmberSoft else Color.Transparent)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = cellVal.ifBlank { "Kosong" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cellVal.isBlank()) WarningAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.width(144.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onEditRow(rowIdx) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit baris ${rowIdx + 1}",
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDuplicateRow(rowIdx) }) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Duplikasi baris ${rowIdx + 1}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteRow(rowIdx) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus baris ${rowIdx + 1}",
                                tint = ErrorCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun ImportDropzoneCard(onPickFile: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BlueSoftSurface,
        border = BorderStroke(1.5.dp, BlueHighlightBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPickFile)
            .testTag("import_excel_dropzone")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BlueHighlightBorder)
            ) {
                Box(
                    modifier = Modifier.size(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Pilih File Excel / CSV",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = RoyalBlueDeep
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Mendukung file .XLSX (Microsoft Excel / Google Sheets), .CSV (koma atau titik koma), dan .TSV. Kolom akan dicocokkan otomatis dengan blok biru di template surat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onPickFile,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("pick_spreadsheet_button")
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Telusuri File")
            }
        }
    }
}

@Composable
private fun ColumnMappingPanel(
    fields: List<TemplateField>,
    pending: PendingImportState,
    onPickAnother: () -> Unit,
    onChangeMapping: (String, Int?) -> Unit,
    onCancel: () -> Unit,
    onApply: (replaceExisting: Boolean) -> Unit
) {
    val matchedCount = pending.columnMapping.values.count { it != null }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ExcelGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pending.spreadsheet.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pending.spreadsheet.rows.size} baris ditemukan • $matchedCount/${fields.size} kolom cocok otomatis",
                        style = MaterialTheme.typography.bodySmall,
                        color = ExcelGreenDark
                    )
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = "Batalkan import")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Pemetaan Kolom (Template → Excel)",
                style = MaterialTheme.typography.labelLarge
            )

            fields.forEach { field ->
                val selectedIdx = pending.columnMapping[field.key]
                var expanded by remember(field.key) { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BlueHighlightBg,
                        border = BorderStroke(0.8.dp, BlueHighlightBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = RoyalBlueDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    }
                    Text("←", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(modifier = Modifier.weight(1.1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedIdx != null) ExcelGreenSoft else WarningAmberSoft,
                            border = BorderStroke(
                                1.dp,
                                if (selectedIdx != null) ExcelGreenBorder else WarningAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = selectedIdx?.let { pending.spreadsheet.headers.getOrNull(it) } ?: "Lewati",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectedIdx != null) ExcelGreenDark else WarningAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Pilih kolom Excel",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("— Lewati kolom ini —") },
                                onClick = {
                                    onChangeMapping(field.key, null)
                                    expanded = false
                                }
                            )
                            pending.spreadsheet.headers.forEachIndexed { colIdx, header ->
                                DropdownMenuItem(
                                    text = { Text("${('A' + (colIdx % 26))}: $header") },
                                    onClick = {
                                        onChangeMapping(field.key, colIdx)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onApply(false) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("append_import_button")
                ) {
                    Text("Tambahkan Baris", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { onApply(true) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("replace_import_button")
                ) {
                    Text("Ganti Semua Data", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            TextButton(onClick = onPickAnother, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Pilih File Lain")
            }
        }
    }
}

@Composable
private fun EditRowDialog(
    rowNumber: Int,
    fields: List<TemplateField>,
    initialValues: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit
) {
    val draft = remember(rowNumber) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { put(it.key, initialValues[it.key].orEmpty()) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Isi Data Baris #$rowNumber") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                fields.forEach { field ->
                    OutlinedTextField(
                        value = draft[field.key].orEmpty(),
                        onValueChange = { draft[field.key] = it },
                        label = { Text(field.label) },
                        placeholder = if (field.sampleValue.isNotBlank()) {
                            { Text(field.sampleValue) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft.toMap()) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("save_row_dialog_button")
            ) {
                Text("Simpan Baris")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
