package com.status.lightpdfreader.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.status.lightpdfreader.R
import com.status.lightpdfreader.data.ReaderOrientation
import com.status.lightpdfreader.pdf.PdfAccessException
import com.status.lightpdfreader.pdf.PdfEmptyException
import com.status.lightpdfreader.pdf.PdfInvalidException
import com.status.lightpdfreader.pdf.PdfPasswordException
import com.status.lightpdfreader.pdf.ReadOnlyPdfDocument
import com.status.lightpdfreader.pdf.RenderedPdfPage
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private sealed interface PdfLoadState {
    data object Loading : PdfLoadState
    data class Ready(val document: ReadOnlyPdfDocument) : PdfLoadState
    data class Failed(@StringRes val message: Int) : PdfLoadState
}

private sealed interface PdfPageState {
    data object Loading : PdfPageState
    data class Ready(val page: RenderedPdfPage) : PdfPageState
    data object Failed : PdfPageState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    uri: Uri,
    initialPage: Int,
    onBack: () -> Unit,
    onDocumentOpened: (displayName: String, pageCount: Int) -> Unit,
    onPageChanged: (page: Int) -> Unit,
    orientationMode: ReaderOrientation,
    onOrientationSelected: (ReaderOrientation) -> Unit,
    onOrientationChanged: (ReaderOrientation) -> Unit,
    onFullscreenChanged: (Boolean) -> Unit,
    onShare: (displayName: String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var loadState by remember(uri) { mutableStateOf<PdfLoadState>(PdfLoadState.Loading) }
    var visiblePage by rememberSaveable(uri.toString()) { mutableIntStateOf(initialPage) }
    var zoom by rememberSaveable(uri.toString()) { mutableFloatStateOf(1f) }
    var displayMode by rememberSaveable(uri.toString()) { mutableStateOf(ReaderDisplayMode.STANDARD) }
    var pendingOrientationMessage by rememberSaveable { mutableStateOf<Int?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val screenScope = rememberCoroutineScope()

    LaunchedEffect(orientationMode) {
        onOrientationChanged(orientationMode)
    }
    LaunchedEffect(displayMode) {
        onFullscreenChanged(displayMode != ReaderDisplayMode.STANDARD)
    }
    LaunchedEffect(pendingOrientationMessage) {
        val message = pendingOrientationMessage ?: return@LaunchedEffect
        // Wait for a possible orientation recreation so the message remains visible afterwards.
        delay(ORIENTATION_MESSAGE_DELAY_MS)
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(resources.getString(message))
        pendingOrientationMessage = null
    }
    LaunchedEffect(uri) {
        loadState = try {
            PdfLoadState.Ready(ReadOnlyPdfDocument.open(context.contentResolver, uri))
        } catch (_: PdfAccessException) {
            PdfLoadState.Failed(R.string.pdf_error_permission)
        } catch (_: PdfPasswordException) {
            PdfLoadState.Failed(R.string.pdf_error_password)
        } catch (_: PdfEmptyException) {
            PdfLoadState.Failed(R.string.pdf_error_empty)
        } catch (_: PdfInvalidException) {
            PdfLoadState.Failed(R.string.pdf_error_invalid)
        }
    }

    val readyDocument = (loadState as? PdfLoadState.Ready)?.document
    DisposableEffect(readyDocument) {
        val closeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        onDispose {
            if (readyDocument == null) {
                closeScope.cancel()
            } else {
                closeScope.launch {
                    try {
                        readyDocument.close()
                    } finally {
                        closeScope.cancel()
                    }
                }
            }
        }
    }
    LaunchedEffect(readyDocument) {
        if (readyDocument != null) {
            visiblePage = visiblePage.coerceIn(0, readyDocument.pageCount - 1)
            onDocumentOpened(readyDocument.displayName, readyDocument.pageCount)
        }
    }
    LaunchedEffect(visiblePage, readyDocument) {
        if (readyDocument != null) {
            delay(PAGE_SAVE_DELAY_MS)
            onPageChanged(visiblePage)
        }
    }

    val exitReader = {
        onPageChanged(visiblePage)
        onFullscreenChanged(false)
        onOrientationChanged(ReaderOrientation.SYSTEM)
        onBack()
    }
    val cycleDisplayMode = {
        val nextMode = displayMode.next()
        displayMode = nextMode
        screenScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(resources.getString(nextMode.messageRes()))
        }
        Unit
    }
    BackHandler(onBack = exitReader)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(
                        text = data.visuals.message,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
        topBar = {
            if (displayMode != ReaderDisplayMode.FOCUS) TopAppBar(
                title = {
                    Column {
                        Text(
                            text = readyDocument?.displayName ?: stringResource(R.string.app_name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (readyDocument != null) {
                            Text(
                                text = stringResource(
                                    R.string.current_page_of_total,
                                    visiblePage + 1,
                                    readyDocument.pageCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = exitReader) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (readyDocument != null) {
                        IconButton(onClick = { zoom = MIN_ZOOM }, enabled = zoom != MIN_ZOOM) {
                            Icon(Icons.Rounded.CenterFocusWeak, contentDescription = stringResource(R.string.fit_width))
                        }
                        IconButton(onClick = { onShare(readyDocument.displayName) }) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share_pdf))
                        }
                        IconButton(
                            onClick = cycleDisplayMode,
                        ) {
                            Icon(
                                imageVector = if (displayMode == ReaderDisplayMode.STANDARD) {
                                    Icons.Rounded.Fullscreen
                                } else {
                                    Icons.Rounded.FullscreenExit
                                },
                                contentDescription = stringResource(displayMode.cycleDescriptionRes()),
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextOrientation = orientationMode.next()
                                pendingOrientationMessage = nextOrientation.messageRes()
                                onOrientationSelected(nextOrientation)
                            },
                        ) {
                            Icon(
                                Icons.Rounded.ScreenRotation,
                                contentDescription = stringResource(orientationMode.cycleDescriptionRes()),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            when (val state = loadState) {
                PdfLoadState.Loading -> LoadingPdf()
                is PdfLoadState.Failed -> PdfError(message = state.message, onBack = exitReader)
                is PdfLoadState.Ready -> PdfPages(
                    document = state.document,
                    initialPage = initialPage,
                    zoom = zoom,
                    onZoomChanged = { zoom = it },
                    onVisiblePageChanged = {
                        visiblePage = it
                    },
                )
            }
            if (displayMode == ReaderDisplayMode.FOCUS) {
                FilledTonalIconButton(
                    onClick = cycleDisplayMode,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.FullscreenExit,
                        contentDescription = stringResource(displayMode.cycleDescriptionRes()),
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingPdf() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.loading_pdf), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PdfError(@StringRes message: Int, onBack: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.pdf_load_error_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(8.dp))
            Text(text = stringResource(message), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) { Text(stringResource(R.string.return_home)) }
        }
    }
}

@Composable
private fun PdfPages(
    document: ReadOnlyPdfDocument,
    initialPage: Int,
    zoom: Float,
    onZoomChanged: (Float) -> Unit,
    onVisiblePageChanged: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val horizontalState = rememberScrollState()
    var gestureZoom by remember(document) { mutableFloatStateOf(zoom) }

    LaunchedEffect(document) {
        listState.scrollToItem(initialPage.coerceIn(0, document.pageCount - 1))
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect(onVisiblePageChanged)
    }

    LaunchedEffect(zoom) {
        gestureZoom = zoom
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(document) {
                awaitEachGesture {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newZoom = if (zoomChange.isFinite()) {
                                (gestureZoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            } else {
                                gestureZoom
                            }
                            if (newZoom != gestureZoom) {
                                gestureZoom = newZoom
                                onZoomChanged(newZoom)
                            }
                            if (newZoom > MIN_ZOOM) {
                                horizontalState.dispatchRawDelta(-panChange.x)
                                listState.dispatchRawDelta(-panChange.y)
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        val baseWidth = maxWidth
        val density = LocalDensity.current
        val renderMultiplier = when {
            zoom < 1.25f -> 1f
            zoom < 1.75f -> 1.5f
            zoom < 2.5f -> 2f
            zoom < 3.5f -> 2.5f
            zoom < 4.5f -> 3f
            else -> 4f
        }
        val targetPixels = with(density) { (baseWidth.toPx() * renderMultiplier).roundToInt() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(horizontalState, enabled = zoom > MIN_ZOOM),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .width(baseWidth * zoom)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = 12.dp,
                    end = 36.dp,
                    bottom = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(document.pageCount, key = { it }) { pageIndex ->
                    PdfPage(
                        document = document,
                        pageIndex = pageIndex,
                        targetWidth = targetPixels,
                    )
                }
            }
        }
        VerticalFastScroller(
            listState = listState,
            totalItems = document.pageCount,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun VerticalFastScroller(
    listState: LazyListState,
    totalItems: Int,
    modifier: Modifier = Modifier,
) {
    if (totalItems <= 1) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val description = stringResource(R.string.fast_scroll)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastRequestedPage by remember { mutableIntStateOf(-1) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    val listFraction by remember(listState, totalItems) {
        derivedStateOf {
            when {
                !listState.canScrollBackward -> 0f
                !listState.canScrollForward -> 1f
                else -> {
                    val pageProgress = listState.firstVisibleItemScrollOffset.toFloat() /
                        (listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 1)
                    ((listState.firstVisibleItemIndex + pageProgress) / (totalItems - 1))
                        .coerceIn(0f, 1f)
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(32.dp)
            .fillMaxHeight()
            .padding(vertical = 12.dp),
    ) {
        val thumbHeight = 60.dp
        val maxTravelPx = with(density) { (maxHeight - thumbHeight).toPx().coerceAtLeast(0f) }
        val displayedFraction = if (isDragging) dragFraction else listFraction
        val thumbOffset = with(density) { (displayedFraction * maxTravelPx).toDp() }
        val dragState = rememberDraggableState { delta ->
            if (maxTravelPx > 0f) {
                dragFraction = (dragFraction + delta / maxTravelPx).coerceIn(0f, 1f)
                val targetPage = (dragFraction * (totalItems - 1)).roundToInt()
                if (targetPage != lastRequestedPage) {
                    lastRequestedPage = targetPage
                    scrollJob?.cancel()
                    scrollJob = scope.launch { listState.scrollToItem(targetPage) }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .align(Alignment.Center)
                .background(
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    RoundedCornerShape(2.dp),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = thumbOffset)
                .width(28.dp)
                .height(thumbHeight)
                .semantics { contentDescription = description }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStarted = {
                        isDragging = true
                        dragFraction = listFraction
                        lastRequestedPage = listState.firstVisibleItemIndex
                    },
                    onDragStopped = {
                        isDragging = false
                        lastRequestedPage = -1
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(12.dp)
                    .height(54.dp)
                    .background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(8.dp),
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(2.dp)
                            .background(
                                MaterialTheme.colorScheme.onPrimary,
                                RoundedCornerShape(1.dp),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPage(
    document: ReadOnlyPdfDocument,
    pageIndex: Int,
    targetWidth: Int,
) {
    var pageState by remember(document, pageIndex) {
        mutableStateOf<PdfPageState>(PdfPageState.Loading)
    }
    LaunchedEffect(document, pageIndex, targetWidth) {
        var renderedPage: RenderedPdfPage? = null
        try {
            renderedPage = document.renderPage(pageIndex, targetWidth)
            pageState = PdfPageState.Ready(renderedPage)
            renderedPage = null
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (pageState !is PdfPageState.Ready) pageState = PdfPageState.Failed
        } finally {
            renderedPage?.bitmap?.recycle()
        }
    }
    val readyPage = (pageState as? PdfPageState.Ready)?.page
    DisposableEffect(readyPage) {
        onDispose { readyPage?.bitmap?.recycle() }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(readyPage?.aspectRatio ?: DEFAULT_PAGE_ASPECT_RATIO),
        shape = RoundedCornerShape(3.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (val state = pageState) {
                PdfPageState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp,
                )
                PdfPageState.Failed -> Text(
                    text = stringResource(R.string.page_render_error),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
                is PdfPageState.Ready -> Image(
                    bitmap = state.page.bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.document_page, pageIndex + 1),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                )
            }
        }
    }
}

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 8f
private const val DEFAULT_PAGE_ASPECT_RATIO = 0.707f
private const val PAGE_SAVE_DELAY_MS = 400L
private const val ORIENTATION_MESSAGE_DELAY_MS = 350L

private fun ReaderOrientation.next(): ReaderOrientation = when (this) {
    ReaderOrientation.SYSTEM -> ReaderOrientation.PORTRAIT
    ReaderOrientation.PORTRAIT -> ReaderOrientation.LANDSCAPE
    ReaderOrientation.LANDSCAPE -> ReaderOrientation.SYSTEM
}

@StringRes
private fun ReaderOrientation.messageRes(): Int = when (this) {
    ReaderOrientation.SYSTEM -> R.string.orientation_message_system
    ReaderOrientation.PORTRAIT -> R.string.orientation_message_portrait
    ReaderOrientation.LANDSCAPE -> R.string.orientation_message_landscape
}

private enum class ReaderDisplayMode {
    STANDARD,
    IMMERSIVE,
    FOCUS;

    fun next(): ReaderDisplayMode = when (this) {
        STANDARD -> IMMERSIVE
        IMMERSIVE -> FOCUS
        FOCUS -> STANDARD
    }
}

@StringRes
private fun ReaderDisplayMode.messageRes(): Int = when (this) {
    ReaderDisplayMode.STANDARD -> R.string.display_mode_standard_message
    ReaderDisplayMode.IMMERSIVE -> R.string.display_mode_immersive_message
    ReaderDisplayMode.FOCUS -> R.string.display_mode_focus_message
}

@StringRes
private fun ReaderDisplayMode.cycleDescriptionRes(): Int = when (this) {
    ReaderDisplayMode.STANDARD -> R.string.display_mode_cycle_standard
    ReaderDisplayMode.IMMERSIVE -> R.string.display_mode_cycle_immersive
    ReaderDisplayMode.FOCUS -> R.string.display_mode_cycle_focus
}

@StringRes
private fun ReaderOrientation.cycleDescriptionRes(): Int = when (this) {
    ReaderOrientation.SYSTEM -> R.string.orientation_cycle_system
    ReaderOrientation.PORTRAIT -> R.string.orientation_cycle_portrait
    ReaderOrientation.LANDSCAPE -> R.string.orientation_cycle_landscape
}
