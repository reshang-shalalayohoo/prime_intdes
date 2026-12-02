package com.wharzc.prime.farmer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.model.AppStrings
import com.wharzc.prime.model.LanguageState
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.HistoryViewModel
import com.wharzc.prime.viewmodel.HourlyAverage
import com.wharzc.prime.viewmodel.SensorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MonitoringScreen(
    viewModel: SensorViewModel,
    historyViewModel: HistoryViewModel,
    selectedCalendar: Calendar = remember { Calendar.getInstance() },
    onSelectCalendar: ((Calendar) -> Unit)? = null
) {
    val liveData by viewModel.sensorData.collectAsState()
    val historyLogs by historyViewModel.monitoringLogs.collectAsState()
    val listState = rememberLazyListState()
    val currentLang = LanguageState.currentLanguage.value

    // Date synchronization state
    val todayCal = remember { Calendar.getInstance() }
    val isTodaySelected = selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            selectedCalendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

    val dateFormat = remember { SimpleDateFormat("MM/dd/yyyy", Locale.US) }
    val selectedDateStr = remember(selectedCalendar) { dateFormat.format(selectedCalendar.time) }
    val displayDateFormat = remember { SimpleDateFormat("MMMM d, yyyy", Locale.US) }
    val selectedDateDisplay = remember(selectedCalendar) { displayDateFormat.format(selectedCalendar.time) }

    LaunchedEffect(selectedDateStr) {
        historyViewModel.loadDataForDate(selectedDateStr)
    }

    val hasHistoricalData = historyLogs.isNotEmpty()

    // Collapse states
    var npkExpanded by remember { mutableStateOf(true) }
    var waterQualityExpanded by remember { mutableStateOf(true) }
    var waterLevelExpanded by remember { mutableStateOf(true) }

    // Active log category dialog
    var activeLogCategory by remember { mutableStateOf<LogCategory?>(null) }

    // Synchronize telemetry readings based on selected calendar date
    val lastLog = historyLogs.lastOrNull()
    val isLive = isTodaySelected

    val dispN = if (isLive) liveData.npk.nitrogen else (lastLog?.avgN?.toInt() ?: 0)
    val dispP = if (isLive) liveData.npk.phosphorus else (lastLog?.avgP?.toInt() ?: 0)
    val dispK = if (isLive) liveData.npk.potassium else (lastLog?.avgK?.toInt() ?: 0)

    val dispTemp = if (isLive) liveData.waterQuality.temperature else (lastLog?.avgTemp?.toDouble() ?: 0.0)
    val dispTurbidity = if (isLive) liveData.waterQuality.turbidity else (lastLog?.avgTurbidity?.toDouble() ?: 0.0)
    val dispPh = if (isLive) liveData.waterQuality.pH else (lastLog?.avgPh?.toDouble() ?: 7.0)

    val dispWaterDist = if (isLive) liveData.waterLevel.distance else (lastLog?.avgWaterLvl?.toDouble() ?: 0.0)
    val dispWaterStatus = if (isLive) liveData.waterLevel.status else (if (lastLog?.isOffline == true) "Offline" else "Online")

    val timestamp = if (isLive) {
        if (liveData.timestamp.isNotBlank()) liveData.timestamp else "Just now"
    } else {
        lastLog?.time?.let { "Recorded: $it" } ?: "Archive"
    }

    // Classifications
    val nStatus = remember(dispN) { SoilNutrientEvaluator.classifyN(dispN) }
    val pStatus = remember(dispP) { SoilNutrientEvaluator.classifyP(dispP) }
    val kStatus = remember(dispK) { SoilNutrientEvaluator.classifyK(dispK) }

    val (nColor, nLabel) = when (nStatus) {
        NutrientStatus.LOW -> PrimeLowYellow to AppStrings.get("low", currentLang)
        NutrientStatus.OPTIMAL -> PrimeOptimalGreen to AppStrings.get("optimal", currentLang)
        NutrientStatus.HIGH -> PrimeHighRed to AppStrings.get("high", currentLang)
    }
    val (pColor, pLabel) = when (pStatus) {
        NutrientStatus.LOW -> PrimeLowYellow to AppStrings.get("low", currentLang)
        NutrientStatus.OPTIMAL -> PrimeOptimalGreen to AppStrings.get("optimal", currentLang)
        NutrientStatus.HIGH -> PrimeHighRed to AppStrings.get("high", currentLang)
    }
    val (kColor, kLabel) = when (kStatus) {
        NutrientStatus.LOW -> PrimeLowYellow to AppStrings.get("low", currentLang)
        NutrientStatus.OPTIMAL -> PrimeOptimalGreen to AppStrings.get("optimal", currentLang)
        NutrientStatus.HIGH -> PrimeHighRed to AppStrings.get("high", currentLang)
    }

    val resolvedLocation = if (liveData.location.city.isNotBlank() && liveData.location.city != "Loading...") {
        "${liveData.location.barangay}, ${liveData.location.city}"
    } else {
        "Brgy. Libertad Road, Bansud, Oriental Mindoro"
    }

    if (activeLogCategory != null) {
        AnalyticsLogModal(
            category = activeLogCategory!!,
            logs = historyLogs,
            onDismiss = { activeLogCategory = null }
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 84.dp)
    ) {
        // Page Heading
        item {
            Row(
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = PrimeGreenPale,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Sensors,
                            contentDescription = null,
                            tint = PrimeGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = AppStrings.get("monitoring_title", currentLang),
                        color = PrimeGreenDark,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CenturyGothicFontFamily,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Detailed soil, water quality & irrigation hardware telemetry",
                        color = PrimeTextMedium,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // Calendar Date Synchronization Header Banner
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLive) PrimeGreenPale.copy(alpha = 0.6f) else PrimeGoldPale.copy(alpha = 0.6f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isLive) PrimeGreen.copy(alpha = 0.25f) else PrimeGoldDark.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isLive) Icons.Filled.Today else Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = if (isLive) PrimeGreenDark else PrimeGoldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLive) "Viewing Today: $selectedDateDisplay" else "Viewing Date: $selectedDateDisplay",
                            color = PrimeTextDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isLive) PrimeOptimalGreen.copy(alpha = 0.18f) else PrimeGoldDark.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (isLive) "LIVE FEED" else "HISTORICAL",
                            color = if (isLive) PrimeOptimalGreen else PrimeGoldDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Empty state when viewing a historical date that has no recorded readings
        if (!isTodaySelected && !hasHistoricalData) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PrimeGoldPale,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.EventBusy,
                                    contentDescription = null,
                                    tint = PrimeGoldDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No monitoring data recorded for this date.",
                            color = PrimeTextDark,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Historical sensor logs are recorded during hardware telemetry sessions. Select another date from the Dashboard calendar or switch back to today's live telemetry.",
                            color = PrimeTextMedium,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        if (onSelectCalendar != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { onSelectCalendar(Calendar.getInstance()) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimeGreen),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Today,
                                    contentDescription = null,
                                    tint = PrimeWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Return to Live Today",
                                    color = PrimeWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isTodaySelected || hasHistoricalData) {

        // 1. Soil Nutrients (NPK) Section
        item {
            CollapsibleAnalyticsCard(
                title = AppStrings.get("npk_title", currentLang),
                icon = Icons.Filled.Grass,
                isExpanded = npkExpanded,
                onToggleExpand = { npkExpanded = !npkExpanded },
                onViewLogs = { activeLogCategory = LogCategory.NPK },
                timestamp = timestamp,
                isLive = isLive
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactNutrientDial(
                        title = AppStrings.get("nitrogen", currentLang),
                        value = dispN.toFloat(),
                        max = 100f,
                        unit = "mg/kg",
                        statusLabel = nLabel,
                        statusColor = nColor
                    )
                    CompactNutrientDial(
                        title = AppStrings.get("phosphorus", currentLang),
                        value = dispP.toFloat(),
                        max = 50f,
                        unit = "mg/kg",
                        statusLabel = pLabel,
                        statusColor = pColor
                    )
                    CompactNutrientDial(
                        title = AppStrings.get("potassium", currentLang),
                        value = dispK.toFloat(),
                        max = 150f,
                        unit = "mg/kg",
                        statusLabel = kLabel,
                        statusColor = kColor
                    )
                }
            }
        }

        // 2. Water Quality Section
        item {
            CollapsibleAnalyticsCard(
                title = AppStrings.get("water_quality_title", currentLang),
                icon = Icons.Filled.Opacity,
                isExpanded = waterQualityExpanded,
                onToggleExpand = { waterQualityExpanded = !waterQualityExpanded },
                onViewLogs = { activeLogCategory = LogCategory.WATER_QUALITY },
                timestamp = timestamp,
                isLive = isLive
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val tempStatus = when {
                            dispTemp < 20.0 -> AppStrings.get("cool", currentLang) to PrimeBlueSoft
                            dispTemp in 20.0..32.0 -> AppStrings.get("optimal", currentLang) to PrimeOptimalGreen
                            else -> AppStrings.get("warm", currentLang) to PrimeHighRed
                        }
                        CompactNutrientDial(
                            title = AppStrings.get("water_temp", currentLang),
                            value = dispTemp.toFloat(),
                            max = 50f,
                            unit = "°C",
                            statusLabel = tempStatus.first,
                            statusColor = tempStatus.second,
                            displayValue = String.format(Locale.US, "%.1f", dispTemp)
                        )

                        val turbStatus = when {
                            dispTurbidity <= 50.0 -> AppStrings.get("clear", currentLang) to PrimeOptimalGreen
                            dispTurbidity in 51.0..250.0 -> AppStrings.get("moderate", currentLang) to PrimeLowYellow
                            else -> AppStrings.get("turbid", currentLang) to PrimeHighRed
                        }
                        CompactNutrientDial(
                            title = AppStrings.get("turbidity", currentLang),
                            value = dispTurbidity.toFloat(),
                            max = 500f,
                            unit = "NTU",
                            statusLabel = turbStatus.first,
                            statusColor = turbStatus.second,
                            displayValue = if (dispTurbidity >= 500.0) "500+" else dispTurbidity.toInt().toString()
                        )
                    }

                    // Compact pH Linear Gauge
                    val formattedPh = String.format(Locale.US, "%.2f", dispPh)
                    val phProgress = (dispPh / 14.0).toFloat().coerceIn(0f, 1f)
                    val (phLabel, phColor) = when {
                        dispPh < 6.0 -> AppStrings.get("acidic", currentLang) to Color(0xFFD97706)
                        dispPh in 6.0..7.5 -> AppStrings.get("neutral", currentLang) to PrimeOptimalGreen
                        else -> AppStrings.get("alkaline", currentLang) to Color(0xFF2563EB)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(PrimeBgLight)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                AppStrings.get("ph_level", currentLang),
                                color = PrimeTextDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = phColor
                            ) {
                                Text(
                                    "pH $formattedPh • $phLabel",
                                    color = PrimeWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LinearProgressIndicator(
                            progress = { phProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = phColor,
                            trackColor = PrimeDivider,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0 (Acidic)", color = PrimeTextLight, fontSize = 9.5.sp)
                            Text("7 (Neutral)", color = PrimeGreenDark, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            Text("14 (Alkaline)", color = PrimeTextLight, fontSize = 9.5.sp)
                        }
                    }
                }
            }
        }

        // 3. Irrigation Water Level Section
        item {
            CollapsibleAnalyticsCard(
                title = AppStrings.get("irrigation_title", currentLang),
                icon = Icons.Filled.Water,
                isExpanded = waterLevelExpanded,
                onToggleExpand = { waterLevelExpanded = !waterLevelExpanded },
                onViewLogs = { activeLogCategory = LogCategory.WATER_LEVEL },
                timestamp = timestamp,
                isLive = isLive
            ) {
                val isSensorError = dispWaterDist >= 999.0 || dispWaterDist <= 0.0 ||
                        dispWaterStatus.contains("ERROR", ignoreCase = true)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaterTankIndicator(
                        distanceCm = dispWaterDist.toFloat(),
                        maxDepthCm = 100f,
                        isError = isSensorError
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val (statusText, statusBg, statusFg) = when {
                            isSensorError -> Triple(AppStrings.get("sensor_error", currentLang), PrimeErrorRed.copy(alpha = 0.12f), PrimeErrorRed)
                            dispWaterStatus.contains("Offline", true) -> Triple("Offline", PrimeGoldDark.copy(alpha = 0.15f), PrimeGoldDark)
                            else -> Triple("Online", PrimeGreenPale, PrimeGreenDark)
                        }

                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = statusBg
                        ) {
                            Text(
                                text = "Status: $statusText",
                                color = statusFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (isSensorError) {
                            Text(
                                text = AppStrings.get("invalid_reading", currentLang),
                                color = PrimeErrorRed,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppStrings.get("sensor_error_desc", currentLang),
                                color = PrimeTextLight,
                                fontSize = 9.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        } else {
                            Text(
                                text = String.format(Locale.US, "%.1f cm", dispWaterDist),
                                color = PrimeTextDark,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = AppStrings.get("distance_to_water", currentLang),
                                color = PrimeTextLight,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }

        // 4. Hardware Deployment Map
        item {
            FarmerLeafletMap(
                latitude = liveData.location.latitude,
                longitude = liveData.location.longitude,
                locationName = resolvedLocation,
                deviceId = "PrimeNode1"
            )
        }
    }
}

enum class LogCategory {
    NPK,
    WATER_QUALITY,
    WATER_LEVEL
}

@Composable
fun CollapsibleAnalyticsCard(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewLogs: (() -> Unit)? = null,
    timestamp: String,
    isLive: Boolean = true,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PrimeGreenPale,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = title,
                                color = PrimeGreenDark,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CenturyGothicFontFamily
                            )
                            if (isLive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = PrimeOptimalGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        color = PrimeOptimalGreen,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = PrimeGoldDark.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "HISTORICAL",
                                        color = PrimeGoldDark,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = timestamp,
                            color = PrimeTextLight,
                            fontSize = 10.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onViewLogs != null) {
                        Text(
                            text = "View Logs",
                            color = PrimeGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onViewLogs() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "arrow")
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = "Toggle",
                        tint = PrimeTextLight,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(rotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = PrimeGreenPale, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun CompactNutrientDial(
    title: String,
    value: Float,
    max: Float,
    unit: String,
    statusLabel: String,
    statusColor: Color,
    displayValue: String? = null
) {
    val progress = (value / max).coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(76.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 7.dp.toPx()
                drawArc(
                    color = Color(0xFFE8ECE8),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = statusColor,
                    startAngle = 135f,
                    sweepAngle = 270f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayValue ?: value.toInt().toString(),
                    color = PrimeTextDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CenturyGothicFontFamily
                )
                Text(
                    text = unit,
                    color = PrimeTextLight,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Text(
            text = title,
            color = PrimeTextDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = statusColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = statusLabel,
                color = statusColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun WaterTankIndicator(
    distanceCm: Float,
    maxDepthCm: Float,
    isError: Boolean = false
) {
    val fillPercentage = if (isError) 0f else (1f - (distanceCm / maxDepthCm)).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(54.dp)
            .height(100.dp)
            .background(Color(0xFFE8ECE8), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (!isError) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fillPercentage)
                    .background(
                        PrimeBlueSoft,
                        RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
                    )
            )
            Text(
                "${(fillPercentage * 100).toInt()}%",
                color = if (fillPercentage > 0.35f) Color.White else PrimeTextDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = PrimeErrorRed,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(24.dp)
            )
        }
    }
}

@Composable
fun AnalyticsLogModal(
    category: LogCategory,
    logs: List<HourlyAverage>,
    onDismiss: () -> Unit
) {
    val title = when (category) {
        LogCategory.NPK -> "Soil Nutrients (NPK) Logs"
        LogCategory.WATER_QUALITY -> "Water Quality Logs"
        LogCategory.WATER_LEVEL -> "Water Level Logs"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = PrimeGreenDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CenturyGothicFontFamily
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = PrimeTextLight)
                }
            }
        },
        text = {
            if (logs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No telemetry logs recorded yet.", color = PrimeTextLight, fontSize = 12.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(logs.size) { index ->
                        val log = logs[index]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = PrimeGreenPale.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (log.time.isNotBlank()) "${log.date} ${log.time}" else log.timeframe,
                                    color = PrimeGreenDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                when (category) {
                                    LogCategory.NPK -> {
                                        Text(
                                            "N: ${log.avgN.toInt()} mg/kg  |  P: ${log.avgP.toInt()} mg/kg  |  K: ${log.avgK.toInt()} mg/kg",
                                            color = PrimeTextDark,
                                            fontSize = 11.sp
                                        )
                                    }
                                    LogCategory.WATER_QUALITY -> {
                                        Text(
                                            "Temp: ${String.format(Locale.US, "%.1f", log.avgTemp)}°C  |  pH: ${String.format(Locale.US, "%.1f", log.avgPh)}  |  Turbidity: ${log.avgTurbidity.toInt()} NTU",
                                            color = PrimeTextDark,
                                            fontSize = 11.sp
                                        )
                                    }
                                    LogCategory.WATER_LEVEL -> {
                                        Text(
                                            "Distance: ${String.format(Locale.US, "%.1f", log.avgWaterLvl)} cm",
                                            color = PrimeTextDark,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PrimeGreen, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = PrimeCardWhite,
        shape = RoundedCornerShape(16.dp)
    )
}
