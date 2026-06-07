package com.libly.app

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.libly.app.annotation.HighlightPolicy
import com.libly.app.core.model.Book
import com.libly.app.core.model.EbookFormat
import com.libly.app.core.model.EbookStatus
import com.libly.app.core.model.HighlightColor
import com.libly.app.core.model.ReadingPosition
import com.libly.app.core.model.TextHighlight
import com.libly.app.database.AndroidDatabaseDriverFactory
import com.libly.app.database.createLiblyDatabase
import com.libly.app.reader.ReadingPositionPolicy
import com.libly.app.repository.BookRepository
import com.libly.app.repository.HighlightRepository
import com.libly.app.repository.ReadingPositionRepository
import com.libly.app.repository.SqlDelightBookRepository
import com.libly.app.repository.SqlDelightHighlightRepository
import com.libly.app.repository.SqlDelightReadingPositionRepository
import com.libly.app.ui.theme.LiblyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val database by lazy { createLiblyDatabase(AndroidDatabaseDriverFactory(applicationContext)) }
    private val bookRepository by lazy { SqlDelightBookRepository(database) }
    private val positionRepository by lazy { SqlDelightReadingPositionRepository(database) }
    private val highlightRepository by lazy { SqlDelightHighlightRepository(database) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LiblyApp(
                bookRepository = bookRepository,
                positionRepository = positionRepository,
                highlightRepository = highlightRepository
            )
        }
    }
}

