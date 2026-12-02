package com.wharzc.prime.model

/**
 * Status classification for soil nutrient levels (N, P, K).
 */
enum class NutrientStatus(val label: String) {
    LOW("Low"),
    OPTIMAL("Optimal"),
    HIGH("High")
}

/**
 * Severity level for the overall soil nutrient evaluation.
 */
enum class SoilSeverity(val badge: String, val titlePrefix: String) {
    GOOD("✅", "Good"),
    WARNING("⚠️", "Warning"),
    CRITICAL("🚨", "Critical")
}

/**
 * Result of soil nutrient evaluation with per-nutrient statuses,
 * fertilizer recommendations, and plain-language guidance.
 */
data class SoilEvaluation(
    val nStatus: NutrientStatus,
    val pStatus: NutrientStatus,
    val kStatus: NutrientStatus,
    val severity: SoilSeverity,
    val headline: String,
    val urgencyNote: String,
    val whatIsHappening: String,
    val countermeasureNote: String?,
    val nKgPerHa: Int,
    val p2o5KgPerHa: Int,
    val k2oKgPerHa: Int,
    val weights: FertilizerWeights,
    val simpleStep: String
)

/**
 * Fertilizer weight calculations per hectare.
 */
data class FertilizerWeights(
    val ureaKg: Double,
    val solophosKg: Double,
    val mopKg: Double
) {
    fun ureaSacks50Kg(): Double = ureaKg / 50.0
    fun solophosSacks50Kg(): Double = solophosKg / 50.0
    fun mopSacks50Kg(): Double = mopKg / 50.0
}

/**
 * Evaluates soil nutrient (NPK) readings and produces fertilizer
 * recommendations for Philippine lowland rice (palay) farming.
 *
 * Thresholds are based on common Philippine rice soil nutrient guidelines.
 */
object SoilNutrientEvaluator {

    // ── N thresholds (mg/kg) ────────────────────────────────

    private const val N_LOW_UPPER = 20    // ≤20 → LOW
    private const val N_HIGH_LOWER = 40   // ≥40 → HIGH

    // ── P thresholds (mg/kg) ────────────────────────────────
    private const val P_LOW_UPPER = 7     // ≤7  → LOW
    private const val P_HIGH_LOWER = 20   // ≥20 → HIGH

    // ── K thresholds (mg/kg) ────────────────────────────────
    private const val K_LOW_UPPER = 50    // ≤50 → LOW
    private const val K_HIGH_LOWER = 120  // ≥120 → HIGH

    // ── Target nutrient needs per hectare (kg/ha) ───────────
    private const val N_TARGET = 80
    private const val P2O5_TARGET = 40
    private const val K2O_TARGET = 40

    // ── Fertilizer nutrient content ─────────────────────────
    private const val UREA_N_FRACTION = 0.46        // Urea is 46% N
    private const val SOLOPHOS_P2O5_FRACTION = 0.18  // Solophos is 18% P₂O₅
    private const val MOP_K2O_FRACTION = 0.60        // MOP is 60% K₂O

    fun classifyN(n: Int): NutrientStatus = when {
        n <= N_LOW_UPPER -> NutrientStatus.LOW
        n >= N_HIGH_LOWER -> NutrientStatus.HIGH
        else -> NutrientStatus.OPTIMAL
    }

    fun classifyP(p: Int): NutrientStatus = when {
        p <= P_LOW_UPPER -> NutrientStatus.LOW
        p >= P_HIGH_LOWER -> NutrientStatus.HIGH
        else -> NutrientStatus.OPTIMAL
    }

    fun classifyK(k: Int): NutrientStatus = when {
        k <= K_LOW_UPPER -> NutrientStatus.LOW
        k >= K_HIGH_LOWER -> NutrientStatus.HIGH
        else -> NutrientStatus.OPTIMAL
    }

