package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.TvProgramItem

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppCard(
    app: AppInfo,
    isPinned: Boolean,
    themePreset: ThemePreset,
    preferences: LauncherPreferences = LauncherPreferences(),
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

    val shape = RoundedCornerShape(preferences.cornerRadiusDp.dp)
    val tint = Color(preferences.glassTintHex)
    val baseAlpha = preferences.cardTransparency.coerceIn(0.08f, 0.85f)
    val focusedAlpha = (baseAlpha + 0.08f).coerceAtMost(0.92f)
    val labelColor = if (themePreset.isLight) Color(0xFF0F172A) else Color.White

    val focusShadow = if (isFocused && !preferences.performanceMode && preferences.focusGlowIntensity > 0.05f) {
        Modifier.shadow(
            elevation = (preferences.focusGlowIntensity * 12f).dp,
            shape = shape,
            ambientColor = themePreset.focusBorderColor,
            spotColor = themePreset.focusBorderColor,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .then(focusShadow)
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
                },
            shape = ClickableSurfaceDefaults.shape(shape = shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = tint.copy(alpha = baseAlpha),
                focusedContainerColor = tint.copy(alpha = focusedAlpha),
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(
                        width = preferences.borderThicknessDp.dp,
                        color = Color.White.copy(alpha = preferences.borderOpacity.coerceIn(0.06f, 0.45f)),
                    ),
                    shape = shape,
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, themePreset.focusBorderColor),
                    shape = shape,
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                                tint = labelColor.copy(alpha = 0.78f),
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
        }

        if (preferences.showAppLabels) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = app.label,
                color = if (isFocused) labelColor else labelColor.copy(alpha = 0.85f),
                fontSize = (12f * preferences.fontScale).sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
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
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = themePreset.cardSurfaceColor,
                focusedContainerColor = themePreset.cardSurfaceColor,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    shape = RoundedCornerShape(14.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.5.dp, themePreset.focusBorderColor),
                    shape = RoundedCornerShape(14.dp),
                ),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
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
                                        themePreset.cardSurfaceColor,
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

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = program.channelName,
                        color = themePreset.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (program.progressPercent > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.White.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(program.progressPercent)
                                .height(4.dp)
                                .background(themePreset.accentColor),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = program.title,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.86f),
            fontSize = 14.sp,
            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (!program.subtitle.isNullOrBlank()) {
            Text(
                text = program.subtitle,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
