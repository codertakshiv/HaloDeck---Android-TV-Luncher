package com.auratv.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.AppIconCache
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.MediaPlaybackState
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.TvProgramItem
import com.auratv.launcher.data.WeatherInfo
import com.auratv.launcher.ui.AppsUiState
import com.auratv.launcher.ui.ThemePrefsUiState
import com.auratv.launcher.ui.components.BentoWidgetsRow
import com.auratv.launcher.ui.components.preBlurredBackdrop
import com.auratv.launcher.ui.components.rememberPreBlurredBackdrop

@Composable
fun HomeScreen(
    appsState: AppsUiState,
    themePrefsState: ThemePrefsUiState,
    mediaState: MediaPlaybackState,
    weatherState: WeatherInfo,
    systemStatus: SystemStatus,
    getLastFocusedPackage: () -> String?,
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
    val theme = themePrefsState.activeTheme
    val prefs = themePrefsState.preferences
    val rootView = LocalView.current
    val rootW = rootView.width.toFloat().coerceAtLeast(1f)
    val rootH = rootView.height.toFloat().coerceAtLeast(1f)
    val blurredBackdrop = rememberPreBlurredBackdrop(theme, prefs)

    val homeApps = remember(appsState.pinnedApps, appsState.visibleApps) {
        if (appsState.pinnedApps.isNotEmpty()) appsState.pinnedApps else appsState.visibleApps
    }

    val hasRealWatchNext = !appsState.isUsingDemoChannels && appsState.watchNextItems.isNotEmpty()
    val recentFallbackApps = remember(appsState.recentApps, homeApps, appsState.visibleApps) {
        (appsState.recentApps + homeApps + appsState.visibleApps).distinctBy { it.packageName }.take(8)
    }

    val hasActiveMedia = mediaState.hasActiveSession && mediaState.title.isNotBlank() && mediaState.title != "No media playing"
    val lastUsedApp = remember(appsState.recentApps, homeApps) {
        appsState.recentApps.firstOrNull()
            ?: getLastFocusedPackage()?.let { pkg -> homeApps.firstOrNull { it.packageName == pkg } }
            ?: homeApps.firstOrNull()
    }

    val focusRequesters = remember(homeApps) {
        homeApps.associate { it.packageName to FocusRequester() }
    }
    val featuredBtnFocus = remember { FocusRequester() }

    LaunchedEffect(focusRestoreTrigger) {
        if (focusRestoreTrigger <= 0) return@LaunchedEffect
        val pkg = getLastFocusedPackage()?.takeIf { focusRequesters.containsKey(it) }
            ?: homeApps.firstOrNull()?.packageName
        val req = pkg?.let { focusRequesters[it] } ?: featuredBtnFocus
        runCatching { req.requestFocus() }
    }

    val sideMargin = (48f * s).dp
    val cardGap = (16f * s).dp
    val useBannerMode = prefs.appCardStyle == AppCardStyle.ORIGINAL_BANNERS
    val hasEnabledWidgets = prefs.showWidgets && prefs.widgetConfigs.any { it.enabled }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = (10f * s).dp, bottom = (40f * s).dp),
    ) {
        // Featured card: media artwork or app banner on the right, title & button on the left
        item(key = "featured_card") {
            val featuredTitle = when {
                hasActiveMedia -> mediaState.title
                lastUsedApp != null -> lastUsedApp.label
                else -> "HaloDeck"
            }
            val featuredSubtitle = when {
                hasActiveMedia -> listOfNotNull(
                    mediaState.artist.takeIf { it.isNotBlank() },
                    mediaState.album.takeIf { it.isNotBlank() },
                ).joinToString(" \u00B7 ").ifBlank { if (mediaState.isPlaying) "Now Playing" else "Paused" }
                lastUsedApp != null -> "Recently used app"
                else -> "Simple. Smart. Seamless."
            }
            val actionLabel = if (hasActiveMedia) "Watch now" else "Open"

            val featuredMediaBmp = remember(hasActiveMedia, mediaState.artwork) {
                if (hasActiveMedia) mediaState.artwork else null
            }

            FeaturedGlassCard(
                title = featuredTitle,
                subtitle = featuredSubtitle,
                buttonLabel = actionLabel,
                mediaBitmap = featuredMediaBmp,
                fallbackApp = if (!hasActiveMedia) lastUsedApp else null,
                themePreset = theme,
                blurredBackdrop = blurredBackdrop,
                rootWidthPx = rootW,
                rootHeightPx = rootH,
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
                    .height((204f * s).dp),
            )
        }

        item(key = "your_apps_label") {
            Text(
                text = "Your apps",
                color = theme.textColor,
                fontSize = (20f * s).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = sideMargin, top = (18f * s).dp, bottom = (6f * s).dp),
            )
        }

        // App row: full 16:9 banner (or centered icon+name); name appears under focused card only in reserved space
        item(key = "apps_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin, vertical = (8f * s).dp),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(homeApps, key = { "home_app_${it.packageName}" }) { app ->
                    MockupAppCard(
                        app = app,
                        width = (133f * s).dp,
                        height = (75f * s).dp,
                        useBannerMode = useBannerMode,
                        reserveLabelBelow = true,
                        themePreset = theme,
                        blurredBackdrop = blurredBackdrop,
                        rootWidthPx = rootW,
                        rootHeightPx = rootH,
                        scale = s,
                        onFocused = { onAppFocused(app.packageName) },
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onOpenAppMenu(app) },
                        modifier = focusRequesters[app.packageName]?.let { Modifier.focusRequester(it) } ?: Modifier,
                    )
                }
            }
        }

        item(key = "bottom_row_label") {
            Text(
                text = if (hasRealWatchNext) "Continue watching" else "Recent",
                color = theme.textColor,
                fontSize = (20f * s).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = sideMargin, top = (10f * s).dp, bottom = (6f * s).dp),
            )
        }

        item(key = "bottom_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin, vertical = (8f * s).dp),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (hasRealWatchNext) {
                    items(appsState.watchNextItems, key = { "wn_${it.id}" }) { program ->
                        MockupWatchCard(
                            program = program,
                            width = (207f * s).dp,
                            height = (117f * s).dp,
                            themePreset = theme,
                            blurredBackdrop = blurredBackdrop,
                            rootWidthPx = rootW,
                            rootHeightPx = rootH,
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
                            useBannerMode = useBannerMode,
                            reserveLabelBelow = true,
                            themePreset = theme,
                            blurredBackdrop = blurredBackdrop,
                            rootWidthPx = rootW,
                            rootHeightPx = rootH,
                            scale = s,
                            onFocused = { onAppFocused(app.packageName) },
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onOpenAppMenu(app) },
                        )
                    }
                }
            }
        }

        if (hasEnabledWidgets) {
            item(key = "widgets_section") {
                Spacer(modifier = Modifier.height((22f * s).dp))
                Text(
                    text = "Weather & Widgets",
                    color = theme.textColor,
                    fontSize = (20f * s).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = sideMargin, bottom = (12f * s).dp),
                )
                BentoWidgetsRow(
                    weather = weatherState,
                    media = mediaState,
                    systemStatus = systemStatus,
                    preferences = prefs,
                    themePreset = theme,
                    isBrightWallpaper = themePrefsState.isBrightWallpaper,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    onOpenMediaAccess = onOpenMediaAccess,
                    modifier = Modifier.padding(horizontal = sideMargin),
                )
            }
        }

        item(key = "halo_connect_section") {
            Spacer(modifier = Modifier.height((24f * s).dp))
            Text(
                text = "Halo Connect & Tools",
                color = theme.textColor,
                fontSize = (20f * s).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = sideMargin, bottom = (12f * s).dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sideMargin, vertical = (6f * s).dp),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
            ) {
                QuickSectionCard(
                    title = "Halo Connect",
                    subtitle = "Pair smartphone remote",
                    icon = Icons.Rounded.QrCode2,
                    themePreset = theme,
                    blurredBackdrop = blurredBackdrop,
                    rootWidthPx = rootW,
                    rootHeightPx = rootH,
                    scale = s,
                    onClick = onOpenHaloConnect,
                    modifier = Modifier.weight(1f),
                )
                QuickSectionCard(
                    title = "Control Center",
                    subtitle = "Volume, sleep timer & speed test",
                    icon = Icons.Rounded.Tune,
                    themePreset = theme,
                    blurredBackdrop = blurredBackdrop,
                    rootWidthPx = rootW,
                    rootHeightPx = rootH,
                    scale = s,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.weight(1f),
                )
                QuickSectionCard(
                    title = "Widgets",
                    subtitle = "Manage weather & dashboard",
                    icon = Icons.Rounded.Widgets,
                    themePreset = theme,
                    blurredBackdrop = blurredBackdrop,
                    rootWidthPx = rootW,
                    rootHeightPx = rootH,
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
    mediaBitmap: ImageBitmap?,
    fallbackApp: AppInfo?,
    themePreset: ThemePreset,
    blurredBackdrop: ImageBitmap?,
    rootWidthPx: Float,
    rootHeightPx: Float,
    scale: Float,
    buttonFocusRequester: FocusRequester,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape((themePreset.panelRadiusDp * scale).dp)
    var btnFocused by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val artW = with(density) { (280f * scale).dp.roundToPx() }.coerceAtLeast(1)
    val artH = with(density) { (156f * scale).dp.roundToPx() }.coerceAtLeast(1)
    var appBannerBmp by remember(fallbackApp?.packageName) {
        mutableStateOf<ImageBitmap?>(fallbackApp?.let { AppIconCache.getCached("feat_b_${it.packageName}") })
    }
    LaunchedEffect(fallbackApp?.packageName) {
        if (fallbackApp != null && appBannerBmp == null) {
            val d = fallbackApp.banner ?: fallbackApp.icon
            appBannerBmp = AppIconCache.getOrLoad("feat_b_${fallbackApp.packageName}", d, artW, artH)
        }
    }

    val rightArtwork = mediaBitmap ?: appBannerBmp

    Box(
        modifier = modifier
            .clip(shape)
            .preBlurredBackdrop(blurredBackdrop, rootWidthPx, rootHeightPx)
            .background(themePreset.cardFillColor)
            .border((1.5f * scale).dp, themePreset.cardBorderColor, shape)
            .padding((24f * scale).dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((24f * scale).dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = title,
                        color = themePreset.textColor,
                        fontSize = (32f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height((6f * scale).dp))
                    Text(
                        text = subtitle,
                        color = themePreset.textMutedColor,
                        fontSize = (16f * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val pillShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val sc = if (btnFocused) 1.06f else 1f
                            scaleX = sc
                            scaleY = sc
                        }
                        .then(if (btnFocused) Modifier.shadow((10f * scale).dp, pillShape, clip = false) else Modifier)
                        .width((152f * scale).dp)
                        .height((44f * scale).dp)
                        .clip(pillShape)
                        .background(themePreset.accentColor)
                        .focusRequester(buttonFocusRequester)
                        .onFocusChanged { btnFocused = it.isFocused }
                        .clickable(onClick = onAction),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = buttonLabel,
                        color = themePreset.onAccentColor,
                        fontSize = (16f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (rightArtwork != null) {
                val artShape = RoundedCornerShape((themePreset.cornerRadiusDp * scale).dp)
                Image(
                    bitmap = rightArtwork,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width((272f * scale).dp)
                        .fillMaxHeight()
                        .clip(artShape)
                        .border((1.dp), themePreset.cardBorderColor, artShape),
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
    useBannerMode: Boolean,
    reserveLabelBelow: Boolean,
    themePreset: ThemePreset,
    blurredBackdrop: ImageBitmap?,
    rootWidthPx: Float,
    rootHeightPx: Float,
    scale: Float,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape((themePreset.cornerRadiusDp * scale).dp)

    val density = LocalDensity.current
    val bannerW = with(density) { width.roundToPx() }.coerceAtLeast(1)
    val bannerH = with(density) { height.roundToPx() }.coerceAtLeast(1)
    val iconPx = with(density) { (36f * scale).dp.roundToPx() }.coerceAtLeast(1)

    val bannerKey = "b_${app.packageName}_${bannerW}x${bannerH}"
    val iconKey = "i_${app.packageName}_${iconPx}"

    var bannerBitmap by remember(bannerKey) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached(bannerKey))
    }
    var iconBitmap by remember(iconKey) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached(iconKey))
    }

    LaunchedEffect(bannerKey, useBannerMode) {
        if (useBannerMode && app.banner != null && bannerBitmap == null) {
            bannerBitmap = AppIconCache.getOrLoad(bannerKey, app.banner, bannerW, bannerH)
        }
        if (iconBitmap == null && app.icon != null) {
            iconBitmap = AppIconCache.getOrLoad(iconKey, app.icon, iconPx, iconPx)
        }
    }

    Column(
        modifier = modifier
            .width(width)
            .zIndex(if (isFocused) 2f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .graphicsLayer {
                    val sc = if (isFocused) 1.06f else 1f
                    scaleX = sc
                    scaleY = sc
                }
                .then(if (isFocused) Modifier.shadow((10f * scale).dp, shape, clip = false) else Modifier)
                .clip(shape)
                .preBlurredBackdrop(blurredBackdrop, rootWidthPx, rootHeightPx)
                .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
                .border(
                    width = ((if (isFocused) 2.5f else 1.5f) * scale).dp,
                    color = if (isFocused) themePreset.accentColor else themePreset.cardBorderColor,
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
                ),
            contentAlignment = Alignment.Center,
        ) {
            val bBmp = if (useBannerMode) bannerBitmap else null
            if (bBmp != null) {
                Image(
                    bitmap = bBmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val textColor = if (isFocused) themePreset.onAccentColor else themePreset.textColor
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = (8f * scale).dp),
                ) {
                    iconBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size((36f * scale).dp)
                                .clip(RoundedCornerShape((8f * scale).dp)),
                        )
                        Spacer(modifier = Modifier.height((4f * scale).dp))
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

        if (reserveLabelBelow) {
            Box(
                modifier = Modifier
                    .height((22f * scale).dp)
                    .padding(top = (4f * scale).dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isFocused) {
                    Text(
                        text = app.label,
                        color = themePreset.textColor,
                        fontSize = (14f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MockupWatchCard(
    program: TvProgramItem,
    width: Dp,
    height: Dp,
    themePreset: ThemePreset,
    blurredBackdrop: ImageBitmap?,
    rootWidthPx: Float,
    rootHeightPx: Float,
    scale: Float,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape((themePreset.cornerRadiusDp * scale).dp)

    Column(
        modifier = Modifier
            .width(width)
            .zIndex(if (isFocused) 2f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .graphicsLayer {
                    val sc = if (isFocused) 1.06f else 1f
                    scaleX = sc
                    scaleY = sc
                }
                .then(if (isFocused) Modifier.shadow((10f * scale).dp, shape, clip = false) else Modifier)
                .clip(shape)
                .preBlurredBackdrop(blurredBackdrop, rootWidthPx, rootHeightPx)
                .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
                .border(
                    width = ((if (isFocused) 2.5f else 1.5f) * scale).dp,
                    color = if (isFocused) themePreset.accentColor else themePreset.cardBorderColor,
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
        }

        Box(
            modifier = Modifier
                .height((22f * scale).dp)
                .padding(top = (4f * scale).dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isFocused) {
                Text(
                    text = program.title,
                    color = themePreset.textColor,
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    themePreset: ThemePreset,
    blurredBackdrop: ImageBitmap?,
    rootWidthPx: Float,
    rootHeightPx: Float,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape((themePreset.cornerRadiusDp * scale).dp)
    val fg = if (isFocused) themePreset.onAccentColor else themePreset.textColor

    Row(
        modifier = modifier
            .height((76f * scale).dp)
            .graphicsLayer {
                val sc = if (isFocused) 1.06f else 1f
                scaleX = sc
                scaleY = sc
            }
            .then(if (isFocused) Modifier.shadow((10f * scale).dp, shape, clip = false) else Modifier)
            .clip(shape)
            .preBlurredBackdrop(blurredBackdrop, rootWidthPx, rootHeightPx)
            .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
            .border(
                width = (1.5f * scale).dp,
                color = if (isFocused) themePreset.accentColor else themePreset.cardBorderColor,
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
            Text(text = title, color = fg, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                color = if (isFocused) fg.copy(alpha = 0.80f) else themePreset.textMutedColor,
                fontSize = (14f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