    fun evaluate(npk: NpkData): SoilEvaluation {
        val nStat = classifyN(npk.nitrogen)
        val pStat = classifyP(npk.phosphorus)
        val kStat = classifyK(npk.potassium)

        // ── Determine needed kg/ha (0 if already optimal or high) ──
        val nNeeded = if (nStat == NutrientStatus.LOW) N_TARGET else 0
        val pNeeded = if (pStat == NutrientStatus.LOW) P2O5_TARGET else 0
        val kNeeded = if (kStat == NutrientStatus.LOW) K2O_TARGET else 0

        val weights = FertilizerWeights(
            ureaKg = if (nNeeded > 0) nNeeded / UREA_N_FRACTION else 0.0,
            solophosKg = if (pNeeded > 0) pNeeded / SOLOPHOS_P2O5_FRACTION else 0.0,
            mopKg = if (kNeeded > 0) kNeeded / MOP_K2O_FRACTION else 0.0
        )

        // ── Severity ───────────────────────────────────────────────
        val statuses = listOf(nStat, pStat, kStat)
        val lowCount = statuses.count { it == NutrientStatus.LOW }
        val highCount = statuses.count { it == NutrientStatus.HIGH }
        val hasAnyLow = lowCount > 0
        val hasAnyHigh = highCount > 0

        val severity = when {
            lowCount >= 2 || (hasAnyLow && hasAnyHigh) -> SoilSeverity.CRITICAL
            hasAnyLow || hasAnyHigh -> SoilSeverity.WARNING
            else -> SoilSeverity.GOOD
        }

        // ── Headline ───────────────────────────────────────────────
        val headline = when (severity) {
            SoilSeverity.GOOD -> "All nutrients are within optimal range"
            SoilSeverity.WARNING -> buildString {
                val lowNames = buildNutrientList(nStat, pStat, kStat, NutrientStatus.LOW)
                val highNames = buildNutrientList(nStat, pStat, kStat, NutrientStatus.HIGH)
                if (lowNames.isNotEmpty()) append("${lowNames.joinToString(", ")} is low")
                if (lowNames.isNotEmpty() && highNames.isNotEmpty()) append("; ")
                if (highNames.isNotEmpty()) append("${highNames.joinToString(", ")} is high")
            }
            SoilSeverity.CRITICAL -> "Multiple nutrient imbalances detected"
        }

        // ── Urgency ────────────────────────────────────────────────
        val urgencyNote = when (severity) {
            SoilSeverity.CRITICAL -> "Act within 1–2 days"
            SoilSeverity.WARNING -> "Address within 3–5 days"
            SoilSeverity.GOOD -> "No immediate action needed"
        }

        // ── What is happening ──────────────────────────────────────
        val whatIsHappening = buildString {
            if (nStat == NutrientStatus.LOW) appendLine("Nitrogen is low — leaves may yellow, stunting growth.")
            if (pStat == NutrientStatus.LOW) appendLine("Phosphorus is low — root development and tillering may slow.")
            if (kStat == NutrientStatus.LOW) appendLine("Potassium is low — plants may be more vulnerable to disease.")
            if (nStat == NutrientStatus.HIGH) appendLine("Nitrogen is high — excessive vegetative growth, risk of lodging.")
            if (pStat == NutrientStatus.HIGH) appendLine("Phosphorus is high — potential nutrient lock-out of zinc/iron.")
            if (kStat == NutrientStatus.HIGH) appendLine("Potassium is high — may suppress calcium/magnesium uptake.")
            if (severity == SoilSeverity.GOOD) append("Your soil nutrients are balanced — the crop should develop normally this season.")
        }.trimEnd()

        // ── Countermeasure (only when any nutrient is HIGH) ────────
        val countermeasureNote: String? = if (hasAnyHigh) {
            buildString {
                appendLine("When nutrients are high, avoid adding more of that nutrient.")
                if (nStat == NutrientStatus.HIGH) appendLine("• Skip urea/ammonium sulfate until N drops to optimal range.")
                if (pStat == NutrientStatus.HIGH) appendLine("• Skip phosphorus fertilizers; flush paddy to leach excess P.")
                if (kStat == NutrientStatus.HIGH) appendLine("• Skip MOP/potash; irrigate to dilute K concentration.")
                append("Monitor readings over the next 1–2 weeks before resuming fertilization.")
            }
        } else null

        // ── Simple step ────────────────────────────────────────────
        val simpleStep = when (severity) {
            SoilSeverity.GOOD -> "Maintain current practices. Re-check soil in 7 days."
            SoilSeverity.WARNING -> {
                val lowNames = buildNutrientList(nStat, pStat, kStat, NutrientStatus.LOW)
                if (lowNames.isNotEmpty()) "Apply recommended fertilizer for ${lowNames.joinToString(" and ")} within 3–5 days."
                else "Hold off on fertilizing high nutrients and re-check in a week."
            }
            SoilSeverity.CRITICAL -> "Apply corrective fertilizer immediately and re-check in 2 days."
        }

        return SoilEvaluation(
            nStatus = nStat,
            pStatus = pStat,
            kStatus = kStat,
            severity = severity,
            headline = headline,
            urgencyNote = urgencyNote,
            whatIsHappening = whatIsHappening,
            countermeasureNote = countermeasureNote,
            nKgPerHa = nNeeded,
            p2o5KgPerHa = pNeeded,
            k2oKgPerHa = kNeeded,
            weights = weights,
            simpleStep = simpleStep
        )
    }

    private fun buildNutrientList(
        nStat: NutrientStatus,
        pStat: NutrientStatus,
        kStat: NutrientStatus,
        target: NutrientStatus
    ): List<String> = buildList {
        if (nStat == target) add("Nitrogen")
        if (pStat == target) add("Phosphorus")
        if (kStat == target) add("Potassium")
    }

    fun formatKg(kg: Double): String = "%.1f kg".format(kg)
    fun formatSacks(sacks: Double): String = "%.1f sack(s)".format(sacks)
}
