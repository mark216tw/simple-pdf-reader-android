package com.status.lightpdfreader.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.status.lightpdfreader.R
import com.status.lightpdfreader.ui.theme.AppThemeColor
import com.status.lightpdfreader.ui.theme.DarkMode
import com.status.lightpdfreader.ui.theme.UserAppearance
import com.status.lightpdfreader.ui.theme.contentColorFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearance: UserAppearance,
    onBack: () -> Unit,
    onThemeColorSelected: (AppThemeColor) -> Unit,
    onDarkModeSelected: (DarkMode) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AppearancePreview() }
            item { SectionTitle(R.string.dark_mode) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkMode.entries.forEach { mode ->
                        ModeOption(
                            mode = mode,
                            selected = appearance.darkMode == mode,
                            onClick = { onDarkModeSelected(mode) },
                        )
                    }
                }
            }
            item { SectionTitle(R.string.theme_color) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppThemeColor.entries.chunked(2).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowColors.forEach { color ->
                                ThemeColorOption(
                                    color = color,
                                    selected = appearance.themeColor == color,
                                    onClick = { onThemeColorSelected(color) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearancePreview() {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
        ) {
            Text(
                text = stringResource(R.string.appearance_preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.preview_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(R.string.preview_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 12.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ModeOption(mode: DarkMode, selected: Boolean, onClick: () -> Unit) {
    val (label, icon) = when (mode) {
        DarkMode.SYSTEM -> R.string.mode_system to Icons.Rounded.SettingsBrightness
        DarkMode.LIGHT -> R.string.mode_light to Icons.Rounded.LightMode
        DarkMode.DARK -> R.string.mode_dark to Icons.Rounded.DarkMode
    }
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val foreground = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = foreground),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null)
            Text(
                text = stringResource(label),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            if (selected) Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.option_selected))
        }
    }
}

@Composable
private fun ThemeColorOption(
    color: AppThemeColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val optionColor = if (isDark) color.darkPrimary else color.lightPrimary
    val foreground = contentColorFor(optionColor)
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) optionColor else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) foreground else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = if (selected) null else BorderStroke(1.dp, optionColor.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Card(
                    modifier = Modifier
                        .width(42.dp)
                        .height(26.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) foreground.copy(alpha = 0.2f) else optionColor,
                    ),
                ) {
                    Spacer(Modifier.fillMaxSize())
                }
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.option_selected))
                }
            }
            Text(
                text = stringResource(color.labelRes()),
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            )
        }
    }
}

@StringRes
private fun AppThemeColor.labelRes(): Int = when (this) {
    AppThemeColor.CORAL -> R.string.theme_coral
    AppThemeColor.ORANGE -> R.string.theme_orange
    AppThemeColor.SUNFLOWER -> R.string.theme_sunflower
    AppThemeColor.MINT -> R.string.theme_mint
    AppThemeColor.SKY -> R.string.theme_sky
    AppThemeColor.GRAPE -> R.string.theme_grape
}
