package com.wharzc.prime.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wharzc.prime.theme.PrimeBgScreen
import com.wharzc.prime.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminDashboard(
    viewModel: AdminViewModel = viewModel(),
    onLogout: () -> Unit
) {
    // 0: Dashboard, 1: Farmers, 2: Monitoring, 3: Maintenance, 4: Profile
    var selectedTab by remember { mutableIntStateOf(AdminNavTab.DASHBOARD.index) }

    // Cross-module navigation state
    var selectedFarmerId by remember { mutableStateOf<String?>(null) }
    var selectedDeviceId by remember { mutableStateOf<String?>(null) }
    var monitoringPreselectedNode by remember { mutableStateOf<String?>(null) }
    var moreRoute by remember { mutableStateOf(AdminMoreRoute.HUB) }
    var selectedAdminDate by remember {
        mutableStateOf(
            SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("Asia/Manila")
            }.format(Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Manila")).time)
        )
    }

    // Header Alert Center state
    var showAlertsModal by remember { mutableStateOf(false) }
    val alerts by viewModel.alerts.collectAsState()
    val readAlertIds by viewModel.readAlertIds.collectAsState()
    val unreadCount = remember(alerts, readAlertIds) {
        alerts.count { it.id !in readAlertIds }
    }

    // Handle Android Back button cleanly within Admin sub-pages
    BackHandler(
        enabled = selectedFarmerId != null ||
            selectedDeviceId != null ||
            (selectedTab == AdminNavTab.PROFILE.index && moreRoute != AdminMoreRoute.HUB) ||
            selectedTab != AdminNavTab.DASHBOARD.index
    ) {
        when {
            selectedFarmerId != null -> {
                selectedFarmerId = null
            }
            selectedTab == AdminNavTab.MAINTENANCE.index && selectedDeviceId != null -> {
                selectedDeviceId = null
            }
            selectedTab == AdminNavTab.PROFILE.index && moreRoute != AdminMoreRoute.HUB -> {
                moreRoute = AdminMoreRoute.HUB
            }
            else -> {
                selectedTab = AdminNavTab.DASHBOARD.index
            }
        }
    }

    fun openMonitoringForNode(nodeId: String) {
        monitoringPreselectedNode = nodeId
        selectedTab = AdminNavTab.MONITORING.index
    }

    fun openDeviceDetails(nodeId: String) {
        selectedDeviceId = nodeId
        selectedTab = AdminNavTab.MAINTENANCE.index
    }

    fun openFarmerDetails(farmerId: String) {
        selectedFarmerId = farmerId
        moreRoute = AdminMoreRoute.HUB
        selectedTab = AdminNavTab.PROFILE.index
    }

    if (showAlertsModal) {
        AdminNotificationCenterModal(
            alerts = alerts,
            readIds = readAlertIds,
            onMarkAllRead = { viewModel.markAllAlertsRead() },
            onMarkRead = { viewModel.markAlertRead(it) },
            onInspectNodeMonitoring = { nodeId -> openMonitoringForNode(nodeId) },
            onInspectDevice = { nodeId -> openDeviceDetails(nodeId) },
            onDismiss = { showAlertsModal = false }
        )
    }

    Scaffold(
        topBar = {
            AdminTopHeader(
                unreadAlertsCount = unreadCount,
                onOpenNotifications = { showAlertsModal = !showAlertsModal }
            )
        },
        bottomBar = {
            AdminBottomNavBar(
                selectedTabIndex = selectedTab,
                onSelectTab = { newIndex ->
                    if (newIndex == AdminNavTab.PROFILE.index) {
                        moreRoute = AdminMoreRoute.HUB
                        selectedFarmerId = null
                    } else {
                        selectedFarmerId = null
                    }
                    if (newIndex == AdminNavTab.MAINTENANCE.index && selectedTab == AdminNavTab.MAINTENANCE.index) {
                        selectedDeviceId = null
                    }
                    selectedTab = newIndex
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(PrimeBgScreen)
        ) {
            when (selectedTab) {
                AdminNavTab.DASHBOARD.index -> AdminHomeScreen(
                    viewModel = viewModel,
                    onNavigateTab = { tab ->
                        if (tab == AdminNavTab.PROFILE.index) {
                            moreRoute = AdminMoreRoute.HUB
                            selectedFarmerId = null
                        }
                        selectedTab = tab
                    },
                    onOpenDeviceDetails = { nodeId -> openDeviceDetails(nodeId) },
                    onOpenSchedules = {
                        moreRoute = AdminMoreRoute.SCHEDULES_ALERTS
                        selectedTab = AdminNavTab.PROFILE.index
                    },
                    selectedDateStr = selectedAdminDate,
                    onSelectDate = { selectedAdminDate = it },
                    onOpenAlertsModal = { showAlertsModal = true }
                )

                AdminNavTab.MAP.index -> AdminMapScreen(
                    viewModel = viewModel,
                    onOpenDeviceDetails = { nodeId -> openDeviceDetails(nodeId) },
                    onOpenFarmerDetails = { fid -> openFarmerDetails(fid) }
                )

                AdminNavTab.MONITORING.index -> AdminMonitoringScreen(
                    viewModel = viewModel,
                    preselectedNodeId = monitoringPreselectedNode,
                    onClearPreselectedNode = { monitoringPreselectedNode = null },
                    onOpenFarmerDetails = { fid -> openFarmerDetails(fid) },
                    selectedDateStr = selectedAdminDate,
                    onSelectDate = { selectedAdminDate = it }
                )

                AdminNavTab.MAINTENANCE.index -> AdminMaintenanceScreen(
                    viewModel = viewModel,
                    selectedDeviceId = selectedDeviceId,
                    onClearSelectedDevice = { selectedDeviceId = null },
                    onOpenDeviceDetails = { nodeId -> openDeviceDetails(nodeId) },
                    onOpenMonitoringForNode = { nodeId -> openMonitoringForNode(nodeId) }
                )

                AdminNavTab.PROFILE.index -> AdminMoreScreen(
                    viewModel = viewModel,
                    currentRoute = moreRoute,
                    onNavigateRoute = { route -> moreRoute = route },
                    onOpenMonitoringForNode = { nodeId -> openMonitoringForNode(nodeId) },
                    onOpenDeviceDetails = { nodeId -> openDeviceDetails(nodeId) },
                    selectedFarmerId = selectedFarmerId,
                    onSelectFarmer = { farmerId -> selectedFarmerId = farmerId },
                    selectedDateStr = selectedAdminDate,
                    onSelectDate = { selectedAdminDate = it },
                    onLogout = onLogout
                )
            }
        }
    }
}
