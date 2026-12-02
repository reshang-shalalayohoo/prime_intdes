package com.wharzc.prime.admin

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.wharzc.prime.R
import com.wharzc.prime.farmer.AnalysisInterval
import com.wharzc.prime.farmer.SensorTrendParam
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AdminAlertItem
import com.wharzc.prime.viewmodel.AdminHardwareDevice
import com.wharzc.prime.viewmodel.ConnectivityStatus
import com.wharzc.prime.viewmodel.HourlyAverage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AdminNavTab(val index: Int, val label: String, val icon: ImageVector) {
    DASHBOARD(0, "Dashboard", Icons.Filled.Dashboard),
    MAP(1, "Map", Icons.Filled.Map),
    MONITORING(2, "Monitoring", Icons.Filled.Sensors),
    MAINTENANCE(3, "Maintenance", Icons.Filled.Build),
    PROFILE(4, "Profile", Icons.Filled.AccountCircle)
}

@Composable
fun AdminTopHeader(
    unreadAlertsCount: Int,
    onOpenNotifications: () -> Unit
) {
    Surface(
        color = PrimeGreenDark,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = PrimeWhite,
                    shadowElevation = 2.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.prime_logo),
                        contentDescription = "PRIME Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(9.dp))

                Column {
                    Text(
                        text = "PRIME Admin Portal",
                        color = PrimeWhite,
                        fontFamily = CenturyGothicFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Centralized IoT Monitoring",
                        color = PrimeGreenPale.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Notification Bell with unread badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PrimeWhite.copy(alpha = 0.14f))
                        .clickable { onOpenNotifications() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Admin Notifications",
                        tint = PrimeWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    if (unreadAlertsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(PrimeHighRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadAlertsCount > 9) "9+" else unreadAlertsCount.toString(),
                                color = PrimeWhite,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

            }
        }
    }
}

