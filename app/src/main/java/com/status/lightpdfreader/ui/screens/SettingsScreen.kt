package com.status.lightpdfreader.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.status.lightpdfreader.R
import com.status.lightpdfreader.ui.theme.DEFAULT_THEME_HUE
import com.status.lightpdfreader.ui.theme.DarkMode
import com.status.lightpdfreader.ui.theme.PRESET_THEME_HUES
import com.status.lightpdfreader.ui.theme.UserAppearance
import com.status.lightpdfreader.ui.theme.contentColorFor
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearance: UserAppearance,
    onBack: () -> Unit,
    onUseDynamicColorChanged: (Boolean) -> Unit,
    onThemeHueChanged: (Float) -> Unit,
    onThemeHueChangeFinished: () -> Unit,
    onResetThemeHue: () -> Unit,
    onDarkModeSelected: (DarkMode) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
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
                DynamicColorOption(
                    checked = appearance.useDynamicColor,
                    onCheckedChange = onUseDynamicColorChanged,
                )
            }
            item {
                ThemeHueSlider(
                    hue = appearance.themeHue,
                    enabled = !appearance.useDynamicColor,
                    onHueChanged = onThemeHueChanged,
                    onHueChangeFinished = onThemeHueChangeFinished,
                    onReset = onResetThemeHue,
                )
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
    val (label, iconRes) = when (mode) {
        DarkMode.SYSTEM -> R.string.mode_system to R.drawable.ic_settings_brightness
        DarkMode.LIGHT -> R.string.mode_light to R.drawable.ic_light_mode
        DarkMode.DARK -> R.string.mode_dark to R.drawable.ic_dark_mode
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
            Icon(painter = painterResource(iconRes), contentDescription = null)
            Text(
                text = stringResource(label),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = stringResource(R.string.option_selected),
                )
            }
        }
    }
}

@Composable
private fun DynamicColorOption(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dynamic_color_title),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.dynamic_color_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ThemeHueSlider(
    hue: Float,
    enabled: Boolean,
    onHueChanged: (Float) -> Unit,
    onHueChangeFinished: () -> Unit,
    onReset: () -> Unit,
) {
    var sliderHue by remember { mutableFloatStateOf(hue) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(hue) {
        if (!isDragging) {
            sliderHue = hue
        }
    }

    val selectedColor = Color.hsv(sliderHue, saturation = 0.78f, value = 0.72f)
    val rainbow = remember {
        Brush.horizontalGradient(
            (0..6).map { step -> Color.hsv(step * 60f, saturation = 0.82f, value = 0.92f) },
        )
    }

    Card(
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(selectedColor, RoundedCornerShape(14.dp)),
                )
                Text(
                    text = stringResource(R.string.theme_hue_value, sliderHue.roundToInt()),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    fontWeight = FontWeight.SemiBold,
                )
                if (enabled && abs(sliderHue - DEFAULT_THEME_HUE) > 1f) {
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.reset_theme_color))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PRESET_THEME_HUES.forEach { presetHue ->
                    val swatchColor = Color.hsv(presetHue, saturation = 0.78f, value = 0.72f)
                    val isSelected = abs(sliderHue - presetHue) < 6f
                    val desc = stringResource(R.string.preset_color_option, presetHue.roundToInt())
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(enabled = enabled) {
                                sliderHue = presetHue
                                onHueChanged(presetHue)
                                onHueChangeFinished()
                            }
                            .semantics { contentDescription = desc },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = contentColorFor(swatchColor),
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .padding(horizontal = 10.dp),
                ) {
                    val trackHeight = 8.dp.toPx()
                    drawRoundRect(
                        brush = rainbow,
                        topLeft = Offset(0f, (size.height - trackHeight) / 2f),
                        size = Size(size.width, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f),
                    )
                }
                Slider(
                    value = sliderHue,
                    enabled = enabled,
                    onValueChange = { value ->
                        isDragging = true
                        sliderHue = value
                        onHueChanged(value)
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        onHueChangeFinished()
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = selectedColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        disabledThumbColor = selectedColor,
                        disabledActiveTrackColor = Color.Transparent,
                        disabledInactiveTrackColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}
