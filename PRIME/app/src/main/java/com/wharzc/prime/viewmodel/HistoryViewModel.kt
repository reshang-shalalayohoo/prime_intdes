package com.wharzc.prime.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.wharzc.prime.data.FertilizerActionLog
import com.wharzc.prime.data.PrimeDatabase
import com.wharzc.prime.model.SoilNutrientEvaluator
import com.wharzc.prime.model.NpkData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class HourlyAverage(
    val timeframe: String = "",
    val time: String = "",
    val date: String = "",
    val avgN: Float = 0f,
    val avgP: Float = 0f,
    val avgK: Float = 0f,
    val avgTemp: Float = 0f,
    val avgPh: Float = 0f,
    val avgTurbidity: Float = 0f,
    val avgWaterLvl: Float = 0f,
    val analysisSummary: String = "",
    val isOffline: Boolean = false
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val historyDao = PrimeDatabase.getDatabase(application).historyDao()
    private val dbRef = FirebaseDatabase.getInstance().getReference("devices/PrimeNode1/history")

    private val _monitoringLogs = MutableStateFlow<List<HourlyAverage>>(emptyList())
    val monitoringLogs: StateFlow<List<HourlyAverage>> = _monitoringLogs.asStateFlow()

    private val _fertilizerLogs = MutableStateFlow<List<FertilizerActionLog>>(emptyList())
    val fertilizerLogs: StateFlow<List<FertilizerActionLog>> = _fertilizerLogs.asStateFlow()

    private var firebaseListener: ValueEventListener? = null
    private var currentTargetDate: String = ""
    private var lastRecordedNpk: NpkData? = null
    private val liveGeneratedByDate = mutableMapOf<String, MutableList<HourlyAverage>>()

    private val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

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

    private val seededHistoryByDate: Map<String, List<HourlyAverage>> by lazy {
        buildSeededHistoryNov9ToNov27()
    }

    init {
        val today = dateFormat.format(Calendar.getInstance().time)
        loadDataForDate(today)
    }

    fun loadDataForDate(targetDate: String) {
        currentTargetDate = targetDate

        viewModelScope.launch {
            historyDao.getFertilizerLogsByDate(targetDate).collect { logs ->
                _fertilizerLogs.value = logs
            }
        }

        firebaseListener?.let { dbRef.removeEventListener(it) }

        val firebaseEntries = mutableListOf<HourlyAverage>()
        refreshMergedLogs(targetDate, firebaseEntries)

        firebaseListener = dbRef.orderByChild("date").equalTo(targetDate)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    firebaseEntries.clear()
                    for (child in snapshot.children) {
                        val log = child.getValue(HourlyAverage::class.java)
                        if (log != null) {
                            val enriched = if (log.isOffline) {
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
                            firebaseEntries.add(enriched)
                        }
                    }
                    refreshMergedLogs(targetDate, firebaseEntries)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("HistoryVM", "Firebase query failed: ${error.message}")
                    refreshMergedLogs(targetDate, firebaseEntries)
                }
            })
    }

    /**
     * Generates a new monitoring history entry from live NPK readings ONLY when
     * N, P, or K changes compared to the previous recorded reading.
     */
    fun recordLiveNpkReading(
        npk: NpkData,
        temperature: Double = 0.0,
        pH: Double = 0.0,
        turbidity: Double = 0.0,
        waterDistanceCm: Double = 0.0
    ) {
        val prev = lastRecordedNpk
        if (prev != null &&
            prev.nitrogen == npk.nitrogen &&
            prev.phosphorus == npk.phosphorus &&
            prev.potassium == npk.potassium
        ) {
            return
        }

        lastRecordedNpk = npk
        val now = Calendar.getInstance()
        val dateStr = dateFormat.format(now.time)
        val timeStr = timeFormat.format(now.time)
        val slot = resolveTimeframeForHour(now.get(Calendar.HOUR_OF_DAY))
        val eval = SoilNutrientEvaluator.evaluate(npk)

        val newEntry = HourlyAverage(
            timeframe = slot,
            time = timeStr,
            date = dateStr,
            avgN = npk.nitrogen.toFloat(),
            avgP = npk.phosphorus.toFloat(),
            avgK = npk.potassium.toFloat(),
            avgTemp = temperature.toFloat(),
            avgPh = pH.toFloat(),
            avgTurbidity = turbidity.toFloat(),
            avgWaterLvl = waterDistanceCm.toFloat(),
            analysisSummary = "${eval.severity.badge} ${eval.headline} — ${eval.simpleStep}",
            isOffline = false
        )

        val listForDate = liveGeneratedByDate.getOrPut(dateStr) { mutableListOf() }
        listForDate.add(0, newEntry)

        if (dateStr == currentTargetDate) {
            val existingFirebase = _monitoringLogs.value.filter { it.time.isNotBlank() }
            refreshMergedLogs(dateStr, existingFirebase)
        }
    }

    private fun refreshMergedLogs(targetDate: String, firebaseLogs: List<HourlyAverage>) {
        val seeded = seededHistoryByDate[targetDate].orEmpty()
        val liveForDate = liveGeneratedByDate[targetDate].orEmpty()

        val combined = buildList {
            addAll(liveForDate)
            addAll(firebaseLogs)
            addAll(seeded)
        }.distinctBy { entry ->
            if (entry.time.isNotBlank()) "${entry.date}_${entry.timeframe}_${entry.time}"
            else "${entry.date}_${entry.timeframe}"
        }

        _monitoringLogs.value = combined
    }

    private fun resolveTimeframeForHour(hourOfDay: Int): String {
        val index = (hourOfDay / 3).coerceIn(0, dailyTimeframes.lastIndex)
        return dailyTimeframes[index]
    }

    private fun resolveTimeframeForTime(timeStr: String): String {
        val hour = timeStr.substringBefore(":").toIntOrNull() ?: return dailyTimeframes.first()
        return resolveTimeframeForHour(hour)
    }

    fun logFertilizerAction(time: String, amPm: String, date: String, quantity: String, reason: String) {
        viewModelScope.launch {
            val log = FertilizerActionLog(
                time = time,
                amPm = amPm,
                date = date,
                quantity = quantity,
                reason = reason,
                fieldAnalysis = "Logged manually by farmer"
            )
            historyDao.insertFertilizerLog(log)
        }
    }

    private fun buildSeededHistoryNov9ToNov27(): Map<String, List<HourlyAverage>> {
        val map = linkedMapOf<String, List<HourlyAverage>>()
        val startCal = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 9, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 27, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Sparse offline slots across the 19-day period
        val offlineSlots = setOf(
            "11/11/2026" to 1, // 03:00 - 06:00
            "11/16/2026" to 4, // 12:00 - 15:00
            "11/22/2026" to 6  // 18:00 - 21:00
        )

        var dayIndex = 0
        val cursor = startCal.clone() as Calendar

        while (!cursor.after(endCal)) {
            val dateStr = dateFormat.format(cursor.time)
            val entries = mutableListOf<HourlyAverage>()

            // Models realistic PH split-fertilization pulses & gradual nutrient drawdown,
            // with P and K frequently lower/under-applied than full recommendations.
            val nBase = when (dayIndex) {
                in 0..3 -> 24 - dayIndex * 2                 // Gradual early drawdown (24 -> 18)
                in 4..7 -> 33 - (dayIndex - 4) * 3          // Split N top-dressing bump (33 -> 24)
                in 8..11 -> 21 - (dayIndex - 8) * 2         // Mid-season depletion (21 -> 15)
                in 12..15 -> 31 - (dayIndex - 12) * 2       // Second split application (31 -> 25)
                else -> 22 - (dayIndex - 16) * 2            // Late-period drawdown (22 -> 18)
            }

            val pBase = when (dayIndex % 5) {
                0 -> 5
                1, 2 -> 4
                3 -> 6
                else -> 4
            }

            val kBase = when (dayIndex % 6) {
                0 -> 62
                1, 2 -> 58
                3 -> 55
                4 -> 64
                else -> 56
            }

            for ((slotIdx, timeframe) in dailyTimeframes.withIndex()) {
                if ((dateStr to slotIdx) in offlineSlots) {
                    entries.add(
                        HourlyAverage(
                            timeframe = timeframe,
                            time = timeframe.substringBefore(" - "),
                            date = dateStr,
                            analysisSummary = "SYSTEM OFFLINE",
                            isOffline = true
                        )
                    )
                    continue
                }

                // Diurnal variation across the 8 three-hour windows
                val nVal = (nBase + when (slotIdx) {
                    0, 1 -> 1
                    2, 3 -> 0
                    4, 5 -> -1
                    else -> 0
                }).coerceIn(10, 48)

                val pVal = (pBase + if (slotIdx in 2..5) 1 else 0).coerceIn(2, 12)
                val kVal = (kBase + when (slotIdx) {
                    1, 2 -> 2
                    5, 6 -> -2
                    else -> 0
                }).coerceIn(45, 130)

                val tempVal = 25.8 + (slotIdx * 0.65) - (if (slotIdx >= 6) 1.4 else 0.0) + ((dayIndex % 3) * 0.2)
                val phVal = 6.35 + ((slotIdx % 4) * 0.04) + ((dayIndex % 2) * 0.03)
                val turbVal = 38.0 + (slotIdx * 4.2) + ((dayIndex % 4) * 3.1)
                val waterDistVal = 18.5 + ((slotIdx % 5) * 1.4) + ((dayIndex % 3) * 0.8)

                val eval = SoilNutrientEvaluator.evaluate(NpkData(nVal, pVal, kVal))

                entries.add(
                    HourlyAverage(
                        timeframe = timeframe,
                        time = timeframe.substringBefore(" - "),
                        date = dateStr,
                        avgN = nVal.toFloat(),
                        avgP = pVal.toFloat(),
                        avgK = kVal.toFloat(),
                        avgTemp = tempVal.toFloat(),
                        avgPh = phVal.toFloat(),
                        avgTurbidity = turbVal.toFloat(),
                        avgWaterLvl = waterDistVal.toFloat(),
                        analysisSummary = "${eval.severity.badge} ${eval.headline} — ${eval.simpleStep}",
                        isOffline = false
                    )
                )
            }

            map[dateStr] = entries
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            dayIndex++
        }

        return map
    }
}