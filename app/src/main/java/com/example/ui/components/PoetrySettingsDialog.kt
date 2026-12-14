package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepMidnight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoetrySettingsDialog(
    initialFontSizeSp: Float,
    initialLineHeightMult: Float,
    initialFontFamily: String,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    onSelectUiLocale: ((com.example.util.UiLocale) -> Unit)? = null,
    onSetAutoAdaptContent: ((Boolean) -> Unit)? = null,
    onDismiss: () -> Unit,
    onApplySettings: (fontSizeSp: Float, lineHeightMult: Float, fontFamily: String) -> Unit
) {
    var fontSizeSp by remember { mutableFloatStateOf(initialFontSizeSp) }
    var lineHeightMult by remember { mutableFloatStateOf(initialLineHeightMult) }
    var fontFamilyType by remember { mutableStateOf(initialFontFamily) }
    val settingsContext = androidx.compose.ui.platform.LocalContext.current
    val activeUiLocale by com.example.util.AppLocaleManager.currentLocale.collectAsState()
    val autoAdaptContent by com.example.util.AppLocaleManager.autoAdaptContentToLocale.collectAsState()

    val resolvedFontFamily = remember(activeUiLocale, fontFamilyType) {
        com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, fontFamilyType)
    }
    val previewLineHeightMult = remember(activeUiLocale, lineHeightMult) {
        com.example.ui.theme.resolveScriptLineHeightMultiplier(activeUiLocale.code, lineHeightMult)
    }
    val previewSampleText = when (activeUiLocale) {
        com.example.util.UiLocale.HINDI -> "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले"
        com.example.util.UiLocale.ODIA -> "ସକାଳର ସୂର୍ଯ୍ୟ କିରଣେ ନୂଆ କବିତାର ଆଲୋକ\nହୃଦୟର ପ୍ରତିଟି ଭାବନାରେ ପ୍ରେମର ମଧୁର ଶ୍ଳୋକ"
        com.example.util.UiLocale.ENGLISH -> "A thousand desires, each worth dying for,\nMany of my longings were fulfilled, yet still I yearn for more."
    }
    val previewAuthor = when (activeUiLocale) {
        com.example.util.UiLocale.HINDI -> "— मिर्ज़ा ग़ालिब"
        com.example.util.UiLocale.ODIA -> "— କାବ୍ୟ ସେତୁ ସଂଗ୍ରହ"
        com.example.util.UiLocale.ENGLISH -> "— Mirza Ghalib"
    }
    val activeScriptBadge = when (activeUiLocale) {
        com.example.util.UiLocale.HINDI -> com.example.util.localizedStringResource(com.example.R.string.script_typography_active_hi)
        com.example.util.UiLocale.ODIA -> com.example.util.localizedStringResource(com.example.R.string.script_typography_active_or)
        com.example.util.UiLocale.ENGLISH -> com.example.util.localizedStringResource(com.example.R.string.script_typography_active_en)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 20.dp)
                .testTag("poetry_settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AntiqueGold.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FormatSize,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.settings_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.settings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // LIVE PREVIEW CARD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.example.util.localizedStringResource(com.example.R.string.settings_preview_label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AntiqueGold
                    )
                    Text(
                        text = activeUiLocale.nativeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = previewSampleText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * previewLineHeightMult).sp,
                                fontFamily = resolvedFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("preview_poetry_text")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = previewAuthor,
                                fontSize = 12.sp,
                                fontFamily = com.example.ui.theme.resolveScriptFontFamily(
                                    activeUiLocale.code,
                                    "serif",
                                    isDisplayHeading = true
                                ),
                                fontWeight = FontWeight.Medium,
                                color = AntiqueGold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AntiqueGold.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${fontSizeSp.toInt()} sp • ${(previewLineHeightMult * 100).toInt()}% line",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "✦ $activeScriptBadge",
                            fontSize = 10.sp,
                            fontFamily = com.example.ui.theme.resolveScriptFontFamily(activeUiLocale.code, "sans"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // FONT SIZE SLIDER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.TextFields, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.settings_font_size),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${fontSizeSp.toInt()} sp",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = AntiqueGold
                    )
                }

                Slider(
                    value = fontSizeSp,
                    onValueChange = { fontSizeSp = it },
                    valueRange = 14f..32f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGold,
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("font_size_slider")
                )

                // Quick Size Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(com.example.util.localizedStringResource(com.example.R.string.settings_preset_compact), 16f, "Compact"),
                        Triple(com.example.util.localizedStringResource(com.example.R.string.settings_preset_standard), 20f, "Standard"),
                        Triple(com.example.util.localizedStringResource(com.example.R.string.settings_preset_comfortable), 24f, "Comfortable"),
                        Triple(com.example.util.localizedStringResource(com.example.R.string.settings_preset_large), 28f, "Large")
                    ).forEach { (label, size, tagSuffix) ->
                        val isSelected = fontSizeSp == size
                        FilterChip(
                            selected = isSelected,
                            onClick = { fontSizeSp = size },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_$tagSuffix")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // APP UI LANGUAGE SELECTION (English • हिन्दी • ଓଡ଼ିଆ)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🌐", fontSize = 16.sp)
                        Column {
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.ui_language_label),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.ui_language_sub),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.util.UiLocale.entries.forEach { localeOption ->
                        val isLocaleSelected = activeUiLocale == localeOption
                        FilterChip(
                            selected = isLocaleSelected,
                            onClick = {
                                if (onSelectUiLocale != null) {
                                    onSelectUiLocale(localeOption)
                                } else {
                                    com.example.util.AppLocaleManager.setUiLocale(settingsContext, localeOption)
                                }
                            },
                            label = {
                                Text(
                                    text = localeOption.nativeLabel,
                                    fontSize = 12.sp,
                                    fontFamily = com.example.ui.theme.resolveScriptFontFamily(localeOption.code, "sans"),
                                    fontWeight = if (isLocaleSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isLocaleSelected,
                                borderColor = if (isLocaleSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_locale_${localeOption.code}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.auto_adapt_content_title),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.auto_adapt_content_sub),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = autoAdaptContent,
                        onCheckedChange = { enabled ->
                            if (onSetAutoAdaptContent != null) {
                                onSetAutoAdaptContent(enabled)
                            } else {
                                com.example.util.AppLocaleManager.setAutoAdaptContentToLocale(settingsContext, enabled)
                            }
                        },
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = DeepMidnight,
                            checkedTrackColor = AntiqueGold
                        ),
                        modifier = Modifier.testTag("settings_auto_adapt_content_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // COLOR THEME / MODE SELECTION
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(if (isDarkTheme) "🌙" else "☀️", fontSize = 16.sp)
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.settings_color_theme_label),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isDarkTheme,
                        onClick = { if (!isDarkTheme) onToggleTheme() },
                        label = {
                            Text(
                                com.example.util.localizedStringResource(com.example.R.string.settings_theme_dark),
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                            selectedLabelColor = AntiqueGold
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isDarkTheme,
                            borderColor = if (isDarkTheme) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_chip_dark")
                    )
                    FilterChip(
                        selected = !isDarkTheme,
                        onClick = { if (isDarkTheme) onToggleTheme() },
                        label = {
                            Text(
                                com.example.util.localizedStringResource(com.example.R.string.settings_theme_light),
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                            selectedLabelColor = AntiqueGold
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !isDarkTheme,
                            borderColor = if (!isDarkTheme) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_chip_light")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // SMART CIRCADIAN SANCTUARY THEMES
                val circadianState by com.example.data.local.CircadianThemeManager.themeState.collectAsState()
                val circadianContext = androidx.compose.ui.platform.LocalContext.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(circadianState.activePhase.emoji, fontSize = 16.sp)
                        Column {
                            Text(
                                text = com.example.util.localizedStringResource(com.example.R.string.settings_circadian_title),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = circadianState.activePhase.title + " • " + circadianState.activePhase.subtitle,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FilterChip(
                        selected = circadianState.autoEnabled,
                        onClick = {
                            com.example.data.local.CircadianThemeManager.setAutoMode(
                                circadianContext,
                                !circadianState.autoEnabled
                            )
                        },
                        label = {
                            Text(
                                text = com.example.util.localizedStringResource(
                                    if (circadianState.autoEnabled) com.example.R.string.settings_mode_auto else com.example.R.string.settings_mode_manual
                                ),
                                fontSize = 10.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                            selectedLabelColor = AntiqueGold
                        ),
                        modifier = Modifier.testTag("circadian_auto_chip")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.data.local.CircadianPhase.entries.forEach { phase ->
                        val isActivePhase = circadianState.activePhase == phase
                        FilterChip(
                            selected = isActivePhase,
                            onClick = {
                                com.example.data.local.CircadianThemeManager.selectManualPhase(circadianContext, phase)
                            },
                            label = {
                                Text(
                                    text = "${phase.emoji} ${phase.title.substringBefore(" ")}",
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isActivePhase,
                                borderColor = if (isActivePhase) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.testTag("circadian_phase_${phase.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // LINE SPACING
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.FormatLineSpacing, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = com.example.util.localizedStringResource(com.example.R.string.settings_line_spacing),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        com.example.util.localizedStringResource(com.example.R.string.settings_spacing_normal) to 1.4f,
                        com.example.util.localizedStringResource(com.example.R.string.settings_spacing_relaxed) to 1.6f,
                        com.example.util.localizedStringResource(com.example.R.string.settings_spacing_spacious) to 1.9f
                    ).forEach { (label, mult) ->
                        val isSelected = lineHeightMult == mult
                        FilterChip(
                            selected = isSelected,
                            onClick = { lineHeightMult = mult },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // FONT FAMILY SELECTION
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.FormatColorText, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = com.example.util.localizedStringResource(com.example.R.string.settings_font_style),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "serif" to com.example.util.localizedStringResource(com.example.R.string.settings_style_serif),
                        "sans" to com.example.util.localizedStringResource(com.example.R.string.settings_style_sans),
                        "mono" to com.example.util.localizedStringResource(com.example.R.string.settings_style_mono)
                    ).forEach { (familyKey, label) ->
                        val isSelected = fontFamilyType == familyKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { fontFamilyType = familyKey },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.25f),
                                selectedLabelColor = AntiqueGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ACTIONS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            fontSizeSp = 20f
                            lineHeightMult = 1.6f
                            fontFamilyType = "serif"
                        }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(com.example.util.localizedStringResource(com.example.R.string.settings_reset), fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(com.example.util.localizedStringResource(com.example.R.string.action_cancel))
                    }

                    Button(
                        onClick = {
                            onApplySettings(fontSizeSp, lineHeightMult, fontFamilyType)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier.testTag("apply_settings_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = DeepMidnight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            com.example.util.localizedStringResource(com.example.R.string.settings_apply),
                            color = DeepMidnight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
