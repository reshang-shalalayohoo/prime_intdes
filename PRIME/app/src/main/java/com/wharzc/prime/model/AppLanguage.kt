package com.wharzc.prime.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    TAGALOG("tl", "Tagalog")
}

// Global observable language state holder
object LanguageState {
    var currentLanguage = mutableStateOf(AppLanguage.ENGLISH)
}

val LocalAppLanguage = compositionLocalOf { LanguageState.currentLanguage }

object AppStrings {
    fun get(key: String, lang: AppLanguage = LanguageState.currentLanguage.value): String {
        return when (lang) {
            AppLanguage.ENGLISH -> englishStrings[key] ?: key
            AppLanguage.TAGALOG -> tagalogStrings[key] ?: englishStrings[key] ?: key
        }
    }

    private val englishStrings = mapOf(
        // Navigation
        "nav_dashboard" to "Dashboard",
        "nav_monitoring" to "Monitoring",
        "nav_fertilizer" to "Fertilizer",
        "nav_history" to "History",
        "nav_profile" to "Profile",

        // Top Header & Controls
        "app_name" to "PRIME",
        "notifications" to "Notifications",
        "mark_all_read" to "Mark as Read",
        "no_notifications" to "No notifications available.",

        // Dashboard Overview
        "hello_farmer" to "Hello",
        "farm_summary_sub" to "General Farm Overview & Health Status",
        "farm_location_label" to "FARM LOCATION • PrimeNode1",
        "view_on_map" to "View on Map ↓",
        "selected_date" to "Selected Date:",
        "live_feed" to "LIVE SENSOR FEED",
        "historical_filter" to "HISTORICAL FILTER",
        "overall_status" to "Overall Status",
        "status_optimal" to "Good Condition",
        "status_warning" to "Attention Needed",
        "status_critical" to "Critical Condition",
        "overall_status_good_desc" to "Soil nutrients and water levels are well-balanced for rice growth.",
        "overall_status_warn_desc" to "One or more parameters require your attention.",
        "quick_shortcuts" to "Quick Actions",
        "shortcut_monitoring" to "Detailed Sensor Monitoring",
        "shortcut_fertilizer" to "Fertilizer Recommendations",
        "device_conn_summary" to "Device Connection Status",
        "esp32_active" to "ESP32 Controller: Online",
        "esp32_offline" to "ESP32 Controller: Offline",
        "node_id" to "Node ID: PrimeNode1",
        "latest_fert_summary" to "Latest Fertilizer Recommendation",
        "view_recommendation" to "View Recommendation ›",
        "no_data_date" to "No sensor readings available for this date.",

        // Device Overview
        "device_overview_title" to "Device & Hardware Overview",
        "device_overview_sub" to "Status of installed IoT monitoring components",
        "main_controller" to "Main Controller",
        "esp32_desc" to "ESP32 micro-controller processing sensor signals & Wi-Fi transmission",
        "soil_sensors" to "Soil Monitoring Sensors",
        "npk_sensor_desc" to "7-in-1 Soil RS485 probe measuring Nitrogen, Phosphorus & Potassium",
        "water_sensors" to "Water Quality Sensors",
        "temp_sensor_desc" to "DS18B20 waterproof digital temperature sensor",
        "turbidity_sensor_desc" to "Optical turbidity sensor measuring water clarity/sediment",
        "ph_sensor_desc" to "Analog glass-electrode probe for acidity/alkalinity",
        "irrigation_sensor" to "Irrigation Monitoring",
        "ultrasonic_sensor_desc" to "JSN-SR04T waterproof ultrasonic distance sensor",
        "comm_modules" to "Communication & Power Modules",
        "wifi_firebase_desc" to "2.4GHz Wi-Fi link syncing with Firebase Realtime Database",
        "power_module_desc" to "5V/3.3V Step-down regulator with Li-Ion battery/solar power",
        "status_online" to "Online / Working",
        "status_warning_label" to "Warning",
        "status_offline" to "Offline / Error",

        // Monitoring Page
        "monitoring_title" to "Sensor Monitoring",
        "npk_title" to "Soil Nutrients (NPK)",
        "water_quality_title" to "Water Quality",
        "irrigation_title" to "Irrigation Water Level",
        "map_title" to "Hardware Deployment Map",
        "view_logs" to "View Logs",
        "trend_analysis_title" to "Trend and Analysis",
        "hourly" to "Hourly",
        "daily" to "Daily",
        "weekly" to "Weekly",
        "nitrogen" to "Nitrogen (N)",
        "phosphorus" to "Phosphorus (P)",
        "potassium" to "Potassium (K)",
        "water_temp" to "Water Temp",
        "turbidity" to "Turbidity",
        "ph_level" to "pH Level",
        "water_level" to "Water Level",
        "sensor_error" to "Sensor Error",
        "invalid_reading" to "Invalid Reading",
        "sensor_error_desc" to "Echo timeout or out of range (999.0 cm). Check ultrasonic wiring.",
        "distance_to_water" to "Sensor distance to water surface",

        // Classifications
        "low" to "Low",
        "optimal" to "Optimal",
        "high" to "High",
        "acidic" to "Acidic",
        "neutral" to "Neutral",
        "alkaline" to "Alkaline",
        "clear" to "Clear",
        "moderate" to "Moderate",
        "turbid" to "Turbid",
        "cool" to "Cool",
        "warm" to "Warm",

        // Fertilizer Page
        "fert_page_title" to "Fertilizer Recommendations",
        "fert_overview_title" to "Soil Nutrient Overview",
        "fert_recommended_products" to "Recommended Fertilizers",
        "application_guide" to "Application Guide",
        "why_recommended" to "Why This is Recommended",
        "schedules_reminders" to "Application Schedules & Alarms",
        "add_schedule" to "+ Add Schedule",
        "no_schedules" to "No scheduled fertilizer tasks yet.",
        "crop_stage" to "Crop: Palay (Lowland Rice)",
        "urea_name" to "Urea (46-0-0)",
        "solophos_name" to "Solophos (0-18-0)",
        "mop_name" to "Muriate of Potash (0-0-60)",

        // Profile & Guide
        "profile_title" to "Farmer Profile & Settings",
        "account_details" to "Account Details",
        "full_name" to "Full Name",
        "email_address" to "Email Address",
        "system_role" to "System Role",
        "farmer_role" to "Farmer / Field User",
        "connected_node" to "Connected Node",
        "language_setting" to "Application Language",
        "open_guide" to "User Guide & Instructions",
        "open_guide_sub" to "Learn how to understand sensors and recommendations",
        "logout_prime" to "Log Out of PRIME",
        "confirm_logout" to "Confirm Logout",
        "logout_message" to "Are you sure you want to log out of your PRIME farmer account?",
        "cancel" to "Cancel",
        "logout" to "Log Out",
        "close" to "Close"
    )

