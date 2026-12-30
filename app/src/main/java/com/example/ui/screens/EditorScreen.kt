package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.FieldCodec
import com.example.data.model.LetterProject
import com.example.data.model.TemplateField
import com.example.ui.components.OfficeEditorController
import com.example.ui.components.OfficeRichEditorWebView
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.BlueHighlightBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ExcelGreenDark
import com.example.ui.theme.ExcelGreenSoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep

@Composable
fun EditorScreen(
    project: LetterProject,
    onUploadTemplate: () -> Unit,
    onUpdateMeta: (title: String?, letterheadTitle: String?, letterheadSubtitle: String?, letterheadAddress: String?, fontStyle: String?) -> Unit,
    onUpdateRichContent: (plain: String, html: String) -> Unit,
    onAutoDetect: () -> Unit,
    onRegisterBlueField: (originalText: String, label: String, sample: String) -> TemplateField,
    onAddField: (label: String, sample: String) -> Unit,
    onRenameField: (oldKey: String, newLabel: String) -> Unit,
    onRemoveField: (key: String, stripFromBody: Boolean) -> Unit,
    onGoToData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editorController = remember { OfficeEditorController() }
    var reloadToken by remember { mutableIntStateOf(0) }
    var showLetterhead by remember { mutableStateOf(false) }
    var pendingMarkText by remember { mutableStateOf<String?>(null) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<TemplateField?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Top Row: Title + Upload + Auto Detect
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = project.title,
                    onValueChange = { onUpdateMeta(it, null, null, null, null) },
                    label = { Text("Judul Template") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_title_input")
                )
                OutlinedButton(
                    onClick = {
                        onAutoDetect()
                        reloadToken += 1
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalBlue),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = RoyalBlue
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("auto_detect_tags_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = "Deteksi otomatis placeholder",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto", maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onUploadTemplate,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("editor_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Upload template surat baru",
                            tint = RoyalBlue
                        )
                    }
                }
            }

            // Status Row: Exact DOCX Fidelity Badge + Kolom Dinamis Counter + Add Column
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    if (project.hasExactDocx) {
                        StatusPill(
                            text = "Format DOCX Asli Terjaga",
                            containerColor = ExcelGreenSoft,
                            contentColor = ExcelGreenDark,
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                    StatusPill(
                        text = "${project.fields.size} kolom Excel",
                        containerColor = BlueHighlightBg,
                        contentColor = RoyalBlueDeep
                    )
                }

                TextButton(
                    onClick = { showAddFieldDialog = true },
                    modifier = Modifier.testTag("add_field_chip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Kolom")
                }
            }

            // Horizontal Blue Dynamic Column Chips (tap to insert into Office Editor cursor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                project.fields.forEach { field ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BlueHighlightBg,
                        border = BorderStroke(1.dp, BlueHighlightBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                editorController.insertChip(field.key, field.label)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                        ) {
                            Text(
                                text = field.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RoyalBlueDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { editingField = field }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Ubah kolom ${field.label}",
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                if (project.fields.isEmpty()) {
                    Text(
                        text = "Blok teks di editor lalu tekan \"Tandai Biru\" untuk membuat kolom Excel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            // Optional Kop Surat editor only for plain/non-EXACT-DOCX templates
            if (!project.hasExactDocx) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable { showLetterhead = !showLetterhead }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.BorderColor,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Kop Surat & Huruf Dasar",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Icon(
                                imageVector = if (showLetterhead) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showLetterhead) "Tutup kop surat" else "Buka kop surat"
                            )
                        }

                        AnimatedVisibility(visible = showLetterhead) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                OutlinedTextField(
                                    value = project.letterheadTitle,
                                    onValueChange = { onUpdateMeta(null, it, null, null, null) },
                                    label = { Text("Nama Instansi / Perusahaan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = project.letterheadSubtitle,
                                    onValueChange = { onUpdateMeta(null, null, it, null, null) },
                                    label = { Text("Divisi / Subjudul Kop") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = project.letterheadAddress,
                                    onValueChange = { onUpdateMeta(null, null, null, it, null) },
                                    label = { Text("Alamat & Kontak") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextFields,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    FilterChip(
                                        selected = project.fontStyle == LetterProject.FONT_SERIF,
                                        onClick = { onUpdateMeta(null, null, null, null, LetterProject.FONT_SERIF) },
                                        label = { Text("Serif Formal") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BlueHighlightBg,
                                            selectedLabelColor = RoyalBlueDeep
                                        )
                                    )
                                    FilterChip(
                                        selected = project.fontStyle == LetterProject.FONT_SANS,
                                        onClick = { onUpdateMeta(null, null, null, null, LetterProject.FONT_SANS) },
                                        label = { Text("Sans Modern") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BlueHighlightBg,
                                            selectedLabelColor = RoyalBlueDeep
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // MS Word-style Rich Office Editor (WebView)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFE7EDF5),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                OfficeRichEditorWebView(
                    project = project,
                    controller = editorController,
                    reloadToken = reloadToken,
                    onContentChanged = onUpdateRichContent,
                    onRequestMarkBlue = { selected -> pendingMarkText = selected },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("office_rich_editor")
                )
            }

            // Bottom CTA to Bulk Data Entry
            Button(
                onClick = onGoToData,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("go_to_data_button")
            ) {
                Text(
                    text = "Lanjut ke Input Data Massal (${project.fields.size} Kolom)",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    pendingMarkText?.let { snippet ->
        MarkBlueFieldDialog(
            initialText = snippet,
            onDismiss = { pendingMarkText = null },
            onConfirm = { label, sample ->
                val field = onRegisterBlueField(snippet, label, sample)
                editorController.insertChip(field.key, field.label)
                pendingMarkText = null
            }
        )
    }

    if (showAddFieldDialog) {
        AddColumnDialog(
            onDismiss = { showAddFieldDialog = false },
            onConfirm = { label, sample ->
                onAddField(label, sample)
                showAddFieldDialog = false
            }
        )
    }

    editingField?.let { field ->
        EditColumnDialog(
            field = field,
            onDismiss = { editingField = null },
            onRename = { newLabel ->
                onRenameField(field.key, newLabel)
                reloadToken += 1
                editingField = null
            },
            onDelete = { stripText ->
                onRemoveField(field.key, stripText)
                reloadToken += 1
                editingField = null
            }
        )
    }
}

@Composable
private fun MarkBlueFieldDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (label: String, sample: String) -> Unit
) {
    var label by remember(initialText) {
        mutableStateOf(
            if (initialText.isNotBlank() && initialText.length <= 32) {
                initialText
            } else {
                ""
            }
        )
    }
    var sample by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tandai Redaksi Biru",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Teks yang ditandai akan menjadi pill biru di surat dan otomatis dibuatkan kolom Excel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nama Kolom Excel") },
                    placeholder = { Text("Contoh: Nama Penerima") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mark_blue_label_input")
                )
                OutlinedTextField(
                    value = sample,
                    onValueChange = { sample = it },
                    label = { Text("Nilai Contoh (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (label.isNotBlank()) {
                    Text(
                        text = "Tag di surat: {{${FieldCodec.sanitizeKey(label)}}}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalBlueDeep,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BlueHighlightBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, sample) },
                enabled = label.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("mark_blue_confirm_button")
            ) {
                Text("Tandai Biru")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun AddColumnDialog(
    onDismiss: () -> Unit,
    onConfirm: (label: String, sample: String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var sample by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kolom Excel Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nama Kolom") },
                    placeholder = { Text("Contoh: Kota Tujuan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sample,
                    onValueChange = { sample = it },
                    label = { Text("Nilai Contoh (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, sample) },
                enabled = label.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text("Tambah")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun EditColumnDialog(
    field: TemplateField,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: (Boolean) -> Unit
) {
    var label by remember(field.key) { mutableStateOf(field.label) }
    var stripFromBody by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Kolom Biru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nama Kolom Excel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Mengubah nama akan memperbarui tag di surat & kolom data Excel secara otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { stripFromBody = !stripFromBody }
                ) {
                    Checkbox(checked = stripFromBody, onCheckedChange = { stripFromBody = it })
                    Text(
                        text = "Hapus juga tag dari isi surat saat dihapus",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onRename(label) },
                enabled = label.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onDelete(stripFromBody) },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCrimson)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus")
                }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        }
    )
}
