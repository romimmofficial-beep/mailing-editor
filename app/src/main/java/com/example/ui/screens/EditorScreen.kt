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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatColorFill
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FieldCodec
import com.example.data.model.LetterProject
import com.example.data.model.TemplateField
import com.example.ui.components.BlueTagVisualTransformation
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.BlueHighlightBorder
import com.example.ui.theme.BlueSoftSurface
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep

@Composable
fun EditorScreen(
    project: LetterProject,
    onUploadTemplate: () -> Unit,
    onUpdateMeta: (title: String?, letterheadTitle: String?, letterheadSubtitle: String?, letterheadAddress: String?, fontStyle: String?) -> Unit,
    onUpdateBody: (String) -> Unit,
    onAutoDetect: () -> Unit,
    onMarkSelection: (body: String, start: Int, end: Int, label: String, sample: String) -> Pair<String, Int>,
    onAddField: (label: String, sample: String) -> Unit,
    onRenameField: (oldKey: String, newLabel: String) -> Unit,
    onRemoveField: (key: String, stripFromBody: Boolean) -> Unit,
    onGoToData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tfv by remember(project.id) {
        mutableStateOf(TextFieldValue(project.bodyTemplate, TextRange(project.bodyTemplate.length)))
    }

    // Sync external body updates (e.g., auto-detect or rename field) without losing cursor unnecessarily
    LaunchedEffect(project.bodyTemplate) {
        if (project.bodyTemplate != tfv.text) {
            val safeCursor = tfv.selection.end.coerceIn(0, project.bodyTemplate.length)
            tfv = TextFieldValue(project.bodyTemplate, TextRange(safeCursor))
        }
    }

    var showLetterhead by remember { mutableStateOf(false) }
    var showMarkDialog by remember { mutableStateOf(false) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<TemplateField?>(null) }

    val hasSelection = tfv.selection.start != tfv.selection.end
    val selectedSnippet = remember(tfv.text, tfv.selection) {
        val s = minOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
        val e = maxOf(tfv.selection.start, tfv.selection.end).coerceIn(s, tfv.text.length)
        tfv.text.substring(s, e).trim()
    }

    val editorFont = if (project.fontStyle == LetterProject.FONT_SERIF) LoraSerifFontFamily else JakartaFontFamily
    val tagTransformer = remember { BlueTagVisualTransformation() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Editable title + Upload & Auto-Detect
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onUploadTemplate,
                        modifier = Modifier.testTag("editor_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Upload template surat baru",
                            tint = RoyalBlue
                        )
                    }
                }
            }

            // Signature Blue-Highlight Action Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BlueSoftSurface,
                border = BorderStroke(1.dp, BlueHighlightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showMarkDialog = true },
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mark_blue_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatColorFill,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasSelection && selectedSnippet.isNotBlank()) {
                                    "Tandai Biru: \"${selectedSnippet.take(14)}\""
                                } else {
                                    "Tandai Redaksi Biru"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onAutoDetect,
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, RoyalBlue),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = RoyalBlue
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auto_detect_tags_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = "Deteksi otomatis placeholder",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = RoyalBlueDeep,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasSelection) {
                                "Teks diblok! Tekan \"Tandai Biru\" untuk menjadikannya kolom Excel dinamis."
                            } else {
                                "Blok kata di editor lalu tekan \"Tandai Biru\" — kolom Excel akan otomatis terbuat."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalBlueDeep
                        )
                    }
                }
            }

            // Dynamic Excel Columns Strip (Blue Chips)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Kolom Dinamis (Excel)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(
                            text = "${project.fields.size} kolom",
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
                        Text("Kolom Baru")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    // Insert {{key}} at cursor
                                    val tag = "{{${field.key}}}"
                                    val s = minOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
                                    val e = maxOf(tfv.selection.start, tfv.selection.end).coerceIn(s, tfv.text.length)
                                    val updated = tfv.text.replaceRange(s, e, tag)
                                    tfv = TextFieldValue(updated, TextRange(s + tag.length))
                                    onUpdateBody(updated)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                            ) {
                                Text(
                                    text = field.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = RoyalBlueDeep,
                                    maxLines = 1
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
                            text = "Belum ada kolom biru. Blok redaksi surat atau tekan + Kolom Baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Collapsible Letterhead (Kop Surat) & Typography Controls
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable { showLetterhead = !showLetterhead }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.BorderColor,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Kop Surat & Gaya Huruf",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (project.fontStyle == LetterProject.FONT_SERIF) "Serif" else "Sans",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showLetterhead) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showLetterhead) "Tutup kop surat" else "Buka kop surat"
                            )
                        }
                    }

                    AnimatedVisibility(visible = showLetterhead) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    label = { Text("Serif Formal (Lora)") },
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

            // Paper Document Interactive Editor Sheet
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (project.letterheadTitle.isNotBlank()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = project.letterheadTitle.uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = editorFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFF0F172A)
                            )
                            if (project.letterheadSubtitle.isNotBlank()) {
                                Text(
                                    text = project.letterheadSubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalBlue
                                )
                            }
                            if (project.letterheadAddress.isNotBlank()) {
                                Text(
                                    text = project.letterheadAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(Color(0xFF0F172A))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    BasicTextField(
                        value = tfv,
                        onValueChange = { next ->
                            tfv = next
                            if (next.text != project.bodyTemplate) {
                                onUpdateBody(next.text)
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = editorFont,
                            fontSize = 14.5.sp,
                            lineHeight = 23.sp,
                            color = Color(0xFF0F172A)
                        ),
                        visualTransformation = tagTransformer,
                        cursorBrush = SolidColor(RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 320.dp)
                            .testTag("letter_body_editor")
                    )
                }
            }

            // Bottom CTA to move to Bulk Data Entry
            Button(
                onClick = onGoToData,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("go_to_data_button")
            ) {
                Text(
                    text = "Lanjut ke Input Data Massal (${project.fields.size} Kolom)",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Dialog: Mark Selected Text (or insert new tag at cursor) as Blue Dynamic Column
    if (showMarkDialog) {
        MarkBlueFieldDialog(
            initialText = selectedSnippet,
            onDismiss = { showMarkDialog = false },
            onConfirm = { label, sample ->
                val s = minOf(tfv.selection.start, tfv.selection.end)
                val e = maxOf(tfv.selection.start, tfv.selection.end)
                val (updated, cursor) = onMarkSelection(tfv.text, s, e, label, sample)
                tfv = TextFieldValue(updated, TextRange(cursor))
                showMarkDialog = false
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
                editingField = null
            },
            onDelete = { stripText ->
                onRemoveField(field.key, stripText)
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
                    text = "Teks yang ditandai akan diblok warna biru dan otomatis menjadi nama kolom di file Excel.",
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
