package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.LetterExportEngine
import com.example.engine.SpreadsheetEngine
import com.example.ui.screens.DataMassalScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.BlueHighlightBg
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import java.io.OutputStream

private data class NavTabSpec(
    val tab: AppTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavTabSpec(AppTab.TEMPLATES, "Template", Icons.Rounded.Description, Icons.Outlined.Description, "nav_templates"),
    NavTabSpec(AppTab.EDITOR, "Editor", Icons.Rounded.EditNote, Icons.Outlined.EditNote, "nav_editor"),
    NavTabSpec(AppTab.DATA, "Data", Icons.Rounded.GridOn, Icons.Outlined.GridOn, "nav_data"),
    NavTabSpec(AppTab.PREVIEW, "Pratinjau", Icons.Rounded.Visibility, Icons.Outlined.Visibility, "nav_preview")
)

private class PendingExportAction(
    val successMessage: String,
    val writer: (OutputStream) -> Unit
)

@Composable
fun SuratMasalApp(
    viewModel: SuratMasalViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Hold export callback across SAF CreateDocument activity result
    var pendingExport by remember { mutableStateOf<PendingExportAction?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Return to Templates tab on back press from secondary screens
    if (state.currentTab != AppTab.TEMPLATES) {
        BackHandler { viewModel.selectTab(AppTab.TEMPLATES) }
    }

    // SAF OpenDocument launchers (zero storage permission required!)
    val pickTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importTemplateFile(context, uri)
    }

    val pickSpreadsheetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importSpreadsheetFile(context, uri)
    }

    // SAF CreateDocument launchers for real downloads
    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val action = pendingExport
        pendingExport = null
        if (uri != null && action != null) {
            viewModel.exportToUri(context, uri, action.successMessage, action.writer)
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val action = pendingExport
        pendingExport = null
        if (uri != null && action != null) {
            viewModel.exportToUri(context, uri, action.successMessage, action.writer)
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val action = pendingExport
        pendingExport = null
        if (uri != null && action != null) {
            viewModel.exportToUri(context, uri, action.successMessage, action.writer)
        }
    }

    val createDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        val action = pendingExport
        pendingExport = null
        if (uri != null && action != null) {
            viewModel.exportToUri(context, uri, action.successMessage, action.writer)
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val action = pendingExport
        pendingExport = null
        if (uri != null && action != null) {
            viewModel.exportToUri(context, uri, action.successMessage, action.writer)
        }
    }

    fun launchTemplatePicker() {
        pickTemplateLauncher.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "text/plain",
                "text/html",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    fun launchSpreadsheetPicker() {
        pickSpreadsheetLauncher.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "text/csv",
                "text/comma-separated-values",
                "text/tab-separated-values",
                "*/*"
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(12.dp),
                        containerColor = Color(0xFF0F172A),
                        contentColor = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = state.currentTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalBlue,
                                        selectedTextColor = RoyalBlueDeep,
                                        indicatorColor = BlueHighlightBg,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoyalBlue,
                                    selectedTextColor = RoyalBlueDeep,
                                    indicatorColor = BlueHighlightBg,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (state.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(36.dp))
                        }
                    } else {
                        Crossfade(
                            targetState = state.currentTab,
                            animationSpec = tween(durationMillis = 180),
                            label = "tab_crossfade"
                        ) { tab ->
                            val active = state.activeProject
                            when {
                                tab == AppTab.TEMPLATES || active == null -> TemplatesScreen(
                                    projects = state.projects,
                                    activeProjectId = state.activeProjectId,
                                    searchQuery = state.searchQuery,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onUploadTemplate = ::launchTemplatePicker,
                                    onCreateBlank = viewModel::createBlankProject,
                                    onOpenProject = viewModel::openProject,
                                    onDuplicateProject = viewModel::duplicateProject,
                                    onDeleteProject = viewModel::deleteProject
                                )

                                tab == AppTab.EDITOR -> EditorScreen(
                                    project = active,
                                    onUploadTemplate = ::launchTemplatePicker,
                                    onUpdateMeta = { title, lhTitle, lhSub, lhAddr, font ->
                                        viewModel.updateMeta(
                                            title = title,
                                            letterheadTitle = lhTitle,
                                            letterheadSubtitle = lhSub,
                                            letterheadAddress = lhAddr,
                                            fontStyle = font
                                        )
                                    },
                                    onUpdateRichContent = viewModel::updateRichContent,
                                    onAutoDetect = viewModel::autoDetectTagsInEditor,
                                    onRegisterBlueField = viewModel::registerBlueFieldFromOffice,
                                    onAddField = viewModel::addManualField,
                                    onRenameField = viewModel::renameField,
                                    onRemoveField = viewModel::removeField,
                                    onGoToData = { viewModel.selectTab(AppTab.DATA) }
                                )

                                tab == AppTab.DATA -> {
                                    val slug = viewModel.safeFileSlug(active.title)
                                    DataMassalScreen(
                                        project = active,
                                        inputMode = state.dataInputMode,
                                        pendingImport = state.pendingImport,
                                        onModeChange = viewModel::setDataInputMode,
                                        onExportXlsxTemplate = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "Format Excel (.xlsx) berhasil disimpan"
                                            ) { out ->
                                                SpreadsheetEngine.writeXlsx(
                                                    fields = active.fields,
                                                    rows = active.rows,
                                                    includeSampleIfEmpty = true,
                                                    output = out
                                                )
                                            }
                                            createXlsxLauncher.launch("format_${slug}.xlsx")
                                        },
                                        onExportCsvTemplate = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "Format CSV berhasil disimpan"
                                            ) { out ->
                                                SpreadsheetEngine.writeCsv(
                                                    fields = active.fields,
                                                    rows = active.rows,
                                                    includeSampleIfEmpty = true,
                                                    output = out
                                                )
                                            }
                                            createCsvLauncher.launch("format_${slug}.csv")
                                        },
                                        onShareXlsxTemplate = {
                                            viewModel.shareFile(
                                                context = context,
                                                fileName = "format_${slug}.xlsx",
                                                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                            ) { out ->
                                                SpreadsheetEngine.writeXlsx(
                                                    fields = active.fields,
                                                    rows = active.rows,
                                                    includeSampleIfEmpty = true,
                                                    output = out
                                                )
                                            }
                                        },
                                        onPickSpreadsheetFile = ::launchSpreadsheetPicker,
                                        onUpdateImportMapping = viewModel::updateImportMapping,
                                        onCancelPendingImport = viewModel::cancelPendingImport,
                                        onApplyPendingImport = viewModel::applyPendingImport,
                                        onAddRow = viewModel::addEmptyRow,
                                        onUpdateRow = viewModel::updateWholeRow,
                                        onDuplicateRow = viewModel::duplicateRow,
                                        onDeleteRow = viewModel::deleteRow,
                                        onClearAllRows = viewModel::clearAllRows,
                                        onGoToPreview = { viewModel.selectTab(AppTab.PREVIEW) }
                                    )
                                }

                                tab == AppTab.PREVIEW -> {
                                    val slug = viewModel.safeFileSlug(active.title)
                                    val allIndices = if (active.rows.isEmpty()) listOf(-1) else active.rows.indices.toList()
                                    val currentRow = active.rows.getOrNull(state.previewRowIndex) ?: emptyMap()

                                    PreviewScreen(
                                        project = active,
                                        previewRowIndex = state.previewRowIndex,
                                        highlightValues = state.highlightPreviewValues,
                                        isExporting = state.isExporting,
                                        onSelectRowIndex = viewModel::setPreviewRowIndex,
                                        onToggleHighlight = viewModel::toggleHighlightPreview,
                                        onExportAllPdf = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "PDF massal (${allIndices.size} surat) berhasil disimpan"
                                            ) { out ->
                                                LetterExportEngine.writePdf(
                                                    project = active,
                                                    rowIndices = allIndices,
                                                    output = out,
                                                    highlightMergedValues = false
                                                )
                                            }
                                            createPdfLauncher.launch("${slug}_semua.pdf")
                                        },
                                        onExportAllDocxZip = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "Arsip ZIP (${allIndices.size} file DOCX) berhasil disimpan"
                                            ) { out ->
                                                LetterExportEngine.writeBulkDocxZip(active, out)
                                            }
                                            createZipLauncher.launch("${slug}_massal_docx.zip")
                                        },
                                        onExportSinglePdf = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "Surat #${state.previewRowIndex + 1} (.pdf) berhasil disimpan"
                                            ) { out ->
                                                LetterExportEngine.writePdf(
                                                    project = active,
                                                    rowIndices = listOf(state.previewRowIndex),
                                                    output = out,
                                                    highlightMergedValues = false
                                                )
                                            }
                                            createPdfLauncher.launch("${slug}_${state.previewRowIndex + 1}.pdf")
                                        },
                                        onExportSingleDocx = {
                                            pendingExport = PendingExportAction(
                                                successMessage = "Surat #${state.previewRowIndex + 1} (.docx) berhasil disimpan"
                                            ) { out ->
                                                LetterExportEngine.writeSingleDocx(active, currentRow, out)
                                            }
                                            createDocxLauncher.launch("${slug}_${state.previewRowIndex + 1}.docx")
                                        },
                                        onShareAllPdf = {
                                            viewModel.shareFile(
                                                context = context,
                                                fileName = "${slug}_semua.pdf",
                                                mimeType = "application/pdf"
                                            ) { out ->
                                                LetterExportEngine.writePdf(
                                                    project = active,
                                                    rowIndices = allIndices,
                                                    output = out,
                                                    highlightMergedValues = false
                                                )
                                            }
                                        },
                                        onGoToData = { viewModel.selectTab(AppTab.DATA) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