@Composable
fun AdminBottomNavBar(
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit
) {
    Surface(
        color = PrimeGreenDark,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 7.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdminNavTab.values().forEach { tab ->
                val isSelected = selectedTabIndex == tab.index
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) PrimeGreenPale else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "adminNavPill"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) PrimeGreenDark else PrimeWhite.copy(alpha = 0.72f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "adminNavTint"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab.index) }
                        .padding(vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillColor)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = if (isSelected) PrimeGreenPale else PrimeWhite.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AdminNotificationCenterModal(
    alerts: List<AdminAlertItem>,
    readIds: Set<String>,
    onMarkAllRead: () -> Unit,
    onMarkRead: (String) -> Unit = {},
    onInspectNodeMonitoring: (String) -> Unit,
    onInspectDevice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val panelWidth = (LocalConfiguration.current.screenWidthDp - 24).coerceAtMost(340).dp
    val popupOffset = with(LocalDensity.current) { 68.dp.roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = androidx.compose.ui.unit.IntOffset(0, popupOffset),
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .padding(end = 12.dp)
                .width(panelWidth),
            shape = RoundedCornerShape(16.dp),
            color = PrimeCardWhite.copy(alpha = 0.94f),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimeWhite.copy(alpha = 0.65f)),
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = PrimeGreenDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Notifications", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    if (alerts.isNotEmpty()) {
                        TextButton(onClick = onMarkAllRead, contentPadding = PaddingValues(horizontal = 4.dp)) {
                            Text("Mark all read", color = PrimeGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                if (alerts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No notifications available.",
                            color = PrimeTextMedium,
                            fontSize = 12.5.sp
                        )
                    }
                } else {
                    alerts.forEach { alert ->
                        val isRead = alert.id in readIds
                        val badgeColor = when (alert.severity) {
                            "CRITICAL" -> PrimeHighRed
                            "WARNING" -> PrimeGoldDark
                            else -> PrimeGreen
                        }
                        Surface(
                            color = if (isRead) PrimeBgScreen else badgeColor.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMarkRead(alert.id)
                                    onDismiss()
                                    onInspectNodeMonitoring(alert.nodeId)
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = alert.title,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = alert.category,
                                            color = badgeColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = alert.message,
                                    color = PrimeTextDark,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Node: ${alert.nodeId} • Farmer: ${alert.farmerName ?: "Unassigned"} • ${alert.timestamp}",
                                    color = PrimeTextLight,
                                    fontSize = 9.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Open Monitoring ›",
                                        color = PrimeGreenDark,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            onMarkRead(alert.id)
                                            onDismiss()
                                            onInspectNodeMonitoring(alert.nodeId)
                                        }
                                    )
                                    Text(
                                        text = "Device Details ›",
                                        color = PrimeGreen,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            onMarkRead(alert.id)
                                            onDismiss()
                                            onInspectDevice(alert.nodeId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun AdminTrendAnalysisCard(
    dailyLogs: List<HourlyAverage>,
    rangeLogs: List<HourlyAverage>,
    nodeLabel: String,
    selectedDateStr: String,
    selectedInterval: AnalysisInterval,
    onSelectInterval: (AnalysisInterval) -> Unit,
    selectedParam: SensorTrendParam,
    onSelectParam: (SensorTrendParam) -> Unit,
    modifier: Modifier = Modifier,
    recordsAreAggregated: Boolean = false,
    loading: Boolean = false,
    loadError: String? = null
) {
    fun extractValue(log: HourlyAverage, param: SensorTrendParam): Float {
        return when (param) {
            SensorTrendParam.NITROGEN -> log.avgN
            SensorTrendParam.PHOSPHORUS -> log.avgP
            SensorTrendParam.POTASSIUM -> log.avgK
            SensorTrendParam.WATER_TEMP -> log.avgTemp
            SensorTrendParam.TURBIDITY -> log.avgTurbidity
            SensorTrendParam.PH_LEVEL -> log.avgPh
            SensorTrendParam.WATER_LEVEL -> log.avgWaterLvl
        }
    }

    val dataPoints: List<Pair<String, Float>> = remember(
        dailyLogs,
        rangeLogs,
        selectedInterval,
        selectedParam,
        recordsAreAggregated
    ) {
        when (selectedInterval) {
            AnalysisInterval.HOURLY -> {
                dailyLogs.filter { !it.isOffline }.map { log ->
                    val lbl = log.time.ifBlank { log.timeframe }
                    lbl to extractValue(log, selectedParam)
                }
            }
            else -> if (recordsAreAggregated) {
                rangeLogs.filter { !it.isOffline }.map { log ->
                    val label = log.time.ifBlank { log.timeframe.ifBlank { log.date } }
                    label to extractValue(log, selectedParam)
                }
            } else when (selectedInterval) {
            AnalysisInterval.DAILY -> {
                val grouped = rangeLogs.filter { !it.isOffline && it.date.isNotBlank() }.groupBy { it.date }
                val dateFmt = SimpleDateFormat("MM/dd/yyyy", Locale.US)
                grouped.entries
                    .sortedBy { entry -> try { dateFmt.parse(entry.key)?.time ?: 0L } catch (_: Exception) { 0L } }
                    .takeLast(14)
                    .map { entry ->
                        val avg = entry.value.map { extractValue(it, selectedParam) }.average().toFloat()
                        val shortDate = entry.key.take(5)
                        shortDate to avg
                    }
            }
            AnalysisInterval.WEEKLY -> {
                val dateFmt = SimpleDateFormat("MM/dd/yyyy", Locale.US)
                val cal = Calendar.getInstance(Locale.US)
                val grouped = rangeLogs.filter { !it.isOffline && it.date.isNotBlank() }.groupBy { log ->
                    try {
                        val parsed = dateFmt.parse(log.date)
                        if (parsed != null) {
                            cal.time = parsed
                            "W${cal.get(Calendar.WEEK_OF_YEAR)}"
                        } else log.date
                    } catch (_: Exception) {
                        log.date
                    }
                }
                grouped.entries.map { entry ->
                    val avg = entry.value.map { extractValue(it, selectedParam) }.average().toFloat()
                    entry.key to avg
                }
            }
            AnalysisInterval.HOURLY -> emptyList()
            }
        }
    }.filter { it.second > 0f }

    val values = dataPoints.map { it.second }
    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 0f
    val avgVal = if (values.isNotEmpty()) values.average().toFloat() else 0f

    fun formatVal(v: Float): String {
        return if (selectedParam in listOf(SensorTrendParam.WATER_TEMP, SensorTrendParam.PH_LEVEL, SensorTrendParam.WATER_LEVEL)) {
            String.format(Locale.US, "%.1f", v)
        } else {
            v.toInt().toString()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = PrimeGreenPale,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = PrimeGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Trend & Analysis",
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            fontFamily = CenturyGothicFontFamily
                        )
                        Text(
                            text = "$nodeLabel • $selectedDateStr",
                            color = PrimeTextLight,
                            fontSize = 10.sp
                        )
                    }
                }

                // Segmented Interval Selector
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PrimeGreenPale.copy(alpha = 0.5f)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        AnalysisInterval.values().forEach { interval ->
                            val isSelected = selectedInterval == interval
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) PrimeGreenDark else Color.Transparent,
                                modifier = Modifier
                                    .clickable { onSelectInterval(interval) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = interval.label,
                                    color = if (isSelected) PrimeWhite else PrimeGreenDark,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SensorTrendParam.values().forEach { param ->
                    val isSelected = selectedParam == param
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) PrimeGreenDark else PrimeGreenPale,
                        modifier = Modifier.clickable { onSelectParam(param) }
                    ) {
                        Text(
                            text = param.displayName,
                            color = if (isSelected) PrimeWhite else PrimeGreenDark,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (loadError != null || loading || dataPoints.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimeGreenPale.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = PrimeTextLight,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                loadError != null -> loadError
                                loading -> "Loading monitoring records..."
                                else -> "No monitoring data available for the selected period."
                            },
                            color = PrimeTextMedium,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("Min", color = PrimeTextLight, fontSize = 10.sp)
                        Text("${formatVal(minVal)} ${selectedParam.unit}", color = PrimeTextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Average", color = PrimeGreenDark, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${formatVal(avgVal)} ${selectedParam.unit}",
                            color = PrimeGreenDark,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CenturyGothicFontFamily
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Max", color = PrimeTextLight, fontSize = 10.sp)
                        Text("${formatVal(maxVal)} ${selectedParam.unit}", color = PrimeTextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimeGreenPale.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val bottomY = height - 16.dp.toPx()
                        val topY = 10.dp.toPx()
                        val chartHeight = bottomY - topY

                        if (values.size == 1) {
                            val cx = width / 2f
                            val cy = (topY + bottomY) / 2f
                            drawCircle(color = PrimeGreenDark, radius = 5.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
                        } else if (values.size > 1) {
                            val range = if (maxVal - minVal < 0.01f) 1f else (maxVal - minVal)
                            val stepX = width / (values.size - 1)

                            val points = values.mapIndexed { idx, v ->
                                val norm = (v - minVal) / range
                                val px = idx * stepX
                                val py = bottomY - (norm * chartHeight)
                                Offset(px, py)
                            }

                            val fillPath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                                lineTo(points.last().x, bottomY)
                                lineTo(points.first().x, bottomY)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(PrimeGreen.copy(alpha = 0.35f), Color.Transparent),
                                    startY = topY,
                                    endY = bottomY
                                )
                            )

                            val strokePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                            }

                            drawPath(
                                path = strokePath,
                                color = PrimeGreenDark,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            points.forEach { pt ->
                                drawCircle(color = PrimeGreenDark, radius = 4.dp.toPx(), center = pt)
                                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(dataPoints.firstOrNull()?.first ?: "", color = PrimeTextLight, fontSize = 9.5.sp)
                    if (dataPoints.size > 2) {
                        Text(dataPoints[dataPoints.size / 2].first, color = PrimeTextLight, fontSize = 9.5.sp)
                    }
                    Text(dataPoints.lastOrNull()?.first ?: "", color = PrimeTextLight, fontSize = 9.5.sp)
                }
            }
        }
    }
}

enum class AdminMapLayer(val label: String, val jsKey: String) {
    STREET("Street", "street"),
    SATELLITE("Satellite", "satellite"),
    TERRAIN("Terrain", "terrain")
}

private class AdminMapJsBridge(
    private val onOpenDevice: (String) -> Unit,
    private val onOpenFarmer: (String) -> Unit
) {
    @JavascriptInterface
    fun openDevice(nodeId: String) {
        onOpenDevice(nodeId)
    }

    @JavascriptInterface
    fun openFarmer(farmerId: String) {
        onOpenFarmer(farmerId)
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun AdminMultiDeviceLeafletMap(
    devices: List<AdminHardwareDevice>,
    focusNodeId: String? = null,
    onOpenDeviceDetails: (String) -> Unit = {},
    onOpenFarmerDetails: (String) -> Unit = {},
    showMapHeader: Boolean = true,
    showConnectivityFilters: Boolean = true,
    showUnmappedDevices: Boolean = true,
    mapHeight: androidx.compose.ui.unit.Dp = 310.dp,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<ConnectivityStatus?>(null) }
    var selectedLayer by remember { mutableStateOf(AdminMapLayer.STREET) }
    var isFullscreen by remember { mutableStateOf(false) }
    var inlineWebView by remember { mutableStateOf<WebView?>(null) }
    var fullscreenWebView by remember { mutableStateOf<WebView?>(null) }

    val filteredDevices = remember(devices, statusFilter) {
        if (statusFilter == null) devices else devices.filter { it.connectivityStatus == statusFilter }
    }
    val mappedDevices = remember(filteredDevices) {
        filteredDevices.filter { it.latitude != null && it.longitude != null }
    }
    val unmappedDevices = remember(filteredDevices) {
        filteredDevices.filter { it.latitude == null || it.longitude == null }
    }

    fun escapeJs(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")
    }

    fun buildMarkersJson(list: List<AdminHardwareDevice>): String {
        return list.joinToString(prefix = "[", postfix = "]") { dev ->
            val lat = String.format(Locale.US, "%.6f", dev.latitude ?: 0.0)
            val lng = String.format(Locale.US, "%.6f", dev.longitude ?: 0.0)
            val farmerLabel = escapeJs(dev.assignedFarmerName ?: "Unassigned")
            val farmerId = escapeJs(dev.assignedFarmerId ?: "")
            val addr = escapeJs(dev.deploymentAddress ?: "Unknown Location")
            val statusStr = dev.connectivityStatus.label
            val locType = when {
                dev.isLiveGps -> "Live Hardware GPS"
                dev.isConfiguredLocation -> "Configured Deployment Location"
                else -> "Stored Location"
            }
            """{"nodeId":"${escapeJs(dev.nodeId)}","farmerName":"$farmerLabel","farmerId":"$farmerId","address":"$addr","status":"$statusStr","locType":"$locType","lat":$lat,"lng":$lng}"""
        }
    }

    fun buildMapHtml(markersJson: String, initialFocusNodeId: String?, layer: AdminMapLayer, showZoom: Boolean): String {
        val focusArg = initialFocusNodeId?.let { "'${escapeJs(it)}'" } ?: "null"
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="utf-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=yes" />
                <title>PRIME Centralized Hardware Map</title>
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" crossorigin="" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet.markercluster@1.5.3/dist/MarkerCluster.css" crossorigin="" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet.markercluster@1.5.3/dist/MarkerCluster.Default.css" crossorigin="" />
                <style>
                    * { box-sizing: border-box; }
                    html, body { height: 100%; width: 100%; margin: 0; padding: 0; background: #E8F5E9; overflow: hidden; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
                    #map { position: absolute; top: 0; right: 0; bottom: 0; left: 0; width: 100%; height: 100%; background: #E8F5E9; }
                    .custom-popup .leaflet-popup-content-wrapper { border-radius: 12px; padding: 4px; box-shadow: 0 4px 14px rgba(0,0,0,0.22); }
                    .custom-popup .leaflet-popup-content { margin: 8px 10px; line-height: 1.38; min-width: 190px; }
                    .badge { display:inline-block; padding: 2px 7px; border-radius: 4px; font-size: 9.5px; font-weight: 800; margin-bottom: 5px; }
                    .b-online { background: #E8F5E9; color: #105522; }
                    .b-offline { background: #FFF8E1; color: #D97706; }
                    .b-unknown { background: #F1F5F9; color: #475569; }
                    .title { color: #105522; font-weight: 800; font-size: 13px; }
                    .sub { color: #252525; font-size: 11px; margin-top: 3px; }
                    .loc { color: #555; font-size: 10.5px; margin-top: 3px; }
                    .actions { margin-top: 8px; display: flex; gap: 6px; flex-wrap: wrap; }
                    .btn { background: #105522; color: #FFF; border: none; border-radius: 6px; padding: 5px 8px; font-size: 10px; font-weight: 700; cursor: pointer; }
                    .btn-sec { background: #E8F5E9; color: #105522; }
                </style>
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js" crossorigin=""></script>
                <script src="https://unpkg.com/leaflet.markercluster@1.5.3/dist/leaflet.markercluster.js" crossorigin=""></script>
            </head>
            <body>
                <div id="map" role="region" aria-label="Centralized Hardware Deployment Map"></div>
                <script>
                    var map, clusterGroup, currentLayer;
                    var tileLayers = {};
                    var currentMarkersData = $markersJson;
                    var focusNode = $focusArg;
                    var activeLayer = "${layer.jsKey}";

                    function initLayers() {
                        tileLayers = {
                            street: L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, subdomains: ['a','b','c'] }),
                            satellite: L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 }),
                            terrain: L.tileLayer('https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png', { maxNativeZoom: 17, maxZoom: 19, subdomains: ['a','b','c'] })
                        };
                    }

                    function makePinIcon(status, label) {
                        var fill = status === 'Online' ? '#176B2C' : (status === 'Offline' ? '#D97706' : '#64748B');
                        var dot = status === 'Online' ? '#FFC107' : '#FFFFFF';
                        return L.divIcon({
                            className: 'prime-pin',
                            html: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="34" height="34" alt="' + label + '"><path fill="' + fill + '" stroke="#FFF" stroke-width="1.2" d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7z"/><circle cx="12" cy="9" r="3" fill="' + dot + '"/></svg>',
                            iconSize: [34, 34],
                            iconAnchor: [17, 34],
                            popupAnchor: [0, -32]
                        });
                    }

                    function renderMarkers(data, focusId) {
                        if (!map) return;
                        if (clusterGroup) {
                            map.removeLayer(clusterGroup);
                        }
                        clusterGroup = (typeof L.markerClusterGroup === 'function')
                            ? L.markerClusterGroup({ showCoverageOnHover: false, maxClusterRadius: 45 })
                            : L.layerGroup();

                        var bounds = [];
                        var targetMarker = null;

                        data.forEach(function(item) {
                            var badgeCls = item.status === 'Online' ? 'b-online' : (item.status === 'Offline' ? 'b-offline' : 'b-unknown');
                            var mTitle = 'PRIME Hardware Deployment – ' + item.nodeId + ' (' + item.farmerName + ')';
                            var m = L.marker([item.lat, item.lng], {
                                icon: makePinIcon(item.status, mTitle),
                                title: mTitle,
                                alt: mTitle,
                                riseOnHover: true
                            });

                            var farmerBtn = item.farmerId
                                ? '<button class="btn btn-sec" onclick="if(window.PrimeBridge)PrimeBridge.openFarmer(\'' + item.farmerId + '\')">Farmer</button>'
                                : '';

                            var html = '<div class="badge ' + badgeCls + '">' + item.status + ' • ' + item.locType + '</div>' +
                                       '<div class="title">' + item.nodeId + '</div>' +
                                       '<div class="sub"><strong>Farmer:</strong> ' + item.farmerName + '</div>' +
                                       '<div class="loc">' + item.address + '</div>' +
                                       '<div class="actions">' +
                                       '<button class="btn" onclick="if(window.PrimeBridge)PrimeBridge.openDevice(\'' + item.nodeId + '\')">Device Details</button>' +
                                       farmerBtn +
                                       '</div>';

                            m.bindPopup(html, { className: 'custom-popup' });
                            clusterGroup.addLayer(m);
                            bounds.push([item.lat, item.lng]);
                            if (focusId && item.nodeId === focusId) {
                                targetMarker = m;
                            }
                        });

                        clusterGroup.addTo(map);
                        if (targetMarker) {
                            var ll = targetMarker.getLatLng();
                            map.setView(ll, 15, { animate: true });
                            targetMarker.openPopup();
                        } else if (bounds.length === 1) {
                            map.setView(bounds[0], 14);
                        } else if (bounds.length > 1) {
                            map.fitBounds(bounds, { padding: [36, 36] });
                        } else {
                            // Neutral Philippines view if filter hides all mapped nodes
                            map.setView([12.8797, 121.7740], 6);
                        }
                    }

                    function initAdminMap() {
                        if (typeof L === 'undefined' || map) return;
                        var mapEl = document.getElementById('map');
                        map = L.map('map', {
                            zoomControl: $showZoom,
                            attributionControl: false,
                            dragging: true,
                            touchZoom: true,
                            scrollWheelZoom: true,
                            doubleClickZoom: true,
                            tap: false
                        }).setView([12.7924, 121.4316], 12);

                        initLayers();
                        currentLayer = tileLayers[activeLayer] || tileLayers.street;
                        currentLayer.addTo(map);

                        renderMarkers(currentMarkersData, focusNode);

                        if (typeof ResizeObserver !== 'undefined' && mapEl) {
                            new ResizeObserver(function() { if (map) map.invalidateSize(true); }).observe(mapEl);
                        }
                        setTimeout(function() { if (map) map.invalidateSize(true); }, 120);
                        setTimeout(function() { if (map) map.invalidateSize(true); }, 450);
                    }

                    window.setAdminLayer = function(k) {
                        activeLayer = k;
                        if (!map || !tileLayers[k]) return;
                        if (currentLayer && map.hasLayer(currentLayer)) map.removeLayer(currentLayer);
                        currentLayer = tileLayers[k];
                        currentLayer.addTo(map);
                        map.invalidateSize(true);
                    };

                    window.updateAdminMarkers = function(newData, focusId) {
                        currentMarkersData = newData;
                        focusNode = focusId;
                        renderMarkers(newData, focusId);
                        if (map) map.invalidateSize(true);
                    };

                    window.recenterAdminMap = function() {
                        renderMarkers(currentMarkersData, focusNode);
                    };
                    window.zoomInAdmin = function() { if (map) map.zoomIn(); };
                    window.zoomOutAdmin = function() { if (map) map.zoomOut(); };

                    if (document.readyState === 'complete' || document.readyState === 'interactive') {
                        setTimeout(initAdminMap, 40);
                    } else {
                        window.addEventListener('DOMContentLoaded', initAdminMap);
                        window.addEventListener('load', initAdminMap);
                    }
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) {
            inlineWebView?.postDelayed({
                inlineWebView?.evaluateJavascript("if(window.map){window.map.invalidateSize(true);}", null)
            }, 180)
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PrimeGreenPale)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"))
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString = "PRIME-Admin-Monitor/1.0 (Android)"
                            addJavascriptInterface(
                                AdminMapJsBridge(
                                    onOpenDevice = { id ->
                                        isFullscreen = false
                                        onOpenDeviceDetails(id)
                                    },
                                    onOpenFarmer = { fid ->
                                        isFullscreen = false
                                        onOpenFarmerDetails(fid)
                                    }
                                ),
                                "PrimeBridge"
                            )
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.postDelayed({
                                        view.evaluateJavascript("if(window.map){window.map.invalidateSize(true);}", null)
                                    }, 200)
                                }
                            }
                            loadDataWithBaseURL(
                                "https://prime-admin.local/",
                                buildMapHtml(buildMarkersJson(mappedDevices), focusNodeId, selectedLayer, false),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            fullscreenWebView = this
                        }
                    },
                    update = { view ->
                        val json = buildMarkersJson(mappedDevices)
                        val focusJs = focusNodeId?.let { "'${escapeJs(it)}'" } ?: "null"
                        view.postDelayed({
                            view.evaluateJavascript(
                                "if(window.updateAdminMarkers){window.updateAdminMarkers($json,$focusJs);}if(window.map){window.map.invalidateSize(true);}",
                                null
                            )
                        }, 180)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (showConnectivityFilters) {
                // Top-left Filter & Count Chip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrimeCardWhite.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 14.dp, end = 64.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Deployment Map (${mappedDevices.size} Mapped Node${if (mappedDevices.size == 1) "" else "s"})",
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(null to "All", ConnectivityStatus.ONLINE to "Online", ConnectivityStatus.OFFLINE to "Offline", ConnectivityStatus.UNKNOWN to "Unknown").forEach { (filterVal, label) ->
                                val isSel = statusFilter == filterVal
                                Surface(
                                    onClick = { statusFilter = filterVal },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) PrimeGreenDark else PrimeBgScreen
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSel) PrimeWhite else PrimeTextDark,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // Simple X close icon at upper-right (no container/border/bg)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 10.dp, end = 12.dp)
                        .size(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isFullscreen = false }
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Map",
                        tint = if (selectedLayer == AdminMapLayer.SATELLITE) PrimeWhite else PrimeGreenDark,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Bottom layer switcher & zoom/recenter
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PrimeCardWhite.copy(alpha = 0.96f),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AdminMapLayer.values().forEach { layer ->
                                val isSel = selectedLayer == layer
                                Surface(
                                    onClick = {
                                        selectedLayer = layer
                                        fullscreenWebView?.evaluateJavascript("if(window.setAdminLayer){window.setAdminLayer('${layer.jsKey}');}", null)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) PrimeGreenDark else PrimeBgScreen
                                ) {
                                    Text(
                                        text = layer.label,
                                        color = if (isSel) PrimeWhite else PrimeTextDark,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimeCardWhite.copy(alpha = 0.96f),
                            shadowElevation = 6.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { fullscreenWebView?.evaluateJavascript("if(window.zoomInAdmin){window.zoomInAdmin();}", null) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Zoom In", tint = PrimeGreenDark)
                                }
                                HorizontalDivider(modifier = Modifier.width(26.dp), color = PrimeDivider)
                                IconButton(
                                    onClick = { fullscreenWebView?.evaluateJavascript("if(window.zoomOutAdmin){window.zoomOutAdmin();}", null) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Zoom Out", tint = PrimeGreenDark)
                                }
                            }
                        }

                        FloatingActionButton(
                            onClick = { fullscreenWebView?.evaluateJavascript("if(window.recenterAdminMap){window.recenterAdminMap();}", null) },
                            containerColor = PrimeGreenDark,
                            contentColor = PrimeWhite,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "Recenter")
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(if (showMapHeader || showConnectivityFilters) 14.dp else 0.dp)) {
                if (showMapHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Centralized Deployment Map",
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CenturyGothicFontFamily,
                            fontSize = 15.sp
                        )
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = PrimeGreenPale) {
                        Text(
                            text = "${mappedDevices.size} Mapped",
                            color = PrimeGreenDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                }

                if (showMapHeader || showConnectivityFilters) Spacer(modifier = Modifier.height(8.dp))

                // Connectivity Filter Pills
                if (showConnectivityFilters) Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        null to "All (${devices.size})",
                        ConnectivityStatus.ONLINE to "Online (${devices.count { it.connectivityStatus == ConnectivityStatus.ONLINE }})",
                        ConnectivityStatus.OFFLINE to "Offline (${devices.count { it.connectivityStatus == ConnectivityStatus.OFFLINE }})",
                        ConnectivityStatus.UNKNOWN to "Unknown (${devices.count { it.connectivityStatus == ConnectivityStatus.UNKNOWN }})"
                    ).forEach { (status, text) ->
                        val isSel = statusFilter == status
                        Surface(
                            onClick = { statusFilter = status },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) PrimeGreenDark else PrimeBgScreen
                        ) {
                            Text(
                                text = text,
                                color = if (isSel) PrimeWhite else PrimeTextDark,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PrimeGreenPale)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"))
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.userAgentString = "PRIME-Admin-Monitor/1.0 (Android)"
                                addJavascriptInterface(
                                    AdminMapJsBridge(
                                        onOpenDevice = onOpenDeviceDetails,
                                        onOpenFarmer = onOpenFarmerDetails
                                    ),
                                    "PrimeBridge"
                                )
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        view?.postDelayed({
                                            view.evaluateJavascript("if(window.map){window.map.invalidateSize(true);}", null)
                                        }, 200)
                                    }
                                }
                                loadDataWithBaseURL(
                                    "https://prime-admin.local/",
                                    buildMapHtml(buildMarkersJson(mappedDevices), focusNodeId, selectedLayer, true),
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                inlineWebView = this
                            }
                        },
                        update = { view ->
                            val json = buildMarkersJson(mappedDevices)
                            val focusJs = focusNodeId?.let { "'${escapeJs(it)}'" } ?: "null"
                            view.postDelayed({
                                view.evaluateJavascript(
                                    "if(window.updateAdminMarkers){window.updateAdminMarkers($json,$focusJs);}if(window.setAdminLayer){window.setAdminLayer('${selectedLayer.jsKey}');}if(window.map){window.map.invalidateSize(true);}",
                                    null
                                )
                            }, 200)
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = PrimeCardWhite.copy(alpha = 0.95f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = { inlineWebView?.evaluateJavascript("if(window.recenterAdminMap){window.recenterAdminMap();}", null) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Recenter", tint = PrimeGreenDark, modifier = Modifier.size(18.dp))
                            }
                        }

                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = PrimeCardWhite.copy(alpha = 0.95f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = { isFullscreen = true },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen", tint = PrimeGreenDark, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Unmapped Devices Card (if any nodes lack known GPS or configured coordinates)
        if (showUnmappedDevices && unmappedDevices.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOff, contentDescription = null, tint = PrimeGoldDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Unmapped Devices (${unmappedDevices.size})",
                            color = PrimeTextDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "Hardware nodes without verified GPS coordinates or configured deployment addresses are listed here rather than plotted at invented coordinates.",
                        color = PrimeTextMedium,
                        fontSize = 11.sp
                    )
                    unmappedDevices.forEach { dev ->
                        Surface(
                            color = PrimeBgScreen,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDeviceDetails(dev.nodeId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(dev.nodeId, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text("Farmer: ${dev.assignedFarmerName ?: "Unassigned"}", color = PrimeTextLight, fontSize = 11.sp)
                                }
                                Text("Inspect ›", color = PrimeGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
