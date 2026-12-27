package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.DocFormat
import com.example.data.local.AppThemeMode
import com.example.data.local.DocumentEntity
import com.example.ui.ActiveEditor
import com.example.ui.MainTab
import com.example.ui.QuadDocViewModel
import com.example.ui.components.CreateDocumentDialog
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.InlineBannerAdSlot
import com.example.ui.components.MoveFolderDialog
import com.example.ui.components.PasswordDialog
import com.example.ui.components.RenameDocumentDialog
import com.example.ui.components.TagEditorDialog
import com.example.ui.editors.DocxTextEditorScreen
import com.example.ui.editors.PdfViewerScreen
import com.example.ui.editors.PptxEditorScreen
import com.example.ui.editors.SpreadsheetEditorScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProUpgradeSheet
import com.example.ui.screens.RewardedAdUnlockDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignatureAndStampSheet
import com.example.ui.screens.SplashAdOverlay
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WatermarkDesignerSheet
import com.example.ui.theme.QuadDocTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: QuadDocViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.prefs.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            QuadDocTheme(darkTheme = darkTheme) {
                QuadDocApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.importDocument(uri)
            }
        }
    }
}

@Composable
private fun QuadDocApp(viewModel: QuadDocViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allDocs by viewModel.allDocuments.collectAsStateWithLifecycle()
    val trashedDocs by viewModel.trashedDocuments.collectAsStateWithLifecycle()
    val filteredDocs by viewModel.filteredDocuments.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val savedStamps by viewModel.savedStamps.collectAsStateWithLifecycle()
    val activeEditor by viewModel.activeEditor.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var moveTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var tagTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var deleteForeverTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var exportTarget by remember { mutableStateOf<DocumentEntity?>(null) }

    // PDF viewer sheet targets
    var pdfSignTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var pdfSignTotalPages by remember { mutableIntStateOf(1) }
    var pdfWatermarkTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var pdfLockTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var pdfRemoveLockTarget by remember { mutableStateOf<DocumentEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission Android Storage Access Framework document picker
    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDocument(uri)
        }
    }

    // Export file back to user-selected device location
    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val doc = exportTarget
        if (uri != null && doc != null) {
            viewModel.exportDocumentToUri(doc, uri)
        }
        exportTarget = null
    }

    fun launchImportPicker() {
        openDocLauncher.launch(
            arrayOf(
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/msword",
                "application/rtf",
                "text/rtf",
                "application/vnd.oasis.opendocument.text",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "application/vnd.oasis.opendocument.spreadsheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/vnd.ms-powerpoint",
                "application/vnd.oasis.opendocument.presentation",
                "text/plain",
                "text/markdown",
                "text/csv",
                "text/comma-separated-values",
                "text/tab-separated-values",
            )
        )
    }

    fun launchExport(doc: DocumentEntity) {
        exportTarget = doc
        exportDocLauncher.launch(doc.fileName)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val editor = activeEditor) {
            is ActiveEditor.TextEditor -> {
                DocxTextEditorScreen(
                    doc = editor.doc,
                    content = editor.content,
                    isDirty = editor.isDirty,
                    isProActive = uiState.prefs.isProPreview,
                    onRequestPremiumAction = viewModel::requestPremiumAction,
                    onContentChange = viewModel::updateTextContent,
                    onSave = { viewModel.saveActiveDocument() },
                    onConvertPdf = { viewModel.convertActiveOrDocToPdf(editor.doc, openAfter = true) },
                    onPrint = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.printDocument(editor.doc) }
                        } else {
                            viewModel.printDocument(editor.doc)
                        }
                    },
                    onShare = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.shareDocument(editor.doc) }
                        } else {
                            viewModel.shareDocument(editor.doc)
                        }
                    },
                    onExport = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { launchExport(editor.doc) }
                        } else {
                            launchExport(editor.doc)
                        }
                    },
                    onBack = viewModel::closeEditor,
                )
            }

            is ActiveEditor.SheetEditor -> {
                SpreadsheetEditorScreen(
                    doc = editor.doc,
                    data = editor.data,
                    isDirty = editor.isDirty,
                    onDataChange = viewModel::updateSheetData,
                    onSave = { viewModel.saveActiveDocument() },
                    onConvertPdf = { viewModel.convertActiveOrDocToPdf(editor.doc, openAfter = true) },
                    onPrint = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.printDocument(editor.doc) }
                        } else {
                            viewModel.printDocument(editor.doc)
                        }
                    },
                    onShare = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.shareDocument(editor.doc) }
                        } else {
                            viewModel.shareDocument(editor.doc)
                        }
                    },
                    onExport = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { launchExport(editor.doc) }
                        } else {
                            launchExport(editor.doc)
                        }
                    },
                    onBack = viewModel::closeEditor,
                )
            }

            is ActiveEditor.SlideEditor -> {
                PptxEditorScreen(
                    doc = editor.doc,
                    content = editor.content,
                    isDirty = editor.isDirty,
                    onContentChange = viewModel::updatePptxContent,
                    onSave = { viewModel.saveActiveDocument() },
                    onConvertPdf = { viewModel.convertActiveOrDocToPdf(editor.doc, openAfter = true) },
                    onPrint = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.printDocument(editor.doc) }
                        } else {
                            viewModel.printDocument(editor.doc)
                        }
                    },
                    onShare = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { viewModel.shareDocument(editor.doc) }
                        } else {
                            viewModel.shareDocument(editor.doc)
                        }
                    },
                    onExport = {
                        if (editor.isDirty) {
                            viewModel.saveActiveDocument { launchExport(editor.doc) }
                        } else {
                            launchExport(editor.doc)
                        }
                    },
                    onBack = viewModel::closeEditor,
                )
            }

            is ActiveEditor.PdfViewer -> {
                val effectivePath = editor.decryptedTempPath ?: editor.doc.localPath
                val decryptedFile = editor.decryptedTempPath?.let(::File)
                PdfViewerScreen(
                    doc = editor.doc,
                    effectiveFilePath = effectivePath,
                    isEncrypted = editor.doc.isEncrypted,
                    isProActive = uiState.prefs.isProPreview,
                    onRequestPremiumAction = viewModel::requestPremiumAction,
                    onApplyTextEdits = { edits ->
                        viewModel.applyPdfTextEdits(editor.doc, File(effectivePath), edits)
                    },
                    onRotatePage = { pageIdx, deg ->
                        viewModel.rotatePdfPage(editor.doc, File(effectivePath), pageIdx, deg)
                    },
                    onDeletePage = { pageIdx ->
                        viewModel.deletePdfPage(editor.doc, File(effectivePath), pageIdx)
                    },
                    onSaveNotes = { notes -> viewModel.savePdfNotes(editor.doc.id, notes) },
                    onOpenSignStamp = { totalPages ->
                        pdfSignTotalPages = totalPages
                        pdfSignTarget = editor.doc
                    },
                    onOpenWatermark = { pdfWatermarkTarget = editor.doc },
                    onLockPdf = { pdfLockTarget = editor.doc },
                    onUnlockPermanent = { pdfRemoveLockTarget = editor.doc },
                    onPrint = { viewModel.printDocument(editor.doc, decryptedFile) },
                    onShare = { viewModel.shareDocument(editor.doc, decryptedFile) },
                    onExport = { launchExport(editor.doc) },
                    onBack = viewModel::closeEditor,
                )
            }

            ActiveEditor.None -> {
                val showBanner = uiState.prefs.showBannerAds &&
                    !uiState.prefs.isProPreview &&
                    uiState.selectedTab != MainTab.SETTINGS

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isExpanded = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        floatingActionButton = {
                            if (uiState.selectedTab == MainTab.HOME || uiState.selectedTab == MainTab.FILES) {
                                FloatingActionButton(
                                    onClick = { showCreateDialog = true },
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    containerColor = com.example.ui.theme.TealMint,
                                    contentColor = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.testTag("fab_create_doc"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Yeni sənəd yarat")
                                }
                            }
                        },
                        bottomBar = {
                            if (!isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding(),
                                ) {
                                    if (showBanner) {
                                        InlineBannerAdSlot(
                                            onUpgradeClick = { viewModel.setShowProSheet(true) },
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets(0, 0, 0, 0),
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = uiState.selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tab.labelAz,
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        tab.labelAz,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (isExpanded) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = uiState.selectedTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = tabIcon(tab, selected),
                                                    contentDescription = tab.labelAz,
                                                )
                                            },
                                            label = { Text(tab.labelAz) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .widthIn(max = 840.dp),
                                ) {
                                    Crossfade(
                                        targetState = uiState.selectedTab,
                                        label = "main_tab_crossfade",
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.HOME -> HomeScreen(
                                                allDocs = allDocs,
                                                documents = filteredDocs,
                                                recentSearches = recentSearches,
                                                searchQuery = uiState.searchQuery,
                                                formatFilter = uiState.formatFilter,
                                                isProActive = uiState.prefs.isProPreview,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onCommitSearch = viewModel::commitSearch,
                                                onClearRecentSearches = viewModel::clearRecentSearches,
                                                onFilterChange = viewModel::setFormatFilter,
                                                onCreateFormat = { fmt -> viewModel.createBlank(fmt) },
                                                onImportClick = ::launchImportPicker,
                                                onOpenTools = { viewModel.selectTab(MainTab.TOOLS) },
                                                onOpenTemplates = { viewModel.selectTab(MainTab.TEMPLATES) },
                                                onOpenFolder = { folder ->
                                                    viewModel.setSelectedFolder(folder)
                                                    viewModel.selectTab(MainTab.FILES)
                                                },
                                                onOpenPro = { viewModel.setShowProSheet(true) },
                                                onOpenDoc = viewModel::openDocument,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onConvertPdf = { viewModel.convertActiveOrDocToPdf(it, openAfter = true) },
                                                onPrint = { viewModel.printDocument(it) },
                                                onShare = viewModel::shareDocument,
                                                onRenameRequest = { renameTarget = it },
                                                onMoveFolderRequest = { moveTarget = it },
                                                onEditTagsRequest = { tagTarget = it },
                                                onDeleteRequest = { deleteTarget = it },
                                            )

                                            MainTab.TOOLS -> ToolsScreen(
                                                allDocs = allDocs,
                                                savedStamps = savedStamps,
                                                watermarkConfig = uiState.prefs.watermark,
                                                createCameraUri = { viewModel.repository.createCameraTempUri() },
                                                onMergePdfs = viewModel::mergePdfs,
                                                onSplitPdf = viewModel::splitPdf,
                                                onImagesToPdf = viewModel::createPdfFromImages,
                                                onSaveStampOnly = viewModel::saveStampOnly,
                                                onStampPdf = viewModel::saveAndStampSignature,
                                                onDeleteStamp = viewModel::deleteSavedStamp,
                                                onOpenWatermarkDesigner = { viewModel.setShowWatermarkSheet(true) },
                                                onApplyWatermarkToPdf = viewModel::applyWatermarkToPdf,
                                                onEncryptPdf = viewModel::encryptPdf,
                                                onPrintDoc = { viewModel.printDocument(it) },
                                            )

                                            MainTab.TEMPLATES -> TemplatesScreen(
                                                isProActive = uiState.prefs.isProPreview,
                                                onUseTemplate = viewModel::createFromTemplate,
                                                onOpenPro = { viewModel.setShowProSheet(true) },
                                            )

                                            MainTab.FILES -> FilesScreen(
                                                documents = filteredDocs,
                                                trashedDocs = trashedDocs,
                                                folders = folders,
                                                searchQuery = uiState.searchQuery,
                                                selectedFolder = uiState.selectedFolder,
                                                selectedTag = uiState.selectedTag,
                                                showTrash = uiState.showTrash,
                                                sortOption = uiState.prefs.sortOption,
                                                isGridView = uiState.prefs.isGridView,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onFolderChange = viewModel::setSelectedFolder,
                                                onTagChange = viewModel::setSelectedTag,
                                                onShowTrashChange = viewModel::setShowTrash,
                                                onCreateFolderClick = { showCreateFolderDialog = true },
                                                onDeleteFolder = viewModel::deleteFolder,
                                                onSortChange = viewModel::setSortOption,
                                                onToggleView = viewModel::toggleGridView,
                                                onImportClick = ::launchImportPicker,
                                                onOpenDoc = viewModel::openDocument,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onConvertPdf = { viewModel.convertActiveOrDocToPdf(it, openAfter = true) },
                                                onPrint = { viewModel.printDocument(it) },
                                                onShare = viewModel::shareDocument,
                                                onRenameRequest = { renameTarget = it },
                                                onMoveFolderRequest = { moveTarget = it },
                                                onEditTagsRequest = { tagTarget = it },
                                                onDeleteRequest = { deleteTarget = it },
                                                onRestoreDoc = viewModel::restoreFromTrash,
                                                onDeleteForeverRequest = { deleteForeverTarget = it },
                                                onEmptyTrashRequest = { showEmptyTrashConfirm = true },
                                            )

                                            MainTab.SETTINGS -> SettingsScreen(
                                                prefs = uiState.prefs,
                                                docCount = allDocs.size,
                                                trashCount = trashedDocs.size,
                                                onThemeChange = viewModel::setThemeMode,
                                                onBannerToggle = viewModel::setShowBannerAds,
                                                onOpenAdToggle = viewModel::setShowOpenAdOnLaunch,
                                                onShowAdEvenIfProToggle = viewModel::setShowAdEvenIfPro,
                                                onPreviewOpenAd = viewModel::triggerAppOpenAdPreview,
                                                onOpenWatermarkDesigner = { viewModel.setShowWatermarkSheet(true) },
                                                onOpenTrash = {
                                                    viewModel.setShowTrash(true)
                                                    viewModel.selectTab(MainTab.FILES)
                                                },
                                                onOpenPro = { viewModel.setShowProSheet(true) },
                                                onClearCache = viewModel::clearCache,
                                            )
                                        }
                                    }
                                }
                                if (isExpanded && showBanner) {
                                    InlineBannerAdSlot(
                                        onUpgradeClick = { viewModel.setShowProSheet(true) },
                                        modifier = Modifier.widthIn(max = 720.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global loading overlay: tells the user which stage is running while a file opens,
        // imports or converts to PDF, and blocks accidental taps behind it.
        AnimatedVisibility(
            visible = uiState.isBusy,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .testTag("busy_overlay"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.widthIn(min = 220.dp, max = 300.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 3.dp,
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Zəhmət olmasa gözləyin",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.busyLabel.ifBlank { "Emal olunur…" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 5-second locked App Open Ad overlay (NO skip button!)
        AnimatedVisibility(
            visible = uiState.showAppOpenAd,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SplashAdOverlay(
                isProUser = uiState.prefs.isProPreview,
                onDismiss = viewModel::dismissAppOpenAd,
                onUpgradeClick = { viewModel.setShowProSheet(true) },
            )
        }
    }

    // ---- Dialogs & Bottom Sheets ----
    if (showCreateDialog) {
        CreateDocumentDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { format: DocFormat, title: String ->
                showCreateDialog = false
                viewModel.createBlank(format, title)
            },
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name, colorHex ->
                showCreateFolderDialog = false
                viewModel.createFolder(name, colorHex)
            },
        )
    }

    renameTarget?.let { target ->
        RenameDocumentDialog(
            currentTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                renameTarget = null
                viewModel.renameDocument(target, newTitle)
            },
        )
    }

    moveTarget?.let { target ->
        MoveFolderDialog(
            currentFolder = target.folderName,
            folders = folders,
            onDismiss = { moveTarget = null },
            onSelect = { folder ->
                moveTarget = null
                viewModel.moveDocumentToFolder(target, folder)
            },
        )
    }

    tagTarget?.let { target ->
        TagEditorDialog(
            docTitle = target.title,
            initialTags = target.tagList(),
            onDismiss = { tagTarget = null },
            onSave = { tags ->
                tagTarget = null
                viewModel.updateTags(target, tags)
            },
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            title = target.title,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                viewModel.moveToTrash(target)
            },
        )
    }

    deleteForeverTarget?.let { target ->
        DeleteConfirmDialog(
            title = target.title,
            message = "“${target.title}” cihazdan birdəfəlik silinəcək. Bu əməliyyat geri qaytarılmır.",
            confirmLabel = "Birdəfəlik sil",
            onDismiss = { deleteForeverTarget = null },
            onConfirm = {
                deleteForeverTarget = null
                viewModel.permanentlyDelete(target)
            },
        )
    }

    if (showEmptyTrashConfirm) {
        DeleteConfirmDialog(
            title = "Zibil qutusunu boşalt",
            message = "${trashedDocs.size} sənəd cihazdan birdəfəlik silinəcək.",
            confirmLabel = "Hamısını sil",
            onDismiss = { showEmptyTrashConfirm = false },
            onConfirm = {
                showEmptyTrashConfirm = false
                viewModel.emptyTrash()
            },
        )
    }

    uiState.unlockTargetDoc?.let { target ->
        PasswordDialog(
            title = "Parollu PDF-i aç",
            subtitle = "“${target.title}” AES-256 ilə qorunur.",
            confirmLabel = "Aç",
            onDismiss = viewModel::dismissUnlockDialog,
            onConfirm = { pwd -> viewModel.unlockAndOpenPdf(target, pwd) },
        )
    }

    pdfSignTarget?.let { target ->
        SignatureAndStampSheet(
            totalPages = pdfSignTotalPages,
            showPlacementOptions = true,
            onDismiss = { pdfSignTarget = null },
            onConfirm = { bmp, name, kind, saveLib, pageIdx, x, y, w ->
                pdfSignTarget = null
                viewModel.saveAndStampSignature(target, bmp, name, kind, saveLib, pageIdx, x, y, w)
            },
        )
    }

    pdfWatermarkTarget?.let { target ->
        WatermarkDesignerSheet(
            initialConfig = uiState.prefs.watermark,
            onDismiss = { pdfWatermarkTarget = null },
            onSave = { cfg ->
                viewModel.updateWatermark(cfg)
                pdfWatermarkTarget = null
                viewModel.notify("Su nişanı ayarları yadda saxlanıldı")
            },
            onApplyToExistingPdf = { cfg ->
                viewModel.updateWatermark(cfg)
                pdfWatermarkTarget = null
                viewModel.applyWatermarkToPdf(target, cfg)
            },
        )
    }

    if (uiState.showWatermarkSheet) {
        WatermarkDesignerSheet(
            initialConfig = uiState.prefs.watermark,
            onDismiss = { viewModel.setShowWatermarkSheet(false) },
            onSave = { cfg ->
                viewModel.updateWatermark(cfg)
                viewModel.setShowWatermarkSheet(false)
                viewModel.notify("Su nişanı ayarları yadda saxlanıldı")
            },
        )
    }

    pdfLockTarget?.let { target ->
        PasswordDialog(
            title = "AES-256 Parol qoy",
            subtitle = "“${target.title}” faylını açmaq üçün parol tələb olunacaq.",
            confirmLabel = "Şifrələ",
            onDismiss = { pdfLockTarget = null },
            onConfirm = { pwd ->
                pdfLockTarget = null
                viewModel.encryptPdf(target, pwd)
            },
        )
    }

    pdfRemoveLockTarget?.let { target ->
        PasswordDialog(
            title = "Parolu birdəfəlik qaldır",
            subtitle = "Kilidi açmaq üçün cari parolu daxil edin.",
            confirmLabel = "Kilidi aç",
            onDismiss = { pdfRemoveLockTarget = null },
            onConfirm = { pwd ->
                pdfRemoveLockTarget = null
                viewModel.removePdfPassword(target, pwd)
            },
        )
    }

    if (uiState.showProSheet) {
        ProUpgradeSheet(
            isProActive = uiState.prefs.isProPreview,
            showAdEvenIfPro = uiState.prefs.showAdEvenIfPro,
            onDismiss = { viewModel.setShowProSheet(false) },
            onToggleProPreview = viewModel::setProPreview,
            onToggleAdEvenIfPro = viewModel::setShowAdEvenIfPro,
        )
    }

    uiState.pendingRewardedFeature?.let { feature ->
        RewardedAdUnlockDialog(
            feature = feature,
            onWatchAdComplete = viewModel::grantRewardedUnlockAndProceed,
            onUpgradePro = {
                viewModel.dismissRewardedDialog()
                viewModel.setShowProSheet(true)
            },
            onDismiss = viewModel::dismissRewardedDialog,
        )
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    MainTab.TOOLS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
    MainTab.TEMPLATES -> if (selected) Icons.Filled.Article else Icons.Outlined.Article
    MainTab.FILES -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
