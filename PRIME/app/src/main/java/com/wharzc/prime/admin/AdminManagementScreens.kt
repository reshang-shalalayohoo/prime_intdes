package com.wharzc.prime.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import com.google.firebase.auth.FirebaseAuth
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AdminViewModel
import com.wharzc.prime.viewmodel.ConnectivityStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AdminMoreRoute {
    HUB,
    DEVICES,
    FERTILIZER,
    HISTORY,
    SCHEDULES_ALERTS,
    REPORTS
}

@Composable
fun AdminMoreScreen(
    viewModel: AdminViewModel,
    currentRoute: AdminMoreRoute,
    onNavigateRoute: (AdminMoreRoute) -> Unit,
    onOpenMonitoringForNode: (String) -> Unit,
    onOpenDeviceDetails: (String) -> Unit,
    selectedFarmerId: String?,
    onSelectFarmer: (String?) -> Unit,
    selectedDateStr: String,
    onSelectDate: (String) -> Unit,
    onLogout: () -> Unit
) {
    when (currentRoute) {
        AdminMoreRoute.HUB -> AdminProfileDrawerScreen(
            viewModel = viewModel,
            selectedFarmerId = selectedFarmerId,
            onSelectFarmer = onSelectFarmer,
            onNavigateRoute = onNavigateRoute,
            onOpenMonitoringForNode = onOpenMonitoringForNode,
            onOpenDeviceDetails = onOpenDeviceDetails,
            onLogout = onLogout
        )
        AdminMoreRoute.DEVICES -> AdminDevicesScreen(
            viewModel = viewModel,
            onOpenMonitoringForNode = onOpenMonitoringForNode,
            onOpenFarmerDetails = {},
            showMapTools = false
        )
        AdminMoreRoute.FERTILIZER -> AdminFertilizerOversightScreen(
            viewModel = viewModel,
            onBack = { onNavigateRoute(AdminMoreRoute.HUB) }
        )
        AdminMoreRoute.HISTORY -> AdminHistoryLogsScreen(
            viewModel = viewModel,
            onBack = { onNavigateRoute(AdminMoreRoute.HUB) },
            selectedDateStr = selectedDateStr,
            onSelectDate = onSelectDate
        )
        AdminMoreRoute.SCHEDULES_ALERTS -> AdminSchedulesAlertsScreen(
            viewModel = viewModel,
            onBack = { onNavigateRoute(AdminMoreRoute.HUB) },
            onOpenMonitoringForNode = onOpenMonitoringForNode,
            onOpenDeviceDetails = onOpenDeviceDetails
        )
        AdminMoreRoute.REPORTS -> AdminReportsScreen(
            viewModel = viewModel,
            onBack = { onNavigateRoute(AdminMoreRoute.HUB) }
        )
    }
}

