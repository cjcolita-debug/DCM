package com.example.avenidodentalclinic.util

import com.example.avenidodentalclinic.domain.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Tooth3dPayload(
    val fdiNumber: Int,
    val colorHex: String,
    val badge: String,
    val visualStyle: String
)

@Serializable
data class DentalChart3dPayload(
    val dentitionMode: String,
    val teeth: List<Tooth3dPayload>
)

object DentalChart3dSerializer {
    private val json = Json { encodeDefaults = true }

    const val COLOR_IVORY = "#F2EEE5"
    const val COLOR_SKY_BLUE = "#2196F3"
    const val COLOR_CARIES_RED = "#E53935"
    const val COLOR_AMALGAM_SLATE = "#607D8B"
    const val COLOR_SEALANT_TEAL = "#00897B"
    const val COLOR_TEMP_AMBER = "#FB8C00"
    const val COLOR_RCT_INDIGO = "#5C6BC0"
    const val COLOR_FRACTURE_CHARCOAL = "#455A64"
    const val COLOR_PROSTHESIS_LIGHT_BLUE = "#90CAF9"
    const val COLOR_IMPLANT_TITANIUM = "#90A4AE"
    const val COLOR_ROOT_FRAGMENT = "#78909C"

    fun toTooth3dPayload(record: FdiToothRecord): Tooth3dPayload {
        val status = record.parsedStatus()
        val findings = record.parsedFindings()
        val surfaces = record.parsedSurfaces()
        val badge = record.primaryBadgeCode()

        val (colorHex, visualStyle) = when (status) {
            FdiToothStatus.MISSING_CARIES,
            FdiToothStatus.MISSING_OTHER -> COLOR_IVORY to "MISSING"

            FdiToothStatus.IMPACTED,
            FdiToothStatus.UNERUPTED -> COLOR_IVORY to "IMPACTED"

            FdiToothStatus.IMPLANT -> COLOR_IMPLANT_TITANIUM to "IMPLANT"
            FdiToothStatus.ROOT_FRAGMENT -> COLOR_ROOT_FRAGMENT to "ROOT_FRAGMENT"
            FdiToothStatus.BRIDGE_PONTIC,
            FdiToothStatus.REMOVABLE_DENTURE -> COLOR_PROSTHESIS_LIGHT_BLUE to "NORMAL"

            FdiToothStatus.UNCHARTED,
            FdiToothStatus.PRESENT_SOUND -> resolveClinicalSurfaceOrFindingVisual(findings, surfaces)
        }

        return Tooth3dPayload(
            fdiNumber = record.fdiNumber,
            colorHex = colorHex,
            badge = badge,
            visualStyle = visualStyle
        )
    }

    private fun resolveClinicalSurfaceOrFindingVisual(
        findings: Set<ToothFinding>,
        surfaces: Map<ToothSurface, SurfaceCondition>
    ): Pair<String, String> {
        // Prioritize active caries visually, then restorations/findings
        if (SurfaceCondition.CARIES in surfaces.values) {
            return COLOR_CARIES_RED to "NORMAL"
        }
        if (SurfaceCondition.COMPOSITE in surfaces.values) {
            return COLOR_SKY_BLUE to "NORMAL"
        }
        if (SurfaceCondition.AMALGAM in surfaces.values) {
            return COLOR_AMALGAM_SLATE to "AMALGAM"
        }
        if (SurfaceCondition.SEALANT in surfaces.values) {
            return COLOR_SEALANT_TEAL to "NORMAL"
        }
        if (SurfaceCondition.TEMPORARY_FILLING in surfaces.values) {
            return COLOR_TEMP_AMBER to "NORMAL"
        }
        if (ToothFinding.CROWN in findings || ToothFinding.BRIDGE_ABUTMENT in findings || ToothFinding.VENEER in findings) {
            return COLOR_SKY_BLUE to "NORMAL"
        }
        if (ToothFinding.ROOT_CANAL in findings) {
            return COLOR_RCT_INDIGO to "NORMAL"
        }
        if (ToothFinding.FRACTURED in findings) {
            return COLOR_FRACTURE_CHARCOAL to "NORMAL"
        }
        return COLOR_IVORY to "NORMAL"
    }

    fun buildPayload(
        fdiTeeth: Map<Int, FdiToothRecord>,
        displayMode: DentitionMode
    ): DentalChart3dPayload {
        val effectiveMode = if (displayMode == DentitionMode.PRIMARY) {
            DentitionMode.PRIMARY
        } else {
            DentitionMode.PERMANENT
        }
        val teethList = DentalChartMapper.teethForDentitionMode(effectiveMode).map { fdi ->
            val rec = fdiTeeth[fdi] ?: FdiToothRecord(fdiNumber = fdi)
            toTooth3dPayload(rec.copy(fdiNumber = fdi))
        }
        return DentalChart3dPayload(
            dentitionMode = effectiveMode.name,
            teeth = teethList
        )
    }

    fun toJson(
        fdiTeeth: Map<Int, FdiToothRecord>,
        displayMode: DentitionMode
    ): String = json.encodeToString(buildPayload(fdiTeeth, displayMode))
}
