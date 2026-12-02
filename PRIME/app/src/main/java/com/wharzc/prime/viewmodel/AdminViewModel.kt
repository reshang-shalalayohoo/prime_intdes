package com.wharzc.prime.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.wharzc.prime.data.FertilizerNotif
import com.wharzc.prime.data.PrimeDatabase
import com.wharzc.prime.model.FarmerUser
import com.wharzc.prime.model.LocationData
import com.wharzc.prime.model.NpkData
import com.wharzc.prime.model.SensorData
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.model.WaterLevelData
import com.wharzc.prime.model.WaterQualityData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

enum class ConnectivityStatus(val label: String) {
    ONLINE("Online"),
    OFFLINE("Offline"),
    UNKNOWN("Unknown")
}

enum class FarmerPresenceStatus(val label: String) {
    ONLINE("Online"),
    OFFLINE("Offline"),
    UNAVAILABLE("Unknown")
}

private const val PRIME_NODE1_CONFIGURED_ADDRESS = "Villapagasa, Bansud, Oriental Mindoro, Philippines"
private const val PRIME_NODE1_CONFIGURED_LATITUDE = 12.7924
private const val PRIME_NODE1_CONFIGURED_LONGITUDE = 121.4316

data class AdminFarmerProfile(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "farmer",
    val authProvider: String = "email",
    val assignedNodeId: String? = null,
    val presenceStatus: FarmerPresenceStatus = FarmerPresenceStatus.UNAVAILABLE,
    val lastActiveTimestamp: String? = null,
    val accountStatus: String = "Active",
    val registrationDate: String? = null
)

data class SensorComponentHealth(
    val name: String,
    val modelOrProtocol: String,
    val reportedReading: String,
    val status: String, // "Working", "Error", "Offline / Stale", "Unknown"
    val isHealthy: Boolean?,
    val isError: Boolean = false,
    val function: String = ""
)

data class AdminHardwareDevice(
    val nodeId: String = "",
    val assignedFarmerId: String? = null,
    val assignedFarmerName: String? = null,
    val hardwareModel: String = "Unknown",
    val connectivityStatus: ConnectivityStatus = ConnectivityStatus.UNKNOWN,
    val lastValidTimestamp: String = "",
    val sensorData: SensorData = SensorData(),
    val hasSensorError: Boolean = false,
    val sensorErrorSummary: String? = null,
    val deploymentAddress: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isLiveGps: Boolean = false,
    val isConfiguredLocation: Boolean = false,
    val components: List<SensorComponentHealth> = emptyList(),
    val registeredDeploymentAddress: String? = null,
    val registeredLatitude: Double? = null,
    val registeredLongitude: Double? = null
)

