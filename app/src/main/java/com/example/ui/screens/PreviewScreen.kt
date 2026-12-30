package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LetterProject
import com.example.ui.components.StatusPill
import com.example.ui.components.buildMergedPreviewAnnotatedString
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.BlueHighlightBorder
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelGreenDark
import com.example.ui.theme.ExcelGreenSoft
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LoraSerifFontFamily
import com.example.ui.theme.PaperDesk
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun PreviewScreen(
    project: LetterProject,
    previewRowIndex: Int,
    highlightValues: Boolean,
    isExporting: Boolean,
    onSelectRowIndex: (Int) -> Unit,
    onToggleHighlight: () -> Unit,
    onExportAllPdf: () -> Unit,
    onExportAllDocxZip: () -> Unit,
    onExportSinglePdf: () -> Unit,
    onExportSingleDocx: () -> Unit,
    onShareAllPdf: () -> Unit,
    onGoToData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalRows = project.rows.size
    val currentRow = project.rows.getOrNull(previewRowIndex) ?: emptyMap()
    val missingFields = remember(project, previewRowIndex) {
        if (totalRows == 0) emptyList() else project.missingFieldsForRow(previewRowIndex)
    }
    val labelMap = remember(project.fields) { project.fields.associate { it.key to it.label } }
    val primaryKey = remember(project.fields) {
        project.fields.firstOrNull {
            it.key.contains("nama") || it.key.contains("penerima") || it.key.contains("pic")
        }?.key ?: project.fields.firstOrNull()?.key
    }
    var pickerOpen by remember { mutableStateOf(false) }

    val letterFont = if (project.fontStyle == LetterProject.FONT_SERIF) LoraSerifFontFamily else JakartaFontFamily
    val annotatedLetter = remember(project.bodyTemplate, currentRow, labelMap, highlightValues) {
        buildMergedPreviewAnnotatedString(
            template = project.bodyTemplate,
            row = currentRow,
            labelMap = labelMap,
            highlightValues = highlightValues,
            highlightBg = BlueHighlightBg,
            highlightFg = RoyalBlueDeep,
            missingBg = WarningAmberSoft,
            missingFg = WarningAmber
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Recipient Pager & Highlight Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onSelectRowIndex(previewRowIndex - 1) },
                            enabled = previewRowIndex > 0,
                            modifier = Modifier.testTag("preview_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Penerima sebelumnya"
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = totalRows > 0) { pickerOpen = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        Text(
                                            text = if (totalRows == 0) {
                                                "Belum ada data (Mode Template)"
                                            } else {
                                                primaryKey?.let { currentRow[it] }?.takeIf { it.isNotBlank() }
                                                    ?: "Penerima #${previewRowIndex + 1}"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (totalRows == 0) "0 data" else "Surat ${previewRowIndex + 1} dari $totalRows",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (totalRows > 0) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Pilih penerima",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = pickerOpen,
                                onDismissRequest = { pickerOpen = false }
                            ) {
                                project.rows.forEachIndexed { idx, row ->
                                    val label = primaryKey?.let { row[it] }?.takeIf { it.isNotBlank() }
                                        ?: "Penerima #${idx + 1}"
                                    DropdownMenuItem(
                                        text = { Text("${idx + 1}. $label") },
                                        onClick = {
                                            onSelectRowIndex(idx)
                                            pickerOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onSelectRowIndex(previewRowIndex + 1) },
                            enabled = previewRowIndex < totalRows - 1,
                            modifier = Modifier.testTag("preview_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Penerima berikutnya"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = highlightValues,
                            onClick = onToggleHighlight,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Highlight,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(if (highlightValues) "Sorot Biru Aktif" else "Tampilan Bersih")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlueHighlightBg,
                                selectedLabelColor = RoyalBlueDeep,
                                selectedLeadingIconColor = RoyalBlue
                            ),
                            modifier = Modifier.testTag("toggle_preview_highlight")
                        )

                        if (totalRows > 0 && missingFields.isEmpty()) {
                            StatusPill(
                                text = "Lengkap",
                                containerColor = ExcelGreenSoft,
                                contentColor = ExcelGreenDark,
                                icon = Icons.Rounded.CheckCircle
                            )
                        } else if (missingFields.isNotEmpty()) {
                            StatusPill(
                                text = "${missingFields.size} kosong",
                                containerColor = WarningAmberSoft,
                                contentColor = WarningAmber,
                                icon = Icons.Outlined.WarningAmber,
                                modifier = Modifier.clickable(onClick = onGoToData)
                            )
                        }
                    }
                }
            }

            // A4 Paper Preview Desk
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PaperDesk,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.8.dp, Color(0xFFD5DEE9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
                        ) {
                            if (project.letterheadTitle.isNotBlank()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = project.letterheadTitle.uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = letterFont,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = Color(0xFF0F172A),
                                        textAlign = TextAlign.Center
                                    )
                                    if (project.letterheadSubtitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = project.letterheadSubtitle,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = RoyalBlue,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    if (project.letterheadAddress.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = project.letterheadAddress,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF475569),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(Color(0xFF0F172A))
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.8.dp)
                                            .background(Color(0xFF94A3B8))
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                }
                            }

                            Text(
                                text = annotatedLetter,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = letterFont,
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp
                                ),
                                color = Color(0xFF0F172A)
                            )

                            Spacer(modifier = Modifier.height(24.dp))
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${project.title} • Pratinjau A4 • Halaman ${if (totalRows == 0) 1 else previewRowIndex + 1}/${totalRows.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Bulk Export & Download Center
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Unduh & Bagikan Hasil",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (totalRows == 0) "1 surat template" else "$totalRows surat siap digabungkan & diunduh",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isExporting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportAllPdf,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_all_pdf_button")
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Semua PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onExportAllDocxZip,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_all_docx_zip_button")
                        ) {
                            Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ZIP DOCX", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportSinglePdf,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_single_pdf_button")
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("1 PDF", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onExportSingleDocx,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_single_docx_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("1 DOCX", maxLines = 1)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BlueHighlightBg,
                            border = BorderStroke(1.dp, BlueHighlightBorder)
                        ) {
                            IconButton(
                                onClick = onShareAllPdf,
                                enabled = !isExporting,
                                modifier = Modifier.testTag("share_all_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Bagikan PDF massal",
                                    tint = RoyalBlueDeep
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
