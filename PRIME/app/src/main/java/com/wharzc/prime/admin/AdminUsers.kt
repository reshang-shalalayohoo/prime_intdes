package com.wharzc.prime.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wharzc.prime.farmer.FarmerLeafletMap
import com.wharzc.prime.admin.AdminMultiDeviceLeafletMap
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AdminFarmerProfile
import com.wharzc.prime.viewmodel.AdminHardwareDevice
import com.wharzc.prime.viewmodel.AdminViewModel
import com.wharzc.prime.viewmodel.ConnectivityStatus
import com.wharzc.prime.viewmodel.FarmerPresenceStatus
import androidx.compose.foundation.BorderStroke
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AdminMapScreen(
    viewModel: AdminViewModel,
    onOpenDeviceDetails: (String) -> Unit = {},
    onOpenFarmerDetails: (String) -> Unit = {}
) {
    val devices by viewModel.devices.collectAsState()
    val isLoading by viewModel.isLoadingDevices.collectAsState()
    val error by viewModel.devicesError.collectAsState()
    val physicalDevices = remember(devices) {
        devices.filter { it.nodeId.isNotBlank() && it.nodeId != "PRIME-AndroidApp" }
            .distinctBy { it.nodeId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PrimeBgScreen),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Map",
                color = PrimeGreenDark,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CenturyGothicFontFamily
            )
        }
        when {
            physicalDevices.isEmpty() && isLoading -> item {
                Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimeGreen)
                }
            }
            physicalDevices.isEmpty() && error != null -> item {
                Text("Unable to load registered hardware. Please try again later.", color = PrimeErrorRed, fontSize = 12.sp)
            }
            physicalDevices.isEmpty() -> item {
                Text("No registered physical monitoring devices are available.", color = PrimeTextMedium, fontSize = 12.sp)
            }
            else -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, PrimeGreenDark.copy(alpha = 0.45f)),
                        color = PrimeCardWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdminMultiDeviceLeafletMap(
                            devices = physicalDevices,
                            onOpenDeviceDetails = onOpenDeviceDetails,
                            onOpenFarmerDetails = onOpenFarmerDetails,
                            showMapHeader = false,
                            showConnectivityFilters = false,
                            showUnmappedDevices = false,
                            mapHeight = 420.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                physicalDevices.forEach { device ->
                    item(key = "hardware-location-${device.nodeId}") {
                        AdminHardwareLocationDetailsCard(device)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminHardwareLocationDetailsCard(device: AdminHardwareDevice) {
    val latitudeValue = device.registeredLatitude ?: device.latitude
    val longitudeValue = device.registeredLongitude ?: device.longitude
    val coordinates = latitudeValue?.let { latitude ->
        longitudeValue?.let { longitude ->
            if (latitude in -90.0..90.0 && longitude in -180.0..180.0 && latitude != 0.0 && longitude != 0.0) {
                String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
            } else {
                null
            }
        }
    } ?: "Unavailable"
    val locationType = if (device.isLiveGps && device.registeredDeploymentAddress == null) {
        "Live GPS Position"
    } else {
        "Registered Hardware Location"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "Hardware Location Details",
                color = PrimeGreenDark,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CenturyGothicFontFamily
            )
            Text(
                "This location represents where the PRIME monitoring device is installed.",
                color = PrimeTextMedium,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
            HorizontalDivider(color = PrimeDivider)
            HardwareLocationInfoRow("Device Name", device.nodeId)
            HardwareLocationInfoRow("Device Type", device.hardwareModel)
            HardwareLocationInfoRow("Assigned Location", locationType)
            HardwareLocationInfoRow(
                "Deployment Address",
                (device.registeredDeploymentAddress ?: device.deploymentAddress)?.takeIf { it.isNotBlank() } ?: "Unavailable"
            )
            HardwareLocationInfoRow("Coordinates", coordinates)
            HardwareLocationInfoRow(
                "Connection Status",
                when (device.connectivityStatus) {
                    ConnectivityStatus.ONLINE -> "Connected"
                    ConnectivityStatus.OFFLINE -> "Disconnected"
                    ConnectivityStatus.UNKNOWN -> "Status Unknown"
                }
            )
            HardwareLocationInfoRow(
                "Last Activity",
                device.lastValidTimestamp.takeIf { it.isNotBlank() } ?: "Unavailable"
            )
        }
    }
}

@Composable
private fun HardwareLocationInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = PrimeTextLight, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = PrimeTextDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AdminRegisteredFarmersTable(
    farmers: List<AdminFarmerProfile>,
    isLoading: Boolean,
    errorMessage: String?,
    onViewFarmer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isLoading && farmers.isEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PrimeGreen)
        } else if (errorMessage != null && farmers.isEmpty()) {
            Text("Unable to load registered farmers. Please try again later.", color = PrimeErrorRed, fontSize = 12.sp)
        } else if (farmers.isEmpty()) {
            Text("No registered farmers found.", color = PrimeTextMedium, fontSize = 12.sp)
        } else {
            Surface(color = PrimeCardWhite, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("User", color = PrimeTextDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.5f))
                    Text("Role", color = PrimeTextDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                    Text("Action", color = PrimeTextDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                }
            }
            farmers.forEach { farmer ->
                Surface(color = PrimeCardWhite, shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            farmer.name,
                            color = PrimeTextDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.5f)
                        )
                        Text(
                            farmer.role.replaceFirstChar { it.uppercase() },
                            color = PrimeTextMedium,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            "View",
                            color = PrimeGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(0.6f).clickable { onViewFarmer(farmer.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUsersScreen(
    viewModel: AdminViewModel = viewModel(),
    selectedFarmerId: String? = null,
    onSelectFarmer: (String?) -> Unit = {},
    onOpenDeviceDetails: (String) -> Unit = {},
    onOpenMonitoringForNode: (String) -> Unit = {}
) {
    val farmers by viewModel.adminFarmers.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val isLoading by viewModel.isLoadingFarmers.collectAsState()
    val errorMsg by viewModel.farmersError.collectAsState()

    val selectedFarmer = remember(farmers, selectedFarmerId) {
        selectedFarmerId?.let { id -> farmers.find { it.id == id } }
    }

    if (selectedFarmer != null) {
        val assignedDevice = devices.find { it.nodeId == selectedFarmer.assignedNodeId }
        AdminFarmerDetailsScreen(
            farmer = selectedFarmer,
            assignedDevice = assignedDevice,
            viewModel = viewModel,
            onBack = { onSelectFarmer(null) },
            onOpenDeviceDetails = onOpenDeviceDetails,
            onOpenMonitoringForNode = onOpenMonitoringForNode
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredFarmers = remember(farmers, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        farmers.filter { farmer ->
            q.isBlank() ||
                farmer.name.lowercase(Locale.US).contains(q) ||
                farmer.email.lowercase(Locale.US).contains(q) ||
                (farmer.assignedNodeId?.lowercase(Locale.US)?.contains(q) == true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Registered Farmers",
                    color = PrimeGreenDark,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CenturyGothicFontFamily
                )
                Text(
                    text = "Registered farmer accounts and device assignments",
                    color = PrimeTextMedium,
                    fontSize = 11.5.sp
                )
            }
            Surface(shape = RoundedCornerShape(8.dp), color = PrimeGreenPale) {
                Text(
                    text = "${farmers.size} total",
                    color = PrimeGreenDark,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search farmer name, email, or account info...", fontSize = 12.5.sp, color = PrimeTextLight) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = PrimeGreenDark, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = PrimeTextLight, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PrimeCardWhite,
                unfocusedContainerColor = PrimeCardWhite,
                focusedBorderColor = PrimeGreen,
                unfocusedBorderColor = PrimeDivider
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        val physicalDevices = devices.filter { it.nodeId != "PRIME-AndroidApp" }
        if (physicalDevices.isNotEmpty()) {
            AdminMultiDeviceLeafletMap(
                devices = physicalDevices,
                showMapHeader = false,
                showConnectivityFilters = false,
                showUnmappedDevices = false,
                mapHeight = 360.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            isLoading && farmers.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimeGreen)
                }
            }
            errorMsg != null && farmers.isEmpty() -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = PrimeErrorRed, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = errorMsg ?: "Unable to load farmers.", color = PrimeTextDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            filteredFarmers.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (farmers.isEmpty()) "No registered farmers found." else "No farmers match the current search or filter.",
                        color = PrimeTextLight,
                        fontSize = 13.5.sp
                    )
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        Surface(
                            color = PrimeCardWhite,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("User", color = PrimeTextLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.5f))
                                Text("Role", color = PrimeTextLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                                Text("Action", color = PrimeTextLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                            }
                        }
                    }
                    items(filteredFarmers, key = { it.id }) { farmer ->
                        Surface(
                            color = PrimeCardWhite,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.5f)) {
                                    Text(farmer.name, color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(farmer.role.replaceFirstChar { it.uppercase() }, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.7f))
                                Text(
                                    "View",
                                    color = PrimeGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.weight(0.6f).clickable { onSelectFarmer(farmer.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFarmerDetailsScreen(
    farmer: AdminFarmerProfile,
    assignedDevice: AdminHardwareDevice?,
    viewModel: AdminViewModel,
    onBack: () -> Unit,
    onOpenDeviceDetails: (String) -> Unit,
    onOpenMonitoringForNode: (String) -> Unit
) {
    val nodeHistoryLogs by viewModel.nodeHistoryLogs.collectAsState()
    val schedules by viewModel.schedules.collectAsState()

    val dateFormat = remember { SimpleDateFormat("MM/dd/yyyy", Locale.US) }
    var selectedDate by remember { mutableStateOf(dateFormat.format(Calendar.getInstance().time)) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(assignedDevice?.nodeId, selectedDate) {
        assignedDevice?.nodeId?.let { nodeId ->
            viewModel.loadNodeHistoryForDate(nodeId, selectedDate)
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        selectedDate = dateFormat.format(Date(millis))
                    }
                    showDatePicker = false
                }) {
                    Text("OK", color = PrimeGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = PrimeTextLight)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
    ) {
        // Sub-page Back Header
        Surface(color = PrimeCardWhite, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    PrimeChevron(PrimeChevronDirection.BACK, PrimeGreenDark, "Back", fontSize = 24.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = farmer.name,
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Farmer Account & Hardware Overview", color = PrimeTextLight, fontSize = 11.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
            // 1. Account Information
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Account Information", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        HorizontalDivider(color = PrimeDivider)
                        FarmerInfoRow("Full Name", farmer.name)
                        FarmerInfoRow("Email", farmer.email)
                        FarmerInfoRow("Role", farmer.role.replaceFirstChar { it.uppercase() })
                        FarmerInfoRow("Account ID", farmer.id)
                        FarmerInfoRow("Auth Provider", farmer.authProvider.replaceFirstChar { it.uppercase() })
                        FarmerInfoRow("Assigned Node", farmer.assignedNodeId ?: "Unassigned")
                        FarmerInfoRow(
                            "Presence",
                            if (farmer.presenceStatus == FarmerPresenceStatus.UNAVAILABLE) "Unknown (Presence unavailable)" else farmer.presenceStatus.label
                        )
                    }
                }
            }

            // 2. Assigned Hardware Section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Assigned Hardware", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        if (assignedDevice == null) {
                            Surface(color = PrimeBgScreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (farmer.assignedNodeId == null) {
                                        "No monitoring device is assigned to this farmer account."
                                    } else {
                                        "The assigned monitoring device '${farmer.assignedNodeId}' is currently unavailable."
                                    },
                                    color = PrimeTextMedium,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            FarmerInfoRow("Device Name", assignedDevice.nodeId)
                            FarmerInfoRow("Device Type", assignedDevice.hardwareModel)
                            FarmerInfoRow(
                                "Connection Status",
                                when (assignedDevice.connectivityStatus) {
                                    ConnectivityStatus.ONLINE -> "Connected"
                                    ConnectivityStatus.OFFLINE -> "Disconnected"
                                    ConnectivityStatus.UNKNOWN -> "Status Unknown"
                                }
                            )
                            FarmerInfoRow("Last Activity", assignedDevice.lastValidTimestamp.ifBlank { "Unavailable" })
                            FarmerInfoRow("Assigned Location", assignedDevice.deploymentAddress ?: "Unavailable")

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenMonitoringForNode(assignedDevice.nodeId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimeGreenDark),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("View Monitoring", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onOpenDeviceDetails(assignedDevice.nodeId) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Device Details", color = PrimeGreenDark, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // If farmer has assigned hardware, show Sensor Readings, Fertilizer Recommendations, Historical Records & Map
            if (assignedDevice != null) {
                val data = assignedDevice.sensorData
                val hasNpk = data.npk.nitrogen > 0 &&
                    data.npk.phosphorus > 0 &&
                    data.npk.potassium > 0
                val eval = SoilNutrientEvaluator.evaluate(data.npk)

                // 3. Latest Sensor Readings & Nutrient Status
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Latest Sensor Readings & Status", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            HorizontalDivider(color = PrimeDivider)
                            FarmerInfoRow("Nitrogen (N)", "${data.npk.nitrogen} mg/kg (${eval.nStatus.label})")
                            FarmerInfoRow("Phosphorus (P)", "${data.npk.phosphorus} mg/kg (${eval.pStatus.label})")
                            FarmerInfoRow("Potassium (K)", "${data.npk.potassium} mg/kg (${eval.kStatus.label})")
                            FarmerInfoRow("Water Temperature", String.format(Locale.US, "%.1f °C", data.waterQuality.temperature))
                            FarmerInfoRow("Water Turbidity", "${data.waterQuality.turbidity.toInt()} NTU")
                            FarmerInfoRow("Water pH", String.format(Locale.US, "%.2f", data.waterQuality.pH))
                            FarmerInfoRow("Irrigation Water Level", String.format(Locale.US, "%.1f cm (%s)", data.waterLevel.distance, data.waterLevel.status))
                        }
                    }
                }

                // 4. Fertilizer Recommendations (using exact Farmer SoilNutrientEvaluator)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fertilizer Overview", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            if (!hasNpk) {
                                Text(
                                    text = "Recommendation unavailable: no valid NPK readings recorded for this device yet.",
                                    color = PrimeTextMedium,
                                    fontSize = 12.sp
                                )
                            } else {
                                Text("${eval.severity.badge} ${eval.headline}", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Timing: ${eval.urgencyNote}", color = PrimeTextMedium, fontSize = 11.5.sp)
                                Text(
                                    text = "Urea (46-0-0): ${SoilNutrientEvaluator.formatKg(eval.weights.ureaKg)} (${SoilNutrientEvaluator.formatSacks(eval.weights.ureaSacks50Kg())})",
                                    color = PrimeTextDark,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "Solophos (0-18-0): ${SoilNutrientEvaluator.formatKg(eval.weights.solophosKg)} (${SoilNutrientEvaluator.formatSacks(eval.weights.solophosSacks50Kg())})",
                                    color = PrimeTextDark,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "MOP (0-0-60): ${SoilNutrientEvaluator.formatKg(eval.weights.mopKg)} (${SoilNutrientEvaluator.formatSacks(eval.weights.mopSacks50Kg())})",
                                    color = PrimeTextDark,
                                    fontSize = 12.sp
                                )
                                Text(text = eval.whatIsHappening, color = PrimeTextMedium, fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                // 5. Historical Records for Selected Date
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
                                Text("Historical Records ($selectedDate)", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                TextButton(onClick = { showDatePicker = true }) {
                                    Text("Select Date", color = PrimeGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            if (nodeHistoryLogs.isEmpty()) {
                                Text("No historical monitoring logs recorded for $selectedDate.", color = PrimeTextLight, fontSize = 12.sp)
                            } else {
                                nodeHistoryLogs.take(5).forEach { log ->
                                    Surface(color = PrimeBgScreen, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(log.timeframe.ifBlank { log.time }, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                            Text(
                                                "NPK: ${log.avgN.toInt()}/${log.avgP.toInt()}/${log.avgK.toInt()} mg/kg • Temp: ${String.format(Locale.US, "%.1f", log.avgTemp)}°C • pH: ${String.format(Locale.US, "%.2f", log.avgPh)}",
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

                // 6. Hardware Deployment Location Map (only if node has coordinates)
                if (assignedDevice.latitude != null && assignedDevice.longitude != null) {
                    item {
                        FarmerLeafletMap(
                            latitude = assignedDevice.sensorData.location.latitude,
                            longitude = assignedDevice.sensorData.location.longitude,
                            locationName = assignedDevice.deploymentAddress ?: "Unknown Location",
                            deviceId = assignedDevice.nodeId
                        )
                    }
                }
            }

            // 7. Associated Schedules (read-only existing records)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Application Schedules", color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (schedules.isEmpty()) {
                            Text(
                                text = "No saved fertilizer schedules found in local Room SQLite.",
                                color = PrimeTextLight,
                                fontSize = 11.5.sp
                            )
                        } else {
                            Text(
                                text = "${schedules.size} schedule(s) exist in local Room SQLite, but the current record model has no farmer or node owner field. It cannot be safely attributed to this farmer.",
                                color = PrimeTextMedium,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmerInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = PrimeTextLight, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = PrimeTextDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
