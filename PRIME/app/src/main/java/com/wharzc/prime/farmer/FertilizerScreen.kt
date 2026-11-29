package com.wharzc.prime.farmer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.data.FertilizerNotif
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.viewmodel.FertilizerViewModel
import com.wharzc.prime.viewmodel.SensorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun isDateExpired(dateStr: String): Boolean {
    val format = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply { isLenient = false }
    return try {
        val parsedDate = format.parse(dateStr) ?: return false
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        parsedDate.before(today)
    } catch (e: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FertilizerScreen(viewModel: SensorViewModel, fertViewModel: FertilizerViewModel) {
    val data by viewModel.sensorData.collectAsState()
    val notifications by fertViewModel.notifications.collectAsState()
    val analysis = remember(data.npk) { SoilNutrientEvaluator.evaluate(data.npk) }

    val scrollState = rememberScrollState()

    var showAddModal by remember { mutableStateOf(false) }
    var notifToDelete by remember { mutableStateOf<FertilizerNotif?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val bgColor = Color(0xFF195532)
    val cardColor = Color(0xFF2A5339)
    val subCardColor = Color(0xFF1E402C)
    val neonGreen = Color(0xFF00FFCC)

    if (notifToDelete != null) {
        AlertDialog(
            onDismissRequest = { notifToDelete = null },
            title = { Text("Delete Schedule", color = Color.White) },
            text = { Text("Are you sure you want to delete this schedule?", color = Color.LightGray) },
            containerColor = cardColor,
            confirmButton = {
                TextButton(onClick = {
                    fertViewModel.deleteNotification(notifToDelete!!)
                    notifToDelete = null
                }) { Text("Delete", color = Color(0xFFEF5350)) }
            },
            dismissButton = {
                TextButton(onClick = { notifToDelete = null }) { Text("Cancel", color = neonGreen) }
            }
        )
    }

    if (showAddModal) {
        AddNotificationModal(
            cardColor = cardColor,
            neonGreen = neonGreen,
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

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .drawWithContent {
                    drawContent()
                    val scrollbarHeight = size.height * (size.height / (scrollState.maxValue + size.height))
                    val scrollbarY = (scrollState.value.toFloat() / scrollState.maxValue) * (size.height - scrollbarHeight)
                    if (scrollState.maxValue > 0) {
                        drawRoundRect(
                            color = neonGreen.copy(alpha = 0.6f),
                            topLeft = Offset(size.width - 8.dp.toPx(), scrollbarY),
                            size = Size(4.dp.toPx(), scrollbarHeight),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // LIVE FIELD ANALYSIS CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "LIVE FIELD ANALYSIS",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )

                    // Status Chips (N, P, K)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NutrientPill(
                            label = "N (${data.npk.nitrogen})",
                            status = analysis.nStatus,
                            modifier = Modifier.weight(1f)
                        )
                        NutrientPill(
                            label = "P (${data.npk.phosphorus})",
                            status = analysis.pStatus,
                            modifier = Modifier.weight(1f)
                        )
                        NutrientPill(
                            label = "K (${data.npk.potassium})",
                            status = analysis.kStatus,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Alert Headline & Urgency Window
                    Surface(
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${analysis.severity.badge} ${analysis.severity.titlePrefix}: ${analysis.headline}",
                                color = neonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Time to act: ${analysis.urgencyNote}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // What's Happening in Plain Words
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "What's Happening in Your Field",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = analysis.whatIsHappening,
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }

                    // High-Nutrient Countermeasure (when any nutrient is HIGH)
                    if (analysis.countermeasureNote != null) {
                        Surface(
                            color = Color(0xFF3A351E),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "If Nutrients Are High (Countermeasure)",
                                    color = Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = analysis.countermeasureNote,
                                    color = Color(0xFFFFF8E1),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    // Target Nutrients Needed per 1 Hectare
                    Surface(
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Needed Nutrient per 1 Hectare",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "• Nitrogen (N): ${analysis.nKgPerHa} kg/ha (${analysis.nStatus.label})",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "• Phosphorus (P): ${analysis.p2o5KgPerHa} kg/ha (${analysis.pStatus.label})",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "• Potassium (K): ${analysis.k2oKgPerHa} kg/ha (${analysis.kStatus.label})",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Fertilizer Needed (Urea, Solophos, MOP)
                    Surface(
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Fertilizer Needed per 1 Hectare",
                                color = neonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "• Urea (46% N): ${SoilNutrientEvaluator.formatKg(analysis.weights.ureaKg)} (~${SoilNutrientEvaluator.formatSacks(analysis.weights.ureaSacks50Kg())})",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "• Solophos (18% P): ${if (analysis.p2o5KgPerHa == 0) "0.0 kg (Skip this season)" else "${SoilNutrientEvaluator.formatKg(analysis.weights.solophosKg)} (~${SoilNutrientEvaluator.formatSacks(analysis.weights.solophosSacks50Kg())})"}",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "• MOP (60% K): ${if (analysis.k2oKgPerHa == 0) "0.0 kg (Skip this season)" else "${SoilNutrientEvaluator.formatKg(analysis.weights.mopKg)} (~${SoilNutrientEvaluator.formatSacks(analysis.weights.mopSacks50Kg())})"}",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Simple Action Step
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Simple Next Step",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = analysis.simpleStep,
                            color = neonGreen,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Text("Fertilizer Schedules", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)

            if (errorMessage != null) {
                Text(errorMessage!!, color = Color(0xFFEF5350), fontSize = 12.sp)
            }

            if (notifications.isEmpty()) {
                Text("No active schedules. Press + to add a notification.", color = Color.Gray, fontSize = 14.sp)
            } else {
                notifications.forEach { notif ->
                    val expired = !notif.isRecurring && isDateExpired(notif.dateOrRule)
                    Card(colors = CardDefaults.cardColors(containerColor = cardColor), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                if (notif.label.isNotBlank()) {
                                    Text(notif.label, color = neonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${notif.time} ${notif.amPm}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    if (expired) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("EXPIRED", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                }
                                Text(
                                    if (notif.isRecurring) "Recurring: ${notif.dateOrRule}" else "Exact: ${notif.dateOrRule}",
                                    color = if (expired) Color(0xFFEF5350) else Color.LightGray,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { notifToDelete = notif }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        FloatingActionButton(
            onClick = { showAddModal = true },
            containerColor = neonGreen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).padding(bottom = 60.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Schedule", tint = bgColor)
        }
    }
}

@Composable
private fun NutrientPill(
    label: String,
    status: NutrientStatus,
    modifier: Modifier = Modifier
) {
    val tint = when (status) {
        NutrientStatus.OPTIMAL -> Color(0xFF67C27B)
        NutrientStatus.LOW -> Color(0xFFFFB74D)
        NutrientStatus.HIGH -> Color(0xFFFF8A65)
    }

    Surface(
        color = Color(0xFF1E402C),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = status.label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNotificationModal(
    cardColor: Color,
    neonGreen: Color,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var amPm by remember { mutableStateOf("AM") }
    var isRecurring by remember { mutableStateOf(true) }
    var exactDate by remember { mutableStateOf("") }

    var timeError by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf(false) }

    var expandedAmPm by remember { mutableStateOf(false) }
    var expandedRecurring by remember { mutableStateOf(false) }
    var recurringRule by remember { mutableStateOf("Sundays to Mondays") }
    val recurringOptions = listOf("Sundays to Mondays", "Weekdays", "Weekends", "Every nth of the month")
    var nthDay by remember { mutableStateOf("1") }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    fun validateTime(): Boolean = "^(0[1-9]|1[0-2]):[0-5][0-9]$".toRegex().matches(time)
    fun validateDate(): Boolean {
        if (!"^(0[1-9]|1[0-2])/(0[1-9]|[12][0-9]|3[01])/\\d{4}$".toRegex().matches(exactDate)) return false
        val format = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply { isLenient = false }
        return try { format.parse(exactDate); true } catch (e: Exception) { false }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val format = SimpleDateFormat("MM/dd/yyyy", Locale.US)
                        exactDate = format.format(java.util.Date(millis))
                        dateError = false
                    }
                    showDatePicker = false
                }) { Text("OK", color = neonGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = Color.Gray) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardColor,
        title = { Text("Add Schedule", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (Optional)", color = Color.LightGray) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { newValue ->
                            val digits = newValue.filter { it.isDigit() }.take(4)
                            var formatted = ""
                            for (i in digits.indices) {
                                formatted += digits[i]
                                if (i == 1 && digits.length > 2) formatted += ":"
                            }
                            time = formatted
                            timeError = false
                        },
                        label = { Text("Time (HH:MM)", color = Color.LightGray) },
                        modifier = Modifier.weight(1f),
                        isError = timeError,
                        supportingText = if (timeError) { { Text("Invalid time (01:00 - 12:59)") } } else null,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        placeholder = { Text("08:00", color = Color.Gray) }
                    )

                    ExposedDropdownMenuBox(expanded = expandedAmPm, onExpandedChange = { expandedAmPm = !expandedAmPm }, modifier = Modifier.weight(0.7f)) {
                        OutlinedTextField(
                            value = amPm,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("AM/PM", color = Color.LightGray) },
                            modifier = Modifier.menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        ExposedDropdownMenu(expanded = expandedAmPm, onDismissRequest = { expandedAmPm = false }) {
                            DropdownMenuItem(text = { Text("AM") }, onClick = { amPm = "AM"; expandedAmPm = false })
                            DropdownMenuItem(text = { Text("PM") }, onClick = { amPm = "PM"; expandedAmPm = false })
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = isRecurring, onClick = { isRecurring = true }, colors = RadioButtonDefaults.colors(selectedColor = neonGreen))
                    Text("Recurring", color = Color.White)
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(selected = !isRecurring, onClick = { isRecurring = false; dateError = false }, colors = RadioButtonDefaults.colors(selectedColor = neonGreen))
                    Text("Exact Date", color = Color.White)
                }

                if (isRecurring) {
                    ExposedDropdownMenuBox(expanded = expandedRecurring, onExpandedChange = { expandedRecurring = !expandedRecurring }) {
                        OutlinedTextField(
                            value = recurringRule,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recurrence", color = Color.LightGray) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        ExposedDropdownMenu(expanded = expandedRecurring, onDismissRequest = { expandedRecurring = false }) {
                            recurringOptions.forEach { selection ->
                                DropdownMenuItem(
                                    text = { Text(selection) },
                                    onClick = {
                                        recurringRule = selection
                                        expandedRecurring = false
                                    }
                                )
                            }
                        }
                    }

                    if (recurringRule == "Every nth of the month") {
                        OutlinedTextField(
                            value = nthDay,
                            onValueChange = { if (it.length <= 2 && it.all { char -> char.isDigit() }) nthDay = it },
                            label = { Text("Day of month (1-31)", color = Color.LightGray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        Text("Note: Day 31 shifts to the last day of the month for shorter months.", color = neonGreen, fontSize = 10.sp)
                    }
                } else {
                    OutlinedTextField(
                        value = exactDate,
                        onValueChange = { newValue ->
                            val digits = newValue.filter { it.isDigit() }.take(8)
                            var formatted = ""
                            for (i in digits.indices) {
                                formatted += digits[i]
                                if (i == 1 && digits.length > 2) formatted += "/"
                                if (i == 3 && digits.length > 4) formatted += "/"
                            }
                            exactDate = formatted
                            dateError = false
                        },
                        label = { Text("Date (MM/DD/YYYY)", color = Color.LightGray) },
                        modifier = Modifier.fillMaxWidth(),
                        isError = dateError,
                        supportingText = if (dateError) { { Text("Invalid date format") } } else null,
                        placeholder = { Text("12/31/2026", color = Color.Gray) },
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = "Pick Date", tint = neonGreen)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val isTimeValid = validateTime()
                val isDateValid = if (!isRecurring) validateDate() else true

                if (!isTimeValid) timeError = true
                if (!isDateValid) dateError = true

                if (isTimeValid && isDateValid) {
                    val rule = if (!isRecurring) exactDate else if (recurringRule == "Every nth of the month") "Day $nthDay of month" else recurringRule
                    onSave(label, time, amPm, isRecurring, rule)
                }
            }) { Text("Save", color = neonGreen) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}