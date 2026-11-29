package com.wharzc.prime.farmer

import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.model.NutrientStatus
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.viewmodel.SensorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val ColorOptimalGreen = Color(0xFF22C55E)
private val ColorLowYellow = Color(0xFFFACC15)
private val ColorHighRed = Color(0xFFEF4444)

private fun npkColorAndLabel(status: NutrientStatus): Pair<Color, String> = when (status) {
    NutrientStatus.LOW -> ColorLowYellow to "Low"
    NutrientStatus.OPTIMAL -> ColorOptimalGreen to "Optimal"
    NutrientStatus.HIGH -> ColorHighRed to "High"
}

private fun cleanBarangayName(raw: String?): String? {
    val cleaned = raw
        ?.replace(Regex("(?i)^(barangay|brgy\\.?|sitio|purok)\\s+"), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() && !it.equals("unnamed road", ignoreCase = true) }
    return cleaned?.let { "Brgy. $it" }
}

private fun extractBarangayAndCity(address: Address?): Pair<String?, String?> {
    if (address == null) return null to null

    val line0Parts = address.getAddressLine(0)
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        .orEmpty()

    val lineBarangay = line0Parts.firstOrNull {
        it.contains("barangay", ignoreCase = true) || it.contains("brgy", ignoreCase = true)
    }

    val barangay = cleanBarangayName(
        address.subLocality ?: lineBarangay ?: address.thoroughfare
    )

    val city = (address.locality ?: address.subAdminArea ?: line0Parts.getOrNull(1))
        ?.replace(Regex("(?i)^municipality of\\s+"), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    return barangay to city
}

private fun formatLocationText(barangay: String?, city: String?, lat: Double, lng: Double): String {
    return when {
        barangay != null && city != null -> "$barangay, $city"
        barangay != null -> barangay
        city != null -> city
        else -> String.format(Locale.US, "%.4f, %.4f", lat, lng)
    }
}

@Composable
fun MonitoringScreen(viewModel: SensorViewModel) {
    val data by viewModel.sensorData.collectAsState()
    val context = LocalContext.current

    val bgColor = Color(0xFF195532)
    val cardColor = Color(0xFF2A5339)
    val neonGreen = Color(0xFF00FFCC)
    val neonBlue = Color(0xFF42A5F5)

    val nStatus = remember(data.npk.nitrogen) { SoilNutrientEvaluator.classifyN(data.npk.nitrogen) }
    val pStatus = remember(data.npk.phosphorus) { SoilNutrientEvaluator.classifyP(data.npk.phosphorus) }
    val kStatus = remember(data.npk.potassium) { SoilNutrientEvaluator.classifyK(data.npk.potassium) }

    val (nColor, nLabel) = npkColorAndLabel(nStatus)
    val (pColor, pLabel) = npkColorAndLabel(pStatus)
    val (kColor, kLabel) = npkColorAndLabel(kStatus)

    var resolvedLocation by remember { mutableStateOf("Locating device...") }

    LaunchedEffect(data.location.latitude, data.location.longitude, data.location.barangay, data.location.city) {
        val lat = data.location.latitude
        val lng = data.location.longitude

        val hasValidCoords = lat != 0.0 && lng != 0.0 &&
                lat in -90.0..90.0 && lng in -180.0..180.0

        if (!hasValidCoords) {
            val fallbackBrgy = cleanBarangayName(data.location.barangay.takeIf { it != "Loading..." })
            val fallbackCity = data.location.city.takeIf { it.isNotBlank() && it != "Loading..." }
            resolvedLocation = when {
                fallbackBrgy != null && fallbackCity != null -> "$fallbackBrgy, $fallbackCity"
                fallbackBrgy != null -> fallbackBrgy
                fallbackCity != null -> fallbackCity
                else -> "Location unavailable"
            }
            return@LaunchedEffect
        }

        resolvedLocation = withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var result: Address? = null
                    geocoder.getFromLocation(lat, lng, 1) { addresses ->
                        result = addresses.firstOrNull()
                    }
                    var attempts = 0
                    while (result == null && attempts < 20) {
                        kotlinx.coroutines.delay(50)
                        attempts++
                    }
                    result
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }

                var (brgy, city) = extractBarangayAndCity(address)

                // Fallback to Nominatim if Geocoder omits Barangay or City
                if (brgy == null || city == null) {
                    val url = java.net.URL(
                        "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&zoom=16&addressdetails=1"
                    )
                    val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                        setRequestProperty("User-Agent", "PRIME-IoT-App/1.0")
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = org.json.JSONObject(body)
                    val addrObj = json.optJSONObject("address")
                    if (addrObj != null) {
                        val osmBrgy = cleanBarangayName(
                            addrObj.optString("neighbourhood").ifBlank {
                                addrObj.optString("suburb").ifBlank {
                                    addrObj.optString("village").ifBlank {
                                        addrObj.optString("hamlet")
                                    }
                                }
                            }
                        )
                        val osmCity = addrObj.optString("city").ifBlank {
                            addrObj.optString("municipality").ifBlank {
                                addrObj.optString("town")
                            }
                        }.takeIf { it.isNotBlank() }

                        brgy = brgy ?: osmBrgy
                        city = city ?: osmCity
                    }
                }

                formatLocationText(brgy, city, lat, lng)
            } catch (_: Exception) {
                String.format(Locale.US, "%.4f, %.4f", lat, lng)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
    ) {
        // Device Location Section (Barangay & City only)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Device Location",
                        tint = neonGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Device Location",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = resolvedLocation,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // NPK Section (Low = Yellow, Optimal = Green, High = Red)
        item {
            SectionTitle("Soil Nutrients (NPK)")
            Card(colors = CardDefaults.cardColors(containerColor = cardColor), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CircularDial(
                        title = "Nitrogen",
                        subtitle = nLabel,
                        value = data.npk.nitrogen.toFloat(),
                        max = 100f,
                        unit = "mg/kg",
                        color = nColor,
                        subtitleColor = nColor
                    )
                    CircularDial(
                        title = "Phosphorus",
                        subtitle = pLabel,
                        value = data.npk.phosphorus.toFloat(),
                        max = 50f,
                        unit = "mg/kg",
                        color = pColor,
                        subtitleColor = pColor
                    )
                    CircularDial(
                        title = "Potassium",
                        subtitle = kLabel,
                        value = data.npk.potassium.toFloat(),
                        max = 150f,
                        unit = "mg/kg",
                        color = kColor,
                        subtitleColor = kColor
                    )
                }
            }
        }

        // Water Quality Section
        item {
            SectionTitle("Water Quality")
            Card(colors = CardDefaults.cardColors(containerColor = cardColor), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CircularDial(
                            title = "Temp",
                            value = data.waterQuality.temperature.toFloat(),
                            max = 50f,
                            unit = "°C",
                            color = Color(0xFFEF5350)
                        )
                        CircularDial(
                            title = "Turbidity",
                            value = data.waterQuality.turbidity.toFloat(),
                            max = 500f,
                            unit = "NTU",
                            color = neonBlue,
                            displayValue = if (data.waterQuality.turbidity >= 500.0) "500+" else data.waterQuality.turbidity.toInt().toString()
                        )
                    }

                    // pH Linear Gauge (formatted to 2 decimal places)
                    val formattedPh = String.format(Locale.US, "%.2f", data.waterQuality.pH)
                    val phProgress = (data.waterQuality.pH / 14.0).toFloat().coerceIn(0f, 1f)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("pH Level: $formattedPh", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { phProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            color = neonGreen,
                            trackColor = Color.DarkGray,
                            strokeCap = StrokeCap.Round
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0 (Acidic)", color = Color.Gray, fontSize = 10.sp)
                            Text("7 (Neutral)", color = Color.Gray, fontSize = 10.sp)
                            Text("14 (Alkaline)", color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Water Level Section
        item {
            SectionTitle("Irrigation Water Level")
            Card(colors = CardDefaults.cardColors(containerColor = cardColor), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaterTankIndicator(distanceCm = data.waterLevel.distance.toFloat(), maxDepthCm = 100f)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Status", color = Color.LightGray, fontSize = 14.sp)
                        Text(data.waterLevel.status, color = neonBlue, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Distance", color = Color.LightGray, fontSize = 14.sp)
                        Text("${data.waterLevel.distance} cm", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, color = Color.LightGray, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
fun CircularDial(
    title: String,
    value: Float,
    max: Float,
    unit: String,
    color: Color,
    subtitle: String? = null,
    subtitleColor: Color = Color.LightGray,
    displayValue: String = value.toInt().toString()
) {
    val progress = (value / max).coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(80.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color.DarkGray,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = 270f * progress,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = displayValue, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(text = unit, color = Color.Gray, fontSize = 10.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        if (subtitle != null) {
            Text(text = subtitle, color = subtitleColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun WaterTankIndicator(distanceCm: Float, maxDepthCm: Float) {
    val fillPercentage = (1f - (distanceCm / maxDepthCm)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .width(60.dp)
            .height(120.dp)
            .background(Color.DarkGray, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(fillPercentage)
                .background(Color(0xFF42A5F5), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
        )
        Text(
            "${(fillPercentage * 100).toInt()}%",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}