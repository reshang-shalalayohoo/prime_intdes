package com.wharzc.prime.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val severity: NotificationSeverity,
    var isRead: Boolean = false
)

enum class NotificationSeverity {
    INFO,
    WARNING,
    CRITICAL
}

object NotificationGenerator {
    fun generateNotifications(data: SensorData): List<NotificationItem> {
        val list = mutableListOf<NotificationItem>()
        val timeNow = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date())

        // 1. Soil Nutrients (NPK) alerts
        val nStatus = SoilNutrientEvaluator.classifyN(data.npk.nitrogen)
        val pStatus = SoilNutrientEvaluator.classifyP(data.npk.phosphorus)
        val kStatus = SoilNutrientEvaluator.classifyK(data.npk.potassium)

        if (nStatus == NutrientStatus.LOW) {
            list.add(
                NotificationItem(
                    id = "npk_n_low",
                    title = "Low Soil Nitrogen (${data.npk.nitrogen} mg/kg)",
                    message = "Nitrogen is deficient. Consider Urea top-dressing application to prevent leaf yellowing.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.WARNING
                )
            )
        } else if (nStatus == NutrientStatus.HIGH) {
            list.add(
                NotificationItem(
                    id = "npk_n_high",
                    title = "High Soil Nitrogen (${data.npk.nitrogen} mg/kg)",
                    message = "Nitrogen level is high. Do not apply additional nitrogen to avoid lodging and blast vulnerability.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.INFO
                )
            )
        }

        if (pStatus == NutrientStatus.LOW) {
            list.add(
                NotificationItem(
                    id = "npk_p_low",
                    title = "Low Soil Phosphorus (${data.npk.phosphorus} mg/kg)",
                    message = "Phosphorus is low. Solophos (0-18-0) application recommended for root vigor.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.WARNING
                )
            )
        }

        if (kStatus == NutrientStatus.LOW) {
            list.add(
                NotificationItem(
                    id = "npk_k_low",
                    title = "Low Soil Potassium (${data.npk.potassium} mg/kg)",
                    message = "Potassium is low. Apply Muriate of Potash (MOP) to enhance grain filling and disease resistance.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.WARNING
                )
            )
        }

        // 2. Water Quality alerts
        if (data.waterQuality.pH > 0.0) {
            if (data.waterQuality.pH < 6.0) {
                list.add(
                    NotificationItem(
                        id = "wq_ph_acidic",
                        title = "Acidic Water (pH ${String.format(Locale.US, "%.2f", data.waterQuality.pH)})",
                        message = "Water acidity is below optimal range (6.0 - 7.5). Soil amendment may be needed.",
                        timestamp = timeNow,
                        severity = NotificationSeverity.WARNING
                    )
                )
            } else if (data.waterQuality.pH > 8.0) {
                list.add(
                    NotificationItem(
                        id = "wq_ph_alkaline",
                        title = "Alkaline Water (pH ${String.format(Locale.US, "%.2f", data.waterQuality.pH)})",
                        message = "Water pH is higher than optimal. Monitor irrigation intake canal.",
                        timestamp = timeNow,
                        severity = NotificationSeverity.INFO
                    )
                )
            }
        }

        if (data.waterQuality.turbidity > 250.0) {
            list.add(
                NotificationItem(
                    id = "wq_turbidity_high",
                    title = "High Turbidity (${data.waterQuality.turbidity.toInt()} NTU)",
                    message = "Heavy sediment or suspended mud detected in irrigation water.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.WARNING
                )
            )
        }

        // 3. Irrigation Water Level alerts & errors
        if (data.waterLevel.distance >= 999.0 || data.waterLevel.distance < 0.0) {
            list.add(
                NotificationItem(
                    id = "wl_sensor_error",
                    title = "Ultrasonic Sensor Error",
                    message = "Water level sensor reported timeout or out-of-range value (999.0 cm). Check probe wiring.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.CRITICAL
                )
            )
        } else if (data.waterLevel.distance > 40.0) {
            list.add(
                NotificationItem(
                    id = "wl_water_low",
                    title = "Low Water Level (${data.waterLevel.distance} cm distance)",
                    message = "Paddy water depth is dropping. Irrigation inflow recommended.",
                    timestamp = timeNow,
                    severity = NotificationSeverity.WARNING
                )
            )
        }

        // 4. Recommendation summary alert
        val eval = SoilNutrientEvaluator.evaluate(data.npk)
        if (eval.severity == SoilSeverity.WARNING || eval.severity == SoilSeverity.CRITICAL) {
            list.add(
                NotificationItem(
                    id = "fert_rec_alert",
                    title = "Fertilizer Recommendation Available",
                    message = "${eval.headline} — ${eval.simpleStep}",
                    timestamp = timeNow,
                    severity = NotificationSeverity.INFO
                )
            )
        }

        return list
    }
}
