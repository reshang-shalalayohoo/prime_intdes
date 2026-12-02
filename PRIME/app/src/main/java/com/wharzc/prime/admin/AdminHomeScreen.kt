package com.wharzc.prime.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.farmer.AnalysisInterval
import com.wharzc.prime.farmer.SensorTrendParam
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AdminViewModel
import com.wharzc.prime.viewmodel.ConnectivityStatus
import com.wharzc.prime.viewmodel.FarmerPresenceStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private data class AdminStatCardData(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit = {}
)

@Composable
fun AdminHomeScreen(
    viewModel: AdminViewModel,
    onNavigateTab: (Int) -> Unit,
    onOpenDeviceDetails: (String) -> Unit,
    onOpenSchedules: () -> Unit,
    selectedDateStr: String,
    onSelectDate: (String) -> Unit,
    onOpenAlertsModal: () -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val schedules by viewModel.schedules.collectAsState()
    val systemTrendLogs by viewModel.systemTrendLogs.collectAsState()
    val isLoadingTrend by viewModel.isLoadingSystemTrend.collectAsState()
    val trendError by viewModel.systemTrendError.collectAsState()
    val isLoadingFarmers by viewModel.isLoadingFarmers.collectAsState()
    val isLoadingDevices by viewModel.isLoadingDevices.collectAsState()

    val selectedCalendar = remember(selectedDateStr) {
        val format = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Manila")
            isLenient = false
        }
        val date = runCatching { format.parse(selectedDateStr) }.getOrNull()
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila")).apply {
            if (date != null) time = date
        }
    }
    var selectedInterval by remember { mutableStateOf(AnalysisInterval.HOURLY) }
    var selectedParam by remember { mutableStateOf(SensorTrendParam.NITROGEN) }
    val deviceIds = remember(devices) { devices.map { it.nodeId }.distinct() }
    LaunchedEffect(deviceIds, selectedDateStr, selectedInterval) {
        viewModel.loadSystemTrendForDate(selectedDateStr, selectedInterval)
    }

    // Genuine presence evaluation: never invent online/offline farmer counts if presence tracking isn't stored in Firestore
    val hasAnyPresenceData = farmers.any { it.presenceStatus != FarmerPresenceStatus.UNAVAILABLE }
    val onlineFarmersCount = farmers.count { it.presenceStatus == FarmerPresenceStatus.ONLINE }
    val offlineFarmersCount = farmers.count { it.presenceStatus == FarmerPresenceStatus.OFFLINE }

    val onlineDevicesCount = devices.count { it.connectivityStatus == ConnectivityStatus.ONLINE }
    val offlineDevicesCount = devices.count { it.connectivityStatus == ConnectivityStatus.OFFLINE }
    val unknownDevicesCount = devices.count { it.connectivityStatus == ConnectivityStatus.UNKNOWN }
    var liveClock by remember { mutableStateOf(Calendar.getInstance().time) }
    LaunchedEffect(Unit) {
        while (true) {
            liveClock = Calendar.getInstance().time
            kotlinx.coroutines.delay(30_000)
        }
    }

    val statCards = listOf(
        AdminStatCardData(
            title = "Registered Farmers",
            value = if (isLoadingFarmers && farmers.isEmpty()) "..." else farmers.size.toString(),
            subtitle = "Firestore farmer accounts",
            icon = Icons.Filled.People,
            accentColor = PrimeGreenDark,
            onClick = { onNavigateTab(AdminNavTab.PROFILE.index) }
        ),
        AdminStatCardData(
            title = "Online Farmers",
            value = if (hasAnyPresenceData) onlineFarmersCount.toString() else "Unknown",
            subtitle = if (hasAnyPresenceData) "Active session signal" else "Presence unavailable",
            icon = Icons.Filled.PersonPin,
            accentColor = if (hasAnyPresenceData) PrimeOptimalGreen else PrimeTextMedium,
            onClick = { onNavigateTab(AdminNavTab.PROFILE.index) }
        ),
        AdminStatCardData(
            title = "Offline Farmers",
            value = if (hasAnyPresenceData) offlineFarmersCount.toString() else "Unknown",
            subtitle = if (hasAnyPresenceData) "No active session" else "Presence unavailable",
            icon = Icons.Filled.PersonOff,
            accentColor = if (hasAnyPresenceData) PrimeGoldDark else PrimeTextMedium,
            onClick = { onNavigateTab(AdminNavTab.PROFILE.index) }
        ),
        AdminStatCardData(
            title = "Connected Devices",
            value = if (isLoadingDevices && devices.isEmpty()) "..." else onlineDevicesCount.toString(),
            subtitle = "Currently communicating",
            icon = Icons.Filled.Router,
            accentColor = if (onlineDevicesCount > 0) PrimeOptimalGreen else PrimeTextMedium,
            onClick = { onNavigateTab(AdminNavTab.MAINTENANCE.index) }
        ),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Greeting Banner
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome, Administrator!",
                        color = PrimeGreenDark,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CenturyGothicFontFamily
                    )
                    Text(
                        text = "Monitor registered farmers, soil conditions, and hardware activity.",
                        color = PrimeTextMedium,
                        fontSize = 12.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(liveClock),
                        color = PrimeGreenDark,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                    Text(
                        text = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(liveClock),
                        color = PrimeTextMedium,
                        fontSize = 11.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        item {
            val today = Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila"))
            val isToday = selectedCalendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                selectedCalendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
            com.wharzc.prime.farmer.FarmerCalendarFilterCard(
                selectedCalendar = selectedCalendar,
                onSelectCalendar = { calendar ->
                    onSelectDate(SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Manila")
                    }.format(calendar.time))
                },
                isToday = isToday
            )
        }

        item {
            AdminTrendAnalysisCard(
                dailyLogs = systemTrendLogs,
                rangeLogs = systemTrendLogs,
                nodeLabel = "Average Across Reporting Devices",
                selectedDateStr = selectedDateStr,
                selectedInterval = selectedInterval,
                onSelectInterval = { selectedInterval = it },
                selectedParam = selectedParam,
                onSelectParam = { selectedParam = it },
                recordsAreAggregated = true,
                loading = isLoadingTrend,
                loadError = trendError
            )
        }

        // Responsive Summary Statistics Grid (2 columns on mobile, 4 columns on wide screens)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    statCards.chunked(columns).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCards.forEach { card ->
                                AdminStatCard(
                                    data = card,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowCards.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Recent Alerts Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active Platform Alerts",
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CenturyGothicFontFamily,
                            fontSize = 14.5.sp
                        )
                        Text(
                            text = "View All",
                            color = PrimeGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onOpenAlertsModal() }
                        )
                    }

                    if (alerts.isEmpty()) {
                        Text(
                            text = "No active sensor warnings, nutrient imbalances, or hardware errors.",
                            color = PrimeTextLight,
                            fontSize = 12.sp
                        )
                    } else {
                        alerts.take(4).forEach { alert ->
                            val sevColor = when (alert.severity) {
                                "CRITICAL" -> PrimeHighRed
                                "WARNING" -> PrimeGoldDark
                                else -> PrimeGreen
                            }
                            Surface(
                                color = sevColor.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDeviceDetails(alert.nodeId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(sevColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = alert.title,
                                            color = PrimeTextDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = alert.message,
                                            color = PrimeTextMedium,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    PrimeChevron(
                                        PrimeChevronDirection.FORWARD,
                                        tint = PrimeTextLight,
                                        contentDescription = null,
                                        fontSize = 24.sp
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

@Composable
private fun AdminStatCard(
    data: AdminStatCardData,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = data.onClick,
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = data.accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = data.icon,
                            contentDescription = null,
                            tint = data.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = data.value,
                    color = data.accentColor,
                    fontSize = if (data.value.length > 4) 14.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CenturyGothicFontFamily,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = data.title,
                color = PrimeTextDark,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                color = PrimeTextLight,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
