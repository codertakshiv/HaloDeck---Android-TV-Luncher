package com.auratv.launcher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.auratv.launcher.data.AppIconCache
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.TvProgramItem
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.components.BentoWidgetsRow
import com.auratv.launcher.ui.components.preBlurredBackdrop

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    scale: Float = 1f,
    listState: LazyListState = rememberLazyListState(),
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchProgram: (TvProgramItem) -> Unit,
    onOpenAppMenu: (AppInfo) -> Unit,
    onAppFocused: (String) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaAccess: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenHaloConnect: () -> Unit,
    onOpenControlCenter: () -> Unit,
    focusRestoreTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    val s = scale
    val theme = uiState.activeTheme
    val prefs = uiState.preferences

    val homeApps = remember(uiState.pinnedApps, uiState.visibleApps) {
        if (uiState.pinnedApps.isNotEmpty()) uiState.pinnedApps else uiState.visibleApps
    }

    val hasRealWatchNext = !uiState.isUsingDemoChannels && uiState.watchNextItems.isNotEmpty()
    val recentFallbackApps = remember(uiState.recentApps, homeApps, uiState.visibleApps) {
        (uiState.recentApps + homeApps + uiState.visibleApps).distinctBy { it.packageName }.take(8)
    }

    val media = uiState.mediaPlayback
    val hasActiveMedia = media.hasActiveSession && media.title.isNotBlank() && media.title != "No media playing"
    val lastUsedApp = remember(uiState.recentApps, uiState.lastFocusedPackage, homeApps) {
        uiState.recentApps.firstOrNull()
            ?: uiState.lastFocusedPackage?.let { pkg -> homeApps.firstOrNull { it.packageName == pkg } }
            ?: homeApps.firstOrNull()
    }

    val focusRequesters = remember(homeApps) {
        homeApps.associate { it.packageName to FocusRequester() }
    }
    val featuredBtnFocus = remember { FocusRequester() }

    LaunchedEffect(focusRestoreTrigger) {
        val pkg = uiState.lastFocusedPackage?.takeIf { focusRequesters.containsKey(it) }
            ?: homeApps.firstOrNull()?.packageName
        val req = pkg?.let { focusRequesters[it] } ?: featuredBtnFocus
        runCatching { req.requestFocus() }
    }

    val sideMargin = (42f * s).dp
    val cardGap = (15f * s).dp
    val hasEnabledWidgets = prefs.showWidgets && prefs.widgetConfigs.any { it.enabled }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = (15f * s).dp, bottom = (36f * s).dp),
    ) {
        // 2. Featured card: x=42, y=78, 876x213, inner padding 30
        item(key = "featured_card") {
            val featuredTitle = when {
                hasActiveMedia -> media.title
                lastUsedApp != null -> lastUsedApp.label
                else -> "HaloDeck"
            }
            val featuredSubtitle = when {
                hasActiveMedia -> listOfNotNull(
                    media.artist.takeIf { it.isNotBlank() },
                    media.album.takeIf { it.isNotBlank() },
                ).joinToString(" \u00B7 ").ifBlank { if (media.isPlaying) "Now Playing" else "Paused" }
                lastUsedApp != null -> "Recently used app"
                else -> "Simple. Smart. Seamless."
            }
            val actionLabel = if (hasActiveMedia) "Watch now" else "Open"

            FeaturedGlassCard(
                title = featuredTitle,
                subtitle = featuredSubtitle,
                buttonLabel = actionLabel,
                themePreset = theme,
                scale = s,
                buttonFocusRequester = featuredBtnFocus,
                onAction = {
                    if (hasActiveMedia) {
                        onMediaPlayPause()
                    } else if (lastUsedApp != null) {
                        onLaunchApp(lastUsedApp)
                    }
                },
                modifier = Modifier
                    .padding(horizontal = sideMargin)
                    .fillMaxWidth()
                    .height((213f * s).dp),
            )
        }

        // 3. "Your apps" label: 18sp bold, centred vertically at y=316
        item(key = "your_apps_label") {
            Box(
                modifier = Modifier
                    .padding(start = sideMargin, top = (14f * s).dp, bottom = (15f * s).dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Your apps",
                    color = theme.textColor,
                    fontSize = (18f * s).sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 4. App row: y=342, six cards of 133x75, gap 15, horizontal scroll, no names under cards
        item(key = "apps_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(homeApps, key = { "home_app_${it.packageName}" }) { app ->
                    MockupAppCard(
                        app = app,
                        width = (133f * s).dp,
                        height = (75f * s).dp,
                        themePreset = theme,
                        scale = s,
                        onFocused = { onAppFocused(app.packageName) },
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onOpenAppMenu(app) },
                        modifier = focusRequesters[app.packageName]?.let { Modifier.focusRequester(it) } ?: Modifier,
                    )
                }
            }
        }

        // 5. "Continue watching" / "Recent" label: 18sp bold, centred vertically at y=444
        item(key = "bottom_row_label") {
            Box(
                modifier = Modifier
                    .padding(start = sideMargin, top = (16f * s).dp, bottom = (15f * s).dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = if (hasRealWatchNext) "Continue watching" else "Recent",
                    color = theme.textColor,
                    fontSize = (18f * s).sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 6. Bottom row: y=470, cards 207x117, gap 15, cut off by screen edge; scrolls up when focused
        item(key = "bottom_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (hasRealWatchNext) {
                    items(uiState.watchNextItems, key = { "wn_${it.id}" }) { program ->
                        MockupWatchCard(
                            program = program,
                            width = (207f * s).dp,
                            height = (117f * s).dp,
                            themePreset = theme,
                            scale = s,
                            onClick = { onLaunchProgram(program) },
                        )
                    }
                } else {
                    items(recentFallbackApps, key = { "recent_${it.packageName}" }) { app ->
                        MockupAppCard(
                            app = app,
                            width = (207f * s).dp,
                            height = (117f * s).dp,
                            themePreset = theme,
                            scale = s,
                            onFocused = { onAppFocused(app.packageName) },
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onOpenAppMenu(app) },
                        )
                    }
                }
            }
        }

        // Below bottom row: Weather & Bento Widgets
        if (hasEnabledWidgets) {
            item(key = "widgets_section") {
                Spacer(modifier = Modifier.height((28f * s).dp))
                Text(
                    text = "Weather & Widgets",
                    color = theme.textColor,
                    fontSize = (18f * s).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = sideMargin, bottom = (12f * s).dp),
                )
                BentoWidgetsRow(
                    weather = uiState.weatherInfo,
                    media = uiState.mediaPlayback,
                    systemStatus = uiState.systemStatus,
                    preferences = prefs,
                    themePreset = theme,
                    isBrightWallpaper = uiState.isBrightWallpaper,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    onOpenMediaAccess = onOpenMediaAccess,
                    modifier = Modifier.padding(horizontal = sideMargin),
                )
            }
        }

        // Below widgets: Halo Connect & Quick Tools row
        item(key = "halo_connect_section") {
            Spacer(modifier = Modifier.height((24f * s).dp))
            Text(
                text = "Halo Connect & Tools",
                color = theme.textColor,
                fontSize = (18f * s).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = sideMargin, bottom = (12f * s).dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
            ) {
                QuickSectionCard(
                    title = "Halo Connect",
                    subtitle = "Pair smartphone remote",
                    icon = Icons.Rounded.QrCode2,
                    themePreset = theme,
                    scale = s,
                    onClick = onOpenHaloConnect,
                    modifier = Modifier.weight(1f),
                )
                QuickSectionCard(
                    title = "Control Center",
                    subtitle = "Volume, sleep timer & speed test",
                    icon = Icons.Rounded.Tune,
                    themePreset = theme,
                    scale = s,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.weight(1f),
                )
                QuickSectionCard(
                    title = "Widgets",
                    subtitle = "Manage weather & dashboard",
                    icon = Icons.Rounded.Widgets,
                    themePreset = theme,
                    scale = s,
                    onClick = onOpenWidgets,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FeaturedGlassCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    themePreset: ThemePreset,
    scale: Float,
    buttonFocusRequester: FocusRequester,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(themePreset.cornerRadiusDp.dp)
    var btnFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(themePreset)
            .background(themePreset.cardFillColor)
            .border(1.5.dp, themePreset.cardBorderColor, shape)
            .padding((30f * scale).dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = title,
                    color = themePreset.textColor,
                    fontSize = (36f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height((6f * scale).dp))
                Text(
                    text = subtitle,
                    color = themePreset.textColor.copy(alpha = 0.78f),
                    fontSize = (18f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .width((152f * scale).dp)
                    .height((42f * scale).dp)
                    .clip(pillShape)
                    .background(themePreset.accentColor)
                    .then(
                        if (btnFocused) {
                            Modifier.border(4.dp, themePreset.textColor, pillShape)
                        } else {
                            Modifier
                        }
                    )
                    .focusRequester(buttonFocusRequester)
                    .onFocusChanged { btnFocused = it.isFocused }
                    .clickable(onClick = onAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = buttonLabel,
                    color = themePreset.onAccentColor,
                    fontSize = (15f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MockupAppCard(
    app: AppInfo,
    width: Dp,
    height: Dp,
    themePreset: ThemePreset,
    scale: Float,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(themePreset.cornerRadiusDp.dp)

    val iconKey = "i_${app.packageName}"
    var iconBitmap by remember(app.packageName) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached(iconKey))
    }
    LaunchedEffect(app.packageName) {
        if (iconBitmap == null && app.icon != null) {
            iconBitmap = AppIconCache.getOrLoad(iconKey, app.icon, 96, 96)
        }
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(elevation = if (isFocused) 12.dp else 8.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(themePreset)
            .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
            .border(
                width = if (isFocused) 4.dp else 1.5.dp,
                color = if (isFocused) themePreset.textColor else themePreset.cardBorderColor,
                shape = shape,
            )
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Menu) {
                    onLongClick()
                    true
                } else {
                    false
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = (10f * scale).dp),
        contentAlignment = Alignment.Center,
    ) {
        val textColor = if (isFocused) themePreset.onAccentColor else themePreset.textColor
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
        ) {
            iconBitmap?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size((26f * scale).dp)
                        .clip(RoundedCornerShape((6f * scale).dp)),
                )
            }
            Text(
                text = app.label,
                color = textColor,
                fontSize = (14f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MockupWatchCard(
    program: TvProgramItem,
    width: Dp,
    height: Dp,
    themePreset: ThemePreset,
    scale: Float,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(themePreset.cornerRadiusDp.dp)

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .shadow(elevation = if (isFocused) 12.dp else 8.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(themePreset)
            .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
            .border(
                width = if (isFocused) 4.dp else 1.5.dp,
                color = if (isFocused) themePreset.textColor else themePreset.cardBorderColor,
                shape = shape,
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.BottomStart,
    ) {
        if (!program.posterUri.isNullOrBlank()) {
            AsyncImage(
                model = program.posterUri,
                contentDescription = program.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            text = program.title,
            color = if (isFocused) themePreset.onAccentColor else themePreset.textColor,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding((12f * scale).dp),
        )
    }
}

@Composable
private fun QuickSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    themePreset: ThemePreset,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(themePreset.cornerRadiusDp.dp)
    val fg = if (isFocused) themePreset.onAccentColor else themePreset.textColor

    Row(
        modifier = modifier
            .height((76f * scale).dp)
            .shadow(elevation = if (isFocused) 12.dp else 8.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(themePreset)
            .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
            .border(
                width = if (isFocused) 4.dp else 1.5.dp,
                color = if (isFocused) themePreset.textColor else themePreset.cardBorderColor,
                shape = shape,
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = (18f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size((24f * scale).dp))
        Column {
            Text(text = title, color = fg, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                color = fg.copy(alpha = 0.75f),
                fontSize = (11f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
