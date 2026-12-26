package com.auratv.launcher.ui.spotlight

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.auratv.launcher.ui.theme.LocalHaloTheme
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auratv.launcher.data.AppIconCache
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.SpotlightAction
import com.auratv.launcher.data.SpotlightCategory
import com.auratv.launcher.data.SpotlightItem
import com.auratv.launcher.data.ThemePreset

@Composable
fun HaloSpotlightOverlay(
    query: String,
    resultsByCategory: Map<SpotlightCategory, List<SpotlightItem>>,
    recentSearches: List<String>,
    searchHistoryEnabled: Boolean,
    suggestedApps: List<AppInfo>,
    themePreset: ThemePreset,
    onQueryChange: (String) -> Unit,
    onSelectItem: (SpotlightItem) -> Unit,
    onSelectRecent: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleHistoryEnabled: () -> Unit,
    onLaunchSuggestedApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val inputFocus = remember { FocusRequester() }
    var voiceMessage by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onQueryChange(spoken)
                voiceMessage = null
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { inputFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val panelShape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .padding(top = 42.dp)
                .width(760.dp)
                .height(540.dp)
                .clip(panelShape)
                .background(themePreset.surfaceRaisedColor)
                .border(1.dp, themePreset.cardBorderColor, panelShape)
                .padding(22.dp),
        ) {
            // Search Bar Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(themePreset.cardFillColor)
                    .border(1.dp, themePreset.accentColor.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = themePreset.accentColor,
                    modifier = Modifier.size(22.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Halo Spotlight — Search apps, settings, widgets, wallpapers...",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 15.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = themePreset.textColor, fontSize = 16.sp),
                        cursorBrush = SolidColor(themePreset.accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocus),
                    )
                }

                if (query.isNotEmpty()) {
                    SpotlightIconBtn(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Clear Search",
                        accent = themePreset.accentColor,
                        onClick = { onQueryChange("") },
                    )
                }

                SpotlightIconBtn(
                    icon = Icons.Rounded.Mic,
                    contentDescription = "Voice Search",
                    accent = themePreset.accentColor,
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search HaloDeck")
                        }
                        if (intent.resolveActivity(context.packageManager) != null) {
                            runCatching { voiceLauncher.launch(intent) }
                                .onFailure { voiceMessage = "Voice recognition unavailable on this device" }
                        } else {
                            voiceMessage = "Speech recognition service unavailable on this device"
                        }
                    },
                )
            }

            if (voiceMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = voiceMessage!!, color = Color(0xFFFBBF24), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (query.isBlank()) {
                // Recent Searches & Suggested Apps
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent Searches",
                                color = themePreset.textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SpotlightChip(
                                    label = if (searchHistoryEnabled) "History: ON" else "History: OFF",
                                    accent = themePreset.accentColor,
                                    onClick = onToggleHistoryEnabled,
                                )
                                if (recentSearches.isNotEmpty()) {
                                    SpotlightChip(
                                        label = "Clear",
                                        icon = Icons.Rounded.DeleteOutline,
                                        accent = themePreset.accentColor,
                                        onClick = onClearHistory,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (recentSearches.isEmpty()) {
                            Text(
                                text = if (searchHistoryEnabled) "No recent searches yet." else "Search history is disabled.",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 13.sp,
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentSearches, key = { "rec_$it" }) { term ->
                                    SpotlightChip(
                                        label = term,
                                        icon = Icons.Rounded.History,
                                        accent = themePreset.accentColor,
                                        onClick = { onSelectRecent(term) },
                                    )
                                }
                            }
                        }
                    }

                    if (suggestedApps.isNotEmpty()) {
                        item {
                            Text(
                                text = "Suggested Applications",
                                color = themePreset.textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(suggestedApps.take(6), key = { "sug_${it.packageName}" }) { app ->
                                    SuggestedAppTile(
                                        app = app,
                                        accent = themePreset.accentColor,
                                        onClick = { onLaunchSuggestedApp(app) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (resultsByCategory.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No results found for \"$query\"",
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 15.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    resultsByCategory.forEach { (category, items) ->
                        item(key = "cat_${category.name}") {
                            Text(
                                text = category.label,
                                color = themePreset.accentColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        items(items.take(8), key = { it.id }) { item ->
                            SpotlightResultRow(
                                item = item,
                                accent = themePreset.accentColor,
                                onClick = { onSelectItem(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightResultRow(
    item: SpotlightItem,
    accent: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    var iconBmp by remember(item.id) {
        mutableStateOf<ImageBitmap?>(item.appInfo?.let { AppIconCache.getCached("i_${it.packageName}") })
    }
    LaunchedEffect(item.id) {
        val app = item.appInfo ?: return@LaunchedEffect
        if (iconBmp == null && app.icon != null) {
            iconBmp = AppIconCache.getOrLoad("i_${app.packageName}", app.icon, 96, 96)
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) themePreset.cardBorderColor else Color.White.copy(alpha = 0.06f))
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, shape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (iconBmp != null) {
            Image(bitmap = iconBmp!!, contentDescription = null, modifier = Modifier.size(34.dp))
        } else {
            val catIcon = when (item.category) {
                SpotlightCategory.APPLICATIONS -> Icons.Rounded.Apps
                SpotlightCategory.SETTINGS -> Icons.Rounded.Settings
                SpotlightCategory.WIDGETS -> Icons.Rounded.Widgets
                SpotlightCategory.WALLPAPERS -> Icons.Rounded.Image
                SpotlightCategory.MEDIA -> Icons.Rounded.Movie
            }
            Icon(imageVector = catIcon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = themePreset.textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.subtitle,
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SuggestedAppTile(
    app: AppInfo,
    accent: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    var iconBmp by remember(app.packageName) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached("i_${app.packageName}"))
    }
    LaunchedEffect(app.packageName) {
        if (iconBmp == null && app.icon != null) {
            iconBmp = AppIconCache.getOrLoad("i_${app.packageName}", app.icon, 96, 96)
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(shape)
            .background(if (isFocused) themePreset.cardBorderColor else themePreset.cardFillColor)
            .then(if (isFocused) Modifier.border(1.5.dp, Color.White, shape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (iconBmp != null) {
            Image(bitmap = iconBmp!!, contentDescription = app.label, modifier = Modifier.size(38.dp))
        } else {
            Icon(Icons.Rounded.Apps, null, tint = accent, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            color = themePreset.textColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpotlightChip(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (isFocused) accent else themePreset.cardFillColor)
            .border(1.dp, if (isFocused) Color.White else themePreset.cardBorderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SpotlightIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    accent: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isFocused) accent else themePreset.cardFillColor)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            modifier = Modifier.size(18.dp),
        )
    }
}
