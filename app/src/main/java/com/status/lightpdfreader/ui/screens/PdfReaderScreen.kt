package com.status.lightpdfreader.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.status.lightpdfreader.R
import com.status.lightpdfreader.data.ReaderOrientation
import com.status.lightpdfreader.data.ReaderPageFilter
import com.status.lightpdfreader.pdf.PdfAccessException
import com.status.lightpdfreader.pdf.PdfEmptyException
import com.status.lightpdfreader.pdf.PdfInvalidException
import com.status.lightpdfreader.pdf.PdfPageLink
import com.status.lightpdfreader.pdf.PdfPasswordException
import com.status.lightpdfreader.pdf.PdfSearchMatch
import com.status.lightpdfreader.pdf.PdfTileRect
import com.status.lightpdfreader.pdf.ReadOnlyPdfDocument
import com.status.lightpdfreader.pdf.RenderedPdfPage
import com.status.lightpdfreader.pdf.RenderedPdfTile
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private sealed interface PdfLoadState {
    data object Loading : PdfLoadState
    data class PasswordRequired(val wrongPassword: Boolean) : PdfLoadState
    data class Ready(val document: ReadOnlyPdfDocument) : PdfLoadState
    data class Failed(@StringRes val message: Int, val isAccessError: Boolean = false) : PdfLoadState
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
    isRecentRecord: Boolean,
    onBack: () -> Unit,
    onReselectPdf: () -> Unit,
    onRemoveRecord: () -> Unit,
    onDocumentOpened: (displayName: String, pageCount: Int) -> Unit,
    onPageChanged: (page: Int) -> Unit,
    orientationMode: ReaderOrientation,
    onOrientationSelected: (ReaderOrientation) -> Unit,
    pageFilter: ReaderPageFilter,
    onPageFilterSelected: (ReaderPageFilter) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    volumeKeyNavigation: Boolean,
    onVolumeKeyNavigationChanged: (Boolean) -> Unit,
    volumeKeyEvents: Flow<Int>,
    onOrientationChanged: (ReaderOrientation) -> Unit,
    onFullscreenChanged: (Boolean) -> Unit,
    onKeepScreenOnApplied: (Boolean) -> Unit,
    onShare: (displayName: String) -> Unit,
    onOpenExternalUri: (Uri) -> Unit,
) {
    val context = LocalContext.current
    var loadState by remember(uri) { mutableStateOf<PdfLoadState>(PdfLoadState.Loading) }
    var documentPassword by remember(uri) { mutableStateOf<String?>(null) }
    var openAttempt by remember(uri) { mutableIntStateOf(0) }
    var visiblePage by rememberSaveable(uri.toString()) { mutableIntStateOf(initialPage) }
    val zoomState = rememberSaveable(uri.toString()) { mutableFloatStateOf(MIN_ZOOM) }
    var chromeVisible by rememberSaveable(uri.toString()) { mutableStateOf(true) }
    var showJumpToPageDialog by remember { mutableStateOf(false) }
    var showReaderSettings by remember { mutableStateOf(false) }
    var jumpTargetPage by remember { mutableStateOf<Int?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Search state (API 35+)
    var isSearchOpen by rememberSaveable(uri.toString()) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(uri.toString()) { mutableStateOf("") }
    var searchMatches by remember(uri) { mutableStateOf<List<PdfSearchMatch>>(emptyList()) }
    var activeMatchIndex by remember(uri) { mutableIntStateOf(0) }
    var isSearching by remember(uri) { mutableStateOf(false) }

    val readyDocument = (loadState as? PdfLoadState.Ready)?.document

    LaunchedEffect(orientationMode) {
        onOrientationChanged(orientationMode)
    }
    LaunchedEffect(chromeVisible, isSearchOpen) {
        onFullscreenChanged(!chromeVisible && !isSearchOpen)
    }
    LaunchedEffect(keepScreenOn) {
        onKeepScreenOnApplied(keepScreenOn)
    }
    DisposableEffect(Unit) {
        onDispose {
            onKeepScreenOnApplied(false)
            onFullscreenChanged(false)
            onOrientationChanged(ReaderOrientation.SYSTEM)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (readyDocument != null) {
            onPageChanged(visiblePage)
        }
    }

    LaunchedEffect(uri, openAttempt) {
        loadState = PdfLoadState.Loading
        loadState = try {
            PdfLoadState.Ready(ReadOnlyPdfDocument.open(context.contentResolver, uri, documentPassword))
        } catch (_: PdfAccessException) {
            PdfLoadState.Failed(R.string.pdf_error_permission, isAccessError = true)
        } catch (error: PdfPasswordException) {
            if (ReadOnlyPdfDocument.supportsPasswordUnlock) {
                PdfLoadState.PasswordRequired(wrongPassword = error.wrongPassword)
            } else {
                PdfLoadState.Failed(R.string.pdf_error_password)
            }
        } catch (_: PdfEmptyException) {
            PdfLoadState.Failed(R.string.pdf_error_empty)
        } catch (_: PdfInvalidException) {
            PdfLoadState.Failed(R.string.pdf_error_invalid)
        }
    }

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

    // Debounced document text search (API 35+)
    LaunchedEffect(readyDocument, isSearchOpen, searchQuery) {
        if (!isSearchOpen || readyDocument == null || searchQuery.isBlank()) {
            searchMatches = emptyList()
            activeMatchIndex = 0
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(SEARCH_DEBOUNCE_MS)
        val matches = readyDocument.searchDocument(searchQuery)
        searchMatches = matches
        isSearching = false
        if (matches.isNotEmpty()) {
            val nearest = matches.indexOfFirst { it.pageIndex >= visiblePage }.takeIf { it >= 0 } ?: 0
            activeMatchIndex = nearest
            jumpTargetPage = matches[nearest].pageIndex
        } else {
            activeMatchIndex = 0
        }
    }

    val exitReader = {
        if (readyDocument != null) onPageChanged(visiblePage)
        onKeepScreenOnApplied(false)
        onFullscreenChanged(false)
        onOrientationChanged(ReaderOrientation.SYSTEM)
        onBack()
    }

    BackHandler {
        when {
            isSearchOpen -> {
                isSearchOpen = false
                searchQuery = ""
            }
            else -> exitReader()
        }
    }

    if (showJumpToPageDialog && readyDocument != null) {
        JumpToPageDialog(
            currentPage = visiblePage + 1,
            pageCount = readyDocument.pageCount,
            onDismiss = { showJumpToPageDialog = false },
            onJump = { target ->
                showJumpToPageDialog = false
                jumpTargetPage = target - 1
            },
        )
    }

    if (showReaderSettings) {
        ReaderSettingsBottomSheet(
            pageFilter = pageFilter,
            onPageFilterSelected = onPageFilterSelected,
            orientationMode = orientationMode,
            onOrientationSelected = onOrientationSelected,
            keepScreenOn = keepScreenOn,
            onKeepScreenOnChanged = onKeepScreenOnChanged,
            volumeKeyNavigation = volumeKeyNavigation,
            onVolumeKeyNavigationChanged = onVolumeKeyNavigationChanged,
            onDismiss = { showReaderSettings = false },
        )
    }

    val matchesByPage = remember(searchMatches) {
        searchMatches.withIndex().groupBy { it.value.pageIndex }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 16.dp),
            ) { data ->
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
                is PdfLoadState.PasswordRequired -> PdfPasswordPrompt(
                    wrongPassword = state.wrongPassword,
                    onSubmit = { entered ->
                        documentPassword = entered
                        openAttempt += 1
                    },
                    onCancel = exitReader,
                )
                is PdfLoadState.Failed -> PdfError(
                    message = state.message,
                    isAccessError = state.isAccessError,
                    isRecentRecord = isRecentRecord,
                    onBack = exitReader,
                    onReselectPdf = onReselectPdf,
                    onRemoveRecord = {
                        onRemoveRecord()
                        exitReader()
                    },
                )
                is PdfLoadState.Ready -> PdfPages(
                    document = state.document,
                    initialPage = visiblePage,
                    jumpTargetPage = jumpTargetPage,
                    onJumpConsumed = { jumpTargetPage = null },
                    zoomState = zoomState,
                    pageFilter = pageFilter,
                    matchesByPage = matchesByPage,
                    activeMatchIndex = activeMatchIndex,
                    volumeKeyNavigation = volumeKeyNavigation,
                    volumeKeyEvents = volumeKeyEvents,
                    onToggleChrome = {
                        if (!isSearchOpen) chromeVisible = !chromeVisible
                    },
                    onJumpToPage = { target -> jumpTargetPage = target },
                    onOpenExternalUri = onOpenExternalUri,
                    onVisiblePageChanged = { visiblePage = it },
                )
            }

            // Animated Top Bar Overlay (Normal or Search Mode)
            AnimatedVisibility(
                visible = chromeVisible || isSearchOpen || readyDocument == null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                if (isSearchOpen && readyDocument != null) {
                    ReaderSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        isSearching = isSearching,
                        matchCount = searchMatches.size,
                        activeIndex = activeMatchIndex,
                        onPrevious = {
                            if (searchMatches.isNotEmpty()) {
                                activeMatchIndex = (activeMatchIndex - 1 + searchMatches.size) % searchMatches.size
                                jumpTargetPage = searchMatches[activeMatchIndex].pageIndex
                            }
                        },
                        onNext = {
                            if (searchMatches.isNotEmpty()) {
                                activeMatchIndex = (activeMatchIndex + 1) % searchMatches.size
                                jumpTargetPage = searchMatches[activeMatchIndex].pageIndex
                            }
                        },
                        onClose = {
                            isSearchOpen = false
                            searchQuery = ""
                        },
                    )
                } else {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = readyDocument?.displayName ?: stringResource(R.string.app_name),
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (readyDocument != null) {
                                    val canJump = readyDocument.pageCount > 1
                                    val jumpDesc = stringResource(R.string.jump_to_page_description)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = if (canJump) {
                                            Modifier
                                                .clickable { showJumpToPageDialog = true }
                                                .semantics { contentDescription = jumpDesc }
                                        } else {
                                            Modifier
                                        },
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.current_page_of_total,
                                                visiblePage + 1,
                                                readyDocument.pageCount,
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = exitReader) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_back),
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                        },
                        actions = {
                            if (readyDocument != null) {
                                if (ReadOnlyPdfDocument.supportsTextSearch) {
                                    IconButton(onClick = { isSearchOpen = true }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_search),
                                            contentDescription = stringResource(R.string.search_in_document),
                                        )
                                    }
                                }
                                IconButton(onClick = { showReaderSettings = true }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_tune),
                                        contentDescription = stringResource(R.string.reader_settings),
                                        tint = if (pageFilter != ReaderPageFilter.NONE || keepScreenOn) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                                IconButton(onClick = { onShare(readyDocument.displayName) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_share),
                                        contentDescription = stringResource(R.string.share_pdf),
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isSearching: Boolean,
    matchCount: Int,
    activeIndex: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.close_search),
                )
            }
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNext() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
            if (isSearching) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else if (query.isNotBlank()) {
                Text(
                    text = if (matchCount > 0) {
                        stringResource(R.string.search_match_count, activeIndex + 1, matchCount)
                    } else {
                        stringResource(R.string.search_no_results)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (matchCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (matchCount > 1) {
                IconButton(onClick = onPrevious) {
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_up),
                        contentDescription = stringResource(R.string.search_previous),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = stringResource(R.string.search_next),
                    )
                }
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close_search),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderSettingsBottomSheet(
    pageFilter: ReaderPageFilter,
    onPageFilterSelected: (ReaderPageFilter) -> Unit,
    orientationMode: ReaderOrientation,
    onOrientationSelected: (ReaderOrientation) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    volumeKeyNavigation: Boolean,
    onVolumeKeyNavigationChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.reader_settings),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.page_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReaderPageFilter.entries.forEachIndexed { index, filter ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, ReaderPageFilter.entries.size),
                            onClick = { onPageFilterSelected(filter) },
                            selected = pageFilter == filter,
                        ) {
                            Text(
                                text = stringResource(filter.labelRes()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.orientation_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReaderOrientation.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, ReaderOrientation.entries.size),
                            onClick = { onOrientationSelected(mode) },
                            selected = orientationMode == mode,
                        ) {
                            Text(
                                text = stringResource(mode.labelRes()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            SettingsSwitchRow(
                title = stringResource(R.string.keep_screen_on),
                description = stringResource(R.string.keep_screen_on_description),
                checked = keepScreenOn,
                onCheckedChange = onKeepScreenOnChanged,
            )

            SettingsSwitchRow(
                title = stringResource(R.string.volume_key_navigation),
                description = stringResource(R.string.volume_key_navigation_description),
                checked = volumeKeyNavigation,
                onCheckedChange = onVolumeKeyNavigationChanged,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun JumpToPageDialog(
    currentPage: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
) {
    val initialText = currentPage.toString()
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(0, initialText.length)))
    }
    val focusRequester = remember { FocusRequester() }
    val parsedPage = fieldValue.text.trim().toIntOrNull()
    val isValid = parsedPage != null && parsedPage in 1..pageCount

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jump_to_page_title), fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = fieldValue,
                onValueChange = { value ->
                    if (value.text.length <= 6 && value.text.all { it.isDigit() }) {
                        fieldValue = value
                    }
                },
                modifier = Modifier.focusRequester(focusRequester),
                singleLine = true,
                label = { Text(stringResource(R.string.jump_to_page_hint, pageCount)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(
                    onGo = { if (isValid) onJump(checkNotNull(parsedPage)) },
                ),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (isValid) onJump(checkNotNull(parsedPage)) },
                enabled = isValid,
            ) {
                Text(stringResource(R.string.jump_to_page_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun PdfPasswordPrompt(
    wrongPassword: Boolean,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var password by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.pdf_password_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(
                    if (wrongPassword) R.string.pdf_password_wrong else R.string.pdf_password_description,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (wrongPassword) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.pdf_password_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                isError = wrongPassword,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (password.isNotEmpty()) onSubmit(password) },
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.return_home))
                }
                Button(
                    onClick = { onSubmit(password) },
                    enabled = password.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.pdf_password_unlock))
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
private fun PdfError(
    @StringRes message: Int,
    isAccessError: Boolean,
    isRecentRecord: Boolean,
    onBack: () -> Unit,
    onReselectPdf: () -> Unit,
    onRemoveRecord: () -> Unit,
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.pdf_load_error_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            if (isAccessError) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onReselectPdf, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reselect_pdf))
                }
                if (isRecentRecord) {
                    OutlinedButton(onClick = onRemoveRecord, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.remove_record))
                    }
                }
            }
            TextButton(onClick = onBack) { Text(stringResource(R.string.return_home)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PdfPages(
    document: ReadOnlyPdfDocument,
    initialPage: Int,
    jumpTargetPage: Int?,
    onJumpConsumed: () -> Unit,
    zoomState: MutableFloatState,
    pageFilter: ReaderPageFilter,
    matchesByPage: Map<Int, List<IndexedValue<PdfSearchMatch>>>,
    activeMatchIndex: Int,
    volumeKeyNavigation: Boolean,
    volumeKeyEvents: Flow<Int>,
    onToggleChrome: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onOpenExternalUri: (Uri) -> Unit,
    onVisiblePageChanged: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val horizontalState = rememberScrollState()
    val pinch = remember(document, zoomState) { PendingPdfPinch() }
    val scope = rememberCoroutineScope()
    var zoomAnimationJob by remember(document) { mutableStateOf<Job?>(null) }
    val zoom = zoomState.floatValue
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pageColorFilter = remember(pageFilter) { pageFilter.toColorFilter() }
    var currentVisiblePage by remember(document) { mutableIntStateOf(initialPage.coerceIn(0, document.pageCount - 1)) }

    LaunchedEffect(document) {
        listState.scrollToItem(initialPage.coerceIn(0, document.pageCount - 1))
    }
    LaunchedEffect(document) {
        document.warmPageAspectRatios()
    }
    LaunchedEffect(jumpTargetPage, document) {
        val target = jumpTargetPage ?: return@LaunchedEffect
        listState.scrollToItem(target.coerceIn(0, document.pageCount - 1))
        onJumpConsumed()
    }
    LaunchedEffect(listState) {
        snapshotFlow { computePrimaryVisiblePage(listState) }
            .distinctUntilChanged()
            .collect { page ->
                currentVisiblePage = page
                onVisiblePageChanged(page)
            }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(document, pinch, isRtl) {
                val startPadding = PDF_START_PADDING.roundToPx()
                val endPadding = PDF_END_PADDING.roundToPx()
                fun pageWidth(scale: Float) = ((size.width * scale).roundToInt() - startPadding - endPadding)
                    .coerceAtLeast(1)

                detectTapGestures(
                    onTap = { tapOffset ->
                        scope.launch {
                            val handled = if (ReadOnlyPdfDocument.supportsPageLinks) {
                                handlePdfLinkTap(
                                    document = document,
                                    tapOffset = tapOffset,
                                    viewportWidth = size.width,
                                    startPadding = startPadding,
                                    pageWidthPx = pageWidth(zoomState.floatValue),
                                    horizontalScrollPx = horizontalState.value,
                                    isRtl = isRtl,
                                    listState = listState,
                                    onJumpToPage = onJumpToPage,
                                    onOpenExternalUri = onOpenExternalUri,
                                )
                            } else {
                                false
                            }
                            if (!handled) {
                                onToggleChrome()
                            }
                        }
                    },
                    onDoubleTap = { tapOffset ->
                        val oldZoom = zoomState.floatValue
                        val targetZoom = if (oldZoom > MIN_ZOOM + 0.05f) MIN_ZOOM else DOUBLE_TAP_ZOOM
                        val focus = Offset(if (isRtl) size.width - tapOffset.x else tapOffset.x, tapOffset.y)
                        val anchor = capturePdfZoomAnchor(
                            focus = focus,
                            pageX = focus.x + horizontalState.value - startPadding,
                            pageWidth = pageWidth(oldZoom),
                            listState = listState,
                        )
                        zoomAnimationJob?.cancel()
                        zoomAnimationJob = scope.launch {
                            val anim = Animatable(oldZoom)
                            anim.animateTo(
                                targetValue = targetZoom,
                                animationSpec = tween(
                                    durationMillis = DOUBLE_TAP_ANIM_MS,
                                    easing = FastOutSlowInEasing,
                                ),
                            ) {
                                val currentZoom = value
                                val widthRatio = pageWidth(currentZoom).toFloat() / anchor.pageWidth
                                pinch.update = PdfPinchUpdate(
                                    zoom = currentZoom,
                                    anchor = anchor,
                                    focus = focus,
                                    horizontalOffset = if (currentZoom <= MIN_ZOOM + 0.001f) {
                                        0f
                                    } else {
                                        startPadding + anchor.pageX * widthRatio - focus.x
                                    },
                                )
                                anchor.pageIndex?.let { index ->
                                    val scrollOffset = listState.layoutInfo.beforeContentPadding +
                                        anchor.pageY * widthRatio + anchor.gapY - focus.y
                                    listState.requestScrollToItem(index, scrollOffset.roundToInt())
                                }
                                zoomState.floatValue = currentZoom
                            }
                        }
                    },
                )
            }
            .pointerInput(pinch, isRtl) {
                val startPadding = PDF_START_PADDING.roundToPx()
                val endPadding = PDF_END_PADDING.roundToPx()
                fun pageWidth(scale: Float) = ((size.width * scale).roundToInt() - startPadding - endPadding)
                    .coerceAtLeast(1)

                awaitEachGesture {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } < 2) continue
                        zoomAnimationJob?.cancel()
                        event.changes.forEach { it.consume() }
                        if (event.changes.count { it.previousPressed && it.pressed } < 2) continue

                        val previous = event.calculateCentroid(useCurrent = false)
                        val pan = event.calculatePan()
                        val oldZoom = zoomState.floatValue
                        val zoomChange = event.calculateZoom()
                        val newZoom = if (zoomChange.isFinite()) {
                            (oldZoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        } else {
                            oldZoom
                        }
                        val leadingPan = Offset(if (isRtl) -pan.x else pan.x, pan.y)
                        val pending = pinch.update?.takeIf { it.zoom == oldZoom }
                        if (newZoom == oldZoom && pending == null) {
                            if (oldZoom > MIN_ZOOM) {
                                horizontalState.dispatchRawDelta(-leadingPan.x)
                                listState.dispatchRawDelta(-leadingPan.y)
                            }
                            continue
                        }

                        val previousFocus = Offset(if (isRtl) size.width - previous.x else previous.x, previous.y)
                        val anchor = pending?.anchor ?: capturePdfZoomAnchor(
                            focus = previousFocus,
                            pageX = previousFocus.x + horizontalState.value - startPadding,
                            pageWidth = pageWidth(oldZoom),
                            listState = listState,
                        )
                        val focus = (pending?.focus ?: previousFocus) + leadingPan
                        val widthRatio = pageWidth(newZoom).toFloat() / anchor.pageWidth
                        pinch.update = PdfPinchUpdate(
                            zoom = newZoom,
                            anchor = anchor,
                            focus = focus,
                            horizontalOffset = startPadding + anchor.pageX * widthRatio - focus.x,
                        )
                        anchor.pageIndex?.let { index ->
                            val scrollOffset = listState.layoutInfo.beforeContentPadding +
                                anchor.pageY * widthRatio + anchor.gapY - focus.y
                            listState.requestScrollToItem(index, scrollOffset.roundToInt())
                        }
                        zoomState.floatValue = newZoom
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        val baseWidth = maxWidth
        val density = LocalDensity.current
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }
        val startPaddingPx = with(density) { PDF_START_PADDING.toPx() }
        val endPaddingPx = with(density) { PDF_END_PADDING.toPx() }
        val statusBarTopPadding = WindowInsets.statusBarsIgnoringVisibility
            .asPaddingValues()
            .calculateTopPadding()

        // Volume key page scrolling
        LaunchedEffect(volumeKeyNavigation, viewportHeightPx) {
            if (!volumeKeyNavigation) return@LaunchedEffect
            volumeKeyEvents.collect { direction ->
                listState.animateScrollBy(direction * viewportHeightPx * 0.85f)
            }
        }

        val renderMultiplier = when {
            zoom < 1.25f -> 1f
            zoom < 1.75f -> 1.5f
            zoom < 2.5f -> 2f
            zoom < 3.5f -> 2.5f
            zoom < 4.5f -> 3f
            else -> 4f
        }
        val immediateTargetPixels = with(density) { (baseWidth.toPx() * renderMultiplier).roundToInt() }
        var debouncedTargetPixels by remember(document) { mutableIntStateOf(immediateTargetPixels) }
        LaunchedEffect(immediateTargetPixels) {
            if (debouncedTargetPixels != immediateTargetPixels) {
                delay(ZOOM_RENDER_DEBOUNCE_MS)
                debouncedTargetPixels = immediateTargetPixels
            }
        }

        // Prefetch adjacent pages after current visible pages have had a chance to acquire the mutex.
        LaunchedEffect(document, currentVisiblePage, debouncedTargetPixels) {
            delay(PREFETCH_DELAY_MS)
            document.prefetchPage(currentVisiblePage + 1, debouncedTargetPixels)
            document.prefetchPage(currentVisiblePage - 1, debouncedTargetPixels)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        val update = pinch.update
                        if (update != null && update.zoom == zoom) {
                            pinch.update = null
                            horizontalState.dispatchRawDelta(update.horizontalOffset - horizontalState.value)
                        }
                        placeable.placeRelative(0, 0)
                    }
                }
                .horizontalScroll(horizontalState, enabled = zoom > MIN_ZOOM),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .width(baseWidth * zoom)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(
                    start = PDF_START_PADDING,
                    top = READER_TOP_CONTENT_PADDING + statusBarTopPadding,
                    end = PDF_END_PADDING,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(document.pageCount, key = { it }) { pageIndex ->
                    PdfPage(
                        document = document,
                        pageIndex = pageIndex,
                        targetWidth = debouncedTargetPixels,
                        listState = listState,
                        horizontalState = horizontalState,
                        zoomState = zoomState,
                        viewportWidthPx = viewportWidthPx,
                        viewportHeightPx = viewportHeightPx,
                        startPaddingPx = startPaddingPx,
                        endPaddingPx = endPaddingPx,
                        isRtl = isRtl,
                        pageFilter = pageFilter,
                        colorFilter = pageColorFilter,
                        pageMatches = matchesByPage[pageIndex].orEmpty(),
                        activeMatchIndex = activeMatchIndex,
                    )
                }
            }
        }
        VerticalFastScroller(
            listState = listState,
            totalItems = document.pageCount,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                .padding(top = 56.dp),
        )
    }
}