private enum class HomeTab {
    Library,
    Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiblyApp(
    bookRepository: BookRepository,
    positionRepository: ReadingPositionRepository,
    highlightRepository: HighlightRepository
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { LiblyPreferences(context) }
    var darkMode by rememberSaveable { mutableStateOf(preferences.darkMode) }
    var readingMode by rememberSaveable { mutableStateOf(preferences.readingMode) }
    var onlineScanEnabled by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(HomeTab.Library) }
    var books by remember { mutableStateOf<List<Book>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<Book?>(null) }
    var pendingImport by remember { mutableStateOf<StagedImport?>(null) }
    var pendingScanConsentUri by remember { mutableStateOf<Uri?>(null) }
    var scanStatus by remember { mutableStateOf<String?>(null) }
    var scanResultMessage by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            books = if (query.isBlank()) bookRepository.getBooks() else bookRepository.searchBooks(query)
        }
    }

    fun recoverPublicBooks() {
        scope.launch {
            AndroidEbookImportGateway.recoverPublicBooks().forEach { recovered ->
                if (bookRepository.getBook(recovered.id) == null) bookRepository.saveBook(recovered)
            }
            refresh()
        }
    }

    fun importUri(uri: Uri, userConsentedToUpload: Boolean) {
        scope.launch {
            scanStatus = "Scanning and validating the ebook..."
            when (val result = AndroidEbookImportGateway.stage(context, uri, onlineScanEnabled, userConsentedToUpload)) {
                is ImportUiResult.Imported -> {
                    bookRepository.saveBook(result.book)
                    scanStatus = null
                    scanResultMessage = result.book.scanSummary()
                    selectedBook = result.book
                    refresh()
                }
                is ImportUiResult.NeedsDecision -> {
                    scanStatus = null
                    pendingImport = result.stagedImport
                }
                is ImportUiResult.Rejected -> {
                    scanStatus = null
                    message = result.message
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (onlineScanEnabled) pendingScanConsentUri = uri else importUri(uri, false)
        }
    }

    LaunchedEffect(Unit) { recoverPublicBooks() }
    LaunchedEffect(query) { refresh() }

    LiblyTheme(darkTheme = darkMode) {
        val book = selectedBook
        if (book != null) {
            ReaderScreen(
                book = book,
                readingMode = readingMode,
                onReadingModeChange = {
                    readingMode = it
                    preferences.readingMode = it
                },
                positionRepository = positionRepository,
                highlightRepository = highlightRepository,
                onBack = {
                    selectedBook = null
                    refresh()
                }
            )
        } else {
            Scaffold(
                topBar = { TopAppBar(title = { Text("Libly") }) }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = tab == HomeTab.Library, onClick = { tab = HomeTab.Library }, label = { Text("Library") })
                        FilterChip(selected = tab == HomeTab.Settings, onClick = { tab = HomeTab.Settings }, label = { Text("Settings") })
                    }
                    when (tab) {
                        HomeTab.Library -> LibraryScreen(
                            books = books,
                            query = query,
                            onQueryChange = { query = it },
                            onImport = { importLauncher.launch(arrayOf("application/pdf", "application/epub+zip", "application/octet-stream")) },
                            onOpen = { selectedBook = it },
                            onDelete = { bookToDelete ->
                                scope.launch {
                                    highlightRepository.deleteHighlightsByBook(bookToDelete.id)
                                    positionRepository.deletePosition(bookToDelete.id)
                                    bookRepository.deleteBook(bookToDelete.id)
                                    AndroidEbookImportGateway.deleteBookFiles(bookToDelete)
                                    refresh()
                                }
                            }
                        )
                        HomeTab.Settings -> SettingsScreen(
                            darkMode = darkMode,
                            readingMode = readingMode,
                            onlineScanEnabled = onlineScanEnabled,
                            onDarkModeChange = {
                                darkMode = it
                                preferences.darkMode = it
                            },
                            onReadingModeChange = {
                                readingMode = it
                                preferences.readingMode = it
                            },
                            onOnlineScanChange = { onlineScanEnabled = it }
                        )
                    }
                }
            }
        }
    }

    val staged = pendingImport
    if (staged != null) {
        RiskDialog(
            stagedImport = staged,
            onCancel = {
                staged.tempFile.delete()
                pendingImport = null
            },
            onSaveQuarantine = {
                scope.launch {
                    val saved = AndroidEbookImportGateway.save(context, staged)
                    bookRepository.saveBook(saved)
                    pendingImport = null
                    scanResultMessage = saved.scanSummary()
                    selectedBook = saved
                    refresh()
                }
            }
        )
    }

    val scanConsentUri = pendingScanConsentUri
    if (scanConsentUri != null) {
        AlertDialog(
            onDismissRequest = { pendingScanConsentUri = null },
            title = { Text("Online malware scan") },
            text = { Text("Allow the file to be uploaded to the scan provider if the hash is unknown?") },
            confirmButton = {
                Button(onClick = {
                    pendingScanConsentUri = null
                    importUri(scanConsentUri, true)
                }) { Text("Allow") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingScanConsentUri = null
                    importUri(scanConsentUri, false)
                }) { Text("Hash only") }
            }
        )
    }

    val currentScanStatus = scanStatus
    if (currentScanStatus != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Scan ebook") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Text(currentScanStatus)
                }
            },
            confirmButton = {}
        )
    }

    val currentScanResult = scanResultMessage
    if (currentScanResult != null) {
        AlertDialog(
            onDismissRequest = { scanResultMessage = null },
            title = { Text("Scan complete") },
            text = { Text(currentScanResult) },
            confirmButton = { TextButton(onClick = { scanResultMessage = null }) { Text("OK") } }
        )
    }

    val currentMessage = message
    if (currentMessage != null) {
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("Import failed") },
            text = { Text(currentMessage) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun LibraryScreen(
    books: List<Book>,
    query: String,
    onQueryChange: (String) -> Unit,
    onImport: () -> Unit,
    onOpen: (Book) -> Unit,
    onDelete: (Book) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Search ebooks") }
            )
            Button(onClick = onImport) { Text("Import") }
        }
        if (books.isEmpty()) {
            EmptyLibrary()
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(books, key = { it.id }) { book ->
                    BookCard(book = book, onOpen = { onOpen(book) }, onDelete = { onDelete(book) })
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your library is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Import a PDF or EPUB to start reading offline.")
        }
    }
}

