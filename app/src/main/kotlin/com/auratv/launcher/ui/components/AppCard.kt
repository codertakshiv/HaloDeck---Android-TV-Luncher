package com.auratv.launcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.AppIconCache
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.NavigationPerformanceMode
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.TvProgramItem

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppCard(
    app: AppInfo,
    isPinned: Boolean,
    themePreset: ThemePreset,
    preferences: LauncherPreferences = LauncherPreferences(),
    isBrightWallpaper: Boolean = true,
    onFocused: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    val bannerKey = "b_${app.packageName}"
    val iconKey = "i_${app.packageName}"

    var bannerBitmap by remember(app.packageName) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached(bannerKey))
    }
    var iconBitmap by remember(app.packageName) {
        mutableStateOf<ImageBitmap?>(AppIconCache.getCached(iconKey))
    }

    val useBannerMode = preferences.appCardStyle == AppCardStyle.ORIGINAL_BANNERS

    LaunchedEffect(app.packageName, useBannerMode) {
        if (useBannerMode && app.banner != null && bannerBitmap == null) {
            bannerBitmap = AppIconCache.getOrLoad(bannerKey, app.banner, 320, 180)
        }
        if (iconBitmap == null && app.icon != null) {
            iconBitmap = AppIconCache.getOrLoad(iconKey, app.icon, 112, 112)
        }
    }

    val navMode = preferences.navigationPerformanceMode
    val targetScale = if (isFocused) navMode.focusScale else 1.0f
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = navMode.focusDurationMs, easing = FastOutSlowInEasing),
        label = "card_scale",
    )

    val shape = RoundedCornerShape(themePreset.cornerRadiusDp.dp)

    val borderStroke = if (isFocused) {
        BorderStroke(4.dp, themePreset.textColor)
    } else {
        BorderStroke(1.5.dp, themePreset.cardBorderColor)
    }

    val shadowMod = if (isFocused) {
        Modifier.shadow(elevation = 10.dp, shape = shape, clip = false)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 1f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .graphicsLayer {
                    scaleX = animScale
                    scaleY = animScale
                }
                .then(shadowMod)
                .clip(shape)
                .preBlurredBackdrop(themePreset, preferences)
                .background(if (isFocused) themePreset.accentColor else themePreset.cardFillColor)
                .border(borderStroke, shape)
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
        ) {
            val bBmp = if (useBannerMode) bannerBitmap else null
            val iBmp = iconBitmap
            if (bBmp != null) {
                Image(
                    bitmap = bBmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (iBmp != null) {
                        Image(
                            bitmap = iBmp,
                            contentDescription = app.label,
                            modifier = Modifier.size(54.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = app.label,
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }

            if (isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Pinned",
                        tint = themePreset.accentColor,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        if (preferences.showAppLabels) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = app.label,
                color = themePreset.textColor.copy(alpha = if (isFocused) 1f else 0.88f),
                style = TextStyle(
                    fontSize = (12f * preferences.fontScale).sp,
                    fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    shadow = if (themePreset.isLight) null else Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ProgramCard(
    program: TvProgramItem,
    themePreset: ThemePreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.width(248.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .onFocusChanged { isFocused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = themePreset.cardSurfaceColor.copy(alpha = 0.25f),
                focusedContainerColor = themePreset.cardSurfaceColor.copy(alpha = 0.35f),
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(16.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, themePreset.focusBorderColor),
                    shape = RoundedCornerShape(16.dp),
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!program.posterUri.isNullOrBlank()) {
                    AsyncImage(
                        model = program.posterUri,
                        contentDescription = program.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        themePreset.cardSurfaceColor.copy(alpha = 0.4f),
                                        themePreset.accentColor.copy(alpha = 0.22f),
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = program.title,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.88f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