private fun computePrimaryVisiblePage(listState: LazyListState): Int {
    val layout = listState.layoutInfo
    val items = layout.visibleItemsInfo
    if (items.isEmpty()) return listState.firstVisibleItemIndex
    val viewportStart = layout.viewportStartOffset
    val viewportEnd = layout.viewportEndOffset
    val viewportCenter = (viewportStart + viewportEnd) / 2
    return items.maxWithOrNull(
        compareBy<androidx.compose.foundation.lazy.LazyListItemInfo> { item ->
            val visibleTop = maxOf(item.offset, viewportStart)
            val visibleBottom = minOf(item.offset + item.size, viewportEnd)
            (visibleBottom - visibleTop).coerceAtLeast(0)
        }.thenBy { item ->
            val itemCenter = item.offset + item.size / 2
            -abs(itemCenter - viewportCenter)
        },
    )?.index ?: listState.firstVisibleItemIndex
}

private suspend fun handlePdfLinkTap(
    document: ReadOnlyPdfDocument,
    tapOffset: Offset,
    viewportWidth: Int,
    startPadding: Int,
    pageWidthPx: Int,
    horizontalScrollPx: Int,
    isRtl: Boolean,
    listState: LazyListState,
    onJumpToPage: (Int) -> Unit,
    onOpenExternalUri: (Uri) -> Unit,
): Boolean {
    val layout = listState.layoutInfo
    val listY = tapOffset.y + layout.viewportStartOffset
    val item = layout.visibleItemsInfo.firstOrNull { listY >= it.offset && listY <= it.offset + it.size }
        ?: return false
    if (item.size <= 0 || pageWidthPx <= 0) return false
    val links = document.getPageLinks(item.index)
    if (links.isEmpty()) return false

    val focusX = if (isRtl) viewportWidth - tapOffset.x else tapOffset.x
    val localX = focusX + horizontalScrollPx - startPadding
    val localY = listY - item.offset
    val normX = localX / pageWidthPx.toFloat()
    val normY = localY / item.size.toFloat()
    if (normX !in 0f..1f || normY !in 0f..1f) return false

    val hit = links.firstOrNull { link ->
        link.bounds.any { rect -> rect.contains(normX, normY) }
    } ?: return false

    when (hit) {
        is PdfPageLink.Goto -> onJumpToPage(hit.targetPage)
        is PdfPageLink.ExternalUri -> onOpenExternalUri(hit.uri)
    }
    return true
}