@Composable
private fun BookCard(book: Book, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${book.format.name} • ${book.fileSizeBytes / 1024L} KB • Scan: ${book.riskLevel}")
            if (book.status == EbookStatus.QUARANTINED) {
                Text("Quarantined: ${book.riskSummary}", color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpen) { Text(if (book.status == EbookStatus.QUARANTINED) "View risk" else "Open") }
                OutlinedButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    darkMode: Boolean,
    readingMode: ReadingMode,
    onlineScanEnabled: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onReadingModeChange: (ReadingMode) -> Unit,
    onOnlineScanChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Dark mode", fontWeight = FontWeight.Medium)
                Text("Charcoal & Soft Blue theme")
            }
            Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Default reading mode", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = readingMode == ReadingMode.SCROLL, onClick = { onReadingModeChange(ReadingMode.SCROLL) }, label = { Text("Scroll") })
                FilterChip(selected = readingMode == ReadingMode.PAGE, onClick = { onReadingModeChange(ReadingMode.PAGE) }, label = { Text("Page buttons") })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Online malware scan", fontWeight = FontWeight.Medium)
                Text("Ask for consent before uploading files")
            }
            Switch(checked = onlineScanEnabled, onCheckedChange = onOnlineScanChange)
        }
        Text("Local backup/export is planned for the next phase.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderScreen(
    book: Book,
    readingMode: ReadingMode,
    onReadingModeChange: (ReadingMode) -> Unit,
    positionRepository: ReadingPositionRepository,
    highlightRepository: HighlightRepository,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(book.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (book.status == EbookStatus.QUARANTINED) {
                Text("File is quarantined", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                Text(book.riskSummary)
                Text("The file will not be opened automatically. Delete it if you do not want to keep it.")
                Button(onClick = onBack) { Text("Back") }
            } else if (book.format == EbookFormat.PDF) {
                PdfReaderScreen(
                    book = book,
                    readingMode = readingMode,
                    onReadingModeChange = onReadingModeChange,
                    positionRepository = positionRepository,
                    highlightRepository = highlightRepository
                )
            } else {
                Text("EPUB reader is not enabled yet in the PDF-first phase.")
            }
        }
    }
}

