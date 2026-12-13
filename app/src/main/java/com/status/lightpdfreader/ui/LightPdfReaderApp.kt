package com.status.lightpdfreader.ui

import android.content.Intent
import android.net.Uri
import android.view.Window
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.status.lightpdfreader.data.ReaderOrientation
import com.status.lightpdfreader.data.ReaderPreferences
import com.status.lightpdfreader.data.ReaderPreferencesState
import com.status.lightpdfreader.data.RecentDocument
import com.status.lightpdfreader.ui.screens.HomeScreen
import com.status.lightpdfreader.ui.screens.PdfReaderScreen
import com.status.lightpdfreader.ui.screens.SettingsScreen
import com.status.lightpdfreader.ui.theme.DEFAULT_THEME_HUE
import com.status.lightpdfreader.ui.theme.LightPdfReaderTheme
import com.status.lightpdfreader.ui.theme.UserAppearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun LightPdfReaderApp(
    preferences: ReaderPreferences,
    incomingDocument: Uri?,
    onIncomingDocumentConsumed: () -> Unit,
    window: Window,
    onFullscreenChanged: (Boolean) -> Unit,
    onOrientationChanged: (ReaderOrientation) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onVolumeKeyInterceptChanged: (Boolean) -> Unit,
    volumeKeyEvents: Flow<Int>,
    onSharePdf: (Uri, String) -> Unit,
    onOpenExternalUri: (Uri) -> Unit,
) {
    val state by produceState<ReaderPreferencesState?>(initialValue = null, preferences) {
        preferences.state.collect { value = it }
    }
    if (state == null) {
        LightPdfReaderTheme(appearance = UserAppearance()) { isDark ->
            SystemBarsEffect(window = window, isDark = isDark)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }
    val loadedState = checkNotNull(state)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var route by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var readerUri by rememberSaveable { mutableStateOf<String?>(null) }
    var themeHuePreview by rememberSaveable { mutableStateOf<Float?>(null) }

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            readerUri = uri.toString()
            route = ROUTE_READER
        }
    }

    LaunchedEffect(incomingDocument) {
        if (incomingDocument != null) {
            readerUri = incomingDocument.toString()
            route = ROUTE_READER
            onIncomingDocumentConsumed()
        }
    }

    LaunchedEffect(route, loadedState.volumeKeyNavigation) {
        onVolumeKeyInterceptChanged(route == ROUTE_READER && loadedState.volumeKeyNavigation)
    }

    BackHandler(enabled = route == ROUTE_SETTINGS) {
        themeHuePreview = null
        route = ROUTE_HOME
        readerUri = null
    }

    val appearance = if (route == ROUTE_SETTINGS && themeHuePreview != null) {
        loadedState.appearance.copy(themeHue = checkNotNull(themeHuePreview))
    } else {
        loadedState.appearance
    }

    LightPdfReaderTheme(appearance = appearance) { isDark ->
        SystemBarsEffect(window = window, isDark = isDark)

        when (route) {
            ROUTE_SETTINGS -> SettingsScreen(
                appearance = appearance,
                onBack = {
                    themeHuePreview = null
                    route = ROUTE_HOME
                },
                onUseDynamicColorChanged = { enabled ->
                    scope.launch { preferences.setUseDynamicColor(enabled) }
                },
                onThemeHueChanged = { themeHuePreview = it },
                onThemeHueChangeFinished = {
                    themeHuePreview?.let { hue -> scope.launch { preferences.setThemeHue(hue) } }
                },
                onResetThemeHue = {
                    themeHuePreview = null
                    scope.launch { preferences.setThemeHue(DEFAULT_THEME_HUE) }
                },
                onDarkModeSelected = { mode -> scope.launch { preferences.setDarkMode(mode) } },
            )

            ROUTE_READER -> {
                val uri = readerUri?.let(Uri::parse)
                if (uri == null) {
                    route = ROUTE_HOME
                } else {
                    val recent = loadedState.recentDocuments.firstOrNull { it.uri == uri.toString() }
                    PdfReaderScreen(
                        uri = uri,
                        initialPage = recent?.lastPage ?: 0,
                        isRecentRecord = recent != null,
                        onBack = {
                            route = ROUTE_HOME
                            readerUri = null
                        },
                        onReselectPdf = { openDocument.launch(arrayOf(PDF_MIME_TYPE)) },
                        onRemoveRecord = {
                            scope.launch { preferences.removeRecent(uri.toString()) }
                        },
                        onDocumentOpened = { displayName, pageCount ->
                            val hasPersistentAccess = context.contentResolver.persistedUriPermissions
                                .any { it.uri == uri && it.isReadPermission }
                            if (hasPersistentAccess) {
                                scope.launch {
                                    preferences.recordOpen(
                                        RecentDocument(
                                            uri = uri.toString(),
                                            displayName = displayName,
                                            lastOpenedAt = System.currentTimeMillis(),
                                            pageCount = pageCount,
                                        ),
                                    )
                                }
                            }
                        },
                        onPageChanged = { page ->
                            scope.launch { preferences.updateReadingPosition(uri.toString(), page) }
                        },
                        orientationMode = loadedState.orientationMode,
                        onOrientationSelected = { mode ->
                            scope.launch { preferences.setOrientationMode(mode) }
                        },
                        pageFilter = loadedState.pageFilter,
                        onPageFilterSelected = { filter ->
                            scope.launch { preferences.setPageFilter(filter) }
                        },
                        keepScreenOn = loadedState.keepScreenOn,
                        onKeepScreenOnChanged = { enabled ->
                            scope.launch { preferences.setKeepScreenOn(enabled) }
                        },
                        volumeKeyNavigation = loadedState.volumeKeyNavigation,
                        onVolumeKeyNavigationChanged = { enabled ->
                            scope.launch { preferences.setVolumeKeyNavigation(enabled) }
                        },
                        volumeKeyEvents = volumeKeyEvents,
                        onOrientationChanged = onOrientationChanged,
                        onFullscreenChanged = onFullscreenChanged,
                        onKeepScreenOnApplied = onKeepScreenOnChanged,
                        onShare = { displayName -> onSharePdf(uri, displayName) },
                        onOpenExternalUri = onOpenExternalUri,
                    )
                }
            }

            else -> HomeScreen(
                recentDocuments = loadedState.recentDocuments,
                onOpenPdf = { openDocument.launch(arrayOf(PDF_MIME_TYPE)) },
                onOpenRecent = { document ->
                    readerUri = document.uri
                    route = ROUTE_READER
                },
                onTogglePin = { document ->
                    scope.launch { preferences.togglePinned(document.uri) }
                },
                onRemoveRecent = { document ->
                    scope.launch { preferences.removeRecent(document.uri) }
                },
                onOpenSettings = {
                    themeHuePreview = null
                    route = ROUTE_SETTINGS
                },
            )
        }
    }
}

@Composable
@Suppress("DEPRECATION") // Required to color the system bars on Android 12-14.
private fun SystemBarsEffect(window: Window, isDark: Boolean) {
    val surface = MaterialTheme.colorScheme.surface.toArgb()
    SideEffect {
        window.statusBarColor = surface
        window.navigationBarColor = surface
        window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
}

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_READER = "reader"
private const val PDF_MIME_TYPE = "application/pdf"
