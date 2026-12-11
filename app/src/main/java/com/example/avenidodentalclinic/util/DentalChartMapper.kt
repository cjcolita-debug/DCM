package com.example.avenidodentalclinic.util

import com.example.avenidodentalclinic.domain.model.*

/**
 * ISO 3950 FDI tooth numbering utilities and non-destructive Universal (1-32) -> FDI conversion.
 */
object DentalChartMapper {

    // Permanent quadrants in anatomical visual order (Patient's Right = posterior->midline; Left = midline->posterior)
    val UPPER_RIGHT_PERMANENT = listOf(18, 17, 16, 15, 14, 13, 12, 11)
    val UPPER_LEFT_PERMANENT = listOf(21, 22, 23, 24, 25, 26, 27, 28)
    val LOWER_RIGHT_PERMANENT = listOf(48, 47, 46, 45, 44, 43, 42, 41)
    val LOWER_LEFT_PERMANENT = listOf(31, 32, 33, 34, 35, 36, 37, 38)

    // Primary (deciduous) quadrants in anatomical visual order
    val UPPER_RIGHT_PRIMARY = listOf(55, 54, 53, 52, 51)
    val UPPER_LEFT_PRIMARY = listOf(61, 62, 63, 64, 65)
    val LOWER_RIGHT_PRIMARY = listOf(85, 84, 83, 82, 81)
    val LOWER_LEFT_PRIMARY = listOf(71, 72, 73, 74, 75)

    val ALL_PERMANENT_FDI: List<Int> =
        UPPER_RIGHT_PERMANENT + UPPER_LEFT_PERMANENT + LOWER_LEFT_PERMANENT + LOWER_RIGHT_PERMANENT

    val ALL_PRIMARY_FDI: List<Int> =
        UPPER_RIGHT_PRIMARY + UPPER_LEFT_PRIMARY + LOWER_LEFT_PRIMARY + LOWER_RIGHT_PRIMARY

    val ALL_VALID_FDI: Set<Int> = (ALL_PERMANENT_FDI + ALL_PRIMARY_FDI).toSet()

    fun isValidFdiNumber(fdiNumber: Int): Boolean = fdiNumber in ALL_VALID_FDI

    fun isUpperArch(fdiNumber: Int): Boolean {
        val quadrant = fdiNumber / 10
        return quadrant in listOf(1, 2, 5, 6)
    }

    fun isRightSide(fdiNumber: Int): Boolean {
        val quadrant = fdiNumber / 10
        return quadrant in listOf(1, 4, 5, 8)
    }

    fun isPrimaryTooth(fdiNumber: Int): Boolean {
        val quadrant = fdiNumber / 10
        return quadrant in 5..8
    }

    fun isAnteriorTooth(fdiNumber: Int): Boolean {
        val toothIndex = fdiNumber % 10
        return toothIndex in 1..3
    }

    /**
     * Returns clinically accurate short surface code for UI display
     * (e.g., Incisal 'I' / Labial 'La' for anterior teeth, Palatal 'P' for upper arch).
     * Canonical storage keys remain [ToothSurface] enum names.
     */
    fun clinicalSurfaceShortCode(fdiNumber: Int, surface: ToothSurface): String {
        val anterior = isAnteriorTooth(fdiNumber)
        val upper = isUpperArch(fdiNumber)
        return when (surface) {
            ToothSurface.OCCLUSAL -> if (anterior) "I" else "O"
            ToothSurface.BUCCAL -> if (anterior) "La" else "B"
            ToothSurface.LINGUAL -> if (upper) "P" else "L"
            ToothSurface.MESIAL -> "M"
            ToothSurface.DISTAL -> "D"
        }
    }

    /**
     * Returns the set of FDI tooth numbers that had non-empty legacy Universal records.
     */
    fun legacyChartedFdiNumbers(legacyTeeth: List<Tooth>): Set<Int> {
        return legacyTeeth.mapNotNull { tooth ->
            val converted = legacyToothToFdiRecord(tooth)
            if (converted != null && converted.isCharted()) converted.fdiNumber else null
        }.toSet()
    }

    /**
     * Converts Universal numbering (1-32) to ISO 3950 Permanent FDI numbering.
     * Returns null for out-of-range inputs.
     */
    fun universalToFdi(universalNumber: Int): Int? = when (universalNumber) {
        in 1..8 -> 19 - universalNumber     // 1->18 .. 8->11 (Upper Right)
        in 9..16 -> universalNumber + 12    // 9->21 .. 16->28 (Upper Left)
        in 17..24 -> 55 - universalNumber   // 17->38 .. 24->31 (Lower Left)
        in 25..32 -> universalNumber + 16   // 25->41 .. 32->48 (Lower Right)
        else -> null
    }

    /**
     * Converts Permanent FDI numbering back to Universal (1-32).
     * Returns null for primary teeth or invalid numbers.
     */
    fun fdiToUniversal(fdiNumber: Int): Int? = when (fdiNumber) {
        in 11..18 -> 19 - fdiNumber
        in 21..28 -> fdiNumber - 12
        in 31..38 -> 55 - fdiNumber
        in 41..48 -> fdiNumber - 16
        else -> null
    }

