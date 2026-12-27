package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocxContent
import com.example.core.docengine.PdfTextEdit
import com.example.core.docengine.PptxContent
import com.example.core.docengine.ScanFilter
import com.example.core.docengine.SpreadsheetData
import com.example.core.docengine.WatermarkConfig
import com.example.core.model.DocFormat
import com.example.data.local.AppPreferences
import com.example.data.local.AppThemeMode
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderEntity
import com.example.data.local.QuadDocDatabase
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedStampEntity
import com.example.data.local.SortOption
import com.example.data.local.UserPrefsState
import com.example.data.repository.DocumentRepository
import com.example.data.templates.DocTemplate
import com.example.ui.screens.PremiumFeature
import com.example.ui.screens.RewardedUnlockTracker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class MainTab(val labelAz: String) {
    HOME("Ana"),
    TOOLS("Alətlər"),
    TEMPLATES("Şablon"),
    FILES("Fayllar"),
    SETTINGS("Ayarlar"),
}

enum class FormatFilter(val labelAz: String) {
    ALL("Hamısı"),
    DOCX("DOCX"),
    XLSX("XLSX"),
    PPTX("PPTX"),
    PDF("PDF"),
    TXT_CSV("TXT/CSV"),
    FAVORITES("Seçilmiş"),
}

sealed interface ActiveEditor {
    data object None : ActiveEditor
    data class TextEditor(val doc: DocumentEntity, val content: DocxContent, val isDirty: Boolean = false) : ActiveEditor
    data class SheetEditor(val doc: DocumentEntity, val data: SpreadsheetData, val isDirty: Boolean = false) : ActiveEditor
    data class SlideEditor(val doc: DocumentEntity, val content: PptxContent, val isDirty: Boolean = false) : ActiveEditor
    data class PdfViewer(val doc: DocumentEntity, val decryptedTempPath: String? = null) : ActiveEditor
}

data class HomeUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val searchQuery: String = "",
    val formatFilter: FormatFilter = FormatFilter.ALL,
    val selectedFolder: String = "Hamısı",
    val selectedTag: String? = null,
    val showTrash: Boolean = false,
    val prefs: UserPrefsState = UserPrefsState(),
    val showAppOpenAd: Boolean = false,
    val showProSheet: Boolean = false,
    val showWatermarkSheet: Boolean = false,
    val unlockTargetDoc: DocumentEntity? = null,
    val pendingRewardedFeature: PremiumFeature? = null,
    val isBusy: Boolean = false,
    /** Human-readable Azerbaijani description of the current loading stage (shown over the UI). */
    val busyLabel: String = "",
)

class QuadDocViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsStore = AppPreferences(application)
    private val db = QuadDocDatabase.getInstance(application)
    val repository = DocumentRepository(application, db.documentDao(), prefsStore)
    private val rewardedTracker = RewardedUnlockTracker()
    private var pendingRewardedCallback: (() -> Unit)? = null

    private val initialPrefs = prefsStore.load()

    private val shouldShowLaunchAd = initialPrefs.showOpenAdOnLaunch &&
        (!initialPrefs.isProPreview || initialPrefs.showAdEvenIfPro)

    private val _uiState = MutableStateFlow(
        HomeUiState(
            prefs = initialPrefs,
            showAppOpenAd = shouldShowLaunchAd,
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _activeEditor = MutableStateFlow<ActiveEditor>(ActiveEditor.None)
    val activeEditor: StateFlow<ActiveEditor> = _activeEditor.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages = _messages.asSharedFlow()

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedDocuments: StateFlow<List<DocumentEntity>> = repository.trashedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedStamps: StateFlow<List<SavedStampEntity>> = repository.savedStamps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredDocuments: StateFlow<List<DocumentEntity>> = combine(
        allDocuments,
        _uiState,
    ) { docs, state ->
        var list = docs
        list = when (state.formatFilter) {
            FormatFilter.ALL -> list
            FormatFilter.DOCX -> list.filter { DocFormat.fromExtension(it.extension).let { f -> f == DocFormat.DOCX || f == DocFormat.DOC || f == DocFormat.RTF || f == DocFormat.ODT } }
            FormatFilter.XLSX -> list.filter { DocFormat.fromExtension(it.extension).let { f -> f == DocFormat.XLSX || f == DocFormat.XLS || f == DocFormat.ODS } }
            FormatFilter.PPTX -> list.filter { DocFormat.fromExtension(it.extension).let { f -> f == DocFormat.PPTX || f == DocFormat.PPT || f == DocFormat.ODP } }
            FormatFilter.PDF -> list.filter { it.extension.equals("pdf", true) }
            FormatFilter.TXT_CSV -> list.filter {
                val e = it.extension.lowercase()
                e == "txt" || e == "csv" || e == "tsv" || e == "md"
            }
            FormatFilter.FAVORITES -> list.filter { it.isFavorite }
        }
        val tag = state.selectedTag
        if (!tag.isNullOrBlank()) {
            list = list.filter { it.tagList().contains(tag) }
        }
        val q = state.searchQuery.trim()
        if (q.isNotEmpty()) {
            list = list.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.extension.contains(q, ignoreCase = true) ||
                    it.previewSnippet.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true) ||
                    it.tagsCsv.contains(q, ignoreCase = true)
            }
        }
        when (state.prefs.sortOption) {
            SortOption.RECENT -> list.sortedByDescending { it.lastOpenedAt }
            SortOption.NAME -> list.sortedBy { it.title.lowercase() }
            SortOption.SIZE -> list.sortedByDescending { it.sizeBytes }
            SortOption.TYPE -> list.sortedBy { it.extension }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try {
                repository.ensureStarterDocuments()
            } catch (_: Throwable) {
                notify("İlkin sənədlər hazırlanmadı")
            }
        }
    }

    fun selectTab(tab: MainTab) = _uiState.update { it.copy(selectedTab = tab) }
    fun setSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }
    fun commitSearch(query: String) {
        viewModelScope.launch { repository.recordSearch(query) }
    }
    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    fun setFormatFilter(filter: FormatFilter) = _uiState.update { it.copy(formatFilter = filter) }
    fun setSelectedFolder(folder: String) = _uiState.update { it.copy(selectedFolder = folder, showTrash = false) }
    fun setSelectedTag(tag: String?) = _uiState.update { it.copy(selectedTag = if (it.selectedTag == tag) null else tag) }
    fun setShowTrash(show: Boolean) = _uiState.update { it.copy(showTrash = show) }

    fun dismissAppOpenAd() = _uiState.update { it.copy(showAppOpenAd = false) }
    fun triggerAppOpenAdPreview() = _uiState.update { it.copy(showAppOpenAd = true) }
    fun setShowProSheet(show: Boolean) = _uiState.update { it.copy(showProSheet = show) }
    fun setShowWatermarkSheet(show: Boolean) = _uiState.update { it.copy(showWatermarkSheet = show) }
    fun dismissUnlockDialog() = _uiState.update { it.copy(unlockTargetDoc = null) }

    fun requestPremiumAction(feature: PremiumFeature, action: () -> Unit) {
        val isPro = _uiState.value.prefs.isProPreview
        if (rewardedTracker.consumeIfNeeded(feature, isPro)) {
            action()
        } else {
            pendingRewardedCallback = action
            _uiState.update { it.copy(pendingRewardedFeature = feature) }
        }
    }

    fun grantRewardedUnlockAndProceed() {
        val feature = _uiState.value.pendingRewardedFeature
        val callback = pendingRewardedCallback
        pendingRewardedCallback = null
        _uiState.update { it.copy(pendingRewardedFeature = null) }
        if (feature != null) {
            rewardedTracker.grantOneUse(feature)
            rewardedTracker.consumeIfNeeded(feature, _uiState.value.prefs.isProPreview)
            notify("${feature.titleAz} bu əməliyyat üçün açıldı")
            callback?.invoke()
        }
    }

    fun dismissRewardedDialog() {
        pendingRewardedCallback = null
        _uiState.update { it.copy(pendingRewardedFeature = null) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefsStore.setThemeMode(mode)
        _uiState.update { it.copy(prefs = it.prefs.copy(themeMode = mode)) }
    }

    fun setShowBannerAds(show: Boolean) {
        prefsStore.setShowBannerAds(show)
        _uiState.update { it.copy(prefs = it.prefs.copy(showBannerAds = show)) }
    }

    fun setShowOpenAdOnLaunch(show: Boolean) {
        prefsStore.setShowOpenAdOnLaunch(show)
        _uiState.update { it.copy(prefs = it.prefs.copy(showOpenAdOnLaunch = show)) }
    }

    fun setShowAdEvenIfPro(show: Boolean) {
        prefsStore.setShowAdEvenIfPro(show)
        _uiState.update { it.copy(prefs = it.prefs.copy(showAdEvenIfPro = show)) }
    }

    fun setProPreview(enabled: Boolean) {
        prefsStore.setProPreview(enabled)
        _uiState.update {
            it.copy(
                prefs = it.prefs.copy(isProPreview = enabled),
                showProSheet = false,
            )
        }
        notify(if (enabled) "QuadDoc Pro sınaq rejimi aktivdir" else "Pulsuz rejim aktiv edildi")
    }

    fun updateWatermark(config: WatermarkConfig) {
        prefsStore.setWatermark(config)
        _uiState.update { it.copy(prefs = it.prefs.copy(watermark = config)) }
    }

    fun toggleGridView() {
        val next = !_uiState.value.prefs.isGridView
        prefsStore.setGridView(next)
        _uiState.update { it.copy(prefs = it.prefs.copy(isGridView = next)) }
    }

    fun setSortOption(option: SortOption) {
        prefsStore.setSortOption(option)
        _uiState.update { it.copy(prefs = it.prefs.copy(sortOption = option)) }
    }

    private fun setBusy(label: String) {
        _uiState.update { it.copy(isBusy = true, busyLabel = label) }
    }

    private fun clearBusy() {
        _uiState.update { it.copy(isBusy = false, busyLabel = "") }
    }

    /**
     * Loads the document into the matching editor and updates the loading overlay stage text.
     * Callers own the busy flag (set before, cleared in their finally block) so nested work never
     * races and hides the spinner while the file is still being parsed.
     */
    private suspend fun openDocumentInternal(doc: DocumentEntity) {
        val file = File(doc.localPath)
        if (!file.exists()) {
            notify("Fayl cihazda tapılmadı")
            return
        }
        repository.markOpened(doc.id)
        val format = DocFormat.fromExtension(doc.extension)
        val progress: (String) -> Unit = { label -> setBusy(label) }
        val editor = when {
            format == DocFormat.PDF -> {
                setBusy("PDF səhifələri hazırlanır…")
                ActiveEditor.PdfViewer(doc)
            }
            format.isWordLike -> {
                setBusy("Mətn sənədi oxunur…")
                ActiveEditor.TextEditor(doc, repository.loadDocxOrTxt(doc, progress))
            }
            format.isSheetLike -> {
                setBusy("Cədvəl oxunur…")
                ActiveEditor.SheetEditor(doc, repository.loadSpreadsheet(doc, progress))
            }
            format.isSlideLike -> {
                setBusy("Təqdimat oxunur…")
                ActiveEditor.SlideEditor(doc, repository.loadPptx(doc, progress))
            }
            else -> {
                setBusy("Fayl oxunur…")
                ActiveEditor.TextEditor(doc, repository.loadDocxOrTxt(doc, progress))
            }
        }
        setBusy("Redaktor hazırlanır…")
        _activeEditor.value = editor
        if (format.isLegacyReadConversion) {
            notify("${format.label} baxış rejimində açıldı (yadda saxladıqda müasir formata çevrilir)")
        }
    }

    fun openDocument(doc: DocumentEntity) {
        if (doc.isEncrypted) {
            _uiState.update { it.copy(unlockTargetDoc = doc) }
            return
        }
        viewModelScope.launch {
            setBusy("Sənəd açılır…")
            try {
                openDocumentInternal(doc)
            } catch (_: Throwable) {
                notify("Faylı açmaq mümkün olmadı — format zədələnmiş ola bilər")
            } finally {
                clearBusy()
            }
        }
    }

    fun unlockAndOpenPdf(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            setBusy("Parol yoxlanılır və PDF açılır…")
            try {
                val decrypted = repository.decryptPdfToTemp(doc, password)
                if (decrypted != null) {
                    repository.markOpened(doc.id)
                    _uiState.update { it.copy(unlockTargetDoc = null) }
                    _activeEditor.value = ActiveEditor.PdfViewer(doc, decryptedTempPath = decrypted.absolutePath)
                } else {
                    notify("Parol yanlışdır")
                }
            } catch (_: Throwable) {
                notify("PDF açılarkən xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun removePdfPassword(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            setBusy("Parol yoxlanılır…")
            try {
                val unlocked = repository.removeEncryption(doc, password)
                if (unlocked != null) {
                    notify("Parol kilidi uğurla qaldırıldı")
                    _activeEditor.value = ActiveEditor.PdfViewer(unlocked)
                } else {
                    notify("Parol yanlışdır")
                }
            } catch (_: Throwable) {
                notify("Parolu qaldırmaq alınmadı")
            } finally {
                clearBusy()
            }
        }
    }

    fun closeEditor() {
        val current = _activeEditor.value
        if (current is ActiveEditor.PdfViewer && current.decryptedTempPath != null) {
            runCatching { File(current.decryptedTempPath).delete() }
        }
        _activeEditor.value = ActiveEditor.None
    }

    fun createBlank(format: DocFormat, title: String? = null) {
        viewModelScope.launch {
            setBusy("Yeni sənəd yaradılır…")
            try {
                val created = repository.createBlankDocument(format, title)
                setBusy("Sənəd açılır…")
                openDocumentInternal(created)
            } catch (_: Throwable) {
                notify("Yeni sənəd yaratmaq alınmadı")
            } finally {
                clearBusy()
            }
        }
    }

    fun createFromTemplate(template: DocTemplate, fields: Map<String, String>) {
        viewModelScope.launch {
            setBusy("Şablon tətbiq edilir…")
            try {
                val created = repository.createFromTemplate(template, fields)
                notify("Şablondan yaradıldı: ${created.title}")
                setBusy("Sənəd açılır…")
                openDocumentInternal(created)
            } catch (_: Throwable) {
                notify("Şablondan yaratmaq alınmadı")
            } finally {
                clearBusy()
            }
        }
    }

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            setBusy("Fayl idxal edilir…")
            try {
                val imported = repository.importFromUri(uri) { label -> setBusy(label) }
                if (imported != null) {
                    notify("Fayl əlavə edildi: ${imported.title}")
                    setBusy("Fayl açılır…")
                    openDocumentInternal(imported)
                } else notify("Faylı açmaq mümkün olmadı")
            } catch (_: Throwable) {
                notify("Fayl idxalı zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun updateTextContent(content: DocxContent) {
        val current = _activeEditor.value
        if (current is ActiveEditor.TextEditor) {
            _activeEditor.value = current.copy(content = content, isDirty = true)
        }
    }

    fun updateSheetData(data: SpreadsheetData) {
        val current = _activeEditor.value
        if (current is ActiveEditor.SheetEditor) {
            _activeEditor.value = current.copy(data = data, isDirty = true)
        }
    }

    fun updatePptxContent(content: PptxContent) {
        val current = _activeEditor.value
        if (current is ActiveEditor.SlideEditor) {
            _activeEditor.value = current.copy(content = content, isDirty = true)
        }
    }

    fun saveActiveDocument(onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                when (val current = _activeEditor.value) {
                    is ActiveEditor.TextEditor -> {
                        val saved = repository.saveDocxOrTxt(current.doc, current.content)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        notify("Yadda saxlanıldı")
                    }
                    is ActiveEditor.SheetEditor -> {
                        val saved = repository.saveSpreadsheet(current.doc, current.data)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        notify("Cədvəl yadda saxlanıldı")
                    }
                    is ActiveEditor.SlideEditor -> {
                        val saved = repository.savePptx(current.doc, current.content)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        notify("Təqdimat yadda saxlanıldı")
                    }
                    else -> Unit
                }
                onSaved?.invoke()
            } catch (_: Throwable) {
                notify("Yadda saxlama zamanı xəta baş verdi")
            }
        }
    }

    fun savePdfNotes(docId: Long, notes: String) {
        viewModelScope.launch {
            repository.updatePdfNotes(docId, notes)
            val current = _activeEditor.value
            if (current is ActiveEditor.PdfViewer && current.doc.id == docId) {
                _activeEditor.value = current.copy(doc = current.doc.copy(pdfNotes = notes))
            }
            notify("Qeydlər yadda saxlanıldı")
        }
    }

    fun convertActiveOrDocToPdf(doc: DocumentEntity, openAfter: Boolean = true) {
        viewModelScope.launch {
            setBusy("PDF-ə çevrilməyə hazırlanır…")
            try {
                val current = _activeEditor.value
                val sourceDoc = when {
                    current is ActiveEditor.TextEditor && current.doc.id == doc.id && current.isDirty -> {
                        val saved = repository.saveDocxOrTxt(current.doc, current.content)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        saved
                    }
                    current is ActiveEditor.SheetEditor && current.doc.id == doc.id && current.isDirty -> {
                        val saved = repository.saveSpreadsheet(current.doc, current.data)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        saved
                    }
                    current is ActiveEditor.SlideEditor && current.doc.id == doc.id && current.isDirty -> {
                        val saved = repository.savePptx(current.doc, current.content)
                        _activeEditor.value = current.copy(doc = saved, isDirty = false)
                        saved
                    }
                    else -> doc
                }
                val pdfDoc = repository.convertToPdf(
                    entity = sourceDoc,
                    watermark = _uiState.value.prefs.watermark,
                    addAsDocument = true,
                    onProgress = { label -> setBusy(label) },
                )
                if (pdfDoc != null) {
                    notify("PDF yaradıldı: ${pdfDoc.title}")
                    if (openAfter) openDocumentInternal(pdfDoc)
                } else notify("PDF çevrilməsi alınmadı")
            } catch (_: Throwable) {
                notify("PDF çevrilməsi zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    // ==================== PDF TOOLKIT ACTIONS ====================

    fun mergePdfs(docs: List<DocumentEntity>, outputTitle: String) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.mergePdfs(docs, outputTitle)
                if (result != null) {
                    notify("PDF-lər birləşdirildi: ${result.title}")
                    openDocumentInternal(result)
                } else notify("Birləşdirmə zamanı xəta baş verdi")
            } catch (_: Throwable) {
                notify("Birləşdirmə zamanı yaddaş çatışmadı")
            } finally {
                clearBusy()
            }
        }
    }

    fun splitPdf(doc: DocumentEntity, pageIndices: List<Int>, outputTitle: String) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.splitPdf(doc, pageIndices, outputTitle)
                if (result != null) {
                    notify("Səhifələr ayrıldı: ${result.title}")
                    openDocumentInternal(result)
                } else notify("PDF ayırma alınmadı")
            } catch (_: Throwable) {
                notify("PDF ayırma zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun createPdfFromImages(uris: List<Uri>, title: String, filter: ScanFilter) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.imagesToPdf(uris, title, filter)
                if (result != null) {
                    notify("Skan PDF yaradıldı (${uris.size} səhifə)")
                    openDocumentInternal(result)
                } else notify("Şəkillərdən PDF yaratmaq alınmadı")
            } catch (_: Throwable) {
                notify("Skan zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun saveAndStampSignature(
        targetDoc: DocumentEntity,
        bitmap: Bitmap,
        name: String,
        kind: String,
        saveToLibrary: Boolean,
        pageIndex: Int,
        xFraction: Float,
        yFraction: Float,
        widthFraction: Float,
    ) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                if (saveToLibrary) repository.saveStampBitmap(name, kind, bitmap)
                val result = repository.applyStampToPdf(targetDoc, bitmap, pageIndex, xFraction, yFraction, widthFraction)
                if (result != null) {
                    notify("İmza/möhür tətbiq edildi")
                    openDocumentInternal(result)
                } else notify("İmzanı yerləşdirmək alınmadı")
            } catch (_: Throwable) {
                notify("İmza tətbiq olunarkən xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun saveStampOnly(name: String, kind: String, bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                repository.saveStampBitmap(name, kind, bitmap)
                notify(if (kind == "SIGNATURE") "İmza saxlanıldı" else "Möhür saxlanıldı")
            } catch (_: Throwable) {
                notify("İmzanı saxlamaq alınmadı")
            }
        }
    }

    fun deleteSavedStamp(stamp: SavedStampEntity) {
        viewModelScope.launch { runCatching { repository.deleteSavedStamp(stamp) } }
    }

    fun applyWatermarkToPdf(doc: DocumentEntity, config: WatermarkConfig) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.applyWatermarkToExistingPdf(doc, config)
                if (result != null) {
                    notify("Su nişanı PDF-ə əlavə edildi")
                    openDocumentInternal(result)
                } else notify("Su nişanı tətbiq olunmadı")
            } catch (_: Throwable) {
                notify("Su nişanı zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun applyPdfTextEdits(doc: DocumentEntity, effectiveFile: File, edits: List<PdfTextEdit>) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.applyPdfTextEdits(doc, effectiveFile, edits)
                if (result != null) {
                    notify("PDF mətni yadda saxlanıldı (${edits.size} dəyişiklik)")
                    openDocumentInternal(result)
                } else {
                    notify("PDF mətnini saxlamaq alınmadı")
                }
            } catch (_: Throwable) {
                notify("PDF redaktəsi zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun rotatePdfPage(doc: DocumentEntity, effectiveFile: File, pageIndex: Int, deltaDegrees: Int) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.rotatePdfPage(doc, effectiveFile, pageIndex, deltaDegrees)
                if (result != null) {
                    notify("Səhifə çevrildi")
                    openDocumentInternal(result)
                } else notify("Səhifəni çevirmək alınmadı")
            } catch (_: Throwable) {
                notify("Səhifə çevrilərkən xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun deletePdfPage(doc: DocumentEntity, effectiveFile: File, pageIndex: Int) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val result = repository.deletePdfPage(doc, effectiveFile, pageIndex)
                if (result != null) {
                    notify("Səhifə silindi")
                    openDocumentInternal(result)
                } else notify("Sonuncu səhifə silinə bilməz")
            } catch (_: Throwable) {
                notify("Səhifə silinərkən xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun encryptPdf(doc: DocumentEntity, password: String) {
        viewModelScope.launch {
            setBusy("Emal olunur…")
            try {
                val updated = repository.encryptPdfDocument(doc, password)
                if (updated != null) {
                    notify("PDF AES-256 parol ilə qorundu")
                    if ((_activeEditor.value as? ActiveEditor.PdfViewer)?.doc?.id == doc.id) {
                        closeEditor()
                    }
                } else notify("Şifrələmə alınmadı")
            } catch (_: Throwable) {
                notify("Şifrələmə zamanı xəta baş verdi")
            } finally {
                clearBusy()
            }
        }
    }

    fun printDocument(doc: DocumentEntity, decryptedFile: File? = null) {
        viewModelScope.launch {
            val ok = repository.printDocument(doc, decryptedFile)
            if (!ok) notify("Çap üçün sənəd hazırlanmadı")
        }
    }

    fun shareDocument(doc: DocumentEntity, overrideFile: File? = null) {
        runCatching { repository.shareDocument(doc, overrideFile) }
            .onFailure { notify("Paylaşım zamanı xəta baş verdi") }
    }

    fun exportDocumentToUri(doc: DocumentEntity, uri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportToUri(doc, uri)
            notify(if (ok) "Fayl cihaza ixrac edildi" else "İxrac alınmadı")
        }
    }

    // ==================== FOLDERS, TAGS & TRASH ====================

    fun createFolder(name: String, colorHex: String) {
        viewModelScope.launch {
            repository.createFolder(name, colorHex)
            notify("Qovluq yaradıldı: $name")
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repository.deleteFolder(folder)
            if (_uiState.value.selectedFolder == folder.name) setSelectedFolder("Hamısı")
            notify("Qovluq silindi")
        }
    }

    fun updateTags(doc: DocumentEntity, tags: List<String>) {
        viewModelScope.launch {
            repository.updateTags(doc.id, tags)
            notify("Etiketlər yeniləndi")
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch { repository.toggleFavorite(doc) }
    }

    fun renameDocument(doc: DocumentEntity, newTitle: String) {
        viewModelScope.launch {
            repository.rename(doc, newTitle)
            notify("Ad dəyişdirildi")
        }
    }

    fun moveDocumentToFolder(doc: DocumentEntity, folderName: String) {
        viewModelScope.launch {
            repository.moveToFolder(doc, folderName)
            notify("'$folderName' qovluğuna köçürüldü")
        }
    }

    fun moveToTrash(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.moveToTrash(doc.id.let { doc })
            closeIfActive(doc.id)
            notify("Zibil qutusuna köçürüldü")
        }
    }

    fun restoreFromTrash(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.restoreFromTrash(doc)
            notify("Bərpa edildi: ${doc.title}")
        }
    }

    fun permanentlyDelete(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.permanentlyDelete(doc)
            closeIfActive(doc.id)
            notify("Birdəfəlik silindi")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val count = repository.emptyTrash()
            notify("Zibil qutusu boşaldıldı ($count fayl)")
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = repository.clearExportCache()
            notify("Keş təmizləndi (${freed / 1024} KB)")
        }
    }

    private fun closeIfActive(docId: Long) {
        val active = _activeEditor.value
        val activeId = when (active) {
            is ActiveEditor.TextEditor -> active.doc.id
            is ActiveEditor.SheetEditor -> active.doc.id
            is ActiveEditor.SlideEditor -> active.doc.id
            is ActiveEditor.PdfViewer -> active.doc.id
            ActiveEditor.None -> null
        }
        if (activeId == docId) closeEditor()
    }

    fun notify(msg: String) { _messages.tryEmit(msg) }
    fun createEmptyParagraph(text: String = ""): DocParagraph = DocParagraph(text = text)
}