@Composable
private fun PdfReaderScreen(
    book: Book,
    readingMode: ReadingMode,
    onReadingModeChange: (ReadingMode) -> Unit,
    positionRepository: ReadingPositionRepository,
    highlightRepository: HighlightRepository
) {
    val scope = rememberCoroutineScope()
    val controllerResult = remember(book.filePath) { runCatching { PdfRenderController(book.filePath) } }
    val controller = controllerResult.getOrNull()
    var pageIndex by rememberSaveable(book.id) { mutableStateOf(0) }
    var highlights by remember { mutableStateOf<List<TextHighlight>>(emptyList()) }
    var pendingDraft by remember { mutableStateOf<PdfHighlightDraft?>(null) }
    var annotationMode by rememberSaveable(book.id) { mutableStateOf(false) }
    var scale by rememberSaveable(book.id) { mutableStateOf(1f) }
    val listState = rememberLazyListState()
    val highlightPolicy = remember { HighlightPolicy() }
    val positionPolicy = remember { ReadingPositionPolicy() }
    val transformState = rememberTransformableState { zoomChange, _, _ -> scale = (scale * zoomChange).coerceIn(1f, 4f) }

    DisposableEffect(controller) {
        onDispose { controller?.close() }
    }

    if (controller == null) {
        Text("PDF could not be opened: ${controllerResult.exceptionOrNull()?.message ?: "invalid file"}")
        return
    }

    suspend fun savePage(index: Int) {
        val safeIndex = index.coerceIn(0, controller.pageCount - 1)
        val progress = if (controller.pageCount <= 1) 1.0 else safeIndex.toDouble() / (controller.pageCount - 1).toDouble()
        positionRepository.savePosition(
            positionPolicy.normalize(
                ReadingPosition(
                    bookId = book.id,
                    locator = "pdf:page:$safeIndex",
                    pageIndex = safeIndex.toLong(),
                    progress = progress,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
    }

    LaunchedEffect(book.id) {
        val saved = positionRepository.getPosition(book.id)
        pageIndex = saved?.pageIndex?.toInt()?.coerceIn(0, controller.pageCount - 1) ?: 0
        highlights = highlightRepository.getHighlights(book.id)
        if (readingMode == ReadingMode.SCROLL) listState.scrollToItem(pageIndex)
    }

    LaunchedEffect(pageIndex, readingMode) {
        if (readingMode == ReadingMode.PAGE) savePage(pageIndex)
    }

    LaunchedEffect(readingMode) {
        if (readingMode == ReadingMode.SCROLL) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .collect { index ->
                    pageIndex = index.coerceIn(0, controller.pageCount - 1)
                    savePage(pageIndex)
                }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Page ${pageIndex + 1} of ${controller.pageCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = readingMode == ReadingMode.SCROLL, onClick = { onReadingModeChange(ReadingMode.SCROLL) }, label = { Text("Scroll") })
            FilterChip(selected = readingMode == ReadingMode.PAGE, onClick = { onReadingModeChange(ReadingMode.PAGE) }, label = { Text("Page") })
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = { annotationMode = !annotationMode }) { Text(if (annotationMode) "Annotating" else "Annotate") }
        OutlinedButton(onClick = { scale = 1f }) { Text("Reset zoom") }
        Text("Zoom ${(scale * 100).toInt()}%")
    }

    if (readingMode == ReadingMode.PAGE) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = pageIndex > 0, onClick = { pageIndex -= 1 }) { Text("Previous") }
            Button(enabled = pageIndex < controller.pageCount - 1, onClick = { pageIndex += 1 }) { Text("Next") }
        }
        PdfPageSurface(
            controller = controller,
            book = book,
            pageIndex = pageIndex,
            highlights = highlights,
            annotationMode = annotationMode,
            scale = scale,
            transformState = transformState,
            modifier = Modifier.fillMaxWidth().height(520.dp),
            onDraft = { pendingDraft = it }
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().height(560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(controller.pageCount) { index ->
                PdfPageSurface(
                    controller = controller,
                    book = book,
                    pageIndex = index,
                    highlights = highlights,
                    annotationMode = annotationMode,
                    scale = scale,
                    transformState = transformState,
                    modifier = Modifier.fillMaxWidth(),
                    onDraft = { pendingDraft = it }
                )
            }
        }
    }

    Text(if (annotationMode) "Annotation mode is on. Drag an area to highlight it." else "Reading mode is on. Highlighting is disabled to prevent accidental marks.")

    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(120.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(highlights, key = { it.id }) { highlight ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(highlight.text, fontWeight = FontWeight.Medium)
                    if (highlight.note.isNotBlank()) Text(highlight.note)
                }
            }
        }
    }

    val draft = pendingDraft
    if (draft != null) {
        var note by rememberSaveable(draft) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingDraft = null },
            title = { Text("Save highlight") },
            text = { OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Optional note") }) },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val highlight = highlightPolicy.create(
                            id = UUID.randomUUID().toString(),
                            bookId = book.id,
                            selectedText = "Highlight on page ${draft.pageIndex + 1}",
                            locator = draft.toLocator(),
                            color = HighlightColor.YELLOW,
                            note = note,
                            pageIndex = draft.pageIndex.toLong(),
                            rangeStart = null,
                            rangeEnd = null,
                            now = now
                        )
                        highlightRepository.saveHighlight(highlight)
                        highlights = highlightRepository.getHighlights(book.id)
                        pendingDraft = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { pendingDraft = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PdfPageSurface(
    controller: PdfRenderController,
    book: Book,
    pageIndex: Int,
    highlights: List<TextHighlight>,
    annotationMode: Boolean,
    scale: Float,
    transformState: androidx.compose.foundation.gestures.TransformableState,
    modifier: Modifier,
    onDraft: (PdfHighlightDraft) -> Unit
) {
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }
    var pageViewSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(pageIndex) {
        bitmap = null
        bitmap = withContext(Dispatchers.IO) { controller.renderPage(pageIndex) }
    }

    val currentBitmap = bitmap
    if (currentBitmap == null) {
        Box(modifier = modifier.height(360.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    BoxWithConstraints(modifier = modifier.horizontalScroll(rememberScrollState())) {
        val pageHeight = maxWidth * currentBitmap.height / currentBitmap.width
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pageHeight)
                .graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f))
                .transformable(transformState)
                .align(Alignment.TopCenter)
                .onSizeChanged { pageViewSize = it }
                .pointerInput(pageIndex, annotationMode) {
                    if (annotationMode) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                dragStart = offset
                                dragEnd = offset
                            },
                            onDrag = { change, _ -> dragEnd = change.position },
                            onDragEnd = {
                                val start = dragStart
                                val end = dragEnd
                                if (start != null && end != null) {
                                    val rect = Rect(start, end).normalize()
                                    if (rect.width > 16f && rect.height > 8f && pageViewSize.width > 0 && pageViewSize.height > 0) {
                                        onDraft(
                                            PdfHighlightDraft(
                                                pageIndex = pageIndex,
                                                left = (rect.left / pageViewSize.width).coerceIn(0f, 1f),
                                                top = (rect.top / pageViewSize.height).coerceIn(0f, 1f),
                                                right = (rect.right / pageViewSize.width).coerceIn(0f, 1f),
                                                bottom = (rect.bottom / pageViewSize.height).coerceIn(0f, 1f)
                                            )
                                        )
                                    }
                                }
                                dragStart = null
                                dragEnd = null
                            },
                            onDragCancel = {
                                dragStart = null
                                dragEnd = null
                            }
                        )
                    }
                }
        ) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = book.title,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.FillBounds
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                highlights.filter { it.pageIndex == pageIndex.toLong() }.forEach { highlight ->
                    highlight.pdfRect()?.let { rect ->
                        drawRect(
                            color = Color(0x66FFD54F),
                            topLeft = Offset(rect.left * size.width, rect.top * size.height),
                            size = androidx.compose.ui.geometry.Size((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height)
                        )
                    }
                }
                val start = dragStart
                val end = dragEnd
                if (annotationMode && start != null && end != null) {
                    val rect = Rect(start, end).normalize()
                    drawRect(
                        color = Color(0x66FFD54F),
                        topLeft = Offset(rect.left, rect.top),
                        size = androidx.compose.ui.geometry.Size(rect.width, rect.height),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }
    }
}

