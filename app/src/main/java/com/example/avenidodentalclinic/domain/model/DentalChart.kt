package com.example.avenidodentalclinic.domain.model

import com.google.firebase.firestore.Exclude

// Legacy Universal 1-32 enum preserved for 100% backward compatibility with existing Firestore documents
enum class ToothStatus {
    HEALTHY,
    CAVITY,
    FILLED,
    MISSING,
    EXTRACTED,
    ROOT_CANAL,
    CROWN,
    OTHER
}

// Legacy Universal 1-32 tooth record preserved untouched
data class Tooth(
    val number: Int = 0,
    val status: ToothStatus = ToothStatus.HEALTHY,
    val notes: String = ""
)

enum class DentitionMode(val label: String) {
    PERMANENT("Permanent"),
    MIXED("Mixed"),
    PRIMARY("Primary")
}

enum class ChartSide(val label: String) {
    RIGHT("Patient's Right"),
    LEFT("Patient's Left")
}

enum class ToothSurface(val shortCode: String, val displayName: String) {
    OCCLUSAL("O", "Occlusal / Incisal"),
    BUCCAL("B", "Buccal / Labial"),
    LINGUAL("L", "Lingual / Palatal"),
    MESIAL("M", "Mesial"),
    DISTAL("D", "Distal")
}

enum class FdiToothStatus(
    val code: String,
    val label: String,
    val description: String
) {
    UNCHARTED("", "Uncharted", "Not yet evaluated"),
    PRESENT_SOUND("✓", "Present (Sound)", "Sound when nothing else is charted"),
    MISSING_CARIES("M", "Missing: Caries", "Missing due to caries"),
    MISSING_OTHER("MO", "Missing: Other Cause", "Missing due to extraction or other cause"),
    IMPACTED("Im", "Impacted", "Impacted tooth"),
    UNERUPTED("Un", "Unerupted", "Unerupted tooth"),
    ROOT_FRAGMENT("Rf", "Root Fragment", "Retained root fragment"),
    IMPLANT("Imp", "Implant", "Dental implant"),
    BRIDGE_PONTIC("P", "Bridge Pontic", "Fixed bridge pontic"),
    REMOVABLE_DENTURE("Rm", "Removable Denture", "Removable prosthesis")
}

enum class ToothFinding(
    val code: String,
    val label: String
) {
    CROWN("JC", "Crown"),
    BRIDGE_ABUTMENT("Ab", "Bridge Abutment"),
    ROOT_CANAL("RCT", "Root Canal Treated"),
    VENEER("V", "Veneer"),
    FRACTURED("Fx", "Fractured")
}

enum class SurfaceCondition(
    val code: String,
    val label: String
) {
    NONE("", "Clear"),
    COMPOSITE("Co", "Composite"),
    CARIES("C", "Caries"),
    AMALGAM("Am", "Amalgam"),
    SEALANT("S", "Sealant"),
    TEMPORARY_FILLING("TF", "Temp Filling")
}

data class FdiToothRecord(
    val fdiNumber: Int = 0,
    val status: String = FdiToothStatus.UNCHARTED.name,
    val findings: List<String> = emptyList(),
    val surfaces: Map<String, String> = emptyMap(),
    val notes: String = "",
    val updatedAt: Long = 0L
) {
    fun parsedStatus(): FdiToothStatus =
        runCatching { FdiToothStatus.valueOf(status) }.getOrDefault(FdiToothStatus.UNCHARTED)

    fun parsedFindings(): Set<ToothFinding> =
        findings.mapNotNull { runCatching { ToothFinding.valueOf(it) }.getOrNull() }.toSet()

    fun parsedSurfaces(): Map<ToothSurface, SurfaceCondition> =
        surfaces.mapNotNull { (k, v) ->
            val surface = runCatching { ToothSurface.valueOf(k) }.getOrNull()
            val condition = runCatching { SurfaceCondition.valueOf(v) }.getOrNull()
            if (surface != null && condition != null && condition != SurfaceCondition.NONE) {
                surface to condition
            } else null
        }.toMap()

    @Exclude
    fun isCharted(): Boolean =
        parsedStatus() != FdiToothStatus.UNCHARTED ||
            parsedFindings().isNotEmpty() ||
            parsedSurfaces().isNotEmpty() ||
            notes.isNotBlank()

    fun primaryBadgeCode(): String {
        val st = parsedStatus()
        if (st != FdiToothStatus.UNCHARTED && st != FdiToothStatus.PRESENT_SOUND) {
            return st.code
        }
        val parsedF = parsedFindings()
        if (parsedF.isNotEmpty()) {
            return parsedF.first().code
        }
        val parsedS = parsedSurfaces()
        if (parsedS.isNotEmpty()) {
            return parsedS.values.first().code
        }
        return ""
    }
}

data class DentalChart(
    val patientId: String = "",
    val teeth: List<Tooth> = emptyList(), // Legacy Universal 1-32 preserved for backward compatibility
    val notation: String = "FDI",
    val dentitionMode: String = DentitionMode.PERMANENT.name,
    val fdiTeeth: Map<String, FdiToothRecord> = emptyMap(),
    val updatedAt: Long = 0L
)