data class AdminAlertItem(
    val id: String,
    val title: String,
    val message: String,
    val nodeId: String,
    val farmerName: String?,
    val timestamp: String,
    val category: String, // "Nutrient", "Water", "Sensor Error", "Connectivity"
    val severity: String  // "CRITICAL", "WARNING", "INFO"
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val db = FirebaseFirestore.getInstance()
    private val rtdb = FirebaseDatabase.getInstance()
    private val notifDao = PrimeDatabase.getDatabase(application).notifDao()

    private val _farmers = MutableStateFlow<List<FarmerUser>>(emptyList())
    val farmers: StateFlow<List<FarmerUser>> = _farmers.asStateFlow()

    private val _adminFarmers = MutableStateFlow<List<AdminFarmerProfile>>(emptyList())
    val adminFarmers: StateFlow<List<AdminFarmerProfile>> = _adminFarmers.asStateFlow()

    private val _devices = MutableStateFlow<List<AdminHardwareDevice>>(emptyList())
    val devices: StateFlow<List<AdminHardwareDevice>> = _devices.asStateFlow()

    private val _schedules = MutableStateFlow<List<FertilizerNotif>>(emptyList())
    val schedules: StateFlow<List<FertilizerNotif>> = _schedules.asStateFlow()

    private val _alerts = MutableStateFlow<List<AdminAlertItem>>(emptyList())
    val alerts: StateFlow<List<AdminAlertItem>> = _alerts.asStateFlow()

    private val _readAlertIds = MutableStateFlow<Set<String>>(emptySet())
    val readAlertIds: StateFlow<Set<String>> = _readAlertIds.asStateFlow()

    private val _nodeHistoryLogs = MutableStateFlow<List<HourlyAverage>>(emptyList())
    val nodeHistoryLogs: StateFlow<List<HourlyAverage>> = _nodeHistoryLogs.asStateFlow()

    private val _weeklyHistoryLogs = MutableStateFlow<List<HourlyAverage>>(emptyList())
    val weeklyHistoryLogs: StateFlow<List<HourlyAverage>> = _weeklyHistoryLogs.asStateFlow()

    private val _systemTrendLogs = MutableStateFlow<List<HourlyAverage>>(emptyList())
    val systemTrendLogs: StateFlow<List<HourlyAverage>> = _systemTrendLogs.asStateFlow()

    private val _isLoadingSystemTrend = MutableStateFlow(false)
    val isLoadingSystemTrend: StateFlow<Boolean> = _isLoadingSystemTrend.asStateFlow()

    private val _systemTrendError = MutableStateFlow<String?>(null)
    val systemTrendError: StateFlow<String?> = _systemTrendError.asStateFlow()

    private val _maintenanceHistoryLogs = MutableStateFlow<List<HourlyAverage>>(emptyList())
    val maintenanceHistoryLogs: StateFlow<List<HourlyAverage>> = _maintenanceHistoryLogs.asStateFlow()

    private val _isLoadingMaintenanceHistory = MutableStateFlow(false)
    val isLoadingMaintenanceHistory: StateFlow<Boolean> = _isLoadingMaintenanceHistory.asStateFlow()

    private val _maintenanceHistoryError = MutableStateFlow<String?>(null)
    val maintenanceHistoryError: StateFlow<String?> = _maintenanceHistoryError.asStateFlow()

    private val _isLoadingFarmers = MutableStateFlow(true)
    val isLoadingFarmers: StateFlow<Boolean> = _isLoadingFarmers.asStateFlow()

    private val _isLoadingDevices = MutableStateFlow(true)
    val isLoadingDevices: StateFlow<Boolean> = _isLoadingDevices.asStateFlow()

    private val _isLoadingHistory = MutableStateFlow(false)
    val isLoadingHistory: StateFlow<Boolean> = _isLoadingHistory.asStateFlow()

    private val _farmersError = MutableStateFlow<String?>(null)
    val farmersError: StateFlow<String?> = _farmersError.asStateFlow()

    private val _devicesError = MutableStateFlow<String?>(null)
    val devicesError: StateFlow<String?> = _devicesError.asStateFlow()

    private val _historyError = MutableStateFlow<String?>(null)
    val historyError: StateFlow<String?> = _historyError.asStateFlow()

    private var firestoreRegistration: ListenerRegistration? = null
    private var devicesListener: ValueEventListener? = null
    private var devicesRefPath: String = "devices"
    private var singleNodeFallbackListener: ValueEventListener? = null
    private var historyListener: ValueEventListener? = null
    private var historyListenerPath: String? = null
    private var weeklyHistoryListener: ValueEventListener? = null
    private var weeklyHistoryListenerPath: String? = null
    private var systemTrendRequestId = 0
    private var maintenanceHistoryRequestId = 0

    private var rawFarmerDocs: List<AdminFarmerProfile> = emptyList()
    private var rawDeviceSnapshots: Map<String, DataSnapshot> = emptyMap()

    private val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.US)

    private val dailyTimeframes = listOf(
        "00:00 - 03:00",
        "03:00 - 06:00",
        "06:00 - 09:00",
        "09:00 - 12:00",
        "12:00 - 15:00",
        "15:00 - 18:00",
        "18:00 - 21:00",
        "21:00 - 00:00"
    )

    init {
        startFirestoreFarmerListener()
        startRtdbDevicesListener()
        observeLocalSchedules()
    }

    private fun startFirestoreFarmerListener() {
        _isLoadingFarmers.value = true
        _farmersError.value = null

        firestoreRegistration = db.collection("users")
            .whereEqualTo("role", "farmer")
            .addSnapshotListener { snapshot, error ->
                _isLoadingFarmers.value = false
                if (error != null) {
                    _farmersError.value = error.localizedMessage ?: "Failed to load registered farmers."
                    Log.e("AdminVM", "Firestore farmers listener error: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    _farmersError.value = null
                    val simpleList = mutableListOf<FarmerUser>()
                    val detailedList = mutableListOf<AdminFarmerProfile>()

                    for (doc in snapshot.documents) {
                        val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Unknown"
                        val email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: "No Email"
                        val role = doc.getString("role") ?: "farmer"
                        val authProvider = doc.getString("authProvider") ?: "email"

                        // Inspect ONLY genuinely existing assignment fields; never invent assignments
                        val assignedNode = doc.getString("assignedNode")
                            ?: doc.getString("deviceId")
                            ?: doc.getString("nodeId")

                        // Inspect ONLY genuine presence fields if they exist
                        val presenceBool = doc.getBoolean("isOnline")
                        val presenceStr = doc.getString("presence") ?: doc.getString("onlineStatus")
                        val presenceStatus = when {
                            presenceBool == true || presenceStr.equals("online", ignoreCase = true) -> FarmerPresenceStatus.ONLINE
                            presenceBool == false || presenceStr.equals("offline", ignoreCase = true) -> FarmerPresenceStatus.OFFLINE
                            else -> FarmerPresenceStatus.UNAVAILABLE
                        }
                        val lastSeen = doc.getString("lastSeen")
                            ?: doc.getTimestamp("lastActiveAt")?.toDate()?.let {
                                SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(it)
                            }
                        val accountStatus = doc.getString("accountStatus") ?: "Registered"
                        val registrationDate = doc.getTimestamp("createdAt")?.toDate()?.let {
                            SimpleDateFormat("MMM d, yyyy", Locale.US).format(it)
                        }

                        simpleList.add(FarmerUser(id = doc.id, name = name, email = email))
                        detailedList.add(
                            AdminFarmerProfile(
                                id = doc.id,
                                name = name,
                                email = email,
                                role = role,
                                authProvider = authProvider,
                                assignedNodeId = assignedNode?.takeIf { it.isNotBlank() },
                                presenceStatus = presenceStatus,
                                lastActiveTimestamp = lastSeen,
                                accountStatus = accountStatus,
                                registrationDate = registrationDate
                            )
                        )
                    }

                    _farmers.value = simpleList
                    rawFarmerDocs = detailedList
                    reconcileRelationshipsAndState()
                }
            }
    }

    private fun startRtdbDevicesListener() {
        _isLoadingDevices.value = true
        _devicesError.value = null

        val devicesRef = rtdb.getReference("devices")
        devicesRefPath = "devices"
        devicesListener = devicesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _isLoadingDevices.value = false
                _devicesError.value = null
                val map = linkedMapOf<String, DataSnapshot>()
                for (child in snapshot.children) {
                    val key = child.key ?: continue
                    if (isPhysicalMonitoringNode(key, child)) {
                        map[key] = child
                    }
                }
                rawDeviceSnapshots = map
                reconcileRelationshipsAndState()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("AdminVM", "Root devices listener failed (${error.message}), falling back to devices/PrimeNode1")
                startPrimeNode1FallbackListener()
            }
        })
    }

    private fun startPrimeNode1FallbackListener() {
        val nodeRef = rtdb.getReference("devices/PrimeNode1")
        singleNodeFallbackListener = nodeRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _isLoadingDevices.value = false
                if (snapshot.exists()) {
                    _devicesError.value = null
                    rawDeviceSnapshots = mapOf("PrimeNode1" to snapshot)
                } else {
                    rawDeviceSnapshots = emptyMap()
                }
                reconcileRelationshipsAndState()
            }

            override fun onCancelled(error: DatabaseError) {
                _isLoadingDevices.value = false
                _devicesError.value = error.message
                Log.e("AdminVM", "Fallback PrimeNode1 listener cancelled: ${error.message}")
            }
        })
    }

    private fun observeLocalSchedules() {
        viewModelScope.launch {
            notifDao.getAllNotifs().collect { list ->
                _schedules.value = list
            }
        }
    }

    private fun isPhysicalMonitoringNode(nodeId: String, snapshot: DataSnapshot): Boolean {
        val normalizedId = nodeId.lowercase(Locale.US)
        if (normalizedId in setOf("prime-androidapp", "androidapp", "app")) return false
        if (nodeId == "PrimeNode1") return snapshot.exists()

        val hasSensorPayload = snapshot.hasChild("npk") ||
            snapshot.hasChild("waterQuality") ||
            snapshot.hasChild("waterLevel")
        val hasHardwareMarker = snapshot.hasChild("hardwareModel") ||
            snapshot.hasChild("deviceModel") ||
            snapshot.hasChild("esp32")
        return hasSensorPayload || hasHardwareMarker
    }

    private fun reconcileRelationshipsAndState() {
        val farmerById = rawFarmerDocs.associateBy { it.id }
        val farmerByEmail = rawFarmerDocs.associateBy { it.email.lowercase(Locale.US) }

        val deviceToFarmerId = mutableMapOf<String, String>()
        rawFarmerDocs.forEach { farmer ->
            farmer.assignedNodeId?.let { nodeId ->
                deviceToFarmerId[nodeId] = farmer.id
            }
        }

        val builtDevices = mutableListOf<AdminHardwareDevice>()
        val builtAlerts = mutableListOf<AdminAlertItem>()

        for ((nodeId, snap) in rawDeviceSnapshots) {
            val sensorData = parseSensorDataSafely(snap)
            val ownerIdField = snap.child("farmerId").getValue(String::class.java)
                ?: snap.child("userId").getValue(String::class.java)
                ?: snap.child("ownerId").getValue(String::class.java)
            val ownerEmailField = snap.child("farmerEmail").getValue(String::class.java)
                ?: snap.child("ownerEmail").getValue(String::class.java)

            val resolvedFarmerId = ownerIdField?.takeIf { it.isNotBlank() }
                ?: ownerEmailField?.let { farmerByEmail[it.lowercase(Locale.US)]?.id }
                ?: deviceToFarmerId[nodeId]

            if (resolvedFarmerId != null) {
                deviceToFarmerId[nodeId] = resolvedFarmerId
            }

            val resolvedFarmerName = resolvedFarmerId?.let { farmerById[it]?.name }
                ?: ownerEmailField?.let { farmerByEmail[it.lowercase(Locale.US)]?.name }

            val connectivity = determineDeviceConnectivity(snap, sensorData)
            val waterStatus = sensorData.waterLevel.status
            val waterDist = sensorData.waterLevel.distance
            val hasWaterSensorErr = waterDist >= 999.0 || waterDist < 0.0 ||
                    waterStatus.contains("ERROR", ignoreCase = true)

            val storedModel = snap.child("hardwareModel").getValue(String::class.java)
                ?: snap.child("model").getValue(String::class.java)
                ?: if (nodeId == "PrimeNode1") "PRIME Monitoring Device (ESP32)" else "Unknown"

            // Coordinates & Deployment Location rules:
            // - Only use valid stored live GPS if lat/lon != 0
            // - Only associate Villapagasa configured fallback with PrimeNode1 (which is configured for Villapagasa)
            val rawLat = sensorData.location.latitude
            val rawLon = sensorData.location.longitude
            val hasValidLiveGps = connectivity == ConnectivityStatus.ONLINE &&
                    rawLat in -90.0..90.0 && rawLat != 0.0 &&
                    rawLon in -180.0..180.0 && rawLon != 0.0

            val rtdbAddress = if (sensorData.location.city.isNotBlank() &&
                !sensorData.location.city.equals("Loading...", ignoreCase = true)
            ) {
                listOf(sensorData.location.barangay, sensorData.location.city)
                    .filter { it.isNotBlank() && !it.equals("Loading...", ignoreCase = true) }
                    .joinToString(", ")
            } else null

            val resolvedLat: Double?
            val resolvedLon: Double?
            val resolvedAddress: String?
            val isConfiguredLoc: Boolean

            when {
                hasValidLiveGps -> {
                    resolvedLat = rawLat
                    resolvedLon = rawLon
                    resolvedAddress = rtdbAddress ?: "GPS Coordinates ($rawLat, $rawLon)"
                    isConfiguredLoc = false
                }
                nodeId == "PrimeNode1" -> {
                    // Verified coordinates for PrimeNode1's configured deployment site in Villapagasa, Bansud, Oriental Mindoro
                    resolvedLat = PRIME_NODE1_CONFIGURED_LATITUDE
                    resolvedLon = PRIME_NODE1_CONFIGURED_LONGITUDE
                    resolvedAddress = PRIME_NODE1_CONFIGURED_ADDRESS
                    isConfiguredLoc = true
                }
                else -> {
                    resolvedLat = null
                    resolvedLon = null
                    resolvedAddress = rtdbAddress
                    isConfiguredLoc = false
                }
            }

            val components = buildSensorComponents(sensorData, connectivity, hasWaterSensorErr, hasValidLiveGps)

            val errorReasons = buildList {
                if (hasWaterSensorErr) {
                    add("Water level sensor reported an error (${if (waterDist >= 999.0) "no distance detected" else waterStatus})")
                }
                if (connectivity == ConnectivityStatus.OFFLINE) add("Device is disconnected or has not reported recently")
            }

            val device = AdminHardwareDevice(
                nodeId = nodeId,
                assignedFarmerId = resolvedFarmerId,
                assignedFarmerName = resolvedFarmerName,
                hardwareModel = storedModel,
                connectivityStatus = connectivity,
                lastValidTimestamp = sensorData.timestamp,
                sensorData = sensorData,
                hasSensorError = hasWaterSensorErr,
                sensorErrorSummary = if (errorReasons.isEmpty()) null else errorReasons.joinToString(" • "),
                deploymentAddress = resolvedAddress,
                latitude = resolvedLat,
                longitude = resolvedLon,
                isLiveGps = hasValidLiveGps,
                isConfiguredLocation = isConfiguredLoc,
                components = components,
                registeredDeploymentAddress = if (nodeId == "PrimeNode1") {
                    PRIME_NODE1_CONFIGURED_ADDRESS
                } else {
                    null
                },
                registeredLatitude = if (nodeId == "PrimeNode1") PRIME_NODE1_CONFIGURED_LATITUDE else null,
                registeredLongitude = if (nodeId == "PrimeNode1") PRIME_NODE1_CONFIGURED_LONGITUDE else null
            )
            builtDevices.add(device)

            builtAlerts.addAll(generateAlertsForDevice(device))
        }

        // Map back farmer assignedNodeId only from genuine links
        val reconciledFarmers = rawFarmerDocs.map { farmer ->
            val linkedNode = farmer.assignedNodeId
                ?: deviceToFarmerId.entries.firstOrNull { it.value == farmer.id }?.key
            farmer.copy(assignedNodeId = linkedNode)
        }

        _adminFarmers.value = reconciledFarmers
        _devices.value = builtDevices
        _alerts.value = builtAlerts
    }

    private fun parseSensorDataSafely(snap: DataSnapshot): SensorData {
        return try {
            snap.getValue(SensorData::class.java) ?: SensorData()
        } catch (e: Exception) {
            Log.e("AdminVM", "Failed parsing node ${snap.key}: ${e.message}")
            val ts = snap.child("timestamp").value?.toString() ?: ""
            val n = (snap.child("npk/nitrogen").value as? Number)?.toInt() ?: 0
            val p = (snap.child("npk/phosphorus").value as? Number)?.toInt() ?: 0
            val k = (snap.child("npk/potassium").value as? Number)?.toInt() ?: 0
            val temp = (snap.child("waterQuality/temperature").value as? Number)?.toDouble() ?: 0.0
            val ph = (snap.child("waterQuality/pH").value as? Number)?.toDouble() ?: 0.0
            val turb = (snap.child("waterQuality/turbidity").value as? Number)?.toDouble() ?: 0.0
            val dist = (snap.child("waterLevel/distance").value as? Number)?.toDouble() ?: 0.0
            val wlStatus = snap.child("waterLevel/status").value?.toString() ?: "UNKNOWN"
            val brgy = snap.child("location/barangay").value?.toString() ?: ""
            val city = snap.child("location/city").value?.toString() ?: ""
            val lat = (snap.child("location/latitude").value as? Number)?.toDouble() ?: 0.0
            val lon = (snap.child("location/longitude").value as? Number)?.toDouble() ?: 0.0

            SensorData(
                timestamp = ts,
                npk = NpkData(n, p, k),
                waterQuality = WaterQualityData(temp, ph, turb),
                waterLevel = WaterLevelData(dist, wlStatus),
                location = LocationData(brgy, city, lat, lon)
            )
        }
    }

    /**
     * Evaluates device connectivity from explicit heartbeat/online flags and timestamp recency.
     * Old stored Firebase data is NEVER treated as online without fresh timestamp or explicit heartbeat.
     */
    private fun determineDeviceConnectivity(snap: DataSnapshot, data: SensorData): ConnectivityStatus {
        val explicitOnline = snap.child("online").getValue(Boolean::class.java)
            ?: snap.child("isOnline").getValue(Boolean::class.java)
        val explicitStatus = snap.child("status").getValue(String::class.java)
            ?: snap.child("deviceStatus").getValue(String::class.java)
        val wlStatus = data.waterLevel.status

        if (explicitOnline == false ||
            explicitStatus.equals("offline", ignoreCase = true) ||
            wlStatus.contains("Offline", ignoreCase = true)
        ) {
            return ConnectivityStatus.OFFLINE
        }

        val tsMs = parseTimestampMillis(data.timestamp)
        val nowMs = System.currentTimeMillis()
        if (tsMs != null) {
            val ageMinutes = (nowMs - tsMs) / 60_000L
            return if (ageMinutes in -5..15) {
                ConnectivityStatus.ONLINE
            } else {
                ConnectivityStatus.OFFLINE
            }
        }

        // If explicit online boolean is set without timestamp parse, treat conservatively
        if (explicitOnline == true || explicitStatus.equals("online", ignoreCase = true)) {
            return ConnectivityStatus.ONLINE
        }

        return ConnectivityStatus.UNKNOWN
    }

    private fun parseTimestampMillis(ts: String): Long? {
        if (ts.isBlank()) return null
        val trimmed = ts.trim()

        trimmed.toLongOrNull()?.let { numeric ->
            return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
        }

        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "MM/dd/yyyy HH:mm:ss",
            "MM/dd/yyyy hh:mm a",
            "MM/dd/yyyy h:mm a",
            "MM/dd/yyyy HH:mm",
            "MMM d, yyyy h:mm a"
        )
        for (pattern in patterns) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.US).parse(trimmed)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun buildSensorComponents(
        data: SensorData,
        connectivity: ConnectivityStatus,
        hasWaterSensorErr: Boolean,
        hasValidLiveGps: Boolean
    ): List<SensorComponentHealth> {
        val isNodeOffline = connectivity == ConnectivityStatus.OFFLINE
        val hasNpk = data.npk.nitrogen > 0 &&
            data.npk.phosphorus > 0 &&
            data.npk.potassium > 0
        val hasTemp = data.waterQuality.temperature > 0.0
        val hasPh = data.waterQuality.pH > 0.0 && data.waterQuality.pH <= 14.0
        val hasTurb = data.waterQuality.turbidity > 0.0

        return listOf(
            SensorComponentHealth(
                name = "ESP32 Microcontroller",
                modelOrProtocol = "Wireless monitoring controller",
                reportedReading = if (data.timestamp.isNotBlank()) "Last sync: ${data.timestamp}" else "No timestamp recorded",
                function = "Collects sensor readings and sends them over the device's wireless connection.",
                status = when (connectivity) {
                    ConnectivityStatus.ONLINE -> "Online"
                    ConnectivityStatus.OFFLINE -> "Offline"
                    ConnectivityStatus.UNKNOWN -> "Unknown"
                },
                isHealthy = when (connectivity) {
                    ConnectivityStatus.ONLINE -> true
                    ConnectivityStatus.OFFLINE -> false
                    ConnectivityStatus.UNKNOWN -> null
                }
            ),
            SensorComponentHealth(
                name = "Soil NPK Sensor",
                modelOrProtocol = "Soil nutrient probe",
                reportedReading = if (hasNpk) "N:${data.npk.nitrogen} P:${data.npk.phosphorus} K:${data.npk.potassium} mg/kg" else "No reading recorded",
                function = "Measures soil nitrogen, phosphorus, and potassium levels.",
                status = when {
                    !hasNpk -> "Unknown"
                    isNodeOffline -> "Stale (Node Offline)"
                    else -> "Reporting"
                },
                isHealthy = if (hasNpk && !isNodeOffline) true else null
            ),
            SensorComponentHealth(
                name = "Water Temperature Probe",
                modelOrProtocol = "Water temperature probe",
                reportedReading = if (hasTemp) String.format(Locale.US, "%.1f °C", data.waterQuality.temperature) else "No reading recorded",
                function = "Measures the temperature of the monitored water.",
                status = when {
                    !hasTemp -> "Unknown"
                    isNodeOffline -> "Stale (Node Offline)"
                    else -> "Reporting"
                },
                isHealthy = if (hasTemp && !isNodeOffline) true else null
            ),
            SensorComponentHealth(
                name = "Water pH Sensor",
                modelOrProtocol = "Water pH probe",
                reportedReading = if (data.waterQuality.pH > 0.0) String.format(Locale.US, "pH %.2f", data.waterQuality.pH) else "No reading recorded",
                function = "Measures water acidity or alkalinity.",
                status = when {
                    data.waterQuality.pH == 0.0 -> "Unknown"
                    data.waterQuality.pH < 0.0 || data.waterQuality.pH > 14.0 -> "Out of Range"
                    isNodeOffline -> "Stale (Node Offline)"
                    else -> "Reporting"
                },
                isHealthy = if (hasPh && !isNodeOffline) true else if (!hasPh && data.waterQuality.pH != 0.0) false else null,
                isError = data.waterQuality.pH < 0.0 || data.waterQuality.pH > 14.0
            ),
            SensorComponentHealth(
                name = "Optical Turbidity Sensor",
                modelOrProtocol = "Water clarity sensor",
                reportedReading = if (hasTurb) "${data.waterQuality.turbidity.toInt()} NTU" else "No reading recorded",
                function = "Measures water clarity using turbidity.",
                status = when {
                    !hasTurb -> "Unknown"
                    isNodeOffline -> "Stale (Node Offline)"
                    else -> "Reporting"
                },
                isHealthy = if (hasTurb && !isNodeOffline) true else null
            ),
            SensorComponentHealth(
                name = "Ultrasonic Water Level Sensor",
                modelOrProtocol = "Water level sensor",
                reportedReading = if (hasWaterSensorErr) {
                    "Error (${data.waterLevel.distance} cm / ${data.waterLevel.status})"
                } else if (data.waterLevel.distance > 0.0) {
                    String.format(Locale.US, "%.1f cm", data.waterLevel.distance)
                } else {
                    "No reading recorded"
                },
                function = "Measures the distance to the water surface.",
                status = when {
                    hasWaterSensorErr -> "Sensor Error"
                    data.waterLevel.distance <= 0.0 -> "Unknown"
                    isNodeOffline -> "Stale (Node Offline)"
                    else -> "Reporting"
                },
                isHealthy = if (!hasWaterSensorErr && data.waterLevel.distance > 0.0 && !isNodeOffline) true else if (hasWaterSensorErr) false else null,
                isError = hasWaterSensorErr
            ),
            SensorComponentHealth(
                name = "GPS Location Module",
                modelOrProtocol = "Location receiver",
                reportedReading = if (hasValidLiveGps) {
                    String.format(Locale.US, "%.4f, %.4f", data.location.latitude, data.location.longitude)
                } else {
                    "No live GPS lock (0.0, 0.0)"
                },
                function = "Provides the monitoring node's live deployment coordinates when available.",
                status = if (hasValidLiveGps) "Live GPS" else "Unavailable / Configured Only",
                isHealthy = if (hasValidLiveGps) true else null
            )
        )
    }

    private fun generateAlertsForDevice(device: AdminHardwareDevice): List<AdminAlertItem> {
        val list = mutableListOf<AdminAlertItem>()
        val data = device.sensorData
        val ts = device.lastValidTimestamp.ifBlank { "No timestamp" }

        if (device.connectivityStatus == ConnectivityStatus.OFFLINE) {
            list.add(
                AdminAlertItem(
                    id = "${device.nodeId}_offline",
                    title = "${device.nodeId} Offline",
                    message = "Hardware node has no active recent telemetry heartbeat. Last reading: $ts.",
                    nodeId = device.nodeId,
                    farmerName = device.assignedFarmerName,
                    timestamp = ts,
                    category = "Connectivity",
                    severity = "WARNING"
                )
            )
        }

        if (device.hasSensorError) {
            list.add(
                AdminAlertItem(
                    id = "${device.nodeId}_wl_error",
                    title = "Ultrasonic Sensor Error (${device.nodeId})",
                    message = "Water level reading invalid (${data.waterLevel.distance} cm, status: ${data.waterLevel.status}).",
                    nodeId = device.nodeId,
                    farmerName = device.assignedFarmerName,
                    timestamp = ts,
                    category = "Sensor Error",
                    severity = "CRITICAL"
                )
            )
        } else if (data.waterLevel.distance > 40.0) {
            list.add(
                AdminAlertItem(
                    id = "${device.nodeId}_wl_low",
                    title = "Low Irrigation Water Level (${device.nodeId})",
                    message = "Surface-to-water distance is ${String.format(Locale.US, "%.1f", data.waterLevel.distance)} cm.",
                    nodeId = device.nodeId,
                    farmerName = device.assignedFarmerName,
                    timestamp = ts,
                    category = "Water",
                    severity = "WARNING"
                )
            )
        }

        if (data.waterQuality.pH > 0.0 && data.waterQuality.pH < 6.0) {
            list.add(
                AdminAlertItem(
                    id = "${device.nodeId}_ph_acidic",
                    title = "Acidic Water Detected (${device.nodeId})",
                    message = "Water pH is ${String.format(Locale.US, "%.2f", data.waterQuality.pH)} (optimal: 6.0–7.5).",
                    nodeId = device.nodeId,
                    farmerName = device.assignedFarmerName,
                    timestamp = ts,
                    category = "Water",
                    severity = "WARNING"
                )
            )
        }

        if (data.waterQuality.turbidity > 250.0) {
            list.add(
                AdminAlertItem(
                    id = "${device.nodeId}_turbidity",
                    title = "High Water Turbidity (${device.nodeId})",
                    message = "Turbidity measured at ${data.waterQuality.turbidity.toInt()} NTU (>250 NTU).",
                    nodeId = device.nodeId,
                    farmerName = device.assignedFarmerName,
                    timestamp = ts,
                    category = "Water",
                    severity = "WARNING"
                )
            )
        }

        val hasAnyNpk = data.npk.nitrogen > 0 &&
            data.npk.phosphorus > 0 &&
            data.npk.potassium > 0
        if (hasAnyNpk) {
            val eval = SoilNutrientEvaluator.evaluate(data.npk)
            if (eval.severity.name == "CRITICAL" || eval.severity.name == "WARNING") {
                list.add(
                    AdminAlertItem(
                        id = "${device.nodeId}_npk_alert",
                        title = "Soil Nutrient Alert (${device.nodeId})",
                        message = "${eval.headline}. ${eval.simpleStep}",
                        nodeId = device.nodeId,
                        farmerName = device.assignedFarmerName,
                        timestamp = ts,
                        category = "Nutrient",
                        severity = eval.severity.name
                    )
                )
            }
        }

        return list
    }

    fun markAlertRead(id: String) {
        _readAlertIds.value = _readAlertIds.value + id
    }

    fun markAllAlertsRead() {
        _readAlertIds.value = _alerts.value.map { it.id }.toSet()
    }

    /**
     * Loads real historical records from Firebase RTDB devices/<nodeId>/history for the exact selected date.
     * Never substitutes records from other dates when empty.
     */
    fun loadNodeHistoryForDate(nodeId: String, targetDate: String) {
        historyListener?.let { l ->
            historyListenerPath?.let { path -> rtdb.getReference(path).removeEventListener(l) }
        }
        _isLoadingHistory.value = true
        _historyError.value = null

        val path = "devices/$nodeId/history"
        historyListenerPath = path
        historyListener = rtdb.getReference(path)
            .orderByChild("date")
            .equalTo(targetDate)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    _isLoadingHistory.value = false
                    _historyError.value = null
                    val parsed = mutableListOf<HourlyAverage>()
                    for (child in snapshot.children) {
                        val log = child.getValue(HourlyAverage::class.java)
                        if (log != null) {
                            parsed.add(enrichLog(log))
                        }
                    }
                    _nodeHistoryLogs.value = parsed.sortedBy { it.timeframe.ifBlank { it.time } }
                }

                override fun onCancelled(error: DatabaseError) {
                    _isLoadingHistory.value = false
                    _historyError.value = error.message
                    _nodeHistoryLogs.value = emptyList()
                }
            })
    }

    /**
     * Loads all history records for the selected node up to recent 100 entries for Daily/Weekly trend aggregation.
     */
    fun loadNodeTrendRange(nodeId: String) {
        weeklyHistoryListener?.let { l ->
            weeklyHistoryListenerPath?.let { path -> rtdb.getReference(path).removeEventListener(l) }
        }
        val path = "devices/$nodeId/history"
        weeklyHistoryListenerPath = path
        weeklyHistoryListener = rtdb.getReference(path)
            .limitToLast(120)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val parsed = mutableListOf<HourlyAverage>()
                    for (child in snapshot.children) {
                        val log = child.getValue(HourlyAverage::class.java)
                        if (log != null && !log.isOffline) {
                            parsed.add(enrichLog(log))
                        }
                    }
                    _weeklyHistoryLogs.value = parsed
                }

                override fun onCancelled(error: DatabaseError) {
                    _weeklyHistoryLogs.value = emptyList()
                }
            })
    }

    fun loadMaintenanceHistory(nodeId: String) {
        val requestId = ++maintenanceHistoryRequestId
        _maintenanceHistoryLogs.value = emptyList()
        _maintenanceHistoryError.value = null
        _isLoadingMaintenanceHistory.value = true

        rtdb.getReference("devices/$nodeId/history")
            .limitToLast(120)
            .get()
            .addOnSuccessListener { snapshot ->
                if (requestId != maintenanceHistoryRequestId) return@addOnSuccessListener
                _maintenanceHistoryLogs.value = snapshot.children
                    .mapNotNull { it.getValue(HourlyAverage::class.java) }
                    .sortedWith(
                        compareBy<HourlyAverage> { maintenanceLogTimestamp(it) ?: Long.MAX_VALUE }
                            .thenBy { it.date }
                            .thenBy { it.time }
                    )
                _isLoadingMaintenanceHistory.value = false
            }
            .addOnFailureListener { error ->
                if (requestId != maintenanceHistoryRequestId) return@addOnFailureListener
                Log.e("AdminVM", "Failed to load maintenance history for $nodeId: ${error.message}", error)
                _maintenanceHistoryLogs.value = emptyList()
                _maintenanceHistoryError.value =
                    error.localizedMessage ?: "Unable to load component history."
                _isLoadingMaintenanceHistory.value = false
            }
    }

    private fun maintenanceLogTimestamp(log: HourlyAverage): Long? {
        val time = log.time.ifBlank { log.timeframe.substringBefore(" - ") }
        val patterns = listOf("MM/dd/yyyy H:mm", "MM/dd/yyyy HH:mm", "MM/dd/yyyy H:mm:ss", "MM/dd/yyyy HH:mm:ss")
        for (pattern in patterns) {
            val format = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("Asia/Manila")
            }
            try {
                return format.parse("${log.date} $time")?.time
            } catch (_: java.text.ParseException) {
                continue
            }
        }
        return null
    }

    fun loadSystemTrendForDate(targetDate: String, interval: com.wharzc.prime.farmer.AnalysisInterval) {
        val requestId = ++systemTrendRequestId
        val nodes = _devices.value
            .map { it.nodeId }
            .filter { it.isNotBlank() && it != "PRIME-AndroidApp" }
            .distinct()
        val dates = historyDatesForPeriod(targetDate, interval)

        _systemTrendLogs.value = emptyList()
        _systemTrendError.value = null
        if (dates.isEmpty()) {
            _systemTrendError.value = "The selected date is invalid."
            _isLoadingSystemTrend.value = false
            return
        }
        if (nodes.isEmpty()) {
            _isLoadingSystemTrend.value = false
            return
        }

        val results = mutableListOf<Pair<String, HourlyAverage>>()
        val failures = mutableListOf<String>()
        val pending = AtomicInteger(nodes.size * dates.size)
        _isLoadingSystemTrend.value = true

        fun finishQuery() {
            if (pending.decrementAndGet() != 0 || requestId != systemTrendRequestId) return
            _isLoadingSystemTrend.value = false
            if (failures.isNotEmpty()) {
                _systemTrendError.value = failures.distinct().joinToString("; ")
                _systemTrendLogs.value = emptyList()
            } else {
                _systemTrendLogs.value = aggregateSystemTrend(results.toList(), interval)
            }
        }

        nodes.forEach { nodeId ->
            dates.forEach { date ->
                rtdb.getReference("devices/$nodeId/history")
                    .orderByChild("date")
                    .equalTo(date)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        snapshot.children.forEach { child ->
                            val log = child.getValue(HourlyAverage::class.java)
                            if (log != null && !log.isOffline && log.date.isNotBlank()) {
                                synchronized(results) { results.add(nodeId to log) }
                            }
                        }
                        finishQuery()
                    }
                    .addOnFailureListener { error ->
                        synchronized(failures) {
                            failures.add("Failed to load $nodeId history for $date: ${error.localizedMessage ?: "Firebase read failed"}")
                        }
                        finishQuery()
                    }
            }
        }
    }

    private fun historyDatesForPeriod(
        targetDate: String,
        interval: com.wharzc.prime.farmer.AnalysisInterval
    ): List<String> {
        val timeZone = TimeZone.getTimeZone("Asia/Manila")
        val format = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
            isLenient = false
            this.timeZone = timeZone
        }
        val target = try {
            format.parse(targetDate)
        } catch (_: java.text.ParseException) {
            null
        } ?: return emptyList()
        val calendar = Calendar.getInstance(timeZone).apply {
            time = target
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = (calendar.clone() as Calendar)
        val dayCount = when (interval) {
            com.wharzc.prime.farmer.AnalysisInterval.HOURLY -> 1
            com.wharzc.prime.farmer.AnalysisInterval.DAILY -> 14
            com.wharzc.prime.farmer.AnalysisInterval.WEEKLY -> {
                start.firstDayOfWeek = Calendar.MONDAY
                start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                start.add(Calendar.WEEK_OF_YEAR, -7)
                ((calendar.timeInMillis - start.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt() + 1
            }
        }
        val firstDay = when (interval) {
            com.wharzc.prime.farmer.AnalysisInterval.WEEKLY -> start
            else -> (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -(dayCount - 1)) }
        }
        return (0 until dayCount).map { offset ->
            val date = (firstDay.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            format.format(date.time)
        }
    }

    private fun aggregateSystemTrend(
        source: List<Pair<String, HourlyAverage>>,
        interval: com.wharzc.prime.farmer.AnalysisInterval
    ): List<HourlyAverage> {
        fun bucketFor(log: HourlyAverage): Pair<String, String> {
            return when (interval) {
                com.wharzc.prime.farmer.AnalysisInterval.HOURLY -> {
                    val hour = parseHistoryHour(log.time)
                    val label = hour?.let { String.format(Locale.US, "%02d:00", it) }
                        ?: log.timeframe.ifBlank { log.time }
                    "${log.date}|$label" to label
                }
                com.wharzc.prime.farmer.AnalysisInterval.DAILY -> log.date to log.date
                com.wharzc.prime.farmer.AnalysisInterval.WEEKLY -> {
                    val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Manila")
                    }
                    val parsed = dateFormat.parse(log.date)
                    val week = Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila"), Locale.US).apply {
                        firstDayOfWeek = Calendar.MONDAY
                        minimalDaysInFirstWeek = 4
                        if (parsed != null) time = parsed
                    }
                    val monday = (week.clone() as Calendar).apply { set(Calendar.DAY_OF_WEEK, Calendar.MONDAY) }
                    val label = "Week of ${SimpleDateFormat("MMM d", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Manila")
                    }.format(monday.time)}"
                    SimpleDateFormat("yyyyMMdd", Locale.US).format(monday.time) to label
                }
            }
        }

        val grouped = source.groupBy { bucketFor(it.second).first }
        return grouped.entries
            .sortedBy { entry ->
                when (interval) {
                    com.wharzc.prime.farmer.AnalysisInterval.HOURLY -> {
                        val first = entry.value.firstOrNull()?.second
                        val hour = first?.let { parseHistoryHour(it.time) } ?: 0
                        (first?.date ?: "") + String.format(Locale.US, "%02d", hour)
                    }
                    com.wharzc.prime.farmer.AnalysisInterval.DAILY -> {
                        (SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("Asia/Manila")
                        }.parse(entry.key)?.time ?: 0L).toString()
                    }
                    com.wharzc.prime.farmer.AnalysisInterval.WEEKLY -> entry.key
                }
            }
            .map { entry ->
                val nodeLogs = entry.value.groupBy { it.first }.values
                fun average(value: (HourlyAverage) -> Float): Float {
                    val nodeAverages = nodeLogs.mapNotNull { logs ->
                        val readings = logs.map { value(it.second) }.filter { it > 0f }
                        readings.takeIf { it.isNotEmpty() }?.average()?.toFloat()
                    }
                    return nodeAverages.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0f
                }
                val representative = entry.value.first().second
                val label = bucketFor(representative).second
                HourlyAverage(
                    timeframe = label,
                    time = label,
                    date = representative.date,
                    avgN = average { it.avgN },
                    avgP = average { it.avgP },
                    avgK = average { it.avgK },
                    avgTemp = average { it.avgTemp },
                    avgPh = average { it.avgPh },
                    avgTurbidity = average { it.avgTurbidity },
                    avgWaterLvl = average { it.avgWaterLvl }
                )
            }
    }

    private fun parseHistoryHour(time: String): Int? {
        val patterns = listOf("H:mm", "HH:mm", "H:mm:ss", "HH:mm:ss", "h:mm a", "h:mm:ss a")
        for (pattern in patterns) {
            val format = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("Asia/Manila")
            }
            try {
                val parsed = format.parse(time.trim()) ?: continue
                val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila"))
                calendar.time = parsed
                return calendar.get(Calendar.HOUR_OF_DAY)
            } catch (_: java.text.ParseException) {
                continue
            }
        }
        return null
    }

    private fun enrichLog(log: HourlyAverage): HourlyAverage {
        return if (log.isOffline) {
            log.copy(
                timeframe = log.timeframe.ifBlank { resolveTimeframeForTime(log.time) },
                analysisSummary = "SYSTEM OFFLINE"
            )
        } else {
            val npk = NpkData(
                nitrogen = log.avgN.roundToInt(),
                phosphorus = log.avgP.roundToInt(),
                potassium = log.avgK.roundToInt()
            )
            val eval = SoilNutrientEvaluator.evaluate(npk)
            log.copy(
                timeframe = log.timeframe.ifBlank { resolveTimeframeForTime(log.time) },
                analysisSummary = log.analysisSummary.ifBlank {
                    "${eval.severity.badge} ${eval.headline} — ${eval.simpleStep}"
                }
            )
        }
    }

    private fun resolveTimeframeForTime(timeStr: String): String {
        val hour = timeStr.substringBefore(":").toIntOrNull() ?: return dailyTimeframes.first()
        val index = (hour / 3).coerceIn(0, dailyTimeframes.lastIndex)
        return dailyTimeframes[index]
    }

    fun isScheduleUpcoming(notif: FertilizerNotif): Boolean {
        if (notif.isRecurring) return true
        return try {
            val parsed = dateFormat.parse(notif.dateOrRule) ?: return true
            val todayCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            !parsed.before(Date(todayCal.timeInMillis))
        } catch (_: Exception) {
            true
        }
    }

    override fun onCleared() {
        super.onCleared()
        firestoreRegistration?.remove()
        devicesListener?.let { rtdb.getReference(devicesRefPath).removeEventListener(it) }
        singleNodeFallbackListener?.let { rtdb.getReference("devices/PrimeNode1").removeEventListener(it) }
        historyListener?.let { l ->
            historyListenerPath?.let { path -> rtdb.getReference(path).removeEventListener(l) }
        }
        weeklyHistoryListener?.let { l ->
            weeklyHistoryListenerPath?.let { path -> rtdb.getReference(path).removeEventListener(l) }
        }
    }
}