private fun Book.scanSummary(): String = "Status: $riskLevel\nStorage: $status\n$riskSummary"

private data class PdfHighlightDraft(
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun toLocator(): String = "pdf:page:$pageIndex:rect:$left,$top,$right,$bottom"
}

private data class PdfRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

private fun Rect.normalize(): Rect = Rect(
    left = minOf(left, right),
    top = minOf(top, bottom),
    right = maxOf(left, right),
    bottom = maxOf(top, bottom)
)

private fun TextHighlight.pdfRect(): PdfRect? {
    val values = locator.substringAfter("rect:", "").split(',')
    if (values.size != 4) return null
    val left = values[0].toFloatOrNull() ?: return null
    val top = values[1].toFloatOrNull() ?: return null
    val right = values[2].toFloatOrNull() ?: return null
    val bottom = values[3].toFloatOrNull() ?: return null
    return PdfRect(left, top, right, bottom)
}

@Composable
private fun RiskDialog(stagedImport: StagedImport, onCancel: () -> Unit, onSaveQuarantine: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Risky file detected") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stagedImport.assessment.summary)
                stagedImport.assessment.findings.forEach { finding ->
                    Text("${finding.title}: ${finding.detail}")
                }
            }
        },
        confirmButton = { Button(onClick = onSaveQuarantine) { Text("Keep quarantined") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Delete") } }
    )
}