@Composable
private fun AdminProfileDrawerScreen(
    viewModel: AdminViewModel,
    selectedFarmerId: String?,
    onSelectFarmer: (String?) -> Unit,
    onNavigateRoute: (AdminMoreRoute) -> Unit,
    onOpenMonitoringForNode: (String) -> Unit,
    onOpenDeviceDetails: (String) -> Unit,
    onLogout: () -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val selectedFarmer = selectedFarmerId?.let { id -> farmers.find { it.id == id } }
    if (selectedFarmer != null) {
        AdminFarmerDetailsScreen(
            farmer = selectedFarmer,
            assignedDevice = devices.find { it.nodeId == selectedFarmer.assignedNodeId },
            viewModel = viewModel,
            onBack = { onSelectFarmer(null) },
            onOpenDeviceDetails = onOpenDeviceDetails,
            onOpenMonitoringForNode = onOpenMonitoringForNode
        )
        return
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var selectedRoute by remember { mutableStateOf<AdminMoreRoute?>(null) }

    if (showLogoutDialog) {
        AdminLogoutConfirmDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                FirebaseAuth.getInstance().signOut()
                onLogout()
            }
        )
    }

    val managementItems = listOf(
        Triple(AdminMoreRoute.DEVICES, "Devices", Icons.Filled.Router),
        Triple(AdminMoreRoute.FERTILIZER, "Fertilizer Overview", Icons.Filled.Eco),
        Triple(AdminMoreRoute.HISTORY, "Monitoring History", Icons.Filled.Timeline),
        Triple(AdminMoreRoute.SCHEDULES_ALERTS, "Alerts and Warnings", Icons.AutoMirrored.Filled.EventNote),
        Triple(AdminMoreRoute.REPORTS, "Reports and Trends", Icons.Filled.Assessment)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.30f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = PrimeCardWhite,
                drawerContentColor = PrimeGreenDark,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .shadow(12.dp, RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)),
                drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Management",
                            color = PrimeGreenDark,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CenturyGothicFontFamily
                        )
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close management menu", tint = PrimeGreenDark)
                        }
                    }
                    HorizontalDivider(color = PrimeDivider)
                    Spacer(modifier = Modifier.height(8.dp))
                    managementItems.forEach { (route, label, icon) ->
                        NavigationDrawerItem(
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            selected = route == selectedRoute,
                            icon = { Icon(icon, contentDescription = null) },
                            onClick = {
                                selectedRoute = route
                                scope.launch {
                                    drawerState.close()
                                    onNavigateRoute(route)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = PrimeGreenDark,
                                unselectedIconColor = PrimeGreen,
                                selectedContainerColor = PrimeGreenPale,
                                selectedTextColor = PrimeGreenDark,
                                selectedIconColor = PrimeGreenDark
                            )
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(color = PrimeDivider)
                    NavigationDrawerItem(
                        label = { Text("Log Out", fontWeight = FontWeight.Bold) },
                        selected = false,
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                showLogoutDialog = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                            unselectedTextColor = PrimeHighRed,
                            unselectedIconColor = PrimeHighRed,
                            selectedContainerColor = PrimeGreenPale,
                            selectedTextColor = PrimeHighRed,
                            selectedIconColor = PrimeHighRed
                        )
                    )
                }
            }
        }
    ) {
        AdminProfileAboutScreen(
            viewModel = viewModel,
            onOpenMenu = { scope.launch { drawerState.open() } },
            onViewFarmer = onSelectFarmer
        )
    }
}

@Composable
private fun MoreMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = PrimeGreenPale, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = PrimeGreenDark, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = PrimeTextMedium, fontSize = 11.sp, lineHeight = 15.sp)
            }
            PrimeChevron(PrimeChevronDirection.FORWARD, PrimeGreen, null, fontSize = 24.sp)
        }
    }
}

