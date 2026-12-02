package com.wharzc.prime.farmer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.wharzc.prime.R
import com.wharzc.prime.model.AppLanguage
import com.wharzc.prime.model.AppStrings
import com.wharzc.prime.model.LanguageState
import com.wharzc.prime.model.NotificationGenerator
import com.wharzc.prime.model.NotificationItem
import com.wharzc.prime.model.NotificationSeverity
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.FertilizerViewModel
import com.wharzc.prime.viewmodel.HistoryViewModel
import com.wharzc.prime.viewmodel.SensorViewModel
import java.util.Calendar

@Composable
fun FarmerDashboard(
    viewModel: SensorViewModel,
    onOpenUserGuide: () -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    // 0: Dashboard, 1: Monitoring, 2: Fertilizer, 3: History, 4: Profile
    var selectedTab by remember { mutableIntStateOf(0) }
    var farmerName by remember {
        mutableStateOf(
            context.getSharedPreferences("prime_auth_session", Context.MODE_PRIVATE)
                .getString("user_name", null)
                ?.takeIf { it.isNotBlank() } ?: "Farmer"
        )
    }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    val fertViewModel: FertilizerViewModel = viewModel()
    val historyViewModel: HistoryViewModel = viewModel()

    val sensorData by viewModel.sensorData.collectAsState()
    val currentLang = LanguageState.currentLanguage.value

    // Language Dropdown state
    var showLangMenu by remember { mutableStateOf(false) }

    // Notifications state
    var showNotificationModal by remember { mutableStateOf(false) }
    var readNotificationIds by remember { mutableStateOf(setOf<String>()) }

    // Dynamically generated real notifications from sensor telemetry
    val notifications = remember(sensorData) {
        NotificationGenerator.generateNotifications(sensorData)
    }
    val unreadCount = remember(notifications, readNotificationIds) {
        notifications.count { it.id !in readNotificationIds }
    }

    LaunchedEffect(Unit) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("users").document(userId)
                .get().addOnSuccessListener { doc ->
                    farmerName = doc.getString("name") ?: "Farmer"
                }
        }
    }

    if (showNotificationModal) {
        NotificationCenterModal(
            notifications = notifications,
            readIds = readNotificationIds,
            onMarkAllRead = {
                readNotificationIds = notifications.map { it.id }.toSet()
            },
            onMarkRead = { readNotificationIds = readNotificationIds + it },
            onOpenNotification = { selectedTab = 1 },
            onDismiss = { showNotificationModal = false }
        )
    }

    Scaffold(
        topBar = {
            // ─── RESTORED STRAIGHT GREEN TOP BANNER ───
            // Straight horizontal bottom edge with rich green (#105522 / #176B2C)
            Surface(
                color = PrimeGreenDark,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Circular White Logo Badge + PRIME Title
                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "PRIME",
                            color = PrimeWhite,
                            fontFamily = CenturyGothicFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    // Right: Notification Bell + Language Selector Dropdown
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Notification Bell with unread badge indicator
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(
                                onClick = { showNotificationModal = !showNotificationModal },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = PrimeWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            if (unreadCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrimeHighRed,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .offset(x = 2.dp, y = 2.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unreadCount.toString(),
                                            color = PrimeWhite,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Language Selection Dropdown Button
                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PrimeGreen.copy(alpha = 0.5f),
                                modifier = Modifier.clickable { showLangMenu = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = currentLang.displayName,
                                        color = PrimeWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Select Language",
                                        tint = PrimeWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false },
                                modifier = Modifier.background(PrimeCardWhite)
                            ) {
                                AppLanguage.values().forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = lang.displayName,
                                                color = if (lang == currentLang) PrimeGreenDark else PrimeTextDark,
                                                fontWeight = if (lang == currentLang) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            LanguageState.currentLanguage.value = lang
                                            context.getSharedPreferences("prime_settings", Context.MODE_PRIVATE)
                                                .edit()
                                                .putString("app_language", lang.code)
                                                .apply()
                                            showLangMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            // ─── 5-ITEM ICON-ONLY BOTTOM NAVIGATION BAR (RICH FOREST GREEN THEME) ───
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
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Dashboard (Farm Overview)
                    IconOnlyNavItem(
                        icon = Icons.Filled.Dashboard,
                        contentDescription = AppStrings.get("nav_dashboard", currentLang),
                        isSelected = selectedTab == 0,
                        onClick = { selectedTab = 0 }
                    )
                    // 2. Monitoring (Detailed Telemetry)
                    IconOnlyNavItem(
                        icon = Icons.Filled.Sensors,
                        contentDescription = AppStrings.get("nav_monitoring", currentLang),
                        isSelected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    )
                    // 3. Fertilizer (Recommendations & Schedules)
                    IconOnlyNavItem(
                        icon = Icons.Filled.Eco,
                        contentDescription = AppStrings.get("nav_fertilizer", currentLang),
                        isSelected = selectedTab == 2,
                        onClick = { selectedTab = 2 }
                    )
                    // 4. History (Sensor Logs)
                    IconOnlyNavItem(
                        icon = Icons.AutoMirrored.Filled.List,
                        contentDescription = AppStrings.get("nav_history", currentLang),
                        isSelected = selectedTab == 3,
                        onClick = { selectedTab = 3 }
                    )
                    // 5. Profile (Farmer Account & Settings)
                    IconOnlyNavItem(
                        icon = Icons.Filled.Person,
                        contentDescription = AppStrings.get("nav_profile", currentLang),
                        isSelected = selectedTab == 4,
                        onClick = { selectedTab = 4 }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(PrimeBgScreen)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    viewModel = viewModel,
                    historyViewModel = historyViewModel,
                    farmerName = farmerName,
                    selectedCalendar = selectedCalendar,
                    onSelectCalendar = { selectedCalendar = it },
                    onNavigateMonitoring = { selectedTab = 1 },
                    onNavigateFertilizer = { selectedTab = 2 }
                )
                1 -> MonitoringScreen(
                    viewModel = viewModel,
                    historyViewModel = historyViewModel,
                    selectedCalendar = selectedCalendar,
                    onSelectCalendar = { selectedCalendar = it }
                )
                2 -> FertilizerScreen(viewModel, fertViewModel)
                3 -> HistoryScreen(historyViewModel)
                4 -> ProfileScreen(
                    onOpenUserGuide = onOpenUserGuide,
                    onSignOut = onLogout
                )
            }
        }
    }
}

/**
 * Icon-only navigation item with animated pill background when selected.
 */
@Composable
fun IconOnlyNavItem(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.10f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "navScale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) PrimeGreenPale else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "navBg"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) PrimeGreenDark else PrimeWhite.copy(alpha = 0.70f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "navIconColor"
    )

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier
                .scale(scale)
                .size(23.dp)
        )
    }
}