private class PendingPdfPinch(var update: PdfPinchUpdate? = null)

private data class PdfPinchUpdate(
    val zoom: Float,
    val anchor: PdfZoomAnchor,
    val focus: Offset,
    val horizontalOffset: Float,
)

private data class PdfZoomAnchor(
    val pageWidth: Int,
    val pageX: Float,
    val pageIndex: Int?,
    val pageY: Float,
    val gapY: Float,
)

private fun capturePdfZoomAnchor(
    focus: Offset,
    pageX: Float,
    pageWidth: Int,
    listState: LazyListState,
): PdfZoomAnchor {
    val layout = listState.layoutInfo
    val listY = focus.y + layout.viewportStartOffset
    val page = layout.visibleItemsInfo.minByOrNull { item ->
        maxOf(item.offset - listY, listY - (item.offset + item.size), 0f)
    } ?: return PdfZoomAnchor(pageWidth, pageX, null, 0f, 0f)
    val localY = listY - page.offset
    val pageY = localY.coerceIn(0f, page.size.toFloat())
    return PdfZoomAnchor(pageWidth, pageX, page.index, pageY, localY - pageY)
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
    var isVisible by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastRequestedPage by remember { mutableIntStateOf(-1) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(listState, isDragging) {
        snapshotFlow { listState.isScrollInProgress || isDragging }
            .distinctUntilChanged()
            .collectLatest { active ->
                if (active) {
                    isVisible = true
                } else {
                    delay(FAST_SCROLLER_HIDE_DELAY_MS)
                    isVisible = false
                }
            }
    }

    val scrollerAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible) 120 else 320),
        label = "fastScrollerAlpha",
    )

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
            .fillMaxHeight()
            .padding(vertical = 12.dp)
            .alpha(scrollerAlpha),
    ) {
        val thumbHeight = 60.dp
        val maxTravelPx = with(density) { (maxHeight - thumbHeight).toPx().coerceAtLeast(0f) }
        val displayedFraction = if (isDragging) dragFraction else listFraction
        val thumbOffset = with(density) { (displayedFraction * maxTravelPx).toDp() }
        val activePage by remember(listState, isDragging, lastRequestedPage) {
            derivedStateOf {
                if (isDragging && lastRequestedPage >= 0) {
                    lastRequestedPage
                } else {
                    listState.firstVisibleItemIndex
                }
            }
        }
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

        if (isDragging) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 40.dp)
                    .offset(y = thumbOffset + 12.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = stringResource(R.string.current_page_of_total, activePage + 1, totalItems),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(32.dp)
                .fillMaxHeight(),
        ) {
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
}

