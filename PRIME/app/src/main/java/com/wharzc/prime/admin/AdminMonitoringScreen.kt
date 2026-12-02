package com.wharzc.prime.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.farmer.AnalysisInterval
import com.wharzc.prime.farmer.CollapsibleAnalyticsCard
import com.wharzc.prime.farmer.CompactNutrientDial
import com.wharzc.prime.farmer.FarmerCalendarFilterCard
import com.wharzc.prime.farmer.SensorTrendParam
import com.wharzc.prime.farmer.WaterTankIndicator
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AdminViewModel
import com.wharzc.prime.viewmodel.ConnectivityStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun AdminMonitoringScreen(
    viewModel: AdminViewModel,
    preselectedNodeId: String? = null,
    onClearPreselectedNode: () -> Unit = {},
    onOpenFarmerDetails: (String) -> Unit = {},
    selectedDateStr: String,
    onSelectDate: (String) -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val historyLogs by viewModel.nodeHistoryLogs.collectAsState()
    val systemTrendLogs by viewModel.systemTrendLogs.collectAsState()
    val isLoadingSystemTrend by viewModel.isLoadingSystemTrend.collectAsState()
    val systemTrendError by viewModel.systemTrendError.collectAsState()
    val isLoadingHistory by viewModel.isLoadingHistory.collectAsState()

    var selectedFarmerId by remember { mutableStateOf<String?>(null) } // null = All / Direct Node
    var selectedNodeId by remember { mutableStateOf<String?>(preselectedNodeId ?: devices.firstOrNull()?.nodeId) }

    LaunchedEffect(preselectedNodeId) {
        if (preselectedNodeId != null) {
            selectedNodeId = preselectedNodeId
            val linkedFarmer = devices.find { it.nodeId == preselectedNodeId }?.assignedFarmerId
            selectedFarmerId = linkedFarmer
            onClearPreselectedNode()
        }
    }

    // Ensure a valid default node when devices finish loading and no farmer mismatch
    LaunchedEffect(devices) {
        if (selectedFarmerId == null && selectedNodeId == null && devices.isNotEmpty()) {
            selectedNodeId = devices.first().nodeId
        }
    }

    val selectedFarmer = remember(farmers, selectedFarmerId) {
        selectedFarmerId?.let { id -> farmers.find { it.id == id } }
    }

    // When a specific farmer is selected, restrict node choices strictly to their linked node(s)
    val availableNodesForSelection = remember(devices, selectedFarmer) {
        if (selectedFarmer == null) {
            devices
        } else {
            devices.filter { it.nodeId == selectedFarmer.assignedNodeId || it.assignedFarmerId == selectedFarmer.id }
        }
    }

    val activeDevice = remember(availableNodesForSelection, selectedNodeId) {
        availableNodesForSelection.find { it.nodeId == selectedNodeId } ?: availableNodesForSelection.firstOrNull()
    }

    // Date Selection synchronized with Farmer Calendar control
    val dateFormat = remember {
        SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Manila")
        }
    }
    val selectedCalendar = remember(selectedDateStr) {
        val parsed = try {
            dateFormat.parse(selectedDateStr)
        } catch (_: java.text.ParseException) {
            null
        }
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila")).apply {
            if (parsed != null) time = parsed
        }
    }
    val todayCal = remember { Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila")) }
    val isTodaySelected = selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
        selectedCalendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
    val selectedDateDisplay = remember(selectedDateStr) {
        SimpleDateFormat("MMMM d, yyyy", Locale.US).format(selectedCalendar.time)
    }

    LaunchedEffect(activeDevice?.nodeId, selectedDateStr) {
        activeDevice?.nodeId?.let { nodeId ->
            viewModel.loadNodeHistoryForDate(nodeId, selectedDateStr)
            viewModel.loadNodeTrendRange(nodeId)
        }
    }

    var showFarmerMenu by remember { mutableStateOf(false) }
    var showNodeMenu by remember { mutableStateOf(false) }
    var npkExpanded by remember { mutableStateOf(true) }
    var waterQualityExpanded by remember { mutableStateOf(true) }
    var waterLevelExpanded by remember { mutableStateOf(true) }
    var trendInterval by remember { mutableStateOf(AnalysisInterval.HOURLY) }
    var trendParam by remember { mutableStateOf(SensorTrendParam.NITROGEN) }
    var selectedCrossCategory by remember { mutableStateOf(NutrientStatus.LOW) }
    val trendDeviceIds = remember(devices) { devices.map { it.nodeId }.distinct() }
    LaunchedEffect(selectedDateStr, trendInterval, trendDeviceIds) {
        viewModel.loadSystemTrendForDate(selectedDateStr, trendInterval)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Heading
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = PrimeGreenPale, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Sensors, contentDescription = null, tint = PrimeGreenDark, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Sensor Monitoring",
                        color = PrimeGreenDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CenturyGothicFontFamily
                    )
                    Text(
                        text = "View soil, water, and irrigation conditions recorded by PRIME.",
                        color = PrimeTextMedium,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // Platform-wide summary: the default Monitoring view never requires selecting a farmer.
        item {
            val validNpkDevices = devices.filter {
                it.sensorData.npk.nitrogen > 0 &&
                    it.sensorData.npk.phosphorus > 0 &&
                    it.sensorData.npk.potassium > 0
            }
            val nutrientCount = { status: NutrientStatus ->
                validNpkDevices.count {
                    val evaluation = SoilNutrientEvaluator.evaluate(it.sensorData.npk)
                    evaluation.nStatus == status ||
                        evaluation.pStatus == status ||
                        evaluation.kStatus == status
                }
            }

            val validTemperature = devices.map { it.sensorData.waterQuality.temperature }
                .filter { it > 0.0 }
            val validTurbidity = devices.map { it.sensorData.waterQuality.turbidity }
                .filter { it >= 0.0 }
            val validPh = devices.map { it.sensorData.waterQuality.pH }
                .filter { it > 0.0 && it <= 14.0 }
            val validWaterLevel = devices.map { it.sensorData.waterLevel.distance }
                .filter { it > 0.0 && it < 999.0 }

            fun aggregate(values: List<Double>): String {
                if (values.isEmpty()) return "Unavailable"
                val min = values.minOrNull() ?: 0.0
                val max = values.maxOrNull() ?: 0.0
                val avg = values.average()
                return "Min ${String.format(Locale.US, "%.1f", min)} • Avg ${String.format(Locale.US, "%.1f", avg)} • Max ${String.format(Locale.US, "%.1f", max)}"
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Farm Monitoring Summary",
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    Text(
                        text = "Soil Nutrient Status — valid farms: ${validNpkDevices.size}",
                        color = PrimeTextMedium,
                        fontSize = 11.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf(
                            "Low" to nutrientCount(NutrientStatus.LOW),
                            "Optimal" to nutrientCount(NutrientStatus.OPTIMAL),
                            "High" to nutrientCount(NutrientStatus.HIGH)
                        ).forEach { (label, count) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(count.toString(), color = PrimeGreenDark, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Text(label, color = PrimeTextLight, fontSize = 10.5.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = PrimeDivider)
                    Text("Water Monitoring Summary", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Temperature (${validTemperature.size} valid nodes): ${aggregate(validTemperature)} °C", color = PrimeTextMedium, fontSize = 11.sp)
                    Text("Turbidity (${validTurbidity.size} valid nodes): ${aggregate(validTurbidity)} NTU", color = PrimeTextMedium, fontSize = 11.sp)
                    Text("pH (${validPh.size} valid nodes): ${aggregate(validPh)}", color = PrimeTextMedium, fontSize = 11.sp)
                    Text("Irrigation level (${validWaterLevel.size} valid nodes): ${aggregate(validWaterLevel)} cm", color = PrimeTextMedium, fontSize = 11.sp)
                    Text(
                        text = "Counts and aggregates include only valid latest readings and never combine reading units.",
                        color = PrimeTextLight,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Farmer & Hardware Node Selectors
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Farmer Selector
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { showFarmerMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = PrimeBgScreen,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Farmer Filter", color = PrimeTextLight, fontSize = 9.5.sp)
                                        Text(
                                            text = selectedFarmer?.name ?: "All / Direct Node",
                                            color = PrimeGreenDark,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = PrimeGreenDark)
                                }
                            }
                            DropdownMenu(expanded = showFarmerMenu, onDismissRequest = { showFarmerMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("All / Direct Hardware Nodes", fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        selectedFarmerId = null
                                        if (selectedNodeId == null) selectedNodeId = devices.firstOrNull()?.nodeId
                                        showFarmerMenu = false
                                    }
                                )
                                farmers.forEach { farmer ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(farmer.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                Text(
                                                    farmer.assignedNodeId?.let { "Node: $it" } ?: "No assigned node",
                                                    fontSize = 10.5.sp,
                                                    color = PrimeTextLight
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedFarmerId = farmer.id
                                            selectedNodeId = farmer.assignedNodeId
                                            showFarmerMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Hardware Node Selector
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { showNodeMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = PrimeBgScreen,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Hardware Node", color = PrimeTextLight, fontSize = 9.5.sp)
                                        Text(
                                            text = activeDevice?.nodeId ?: "None Assigned",
                                            color = PrimeGreenDark,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = PrimeGreenDark)
                                }
                            }
                            DropdownMenu(expanded = showNodeMenu, onDismissRequest = { showNodeMenu = false }) {
                                if (availableNodesForSelection.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No hardware assigned to selected farmer") },
                                        onClick = { showNodeMenu = false }
                                    )
                                } else {
                                    availableNodesForSelection.forEach { dev ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(dev.nodeId, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(
                                                        "${dev.connectivityStatus.label} • ${dev.assignedFarmerName ?: "Unassigned"}",
                                                        fontSize = 10.5.sp,
                                                        color = PrimeTextLight
                                                    )
                                                }
                                            },
                                            onClick = {
                                                selectedNodeId = dev.nodeId
                                                showNodeMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Selection Summary
                    Surface(color = PrimeGreenPale.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = if (activeDevice != null) {
                                    "Node: ${activeDevice.nodeId} • Farmer: ${selectedFarmer?.name ?: activeDevice.assignedFarmerName ?: "Unassigned"}"
                                } else {
                                    "Farmer: ${selectedFarmer?.name ?: "None"} • No hardware node assigned"
                                },
                                color = PrimeGreenDark,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Location: ${activeDevice?.deploymentAddress ?: "Unmapped / Not Configured"}",
                                color = PrimeTextMedium,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Date Selection Calendar Card (matches Farmer UI)
        item {
            FarmerCalendarFilterCard(
                selectedCalendar = selectedCalendar,
                onSelectCalendar = {
                    onSelectDate(dateFormat.format(it.time))
                },
                isToday = isTodaySelected
            )
        }

        // Viewing Mode Banner (LIVE FEED vs HISTORICAL)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isTodaySelected) PrimeGreenPale.copy(alpha = 0.65f) else PrimeGoldPale.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTodaySelected) "Viewing Today: $selectedDateDisplay" else "Historical Date: $selectedDateDisplay",
                        color = PrimeTextDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isTodaySelected) PrimeOptimalGreen.copy(alpha = 0.16f) else PrimeGoldDark.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (isTodaySelected) "LIVE FEED" else "HISTORICAL",
                            color = if (isTodaySelected) PrimeOptimalGreen else PrimeGoldDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (activeDevice == null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.DevicesOther, contentDescription = null, tint = PrimeTextLight, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (selectedFarmer != null) {
                                "${selectedFarmer.name} does not have an assigned hardware device."
                            } else {
                                "No hardware devices are registered in Firebase RTDB."
                            },
                            color = PrimeTextDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Sensor Connection Status Card
            item {
                val connColor = when (activeDevice.connectivityStatus) {
                    ConnectivityStatus.ONLINE -> PrimeOptimalGreen
                    ConnectivityStatus.OFFLINE -> PrimeHighRed
                    ConnectivityStatus.UNKNOWN -> PrimeTextMedium
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sensor Connection Status", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = buildString {
                                    append("Node: ${activeDevice.nodeId} • ")
                                    append(if (activeDevice.lastValidTimestamp.isNotBlank()) "Last reading: ${activeDevice.lastValidTimestamp}" else "No timestamp recorded")
                                    activeDevice.sensorErrorSummary?.let { append("\n$it") }
                                },
                                color = PrimeTextMedium,
                                fontSize = 11.sp
                            )
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = connColor.copy(alpha = 0.14f)) {
                            Text(
                                text = activeDevice.connectivityStatus.label,
                                color = connColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Decide Live vs Historical readings
            val lastHistLog = historyLogs.lastOrNull()
            val hasHistoricalData = historyLogs.isNotEmpty()

            if (!isTodaySelected && isLoadingHistory) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimeGreen)
                    }
                }
            } else if (!isTodaySelected && !hasHistoricalData) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.EventBusy, contentDescription = null, tint = PrimeGoldDark, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No monitoring data recorded for ${activeDevice.nodeId} on $selectedDateStr.",
                                color = PrimeTextDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (isTodaySelected &&
                activeDevice.connectivityStatus != ConnectivityStatus.ONLINE
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.WifiOff,
                                contentDescription = null,
                                tint = PrimeTextMedium,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No verified live reading is available.",
                                color = PrimeTextDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${activeDevice.nodeId} is ${activeDevice.connectivityStatus.label.lowercase(Locale.US)}. Stored telemetry is not shown as live.",
                                color = PrimeTextMedium,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val live = activeDevice.sensorData
                val dispN = if (isTodaySelected) live.npk.nitrogen else (lastHistLog?.avgN?.toInt() ?: 0)
                val dispP = if (isTodaySelected) live.npk.phosphorus else (lastHistLog?.avgP?.toInt() ?: 0)
                val dispK = if (isTodaySelected) live.npk.potassium else (lastHistLog?.avgK?.toInt() ?: 0)
                val dispTemp = if (isTodaySelected) live.waterQuality.temperature else (lastHistLog?.avgTemp?.toDouble() ?: 0.0)
                val dispTurb = if (isTodaySelected) live.waterQuality.turbidity else (lastHistLog?.avgTurbidity?.toDouble() ?: 0.0)
                val dispPh = if (isTodaySelected) live.waterQuality.pH else (lastHistLog?.avgPh?.toDouble() ?: 0.0)
                val dispDist = if (isTodaySelected) live.waterLevel.distance else (lastHistLog?.avgWaterLvl?.toDouble() ?: 0.0)
                val dispWlStatus = if (isTodaySelected) live.waterLevel.status else (if (lastHistLog?.isOffline == true) "Offline" else "Recorded")
                val cardTs = if (isTodaySelected) live.timestamp.ifBlank { "No timestamp" } else "Recorded: ${lastHistLog?.time ?: selectedDateStr}"

                val nStatus = SoilNutrientEvaluator.classifyN(dispN)
                val pStatus = SoilNutrientEvaluator.classifyP(dispP)
                val kStatus = SoilNutrientEvaluator.classifyK(dispK)

                fun statusStyle(st: NutrientStatus) = when (st) {
                    NutrientStatus.LOW -> PrimeLowYellow to "Low"
                    NutrientStatus.OPTIMAL -> PrimeOptimalGreen to "Optimal"
                    NutrientStatus.HIGH -> PrimeHighRed to "High"
                }
                val (nCol, nLbl) = statusStyle(nStatus)
                val (pCol, pLbl) = statusStyle(pStatus)
                val (kCol, kLbl) = statusStyle(kStatus)

                // 1. Soil Nutrients (NPK)
                item {
                    CollapsibleAnalyticsCard(
                        title = "Soil Nutrients (NPK)",
                        icon = Icons.Filled.Grass,
                        isExpanded = npkExpanded,
                        onToggleExpand = { npkExpanded = !npkExpanded },
                        timestamp = cardTs,
                        isLive = isTodaySelected && activeDevice.connectivityStatus == ConnectivityStatus.ONLINE
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            CompactNutrientDial("Nitrogen (N)", dispN.toFloat(), 100f, "mg/kg", nLbl, nCol)
                            CompactNutrientDial("Phosphorus (P)", dispP.toFloat(), 50f, "mg/kg", pLbl, pCol)
                            CompactNutrientDial("Potassium (K)", dispK.toFloat(), 150f, "mg/kg", kLbl, kCol)
                        }
                    }
                }

                // 2. Water Quality
                item {
                    CollapsibleAnalyticsCard(
                        title = "Water Quality",
                        icon = Icons.Filled.Opacity,
                        isExpanded = waterQualityExpanded,
                        onToggleExpand = { waterQualityExpanded = !waterQualityExpanded },
                        timestamp = cardTs,
                        isLive = isTodaySelected && activeDevice.connectivityStatus == ConnectivityStatus.ONLINE
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                val (tLbl, tCol) = when {
                                    dispTemp < 20.0 -> "Cool" to PrimeLowYellow
                                    dispTemp in 20.0..32.0 -> "Optimal" to PrimeOptimalGreen
                                    else -> "Warm" to PrimeHighRed
                                }
                                CompactNutrientDial(
                                    title = "Temperature",
                                    value = dispTemp.toFloat(),
                                    max = 50f,
                                    unit = "°C",
                                    statusLabel = tLbl,
                                    statusColor = tCol,
                                    displayValue = String.format(Locale.US, "%.1f", dispTemp)
                                )

                                val (tbLbl, tbCol) = when {
                                    dispTurb <= 50.0 -> "Clear" to PrimeOptimalGreen
                                    dispTurb in 51.0..250.0 -> "Moderate" to PrimeLowYellow
                                    else -> "Turbid" to PrimeHighRed
                                }
                                CompactNutrientDial(
                                    title = "Turbidity",
                                    value = dispTurb.toFloat(),
                                    max = 500f,
                                    unit = "NTU",
                                    statusLabel = tbLbl,
                                    statusColor = tbCol,
                                    displayValue = if (dispTurb >= 500.0) "500+" else dispTurb.toInt().toString()
                                )
                            }

                            val formattedPh = String.format(Locale.US, "%.2f", dispPh)
                            val phProgress = (dispPh / 14.0).toFloat().coerceIn(0f, 1f)
                            val (phLbl, phCol) = when {
                                dispPh < 6.0 -> "Acidic" to Color(0xFFD97706)
                                dispPh in 6.0..7.5 -> "Neutral" to PrimeOptimalGreen
                                else -> "Alkaline" to Color(0xFF2563EB)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimeBgLight)
                                    .padding(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Water pH Level", color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    Surface(shape = RoundedCornerShape(4.dp), color = phCol) {
                                        Text("pH $formattedPh • $phLbl", color = PrimeWhite, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { phProgress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = phCol,
                                    trackColor = PrimeDivider,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                // 3. Irrigation Water Level
                item {
                    CollapsibleAnalyticsCard(
                        title = "Irrigation Water Level",
                        icon = Icons.Filled.Water,
                        isExpanded = waterLevelExpanded,
                        onToggleExpand = { waterLevelExpanded = !waterLevelExpanded },
                        timestamp = cardTs,
                        isLive = isTodaySelected && activeDevice.connectivityStatus == ConnectivityStatus.ONLINE
                    ) {
                        val isError = dispDist >= 999.0 || dispDist <= 0.0 || dispWlStatus.contains("ERROR", true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WaterTankIndicator(distanceCm = dispDist.toFloat(), maxDepthCm = 100f, isError = isError)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isError) "Sensor Error" else String.format(Locale.US, "%.1f cm", dispDist),
                                    color = if (isError) PrimeErrorRed else PrimeTextDark,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text("Status: $dispWlStatus", color = PrimeTextMedium, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // 4. Individual-Node Trend & Analysis Card
            item {
                AdminTrendAnalysisCard(
                    dailyLogs = systemTrendLogs,
                    rangeLogs = systemTrendLogs,
                    nodeLabel = "Average Across Reporting Devices",
                    selectedDateStr = selectedDateStr,
                    selectedInterval = trendInterval,
                    onSelectInterval = { trendInterval = it },
                    selectedParam = trendParam,
                    onSelectParam = { trendParam = it },
                    recordsAreAggregated = true,
                    loading = isLoadingSystemTrend,
                    loadError = systemTrendError
                )
            }
        }

        // 5. Cross-Farmer / Cross-Node Classification Summary (never mixes units or merges separate sensors)
        item {
            val evaluatedDevices = remember(devices) {
                devices.filter {
                    it.sensorData.npk.nitrogen > 0 &&
                        it.sensorData.npk.phosphorus > 0 &&
                        it.sensorData.npk.potassium > 0
                }
                    .map { dev -> dev to SoilNutrientEvaluator.evaluate(dev.sensorData.npk) }
            }
            val matchingDevices = remember(evaluatedDevices, selectedCrossCategory) {
                evaluatedDevices.filter { (_, eval) ->
                    eval.nStatus == selectedCrossCategory || eval.pStatus == selectedCrossCategory || eval.kStatus == selectedCrossCategory
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Platform-Wide Nutrient Classifications",
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        fontFamily = CenturyGothicFontFamily
                    )
                    Text(
                        text = "Nutrients are classified for each monitored farm with valid readings.",
                        color = PrimeTextMedium,
                        fontSize = 11.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            NutrientStatus.LOW to PrimeLowYellow,
                            NutrientStatus.OPTIMAL to PrimeOptimalGreen,
                            NutrientStatus.HIGH to PrimeHighRed
                        ).forEach { (st, col) ->
                            val cnt = evaluatedDevices.count { (_, eval) -> eval.nStatus == st || eval.pStatus == st || eval.kStatus == st }
                            val isSel = selectedCrossCategory == st
                            Surface(
                                onClick = { selectedCrossCategory = st },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) col else col.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${st.label} ($cnt)",
                                    color = if (isSel) PrimeWhite else col,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (matchingDevices.isEmpty()) {
                        Text("No nodes currently match the ${selectedCrossCategory.label} classification.", color = PrimeTextLight, fontSize = 11.5.sp)
                    } else {
                        matchingDevices.forEach { (dev, eval) ->
                            Surface(
                                color = PrimeBgScreen,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        dev.assignedFarmerId?.let { fid -> onOpenFarmerDetails(fid) }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(9.dp)) {
                                    Text(
                                        text = "${dev.nodeId} • Farmer: ${dev.assignedFarmerName ?: "Unassigned"}",
                                        color = PrimeGreenDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "N:${dev.sensorData.npk.nitrogen} (${eval.nStatus.label}) • P:${dev.sensorData.npk.phosphorus} (${eval.pStatus.label}) • K:${dev.sensorData.npk.potassium} (${eval.kStatus.label})",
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
    }
}