/**
 * Notification Center Dialog showing real system and sensor alerts
 */
@Composable
fun NotificationCenterModal(
    notifications: List<NotificationItem>,
    readIds: Set<String>,
    onMarkAllRead: () -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onDismiss: () -> Unit
) {
    val currentLang = LanguageState.currentLanguage.value
    val panelWidth = (LocalConfiguration.current.screenWidthDp - 24).coerceAtMost(340).dp
    val popupOffset = with(LocalDensity.current) { 68.dp.roundToPx() }

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, popupOffset),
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
                    Text(
                        text = AppStrings.get("notifications", currentLang),
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    if (notifications.isNotEmpty()) {
                        Text(
                            text = AppStrings.get("mark_all_read", currentLang),
                            color = PrimeGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onMarkAllRead() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = AppStrings.get("no_notifications", currentLang),
                            color = PrimeTextLight,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        notifications.forEach { item ->
                            val isRead = item.id in readIds
                            val iconColor = when (item.severity) {
                                NotificationSeverity.CRITICAL -> PrimeErrorRed
                                NotificationSeverity.WARNING -> PrimeLowYellow
                                NotificationSeverity.INFO -> PrimeGreen
                            }
                            Surface(
                                color = if (isRead) PrimeBgScreen else PrimeBgLight,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onMarkRead(item.id)
                                        onDismiss()
                                        onOpenNotification(item)
                                    }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = when (item.severity) {
                                            NotificationSeverity.CRITICAL -> Icons.Filled.Error
                                            NotificationSeverity.WARNING -> Icons.Filled.Warning
                                            NotificationSeverity.INFO -> Icons.Filled.Info
                                        },
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.title,
                                            color = PrimeTextDark,
                                            fontWeight = if (isRead) FontWeight.SemiBold else FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(item.message, color = PrimeTextMedium, fontSize = 11.sp, lineHeight = 14.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.timestamp, color = PrimeTextLight, fontSize = 9.5.sp)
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