private data class TileTriggerSnapshot(
    val zoom: Float,
    val horizontalScrollPx: Int,
    val firstVisibleIndex: Int,
    val firstVisibleScrollOffset: Int,
)

@Composable
private fun PdfPage(
    document: ReadOnlyPdfDocument,
    pageIndex: Int,
    targetWidth: Int,
    listState: LazyListState,
    horizontalState: ScrollState,
    zoomState: MutableFloatState,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    startPaddingPx: Float,
    endPaddingPx: Float,
    isRtl: Boolean,
    pageFilter: ReaderPageFilter,
    colorFilter: ColorFilter?,
    pageMatches: List<IndexedValue<PdfSearchMatch>>,
    activeMatchIndex: Int,
) {
    val density = LocalDensity.current
    var pageState by remember(document, pageIndex) {
        val cached = document.getCachedPage(pageIndex, targetWidth)
        mutableStateOf<PdfPageState>(
            if (cached != null) PdfPageState.Ready(cached) else PdfPageState.Loading,
        )
    }
    var hdTile by remember(document, pageIndex) { mutableStateOf<RenderedPdfTile?>(null) }

    LaunchedEffect(document, pageIndex, targetWidth) {
        document.getCachedPage(pageIndex, targetWidth)?.let { cached ->
            pageState = PdfPageState.Ready(cached)
            return@LaunchedEffect
        }
        try {
            val renderedPage = document.renderPage(pageIndex, targetWidth)
            pageState = PdfPageState.Ready(renderedPage)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (pageState !is PdfPageState.Ready) pageState = PdfPageState.Failed
        }
    }

    // Observe scroll & zoom inside snapshotFlow so PdfPages doesn't recompose on every scroll pixel.
    LaunchedEffect(document, pageIndex, viewportWidthPx, viewportHeightPx, isRtl) {
        snapshotFlow {
            val z = zoomState.floatValue
            if (z <= TILE_ZOOM_THRESHOLD) {
                null
            } else {
                TileTriggerSnapshot(
                    zoom = z,
                    horizontalScrollPx = horizontalState.value,
                    firstVisibleIndex = listState.firstVisibleItemIndex,
                    firstVisibleScrollOffset = listState.firstVisibleItemScrollOffset,
                )
            }
        }
            .distinctUntilChanged()
            .collectLatest { snap ->
                if (snap == null) {
                    hdTile = null
                    return@collectLatest
                }
                delay(TILE_RENDER_DEBOUNCE_MS)
                val layoutInfo = listState.layoutInfo
                val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == pageIndex }
                if (itemInfo == null || itemInfo.size <= 0) {
                    hdTile = null
                    return@collectLatest
                }
                val fullPageWidthPx = (viewportWidthPx * snap.zoom - startPaddingPx - endPaddingPx)
                    .coerceAtLeast(1f)
                val pageWidthInt = fullPageWidthPx.roundToInt().coerceAtLeast(1)
                val pageHeightInt = itemInfo.size
                val marginX = (viewportWidthPx * TILE_MARGIN_FRACTION).roundToInt()
                val marginY = (viewportHeightPx * TILE_MARGIN_FRACTION).roundToInt()

                val visibleLeft = if (isRtl) {
                    (pageWidthInt - (snap.horizontalScrollPx - startPaddingPx) - viewportWidthPx)
                        .roundToInt()
                } else {
                    (snap.horizontalScrollPx - startPaddingPx).roundToInt()
                }
                val visibleRight = (visibleLeft + viewportWidthPx).roundToInt()
                val visibleTop = (layoutInfo.viewportStartOffset - itemInfo.offset)
                val visibleBottom = (layoutInfo.viewportEndOffset - itemInfo.offset)

                val tileLeft = (visibleLeft - marginX).coerceIn(0, pageWidthInt)
                val tileRight = (visibleRight + marginX).coerceIn(tileLeft, pageWidthInt)
                val tileTop = (visibleTop - marginY).coerceIn(0, pageHeightInt)
                val tileBottom = (visibleBottom + marginY).coerceIn(tileTop, pageHeightInt)

                val rect = PdfTileRect(
                    left = tileLeft,
                    top = tileTop,
                    width = tileRight - tileLeft,
                    height = tileBottom - tileTop,
                )
                if (rect.width <= 0 || rect.height <= 0) {
                    hdTile = null
                    return@collectLatest
                }
                val rendered = document.renderTile(
                    index = pageIndex,
                    fullPageWidthPx = fullPageWidthPx,
                    tileRect = rect,
                )
                if (rendered != null) {
                    hdTile = rendered
                }
            }
    }

    val readyPage = (pageState as? PdfPageState.Ready)?.page
    val aspectRatio = readyPage?.aspectRatio
        ?: document.getCachedAspectRatio(pageIndex)
        ?: DEFAULT_PAGE_ASPECT_RATIO
    val cardBackground = when (pageFilter) {
        ReaderPageFilter.NONE -> Color.White
        ReaderPageFilter.NIGHT -> Color(0xFF1A1A1A)
        ReaderPageFilter.SEPIA -> Color(0xFFF6ECD9)
    }
    val currentFullPageWidthPx = (viewportWidthPx * zoomState.floatValue - startPaddingPx - endPaddingPx)
        .coerceAtLeast(1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio),
        shape = RoundedCornerShape(3.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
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
                is PdfPageState.Ready -> {
                    Image(
                        bitmap = state.page.bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.document_page, pageIndex + 1),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds,
                        colorFilter = colorFilter,
                    )
                    val tile = hdTile
                    if (tile != null &&
                        zoomState.floatValue > TILE_ZOOM_THRESHOLD &&
                        abs(tile.fullPageWidthPx - currentFullPageWidthPx) < 1f
                    ) {
                        val tileWidthDp = with(density) { tile.rect.width.toDp() }
                        val tileHeightDp = with(density) { tile.rect.height.toDp() }
                        Image(
                            bitmap = tile.bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .absoluteOffset { IntOffset(tile.rect.left, tile.rect.top) }
                                .width(tileWidthDp)
                                .height(tileHeightDp),
                            contentScale = ContentScale.FillBounds,
                            colorFilter = colorFilter,
                        )
                    }
                    if (pageMatches.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            pageMatches.forEach { indexed ->
                                val isActive = indexed.index == activeMatchIndex
                                val highlightColor = if (isActive) {
                                    Color(0x99FF9800)
                                } else {
                                    Color(0x66FFEB3B)
                                }
                                indexed.value.bounds.forEach { rect ->
                                    val left = rect.left * size.width
                                    val top = rect.top * size.height
                                    val width = (rect.right - rect.left) * size.width
                                    val height = (rect.bottom - rect.top) * size.height
                                    drawRoundRect(
                                        color = highlightColor,
                                        topLeft = Offset(left, top),
                                        size = Size(width, height),
                                        cornerRadius = CornerRadius(4f, 4f),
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

private const val MIN_ZOOM = 1f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_ZOOM = 8f
private const val TILE_ZOOM_THRESHOLD = 1.5f
private const val TILE_MARGIN_FRACTION = 0.15f
private val PDF_START_PADDING = 12.dp
private val PDF_END_PADDING = 12.dp
private val READER_TOP_CONTENT_PADDING = 72.dp
private const val DEFAULT_PAGE_ASPECT_RATIO = 0.707f
private const val PAGE_SAVE_DELAY_MS = 400L
private const val ZOOM_RENDER_DEBOUNCE_MS = 150L
private const val TILE_RENDER_DEBOUNCE_MS = 160L
private const val PREFETCH_DELAY_MS = 120L
private const val SEARCH_DEBOUNCE_MS = 250L
private const val DOUBLE_TAP_ANIM_MS = 220
private const val FAST_SCROLLER_HIDE_DELAY_MS = 1500L

private fun ReaderPageFilter.toColorFilter(): ColorFilter? = when (this) {
    ReaderPageFilter.NONE -> null
    ReaderPageFilter.NIGHT -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -0.78f, 0f, 0f, 0f, 225f,
                0f, -0.78f, 0f, 0f, 225f,
                0f, 0f, -0.78f, 0f, 225f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    ReaderPageFilter.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.96f, 0f, 0f, 0f, 0f,
                0f, 0.91f, 0f, 0f, 0f,
                0f, 0f, 0.80f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

@StringRes
private fun ReaderPageFilter.labelRes(): Int = when (this) {
    ReaderPageFilter.NONE -> R.string.page_filter_none
    ReaderPageFilter.NIGHT -> R.string.page_filter_night
    ReaderPageFilter.SEPIA -> R.string.page_filter_sepia
}

@StringRes
private fun ReaderOrientation.labelRes(): Int = when (this) {
    ReaderOrientation.SYSTEM -> R.string.orientation_system
    ReaderOrientation.PORTRAIT -> R.string.orientation_portrait
    ReaderOrientation.LANDSCAPE -> R.string.orientation_landscape
}
