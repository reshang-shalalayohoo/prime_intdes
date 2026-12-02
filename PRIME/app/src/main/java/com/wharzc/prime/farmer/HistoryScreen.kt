package com.wharzc.prime.farmer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.SignalCellularConnectedNoInternet0Bar
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.theme.*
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
                }) { Text("OK", color = PrimeGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = PrimeTextLight) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PrimeBgScreen)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Date Picker Trigger Card
            Card(
                onClick = { showDatePicker = true },
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = PrimeGreenPale
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.CalendarMonth,
                                    contentDescription = "Pick Date",
                                    tint = PrimeGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("HISTORY LOG DATE", color = PrimeGreenDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(selectedDate, color = PrimeTextDark, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PrimeGreenPale
                    ) {
                        Text(
                            "Change",
                            color = PrimeGreenDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (monitoringLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No monitoring data recorded for this date yet.",
                        color = PrimeTextLight,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(monitoringLogs) { log ->
                        if (log.isOffline || log.analysisSummary == "SYSTEM OFFLINE") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.SignalCellularConnectedNoInternet0Bar,
                                        contentDescription = null,
                                        tint = PrimeGoldDark,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = log.timeframe.ifBlank { log.time },
                                            color = PrimeTextDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "SYSTEM OFFLINE",
                                            color = PrimeGoldDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.Timeline,
                                                contentDescription = null,
                                                tint = PrimeGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = log.timeframe.ifBlank { log.time },
                                                color = PrimeGreenDark,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }

                                        if (log.time.isNotBlank() && log.time != log.timeframe.substringBefore(" - ")) {
                                            Text(
                                                text = "@ ${log.time}",
                                                color = PrimeTextLight,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = PrimeDivider)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "NPK: ${log.avgN.toInt()} / ${log.avgP.toInt()} / ${log.avgK.toInt()} mg/kg",
                                            color = PrimeTextDark,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            "${String.format(Locale.US, "%.1f", log.avgTemp)}°C",
                                            color = PrimeGreenDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "pH: ${String.format(Locale.US, "%.2f", log.avgPh)}",
                                            color = PrimeTextMedium,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "Turb: ${String.format(Locale.US, "%.1f", log.avgTurbidity)} NTU",
                                            color = PrimeTextMedium,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "Water: ${String.format(Locale.US, "%.1f", log.avgWaterLvl)} cm",
                                            color = PrimeTextMedium,
                                            fontSize = 12.sp
                                        )
                                    }

                                    if (log.analysisSummary.isNotBlank()) {
                                        Surface(
                                            color = PrimeBgLight,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = log.analysisSummary,
                                                color = PrimeGreenDark,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(8.dp)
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
}