@Composable
private fun SubPageTopBar(title: String, subtitle: String, onBack: () -> Unit) {
    Surface(color = PrimeCardWhite, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                PrimeChevron(PrimeChevronDirection.BACK, PrimeGreenDark, "Back", fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(title, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(subtitle, color = PrimeTextLight, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun AdminFertilizerOversightScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val devices by viewModel.devices.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        SubPageTopBar("Fertilizer Overview", "Fertilizer guidance based on recorded soil nutrient conditions", onBack)

        if (devices.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hardware telemetry records available.", color = PrimeTextLight, fontSize = 13.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
            ) {
                items(devices, key = { it.nodeId }) { device ->
                    val npk = device.sensorData.npk
                    val hasValidNpk = npk.nitrogen >= 0 &&
                        npk.phosphorus >= 0 &&
                        npk.potassium >= 0 &&
                        (npk.nitrogen > 0 || npk.phosphorus > 0 || npk.potassium > 0)
                    val eval = SoilNutrientEvaluator.evaluate(npk)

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
                                Column {
                                    Text(
                                        text = "Farmer: ${device.assignedFarmerName ?: "Unassigned"}",
                                        color = PrimeGreenDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Node: ${device.nodeId} • Recorded: ${device.lastValidTimestamp.ifBlank { "No timestamp" }}",
                                        color = PrimeTextLight,
                                        fontSize = 11.sp
                                    )
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = PrimeGreenPale) {
                                    Text("Read-Only", color = PrimeGreenDark, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }

                            HorizontalDivider(color = PrimeDivider)

                            if (!hasValidNpk) {
                                Surface(color = PrimeBgScreen, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Fertilizer quantities are unavailable because no valid soil NPK readings have been recorded for this node yet.",
                                        color = PrimeTextMedium,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "NPK: N=${npk.nitrogen} mg/kg (${eval.nStatus.label}) • P=${npk.phosphorus} mg/kg (${eval.pStatus.label}) • K=${npk.potassium} mg/kg (${eval.kStatus.label})",
                                    color = PrimeTextDark,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Surface(color = PrimeBgLight, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${eval.severity.badge} ${eval.headline}", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Recommended Timing: ${eval.urgencyNote}", color = PrimeTextMedium, fontSize = 11.sp)
                                    }
                                }

                                // Dosage rows (only shows kg when nutrient requires supplementation or verified)
                                FertilizerOversightProductRow(
                                    product = "Urea (46-0-0)",
                                    neededKg = eval.weights.ureaKg,
                                    sacks = eval.weights.ureaSacks50Kg(),
                                    timing = "Basal / Early Tillering & Panicle Initiation",
                                    hasReading = hasValidNpk
                                )
                                FertilizerOversightProductRow(
                                    product = "Solophos (0-18-0)",
                                    neededKg = eval.weights.solophosKg,
                                    sacks = eval.weights.solophosSacks50Kg(),
                                    timing = "Basal Application",
                                    hasReading = hasValidNpk
                                )
                                FertilizerOversightProductRow(
                                    product = "Muriate of Potash (0-0-60)",
                                    neededKg = eval.weights.mopKg,
                                    sacks = eval.weights.mopSacks50Kg(),
                                    timing = "Split (Basal + Panicle Initiation)",
                                    hasReading = hasValidNpk
                                )

                                Text(eval.whatIsHappening, color = PrimeTextDark, fontSize = 11.5.sp, lineHeight = 16.sp)
                                eval.countermeasureNote?.let { note ->
                                    Text("⚠️ $note", color = PrimeGoldDark, fontSize = 11.sp, lineHeight = 15.sp)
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
private fun FertilizerOversightProductRow(
    product: String,
    neededKg: Double,
    sacks: Double,
    timing: String,
    hasReading: Boolean
) {
    Surface(color = PrimeBgScreen, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product, color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(timing, color = PrimeTextLight, fontSize = 10.sp)
            }
            Text(
                text = if (!hasReading) {
                    "Unavailable"
                } else if (neededKg <= 0.0) {
                    "None needed"
                } else {
                    "${SoilNutrientEvaluator.formatKg(neededKg)}/ha (${SoilNutrientEvaluator.formatSacks(sacks)})"
                },
                color = PrimeGreenDark,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHistoryLogsScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit,
    selectedDateStr: String,
    onSelectDate: (String) -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val logs by viewModel.nodeHistoryLogs.collectAsState()
    val isLoading by viewModel.isLoadingHistory.collectAsState()
    val historyError by viewModel.historyError.collectAsState()

    var selectedFarmerId by remember { mutableStateOf<String?>(null) }
    var selectedNodeId by remember { mutableStateOf(devices.firstOrNull()?.nodeId) }
    var showFarmerMenu by remember { mutableStateOf(false) }
    var showNodeMenu by remember { mutableStateOf(false) }

    val dateFormat = remember {
        SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Manila")
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedFarmer = farmers.find { it.id == selectedFarmerId }
    val nodeChoices = remember(devices, selectedFarmer) {
        if (selectedFarmer == null) devices
        else devices.filter { it.nodeId == selectedFarmer.assignedNodeId || it.assignedFarmerId == selectedFarmer.id }
    }
    val activeNodeId = nodeChoices.find { it.nodeId == selectedNodeId }?.nodeId ?: nodeChoices.firstOrNull()?.nodeId

    LaunchedEffect(activeNodeId, selectedDateStr) {
        activeNodeId?.let { viewModel.loadNodeHistoryForDate(it, selectedDateStr) }
    }

    if (showDatePicker) {
        val selectedMillis = try {
            dateFormat.parse(selectedDateStr)?.time
        } catch (_: java.text.ParseException) {
            null
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onSelectDate(dateFormat.format(Date(it))) }
                    showDatePicker = false
                }) { Text("OK", color = PrimeGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = PrimeTextLight) }
            }
        ) { DatePicker(state = state) }
    }

    Column(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        SubPageTopBar("Monitoring History", "Review previously recorded soil and water measurements", onBack)

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            Spacer(modifier = Modifier.height(10.dp))

            // Farmer + Node + Date Filters
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = { showFarmerMenu = true },
                        color = PrimeCardWhite,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Farmer", color = PrimeTextLight, fontSize = 9.5.sp)
                                Text(selectedFarmer?.name ?: "All Nodes", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = PrimeGreenDark)
                        }
                    }
                    DropdownMenu(expanded = showFarmerMenu, onDismissRequest = { showFarmerMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("All / Direct Hardware Nodes") },
                            onClick = { selectedFarmerId = null; showFarmerMenu = false }
                        )
                        farmers.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.name) },
                                onClick = { selectedFarmerId = f.id; selectedNodeId = f.assignedNodeId; showFarmerMenu = false }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = { showNodeMenu = true },
                        color = PrimeCardWhite,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Node", color = PrimeTextLight, fontSize = 9.5.sp)
                                Text(activeNodeId ?: "None", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = PrimeGreenDark)
                        }
                    }
                    DropdownMenu(expanded = showNodeMenu, onDismissRequest = { showNodeMenu = false }) {
                        if (nodeChoices.isEmpty()) {
                            DropdownMenuItem(text = { Text("No assigned node") }, onClick = { showNodeMenu = false })
                        } else {
                            nodeChoices.forEach { dev ->
                                DropdownMenuItem(
                                    text = { Text(dev.nodeId) },
                                    onClick = { selectedNodeId = dev.nodeId; showNodeMenu = false }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                onClick = { showDatePicker = true },
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = PrimeGreenDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Date: $selectedDateStr", color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text("Change Date", color = PrimeGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                activeNodeId == null -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No hardware node selected or assigned to this farmer.", color = PrimeTextLight, fontSize = 13.sp)
                    }
                }
                isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimeGreen)
                    }
                }
                historyError != null -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Error loading logs: $historyError", color = PrimeErrorRed, fontSize = 13.sp)
                    }
                }
                logs.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No historical monitoring logs stored for $activeNodeId on $selectedDateStr.", color = PrimeTextLight, fontSize = 13.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(logs) { log ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = if (log.isOffline) PrimeGoldPale else PrimeCardWhite),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(log.timeframe.ifBlank { log.time }, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        if (log.time.isNotBlank()) Text(log.time, color = PrimeTextLight, fontSize = 11.sp)
                                    }
                                    if (log.isOffline) {
                                        Text("SYSTEM OFFLINE", color = PrimeGoldDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    } else {
                                        Text(
                                            "NPK: ${log.avgN.toInt()}/${log.avgP.toInt()}/${log.avgK.toInt()} mg/kg • Temp: ${String.format(Locale.US, "%.1f", log.avgTemp)}°C",
                                            color = PrimeTextDark,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "pH: ${String.format(Locale.US, "%.2f", log.avgPh)} • Turbidity: ${String.format(Locale.US, "%.1f", log.avgTurbidity)} NTU • Water: ${String.format(Locale.US, "%.1f", log.avgWaterLvl)} cm",
                                            color = PrimeTextMedium,
                                            fontSize = 11.sp
                                        )
                                        if (log.analysisSummary.isNotBlank()) {
                                            Text(log.analysisSummary, color = PrimeGreenDark, fontSize = 11.sp)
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
}

@Composable
fun AdminSchedulesAlertsScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit,
    onOpenMonitoringForNode: (String) -> Unit,
    onOpenDeviceDetails: (String) -> Unit
) {
    val schedules by viewModel.schedules.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val readAlertIds by viewModel.readAlertIds.collectAsState()

    var sectionTab by remember { mutableIntStateOf(0) } // 0: Schedules, 1: Alerts
    var upcomingOnly by remember { mutableStateOf(true) }

    val filteredSchedules = remember(schedules, upcomingOnly) {
        schedules.filter { notif ->
            val upcoming = viewModel.isScheduleUpcoming(notif)
            if (upcomingOnly) upcoming else !upcoming
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        SubPageTopBar("Alerts and Warnings", "See issues that may need attention", onBack)

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Schedules (${schedules.size})", 1 to "Alerts (${alerts.size})").forEach { (idx, label) ->
                    val isSel = sectionTab == idx
                    Surface(
                        onClick = { sectionTab = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) PrimeGreenDark else PrimeCardWhite,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            color = if (isSel) PrimeWhite else PrimeTextDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp).wrapContentWidth(Alignment.CenterHorizontally)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (sectionTab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { upcomingOnly = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (upcomingOnly) PrimeGreenPale else PrimeCardWhite
                    ) {
                        Text("Upcoming / Recurring", color = PrimeGreenDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Surface(
                        onClick = { upcomingOnly = false },
                        shape = RoundedCornerShape(10.dp),
                        color = if (!upcomingOnly) PrimeGreenPale else PrimeCardWhite
                    ) {
                        Text("Past One-Time", color = PrimeGreenDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Showing saved schedules from existing local Room storage (completion confirmation is not tracked by the current model).",
                    color = PrimeTextLight,
                    fontSize = 10.5.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (filteredSchedules.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No matching schedules found.", color = PrimeTextLight, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredSchedules, key = { it.id }) { sched ->
                            Card(colors = CardDefaults.cardColors(containerColor = PrimeCardWhite), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(sched.label, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Surface(shape = RoundedCornerShape(4.dp), color = PrimeGreenPale) {
                                            Text(
                                                text = if (sched.isRecurring) "Recurring" else "One-Time",
                                                color = PrimeGreenDark,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text("Schedule: ${sched.dateOrRule} at ${sched.time} ${sched.amPm}", color = PrimeTextDark, fontSize = 11.5.sp)
                                    Text("State: Scheduled (Read-Only)", color = PrimeTextLight, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                if (alerts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No active alerts.", color = PrimeTextLight, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(alerts, key = { it.id }) { alert ->
                            val isRead = alert.id in readAlertIds
                            val sevCol = when (alert.severity) {
                                "CRITICAL" -> PrimeHighRed
                                "WARNING" -> PrimeGoldDark
                                else -> PrimeGreen
                            }
                            Card(
                                onClick = { viewModel.markAlertRead(alert.id) },
                                colors = CardDefaults.cardColors(containerColor = if (isRead) PrimeCardWhite else sevCol.copy(alpha = 0.08f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(alert.title, color = sevCol, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                        Text(if (isRead) "Read" else "Unread", color = PrimeTextLight, fontSize = 10.sp)
                                    }
                                    Text(alert.message, color = PrimeTextDark, fontSize = 11.5.sp)
                                    Text("Node: ${alert.nodeId} • Farmer: ${alert.farmerName ?: "Unassigned"} • ${alert.timestamp}", color = PrimeTextLight, fontSize = 10.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        Text("Open Monitoring ›", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.clickable { onOpenMonitoringForNode(alert.nodeId) })
                                        Text("Inspect Device ›", color = PrimeGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.clickable { onOpenDeviceDetails(alert.nodeId) })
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
private fun ReportMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = PrimeTextMedium, fontSize = 12.sp)
        Text(value, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
    }
}

@Composable
fun AdminReportsScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val schedules by viewModel.schedules.collectAsState()

    val validNpkDevices = devices.filter {
        it.sensorData.npk.nitrogen > 0 &&
            it.sensorData.npk.phosphorus > 0 &&
            it.sensorData.npk.potassium > 0
    }
    val lowNpk = validNpkDevices.count {
        val evaluation = SoilNutrientEvaluator.evaluate(it.sensorData.npk)
        evaluation.nStatus == NutrientStatus.LOW ||
            evaluation.pStatus == NutrientStatus.LOW ||
            evaluation.kStatus == NutrientStatus.LOW
    }
    val highNpk = validNpkDevices.count {
        val evaluation = SoilNutrientEvaluator.evaluate(it.sensorData.npk)
        evaluation.nStatus == NutrientStatus.HIGH ||
            evaluation.pStatus == NutrientStatus.HIGH ||
            evaluation.kStatus == NutrientStatus.HIGH
    }
    val connected = devices.count { it.connectivityStatus == ConnectivityStatus.ONLINE }
    val disconnected = devices.count { it.connectivityStatus == ConnectivityStatus.OFFLINE }
    val unknown = devices.count { it.connectivityStatus == ConnectivityStatus.UNKNOWN }
    val unmapped = devices.count { it.latitude == null || it.longitude == null }

    Column(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        SubPageTopBar("Reports and Trends", "Understand monitoring activity and conditions over time", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
            val reportSections = listOf(
                "Farmer Registration" to listOf(
                    "Registered accounts" to farmers.size.toString(),
                    "With assigned devices" to farmers.count { it.assignedNodeId != null }.toString(),
                    "Without assigned devices" to farmers.count { it.assignedNodeId == null }.toString()
                ),
                "Device Operations" to listOf(
                    "Registered devices" to devices.size.toString(),
                    "Connected" to connected.toString(),
                    "Disconnected" to disconnected.toString(),
                    "Status unknown" to unknown.toString(),
                    "Without known location" to unmapped.toString()
                ),
                "Nutrient Monitoring" to listOf(
                    "Farms with valid NPK" to validNpkDevices.size.toString(),
                    "Low or insufficient" to lowNpk.toString(),
                    "High or excessive" to highNpk.toString(),
                    "Active nutrient/sensor alerts" to alerts.size.toString()
                ),
                "Schedules & Recommendations" to listOf(
                    "Saved schedules" to schedules.size.toString(),
                    "Upcoming schedules" to schedules.count { viewModel.isScheduleUpcoming(it) }.toString(),
                    "Past schedules" to schedules.count { !viewModel.isScheduleUpcoming(it) }.toString()
                )
            )

            reportSections.forEach { (title, rows) ->
                item(key = title) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(title, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            HorizontalDivider(color = PrimeDivider)
                            rows.forEach { (label, value) -> ReportMetricRow(label, value) }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = PrimeGreenPale.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Report values are derived only from registered accounts, connected Firebase RTDB nodes, existing alerts, and saved local schedules. No yield, fertilizer-saving, or productivity claims are inferred.",
                        color = PrimeTextMedium,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AdminProfileAboutScreen(
    viewModel: AdminViewModel,
    onOpenMenu: () -> Unit,
    onViewFarmer: (String) -> Unit
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val isLoadingFarmers by viewModel.isLoadingFarmers.collectAsState()
    val farmersError by viewModel.farmersError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Matching Farmer Profile Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .background(Brush.verticalGradient(colors = listOf(PrimeGreenDark, PrimeGreen))),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(66.dp),
                    shape = CircleShape,
                    color = PrimeWhite,
                    shadowElevation = 3.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Administrator", tint = PrimeGreenDark, modifier = Modifier.size(38.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("PRIME Administrator", color = PrimeWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = CenturyGothicFontFamily)
                Text("Account: prime_admin", color = PrimeGreenPale, fontSize = 11.5.sp)
            }
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 6.dp).size(48.dp)
            ) {
                Icon(Icons.Filled.Menu, contentDescription = "Open management menu", tint = PrimeWhite)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Account Details Card
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account Details", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontFamily = CenturyGothicFontFamily, fontSize = 14.sp)
                HorizontalDivider(color = PrimeDivider)
                AdminAccountRow("Account Identifier", "prime_admin")
                AdminAccountRow("Display Name", "PRIME Administrator")
                AdminAccountRow("Assigned Role", "System Administrator")
                AdminAccountRow("Portal Access", "Monitoring, Farmers & Hardware Oversight")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // About PRIME Card (Preserving exact existing names & credits)
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "About PRIME",
                    color = PrimeGreenDark,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CenturyGothicFontFamily,
                    fontSize = 14.sp
                )
                Text(
                    text = "Palay Resource and Irrigation Monitoring for Fertilizer Efficiency",
                    color = PrimeGreen,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = PrimeDivider)
                Text("Developers:", color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = "• Reshallyn D. Mortel\n• Silwen Dellova Galos\n• Jefferson Naquita\n• Cecille Ariane Dela Peña",
                    color = PrimeTextMedium,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp
                )
                Text("Consultant:", color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("• AphelioS", color = PrimeTextMedium, fontSize = 12.5.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Verified System Information Card
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("System Information", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontFamily = CenturyGothicFontFamily, fontSize = 14.sp)
                HorizontalDivider(color = PrimeDivider)
                AdminAccountRow("Application Package", "com.wharzc.prime")
                AdminAccountRow("Application", "PRIME")
                AdminAccountRow("Application Version", "4.0")
                AdminAccountRow("Application Type", "Agricultural IoT Monitoring and Fertilizer Decision Support")
                AdminAccountRow("Account Directory", "Cloud Firestore (users)")
                AdminAccountRow("Telemetry Backend", "Firebase RTDB (devices/)")
                AdminAccountRow("Local Cache", "Room SQLite (prime_database)")
                AdminAccountRow("Mapping Engine", "Leaflet.js 1.9.4 + OSM / Esri / OpenTopoMap")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Registered Farmers",
                color = PrimeGreenDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CenturyGothicFontFamily
            )
            AdminRegisteredFarmersTable(
                farmers = farmers,
                isLoading = isLoadingFarmers,
                errorMessage = farmersError,
                onViewFarmer = onViewFarmer
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun AdminAccountRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PrimeTextLight, fontSize = 11.5.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, color = PrimeTextDark, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AdminLogoutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Log Out", color = PrimeTextDark, fontWeight = FontWeight.Bold, fontFamily = CenturyGothicFontFamily) },
        text = { Text("Are you sure you want to log out of the PRIME Admin Portal?", color = PrimeTextMedium) },
        containerColor = PrimeCardWhite,
        shape = RoundedCornerShape(16.dp),
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = PrimeErrorRed),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Log Out", color = PrimeWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PrimeGreenDark, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
