package com.auratv.launcher.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.DashboardWidgetType
import com.auratv.launcher.data.GeoLocationResult
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherUiState

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun WidgetManagerScreen(
    uiState: LauncherUiState,
    onToggleDashboardWidgets: () -> Unit,
    onToggleWidgetEnabled: (DashboardWidgetType) -> Unit,
    onCycleWidgetSize: (DashboardWidgetType) -> Unit,
    onMoveWidget: (DashboardWidgetType, Int) -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectCity: (GeoLocationResult) -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = uiState.activeTheme
    val themePreset = theme
    val prefs = uiState.preferences
    var cityQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Widget Manager",
                        color = themePreset.textColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Enable, resize, and reorder dashboard widgets. Disable all to expand the app grid.",
                        color = themePreset.textMutedColor,
                        fontSize = 13.sp,
                    )
                }

                WidgetPillButton(
                    label = if (prefs.showWidgets) "Dashboard Widgets: ON" else "Dashboard Widgets: OFF",
                    themePreset = theme,
                    highlighted = prefs.showWidgets,
                    onClick = onToggleDashboardWidgets,
                )
            }
        }

        // Weather Location & Refresh Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(themePreset.cardFillColor)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Weather Location: ${prefs.weatherLocationName}",
                            color = themePreset.textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    WidgetPillButton(
                        label = "Refresh Weather",
                        icon = Icons.Rounded.Refresh,
                        themePreset = theme,
                        onClick = onRefreshWeather,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        if (cityQuery.isEmpty()) {
                            Text(
                                text = "Type city name (e.g. Mumbai, London, Tokyo)...",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = cityQuery,
                            onValueChange = { cityQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = themePreset.textColor, fontSize = 14.sp),
                            cursorBrush = SolidColor(theme.accentColor),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    WidgetPillButton(
                        label = "Search City",
                        icon = Icons.Rounded.Search,
                        themePreset = theme,
                        onClick = { onSearchCity(cityQuery) },
                    )
                }

                if (uiState.citySearchResults.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.citySearchResults.take(4).forEach { city ->
                            WidgetPillButton(
                                label = "${city.name}, ${city.country}",
                                themePreset = theme,
                                onClick = {
                                    onSelectCity(city)
                                    cityQuery = ""
                                },
                            )
                        }
                    }
                }
            }
        }

        // Widget List
        items(prefs.widgetConfigs, key = { it.type.name }) { config ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(themePreset.cardFillColor)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (config.enabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (config.enabled) theme.accentColor else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = config.type.displayName,
                            color = themePreset.textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (config.enabled) "Visible • Size: ${config.size.label}" else "Hidden",
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 12.sp,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WidgetPillButton(
                        label = if (config.enabled) "Disable" else "Enable",
                        themePreset = theme,
                        highlighted = config.enabled,
                        onClick = { onToggleWidgetEnabled(config.type) },
                    )
                    WidgetPillButton(
                        label = config.size.label,
                        icon = Icons.Rounded.AspectRatio,
                        themePreset = theme,
                        onClick = { onCycleWidgetSize(config.type) },
                    )
                    WidgetIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        themePreset = theme,
                        onClick = { onMoveWidget(config.type, -1) },
                    )
                    WidgetIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        themePreset = theme,
                        onClick = { onMoveWidget(config.type, 1) },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WidgetPillButton(
    label: String,
    themePreset: ThemePreset,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (highlighted) themePreset.accentColor else themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = if (highlighted) themePreset.onAccentColor else themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.5.dp, themePreset.cardBorderColor), shape = RoundedCornerShape(10.dp)),
            focusedBorder = Border(BorderStroke(4.dp, themePreset.textColor), shape = RoundedCornerShape(10.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WidgetIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(4.dp, themePreset.textColor), shape = CircleShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
    ) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}