    private val tagalogStrings = mapOf(
        // Navigation
        "nav_dashboard" to "Dashboard",
        "nav_monitoring" to "Pagmomonitor",
        "nav_fertilizer" to "Pataba",
        "nav_history" to "Kasaysayan",
        "nav_profile" to "Profile",

        // Top Header & Controls
        "app_name" to "PRIME",
        "notifications" to "Mga Abiso",
        "mark_all_read" to "Markahan na Nabasa",
        "no_notifications" to "Walang available na mga abiso.",

        // Dashboard Overview
        "hello_farmer" to "Kamusta",
        "farm_summary_sub" to "Pangkalahatang Tanawin at Kalagayan ng Bukid",
        "farm_location_label" to "LOKASYON NG BUKID • PrimeNode1",
        "view_on_map" to "Tingnan sa Mapa ↓",
        "selected_date" to "Napiling Petsa:",
        "live_feed" to "LIVE NA TALA",
        "historical_filter" to "NAKARAANG PETSA",
        "overall_status" to "Pangkalahatang Kalagayan",
        "status_optimal" to "Maayos na Kalagayan",
        "status_warning" to "Kailangan ng Pansin",
        "status_critical" to "Nangangailangan ng Aksyon",
        "overall_status_good_desc" to "Balanse ang sustansya ng lupa at tubig para sa magandang ani.",
        "overall_status_warn_desc" to "May ilang sukat na nangangailangan ng iyong pagsusuri.",
        "quick_shortcuts" to "Mabilisang Aksyon",
        "shortcut_monitoring" to "Detalyadong Pagmomonitor ng Sensor",
        "shortcut_fertilizer" to "Rekomendasyon sa Pataba",
        "device_conn_summary" to "Kalagayan ng mga Kagamitan (Device)",
        "esp32_active" to "ESP32 Controller: Nakakonekta",
        "esp32_offline" to "ESP32 Controller: Hindi Nakakonekta",
        "node_id" to "Node ID: PrimeNode1",
        "latest_fert_summary" to "Pinakabagong Payo sa Pataba",
        "view_recommendation" to "Tingnan ang Rekomendasyon ›",
        "no_data_date" to "Walang nakatalang sensor reading para sa petsang ito.",

        // Device Overview
        "device_overview_title" to "Kagamitan at Hardware ng PRIME",
        "device_overview_sub" to "Kalagayan ng mga nakakabit na sensor at controller",
        "main_controller" to "Pangunahing Controller",
        "esp32_desc" to "ESP32 board na nagpoproseso ng sensor at nagpapadala sa Wi-Fi",
        "soil_sensors" to "Sensor sa Sustansya ng Lupa",
        "npk_sensor_desc" to "NPK probe na sumusukat sa Nitrogen, Phosphorus at Potassium",
        "water_sensors" to "Sensor sa Kalidad ng Tubig",
        "temp_sensor_desc" to "DS18B20 waterproof sensor para sa temperatura ng tubig",
        "turbidity_sensor_desc" to "Optical turbidity sensor para sa linaw at labo ng tubig",
        "ph_sensor_desc" to "Probe para sa asido at alkalinity (pH) ng tubig",
        "irrigation_sensor" to "Pagmomonitor ng Irigasyon",
        "ultrasonic_sensor_desc" to "Waterproof ultrasonic sensor na sumusukat sa taas ng tubig",
        "comm_modules" to "Koneksyon at Suplay ng Kuryente",
        "wifi_firebase_desc" to "Wi-Fi link na nagpapadala ng live data sa Firebase database",
        "power_module_desc" to "Power regulator na may baterya at solar support",
        "status_online" to "Gumagana / Online",
        "status_warning_label" to "Babala",
        "status_offline" to "Offline / May Problema",

        // Monitoring Page
        "monitoring_title" to "Detalyadong Pagmomonitor",
        "npk_title" to "Sustansya ng Lupa (NPK)",
        "water_quality_title" to "Kalidad ng Tubig",
        "irrigation_title" to "Lebel ng Tubig sa Irigasyon",
        "map_title" to "Mapa ng Nakakabit na Kagamitan",
        "view_logs" to "Talaan",
        "trend_analysis_title" to "Pagsusuri at Trend ng Datos",
        "hourly" to "Bawat Oras",
        "daily" to "Arawan",
        "weekly" to "Lingguhan",
        "nitrogen" to "Nitrogen (N)",
        "phosphorus" to "Phosphorus (P)",
        "potassium" to "Potassium (K)",
        "water_temp" to "Temperatura ng Tubig",
        "turbidity" to "Labo ng Tubig",
        "ph_level" to "Lebel ng pH",
        "water_level" to "Lebel ng Tubig",
        "sensor_error" to "Problema sa Sensor",
        "invalid_reading" to "Maling Sukat",
        "sensor_error_desc" to "Out of range o walang echo (999.0 cm). Tignan ang kable ng sensor.",
        "distance_to_water" to "Layo ng sensor mula sa ibabaw ng tubig",

        // Classifications
        "low" to "Mababa",
        "optimal" to "Sapat / Tamang-tama",
        "high" to "Mataas",
        "acidic" to "Maasido (Acidic)",
        "neutral" to "Neutral (Balanse)",
        "alkaline" to "Alkaline",
        "clear" to "Malinaw",
        "moderate" to "Katamtaman",
        "turbid" to "Malabo",
        "cool" to "Malamig",
        "warm" to "Maikit / Mainit",

        // Fertilizer Page
        "fert_page_title" to "Rekomendasyon sa Pataba",
        "fert_overview_title" to "Pagsusuri sa Sustansya ng Lupa",
        "fert_recommended_products" to "Mga Inirerekomendang Pataba",
        "application_guide" to "Gabay sa Pagpapataba",
        "why_recommended" to "Paliwanag sa Rekomendasyon",
        "schedules_reminders" to "Iskedyul at Paalala sa Paglalagay",
        "add_schedule" to "+ Magdagdag ng Iskedyul",
        "no_schedules" to "Walang nakatakdang iskedyul sa ngayon.",
        "crop_stage" to "Pananim: Palay",
        "urea_name" to "Urea (46-0-0)",
        "solophos_name" to "Solophos (0-18-0)",
        "mop_name" to "Muriate of Potash (0-0-60)",

        // Profile & Guide
        "profile_title" to "Profile ng Magsasaka at Settings",
        "account_details" to "Impormasyon ng Account",
        "full_name" to "Buong Pangalan",
        "email_address" to "Email Address",
        "system_role" to "Tungkulin sa Sistema",
        "farmer_role" to "Magsasaka / Field User",
        "connected_node" to "Nakakonektang Node",
        "language_setting" to "Wika ng Application",
        "open_guide" to "Gabay sa Paggamit ng PRIME",
        "open_guide_sub" to "Matutunan kung paano unawain ang mga sensor at pataba",
        "logout_prime" to "Mag-Log Out sa PRIME",
        "confirm_logout" to "Kumpirmahin ang Pag-logout",
        "logout_message" to "Sigurado ka bang nais mong mag-log out sa iyong PRIME account?",
        "cancel" to "Kanselahin",
        "logout" to "Mag-Log Out",
        "close" to "Isara"
    )
}