    /**
     * Converts a legacy Universal [Tooth] into an [FdiToothRecord] without mutating legacy data.
     */
    fun legacyToothToFdiRecord(tooth: Tooth): FdiToothRecord? {
        val fdi = universalToFdi(tooth.number) ?: return null
        val isUnmodifiedHealthy = tooth.status == ToothStatus.HEALTHY && tooth.notes.isBlank()
        if (isUnmodifiedHealthy) {
            return FdiToothRecord(fdiNumber = fdi, status = FdiToothStatus.UNCHARTED.name)
        }

        return when (tooth.status) {
            ToothStatus.HEALTHY -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                notes = tooth.notes
            )
            ToothStatus.CAVITY -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.CARIES.name),
                notes = tooth.notes
            )
            ToothStatus.FILLED -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.COMPOSITE.name),
                notes = tooth.notes
            )
            ToothStatus.MISSING -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.MISSING_CARIES.name,
                notes = tooth.notes
            )
            ToothStatus.EXTRACTED -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.MISSING_OTHER.name,
                notes = tooth.notes
            )
            ToothStatus.ROOT_CANAL -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                findings = listOf(ToothFinding.ROOT_CANAL.name),
                notes = tooth.notes
            )
            ToothStatus.CROWN -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                findings = listOf(ToothFinding.CROWN.name),
                notes = tooth.notes
            )
            ToothStatus.OTHER -> FdiToothRecord(
                fdiNumber = fdi,
                status = FdiToothStatus.PRESENT_SOUND.name,
                notes = tooth.notes.ifBlank { "Other clinical finding" }
            )
        }
    }

    /**
     * Resolves a complete, read-safe FDI tooth map from a Firestore [DentalChart].
     * Legacy Universal records are converted in memory first, then overlaid with any
     * explicitly saved [DentalChart.fdiTeeth] records. Never mutates or deletes legacy data.
     */
    fun resolveFdiTeeth(chart: DentalChart?): Map<Int, FdiToothRecord> {
        val result = mutableMapOf<Int, FdiToothRecord>()
        ALL_VALID_FDI.forEach { fdi ->
            result[fdi] = FdiToothRecord(fdiNumber = fdi)
        }

        if (chart == null) return result

        // 1. Non-destructive in-memory conversion of legacy Universal 1-32 records
        chart.teeth.forEach { legacyTooth ->
            val converted = legacyToothToFdiRecord(legacyTooth)
            if (converted != null && converted.isCharted()) {
                result[converted.fdiNumber] = converted
            }
        }

        // 2. Overlay native FDI records (authoritative once charted in FDI)
        chart.fdiTeeth.forEach { (key, record) ->
            val fdi = record.fdiNumber.takeIf { isValidFdiNumber(it) }
                ?: key.toIntOrNull()?.takeIf { isValidFdiNumber(it) }
                ?: return@forEach
            result[fdi] = record.copy(fdiNumber = fdi)
        }

        return result
    }

    /**
     * Returns the ordered FDI teeth belonging to the given [mode].
     */
    fun teethForDentitionMode(mode: DentitionMode): List<Int> = when (mode) {
        DentitionMode.PERMANENT -> ALL_PERMANENT_FDI
        DentitionMode.PRIMARY -> ALL_PRIMARY_FDI
        DentitionMode.MIXED -> ALL_PERMANENT_FDI + ALL_PRIMARY_FDI
    }

    /**
     * Marks all currently UNCHARTED teeth in [mode] as PRESENT_SOUND without altering
     * any teeth that already have findings, surface conditions, notes, or non-uncharted statuses.
     */
    fun markUnchartedAsSound(
        currentMap: Map<Int, FdiToothRecord>,
        mode: DentitionMode,
        timestamp: Long = System.currentTimeMillis()
    ): Map<Int, FdiToothRecord> {
        val updated = currentMap.toMutableMap()
        teethForDentitionMode(mode).forEach { fdi ->
            val existing = updated[fdi] ?: FdiToothRecord(fdiNumber = fdi)
            if (!existing.isCharted()) {
                updated[fdi] = existing.copy(
                    status = FdiToothStatus.PRESENT_SOUND.name,
                    updatedAt = timestamp
                )
            }
        }
        return updated
    }

    /**
     * Serializes charted teeth into Firestore map format (String FDI key -> FdiToothRecord).
     * If a tooth previously had a legacy Universal record and was explicitly reset to UNCHARTED
     * ([legacyOverrideFdiNumbers]), an explicit UNCHARTED FDI record is retained so the legacy
     * condition is not resurrected on reload — while the legacy `teeth` array remains untouched.
     */
    fun toFirestoreFdiMap(
        teethMap: Map<Int, FdiToothRecord>,
        legacyOverrideFdiNumbers: Set<Int> = emptySet()
    ): Map<String, FdiToothRecord> {
        return teethMap
            .filter { (fdi, record) ->
                isValidFdiNumber(fdi) && (record.isCharted() || fdi in legacyOverrideFdiNumbers)
            }
            .mapKeys { (fdi, _) -> fdi.toString() }
    }

    /**
     * Maps visual 5-surface positions (TOP, BOTTOM, LEFT, RIGHT, CENTER) to clinical [ToothSurface]
     * based on the tooth's quadrant (Upper vs Lower, Right vs Left).
     */
    fun visualPositionToSurface(fdiNumber: Int, position: VisualSurfacePosition): ToothSurface {
        val isUpper = isUpperArch(fdiNumber)
        val isRight = isRightSide(fdiNumber)
        return when (position) {
            VisualSurfacePosition.CENTER -> ToothSurface.OCCLUSAL
            VisualSurfacePosition.TOP -> if (isUpper) ToothSurface.BUCCAL else ToothSurface.LINGUAL
            VisualSurfacePosition.BOTTOM -> if (isUpper) ToothSurface.LINGUAL else ToothSurface.BUCCAL
            VisualSurfacePosition.LEFT -> if (isRight) ToothSurface.DISTAL else ToothSurface.MESIAL
            VisualSurfacePosition.RIGHT -> if (isRight) ToothSurface.MESIAL else ToothSurface.DISTAL
        }
    }
}

enum class VisualSurfacePosition {
    CENTER,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT
}
