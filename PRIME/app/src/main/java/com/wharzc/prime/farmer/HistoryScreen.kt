package com.wharzc.prime.farmer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.viewmodel.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    var showDatePicker by remember { mutableStateOf(false) }

    val monitoringLogs by viewModel.monitoringLogs.collectAsState()

    val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.US)
    var selectedDate by remember { mutableStateOf(dateFormat.format(Calendar.getInstance().time)) }
    val datePickerState = rememberDatePickerState()

    val bgColor = Color(0xFF195532)
    val cardColor = Color(0xFF2A5339)
    val offlineCardColor = Color(0xFF223B2C)
    val neonGreen = Color(0xFF00FFCC)

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val newDate = dateFormat.format(java.util.Date(millis))
                        selectedDate = newDate
                        viewModel.loadDataForDate(newDate)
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

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            // Date Picker Trigger
            Card(
                onClick = { showDatePicker = true },
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Date: $selectedDate", color = Color.White, fontWeight = FontWeight.Bold)
                    Icon(Icons.Filled.CalendarToday, contentDescription = "Pick Date", tint = neonGreen)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (monitoringLogs.isEmpty()) {
                Text("No monitoring data recorded for this date yet.", color = Color.Gray)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(monitoringLogs) { log ->
                        if (log.isOffline || log.analysisSummary == "SYSTEM OFFLINE") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = offlineCardColor),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = log.timeframe.ifBlank { log.time },
                                        color = Color.LightGray,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "SYSTEM OFFLINE",
                                        color = Color(0xFFFFB74D),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardColor),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = log.timeframe.ifBlank { log.time },
                                            color = neonGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        if (log.time.isNotBlank() && log.time != log.timeframe.substringBefore(" - ")) {
                                            Text(
                                                text = "Logged at ${log.time}",
                                                color = Color.LightGray,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Avg NPK: ${log.avgN.toInt()}/${log.avgP.toInt()}/${log.avgK.toInt()} mg/kg",
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "Temp: ${String.format(Locale.US, "%.1f", log.avgTemp)}°C",
                                            color = Color.White
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "pH: ${String.format(Locale.US, "%.2f", log.avgPh)}",
                                            color = Color.White
                                        )
                                        Text(
                                            "Turb: ${String.format(Locale.US, "%.1f", log.avgTurbidity)} NTU",
                                            color = Color.White
                                        )
                                    }

                                    Text(
                                        "Water Dist: ${String.format(Locale.US, "%.1f", log.avgWaterLvl)} cm",
                                        color = Color.LightGray,
                                        fontSize = 12.sp
                                    )

                                    if (log.analysisSummary.isNotBlank()) {
                                        Text(
                                            text = log.analysisSummary,
                                            color = Color(0xFFE0F2F1),
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            modifier = Modifier.padding(top = 2.dp)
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
}