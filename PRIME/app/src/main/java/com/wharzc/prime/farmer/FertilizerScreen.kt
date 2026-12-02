package com.wharzc.prime.farmer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.data.FertilizerNotif
import com.wharzc.prime.model.AppStrings
import com.wharzc.prime.model.LanguageState
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.model.SoilSeverity
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.FertilizerViewModel
import com.wharzc.prime.viewmodel.SensorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FertilizerScreen(viewModel: SensorViewModel, fertViewModel: FertilizerViewModel) {
    val data by viewModel.sensorData.collectAsState()
    val notifications by fertViewModel.notifications.collectAsState()
    val analysis = remember(data.npk) { SoilNutrientEvaluator.evaluate(data.npk) }
    val currentLang = LanguageState.currentLanguage.value

    val scrollState = rememberScrollState()
    var showAddModal by remember { mutableStateOf(false) }
    var notifToDelete by remember { mutableStateOf<FertilizerNotif?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val todayDate = remember {
        SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Calendar.getInstance().time)
    }

    val farmLocation = if (data.location.city.isNotBlank() && data.location.city != "Loading...") {
        "${data.location.barangay}, ${data.location.city}"
    } else {
        "Brgy. San Ildefonso, Bulacan"
    }

    if (notifToDelete != null) {
        AlertDialog(
            onDismissRequest = { notifToDelete = null },
            title = { Text("Delete Schedule", color = PrimeTextDark, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this schedule?", color = PrimeTextMedium) },
            containerColor = PrimeCardWhite,
            shape = RoundedCornerShape(16.dp),
            confirmButton = {
                TextButton(onClick = {
                    fertViewModel.deleteNotification(notifToDelete!!)
                    notifToDelete = null
                }) { Text("Delete", color = PrimeErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { notifToDelete = null }) { Text("Cancel", color = PrimeGreen) }
            }
        )
    }

    if (showAddModal) {
        AddNotificationModal(
            onDismiss = { showAddModal = false },
            onSave = { label, time, amPm, isRecurring, rule ->
                val isDuplicate = notifications.any { it.time == time && it.amPm == amPm && it.dateOrRule == rule }
                if (notifications.size >= 10) {
                    errorMessage = "Maximum 10 notifications allowed."
                } else if (isDuplicate) {
                    errorMessage = "This exact schedule already exists."
                } else {
                    fertViewModel.addNotification(
                        FertilizerNotif(label = label, time = time, amPm = amPm, isRecurring = isRecurring, dateOrRule = rule)
                    )
                    errorMessage = null
                    showAddModal = false
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // ─── A. FERTILIZER RECOMMENDATION OVERVIEW ───
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Eco, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.get("fert_overview_title", currentLang),
                                color = PrimeGreenDark,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CenturyGothicFontFamily,
                                fontSize = 14.5.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PrimeGreenPale
                        ) {
                            Text(
                                AppStrings.get("crop_stage", currentLang),
                                color = PrimeGreenDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PrimeTextLight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(farmLocation, color = PrimeTextDark, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = PrimeTextLight, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(todayDate, color = PrimeTextLight, fontSize = 11.sp)
                        }
                    }

                    // NPK Nutrient Status Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NutrientPill(label = "N: ${data.npk.nitrogen} mg/kg", status = analysis.nStatus, modifier = Modifier.weight(1f))
                        NutrientPill(label = "P: ${data.npk.phosphorus} mg/kg", status = analysis.pStatus, modifier = Modifier.weight(1f))
                        NutrientPill(label = "K: ${data.npk.potassium} mg/kg", status = analysis.kStatus, modifier = Modifier.weight(1f))
                    }

                    // Urgent condition headline banner
                    Surface(
                        color = PrimeBgLight,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${analysis.severity.badge} ${analysis.headline}",
                                color = PrimeGreenDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Timing: ${analysis.urgencyNote}",
                                color = PrimeTextMedium,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // ─── B. RECOMMENDED FERTILIZER PRODUCTS ───
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = AppStrings.get("fert_recommended_products", currentLang),
                        color = PrimeGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CenturyGothicFontFamily,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FertilizerProductCard(
                            name = AppStrings.get("urea_name", currentLang),
                            nutrient = "46% Nitrogen (N)",
                            quantityKg = analysis.weights.ureaKg,
                            sacks = analysis.weights.ureaSacks50Kg(),
                            timing = "Basal / Early Tillering & Panicle Initiation",
                            reason = if (analysis.nStatus == NutrientStatus.LOW) "Low nitrogen limits tillering and panicle development." else "Nitrogen supply for grain formation."
                        )

                        FertilizerProductCard(
                            name = AppStrings.get("solophos_name", currentLang),
                            nutrient = "18% Phosphorus (P₂O₅)",
                            quantityKg = analysis.weights.solophosKg,
                            sacks = analysis.weights.solophosSacks50Kg(),
                            timing = "Basal Application (Upon Transplanting / Land Prep)",
                            reason = if (analysis.pStatus == NutrientStatus.LOW) "Phosphorus deficiency restricts root growth and stooling." else "Optimal maintenance of root structure."
                        )

                        FertilizerProductCard(
                            name = AppStrings.get("mop_name", currentLang),
                            nutrient = "60% Potassium (K₂O)",
                            quantityKg = analysis.weights.mopKg,
                            sacks = analysis.weights.mopSacks50Kg(),
                            timing = "Split application (Basal + Panicle Initiation)",
                            reason = if (analysis.kStatus == NutrientStatus.LOW) "Potassium needed for grain weight and disease resistance." else "Maintains stem strength against lodging."
                        )
                    }
                }
            }

            // ─── C. APPLICATION GUIDE ───
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.get("application_guide", currentLang),
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CenturyGothicFontFamily,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    GuideStepItem(number = "1", title = "What fertilizer to use:", desc = "Urea (46-0-0), Solophos (0-18-0), and Muriate of Potash (0-0-60).")
                    GuideStepItem(number = "2", title = "How much to apply:", desc = "${analysis.weights.ureaKg.toInt()} kg Urea (${String.format(Locale.US, "%.1f", analysis.weights.ureaSacks50Kg())} sacks), ${analysis.weights.solophosKg.toInt()} kg Solophos, and ${analysis.weights.mopKg.toInt()} kg MOP per hectare.")
                    GuideStepItem(number = "3", title = "When to apply:", desc = "Apply Phosphorus fully as basal. Split Nitrogen and Potassium between early tillering (14-21 DAT) and panicle initiation (40-45 DAT).")
                    GuideStepItem(number = "4", title = "How to apply properly:", desc = "Ensure a shallow water depth (2-3 cm) before broadcasting. Avoid applying during heavy rain or noon heat.")
                }
            }

            // ─── D. RECOMMENDATION EXPLANATION ───
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.get("why_recommended", currentLang),
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CenturyGothicFontFamily,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = analysis.whatIsHappening,
                        color = PrimeTextDark,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    analysis.countermeasureNote?.let { note ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = PrimeLowYellow.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ Agronomic Note: $note",
                                color = PrimeGreenDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }

            // ─── E. APPLICATION SCHEDULES & ALARMS ───
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.get("schedules_reminders", currentLang),
                                color = PrimeGreenDark,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CenturyGothicFontFamily,
                                fontSize = 13.5.sp
                            )
                        }

                        TextButton(
                            onClick = { showAddModal = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = PrimeGreen)
                        ) {
                            Text(AppStrings.get("add_schedule", currentLang), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }

                    if (notifications.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = AppStrings.get("no_schedules", currentLang),
                                color = PrimeTextLight,
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            notifications.forEach { notif ->
                                Surface(
                                    color = PrimeBgLight,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(notif.label, color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text("${notif.time} ${notif.amPm} • ${notif.dateOrRule}", color = PrimeTextMedium, fontSize = 10.5.sp)
                                        }

                                        IconButton(onClick = { notifToDelete = notif }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = PrimeErrorRed, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(84.dp))
        }
    }
}

@Composable
fun FertilizerProductCard(
    name: String,
    nutrient: String,
    quantityKg: Double,
    sacks: Double,
    timing: String,
    reason: String
) {
    Surface(
        color = PrimeBgLight,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = PrimeGreen
                ) {
                    Text(
                        "${quantityKg.toInt()} kg/ha (~${String.format(Locale.US, "%.1f", sacks)} sacks)",
                        color = PrimeWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(nutrient, color = PrimeGreenSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Timing: $timing", color = PrimeTextDark, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text("Why: $reason", color = PrimeTextMedium, fontSize = 10.5.sp)
        }
    }
}

@Composable
fun GuideStepItem(number: String, title: String, desc: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = PrimeGreen,
            modifier = Modifier.size(18.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, color = PrimeWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(title, color = PrimeGreenDark, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            Text(desc, color = PrimeTextMedium, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
fun NutrientPill(label: String, status: NutrientStatus, modifier: Modifier = Modifier) {
    val (color, text) = when (status) {
        NutrientStatus.LOW -> PrimeLowYellow to "Low"
        NutrientStatus.OPTIMAL -> PrimeOptimalGreen to "Optimal"
        NutrientStatus.HIGH -> PrimeHighRed to "High"
    }

    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = PrimeTextDark, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
            Text(text = text, color = color, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
        }
    }
}

@Composable
fun AddNotificationModal(
    onDismiss: () -> Unit,
    onSave: (label: String, time: String, amPm: String, isRecurring: Boolean, rule: String) -> Unit
) {
    var label by remember { mutableStateOf("Urea Top-Dressing") }
    var time by remember { mutableStateOf("07:00") }
    var amPm by remember { mutableStateOf("AM") }
    var rule by remember { mutableStateOf("Daily") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fertilizer Schedule", color = PrimeGreenDark, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Task Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Time (HH:MM)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amPm,
                        onValueChange = { amPm = it },
                        label = { Text("AM/PM") },
                        modifier = Modifier.width(90.dp)
                    )
                }
                OutlinedTextField(
                    value = rule,
                    onValueChange = { rule = it },
                    label = { Text("Rule / Date") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label, time, amPm, true, rule) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimeGreen)
            ) {
                Text("Save", color = PrimeWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PrimeTextLight) }
        }
    )
}
