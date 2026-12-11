package com.example.avenidodentalclinic

import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.util.DentalChartMapper
import com.example.avenidodentalclinic.util.VisualSurfacePosition
import org.junit.Assert.*
import org.junit.Test

class DentalChartMapperTest {

    @Test
    fun universalToFdi_mapsAll32PermanentTeethAccuratelyAndBijectively() {
        // Spot-check anatomical landmarks
        assertEquals(18, DentalChartMapper.universalToFdi(1))  // Upper Right 3rd molar
        assertEquals(11, DentalChartMapper.universalToFdi(8))  // Upper Right central incisor
        assertEquals(21, DentalChartMapper.universalToFdi(9))  // Upper Left central incisor
        assertEquals(28, DentalChartMapper.universalToFdi(16)) // Upper Left 3rd molar
        assertEquals(38, DentalChartMapper.universalToFdi(17)) // Lower Left 3rd molar
        assertEquals(36, DentalChartMapper.universalToFdi(19)) // Lower Left 1st molar
        assertEquals(31, DentalChartMapper.universalToFdi(24)) // Lower Left central incisor
        assertEquals(41, DentalChartMapper.universalToFdi(25)) // Lower Right central incisor
        assertEquals(48, DentalChartMapper.universalToFdi(32)) // Lower Right 3rd molar

        // Bijective round-trip across all 32 Universal teeth
        val mappedFdi = mutableSetOf<Int>()
        for (u in 1..32) {
            val fdi = DentalChartMapper.universalToFdi(u)
            assertNotNull("Expected valid FDI for Universal $u", fdi)
            assertTrue(DentalChartMapper.isValidFdiNumber(fdi!!))
            assertEquals(u, DentalChartMapper.fdiToUniversal(fdi))
            mappedFdi.add(fdi)
        }
        assertEquals(32, mappedFdi.size)

        // Out-of-range inputs return null
        assertNull(DentalChartMapper.universalToFdi(0))
        assertNull(DentalChartMapper.universalToFdi(33))
        assertNull(DentalChartMapper.fdiToUniversal(55)) // Primary tooth has no 1-32 Universal int
        assertFalse(DentalChartMapper.isValidFdiNumber(19))
        assertFalse(DentalChartMapper.isValidFdiNumber(56))
    }

    @Test
    fun dentitionModes_returnCorrectPermanentPrimaryAndMixedCounts() {
        assertEquals(32, DentalChartMapper.teethForDentitionMode(DentitionMode.PERMANENT).size)
        assertEquals(20, DentalChartMapper.teethForDentitionMode(DentitionMode.PRIMARY).size)
        assertEquals(52, DentalChartMapper.teethForDentitionMode(DentitionMode.MIXED).size)

        // Verify primary quadrant bounds
        assertTrue(DentalChartMapper.isPrimaryTooth(55))
        assertTrue(DentalChartMapper.isPrimaryTooth(81))
        assertFalse(DentalChartMapper.isPrimaryTooth(36))
    }

    @Test
    fun resolveFdiTeeth_preservesLegacyUniversalRecordsAndOverlaysFdiEdits() {
        val legacyTeeth = listOf(
            Tooth(number = 19, status = ToothStatus.FILLED, notes = "Old composite"), // -> FDI 36
            Tooth(number = 1, status = ToothStatus.EXTRACTED, notes = "Wisdom removed"), // -> FDI 18
            Tooth(number = 8, status = ToothStatus.ROOT_CANAL, notes = "RCT 2024"), // -> FDI 11
            Tooth(number = 14, status = ToothStatus.CROWN, notes = "Zirconia"), // -> FDI 26
            Tooth(number = 3, status = ToothStatus.CAVITY, notes = "Decay") // -> FDI 16
        )
        val fdiOverride = mapOf(
            "36" to FdiToothRecord(
                fdiNumber = 36,
                status = FdiToothStatus.PRESENT_SOUND.name,
                surfaces = mapOf(
                    ToothSurface.OCCLUSAL.name to SurfaceCondition.COMPOSITE.name,
                    ToothSurface.DISTAL.name to SurfaceCondition.CARIES.name
                ),
                notes = "Updated in FDI chart"
            )
        )
        val chart = DentalChart(
            patientId = "p1",
            teeth = legacyTeeth,
            fdiTeeth = fdiOverride
        )

        val resolved = DentalChartMapper.resolveFdiTeeth(chart)

        // FDI 36 should use the newer fdiTeeth override with both independent surfaces preserved
        val tooth36 = resolved[36]!!
        assertEquals("Updated in FDI chart", tooth36.notes)
        assertEquals(SurfaceCondition.COMPOSITE, tooth36.parsedSurfaces()[ToothSurface.OCCLUSAL])
        assertEquals(SurfaceCondition.CARIES, tooth36.parsedSurfaces()[ToothSurface.DISTAL])

        // Legacy teeth not yet edited in FDI are seamlessly converted
        assertEquals(FdiToothStatus.MISSING_OTHER, resolved[18]!!.parsedStatus())
        assertTrue(ToothFinding.ROOT_CANAL in resolved[11]!!.parsedFindings())
        assertTrue(ToothFinding.CROWN in resolved[26]!!.parsedFindings())
        assertEquals(SurfaceCondition.CARIES, resolved[16]!!.parsedSurfaces()[ToothSurface.OCCLUSAL])

        // Legacy list itself was never mutated
        assertEquals(5, chart.teeth.size)
    }

    @Test
    fun surfaceMapping_followsClinicalQuadrantAnatomy() {
        // Upper Right (18..11): Top=Buccal, Bottom=Lingual, Left=Distal, Right=Mesial
        assertEquals(ToothSurface.BUCCAL, DentalChartMapper.visualPositionToSurface(16, VisualSurfacePosition.TOP))
        assertEquals(ToothSurface.LINGUAL, DentalChartMapper.visualPositionToSurface(16, VisualSurfacePosition.BOTTOM))
        assertEquals(ToothSurface.DISTAL, DentalChartMapper.visualPositionToSurface(16, VisualSurfacePosition.LEFT))
        assertEquals(ToothSurface.MESIAL, DentalChartMapper.visualPositionToSurface(16, VisualSurfacePosition.RIGHT))
        assertEquals(ToothSurface.OCCLUSAL, DentalChartMapper.visualPositionToSurface(16, VisualSurfacePosition.CENTER))

        // Lower Left (31..38): Top=Lingual, Bottom=Buccal, Left=Mesial, Right=Distal
        assertEquals(ToothSurface.LINGUAL, DentalChartMapper.visualPositionToSurface(36, VisualSurfacePosition.TOP))
        assertEquals(ToothSurface.BUCCAL, DentalChartMapper.visualPositionToSurface(36, VisualSurfacePosition.BOTTOM))
        assertEquals(ToothSurface.MESIAL, DentalChartMapper.visualPositionToSurface(36, VisualSurfacePosition.LEFT))
        assertEquals(ToothSurface.DISTAL, DentalChartMapper.visualPositionToSurface(36, VisualSurfacePosition.RIGHT))
    }

    @Test
    fun multiSelectAndFirestoreSerialization_roundTripsIndependentlyPerSurface() {
        val initial = DentalChartMapper.resolveFdiTeeth(null).toMutableMap()
        val selectedBatch = listOf(21, 22, 55)
        val template = FdiToothRecord(
            status = FdiToothStatus.PRESENT_SOUND.name,
            findings = listOf(ToothFinding.VENEER.name),
            surfaces = mapOf(
                ToothSurface.MESIAL.name to SurfaceCondition.COMPOSITE.name,
                ToothSurface.OCCLUSAL.name to SurfaceCondition.SEALANT.name
            )
        )

        selectedBatch.forEach { fdi ->
            initial[fdi] = template.copy(
                fdiNumber = fdi,
                notes = "Batch charted #$fdi"
            )
        }

        val firestoreMap = DentalChartMapper.toFirestoreFdiMap(initial)
        assertEquals(3, firestoreMap.size)
        assertTrue(firestoreMap.containsKey("21"))
        assertTrue(firestoreMap.containsKey("22"))
        assertTrue(firestoreMap.containsKey("55"))

        // Reload round-trip
        val reloaded = DentalChartMapper.resolveFdiTeeth(
            DentalChart(patientId = "p2", fdiTeeth = firestoreMap)
        )
        selectedBatch.forEach { fdi ->
            val rec = reloaded[fdi]!!
            assertTrue(ToothFinding.VENEER in rec.parsedFindings())
            assertEquals(SurfaceCondition.COMPOSITE, rec.parsedSurfaces()[ToothSurface.MESIAL])
            assertEquals(SurfaceCondition.SEALANT, rec.parsedSurfaces()[ToothSurface.OCCLUSAL])
            assertEquals("Batch charted #$fdi", rec.notes)
        }
    }

    @Test
    fun markUnchartedAsSound_onlyUpdatesUnchartedTeethInSelectedMode() {
        val initial = DentalChartMapper.resolveFdiTeeth(null).toMutableMap()
        initial[36] = FdiToothRecord(
            fdiNumber = 36,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.COMPOSITE.name),
            notes = "Keep existing restoration"
        )
        initial[18] = FdiToothRecord(
            fdiNumber = 18,
            status = FdiToothStatus.IMPACTED.name
        )

        val updated = DentalChartMapper.markUnchartedAsSound(initial, DentitionMode.PERMANENT)

        // All 32 permanent teeth should now be charted
        assertTrue(DentalChartMapper.ALL_PERMANENT_FDI.all { updated[it]!!.isCharted() })
        // Existing charted teeth remain untouched
        assertEquals(FdiToothStatus.IMPACTED, updated[18]!!.parsedStatus())
        assertEquals("Keep existing restoration", updated[36]!!.notes)
        assertEquals(SurfaceCondition.COMPOSITE, updated[36]!!.parsedSurfaces()[ToothSurface.OCCLUSAL])
        // Primary teeth remain uncharted when mode is PERMANENT
        assertEquals(FdiToothStatus.UNCHARTED, updated[55]!!.parsedStatus())
    }

    @Test
    fun resetOnLegacyUniversalTooth_doesNotResurrectLegacyFindingAndLeavesLegacyUntouched() {
        // Legacy Universal #19 = FILLED -> FDI 36
        val legacyTeeth = listOf(Tooth(number = 19, status = ToothStatus.FILLED, notes = "Legacy filling"))
        val initialChart = DentalChart(patientId = "p3", teeth = legacyTeeth)

        // Initial load resolves legacy tooth 36 as Composite
        val resolvedBefore = DentalChartMapper.resolveFdiTeeth(initialChart).toMutableMap()
        assertEquals(SurfaceCondition.COMPOSITE, resolvedBefore[36]!!.parsedSurfaces()[ToothSurface.OCCLUSAL])

        // Clinician explicitly resets tooth 36 to UNCHARTED
        resolvedBefore[36] = FdiToothRecord(fdiNumber = 36, status = FdiToothStatus.UNCHARTED.name)

        // Compute legacy overrides so reset persists across reload without deleting legacy `teeth`
        val legacyOverrides = DentalChartMapper.legacyChartedFdiNumbers(legacyTeeth)
            .filter { fdi -> resolvedBefore[fdi]?.isCharted() != true }
            .toSet()
        val serializedFdi = DentalChartMapper.toFirestoreFdiMap(resolvedBefore, legacyOverrides)
        assertTrue(serializedFdi.containsKey("36"))

        // Simulate app restart reloading Firestore doc containing untouched legacy `teeth` + saved `fdiTeeth`
        val reloadedChart = DentalChart(
            patientId = "p3",
            teeth = legacyTeeth, // untouched!
            fdiTeeth = serializedFdi
        )
        val resolvedAfter = DentalChartMapper.resolveFdiTeeth(reloadedChart)

        assertEquals(FdiToothStatus.UNCHARTED, resolvedAfter[36]!!.parsedStatus())
        assertTrue(resolvedAfter[36]!!.parsedSurfaces().isEmpty())
        assertEquals(1, reloadedChart.teeth.size)
        assertEquals(ToothStatus.FILLED, reloadedChart.teeth.first().status)
    }

    @Test
    fun dentitionModeSwitch_preservesBothPermanentAndPrimaryChartedRecords() {
        val state = DentalChartMapper.resolveFdiTeeth(null).toMutableMap()
        // Chart one Primary tooth (55) and one Permanent tooth (26)
        state[55] = FdiToothRecord(
            fdiNumber = 55,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.CARIES.name)
        )
        state[26] = FdiToothRecord(
            fdiNumber = 26,
            status = FdiToothStatus.PRESENT_SOUND.name,
            findings = listOf(ToothFinding.CROWN.name)
        )

        // Serialize while viewing PERMANENT mode — primary tooth 55 MUST still be preserved!
        val savedMap = DentalChartMapper.toFirestoreFdiMap(state)
        assertTrue(savedMap.containsKey("55"))
        assertTrue(savedMap.containsKey("26"))

        // Reload in PRIMARY mode — both teeth remain intact
        val reloaded = DentalChartMapper.resolveFdiTeeth(
            DentalChart(patientId = "p4", dentitionMode = DentitionMode.PRIMARY.name, fdiTeeth = savedMap)
        )
        assertEquals(SurfaceCondition.CARIES, reloaded[55]!!.parsedSurfaces()[ToothSurface.OCCLUSAL])
        assertTrue(ToothFinding.CROWN in reloaded[26]!!.parsedFindings())
    }

    @Test
    fun clinicalSurfaceShortCode_distinguishesAnteriorAndUpperPalatal() {
        // Upper anterior (11): Incisal (I), Labial (La), Palatal (P)
        assertEquals("I", DentalChartMapper.clinicalSurfaceShortCode(11, ToothSurface.OCCLUSAL))
        assertEquals("La", DentalChartMapper.clinicalSurfaceShortCode(11, ToothSurface.BUCCAL))
        assertEquals("P", DentalChartMapper.clinicalSurfaceShortCode(11, ToothSurface.LINGUAL))
        // Lower posterior (36): Occlusal (O), Buccal (B), Lingual (L)
        assertEquals("O", DentalChartMapper.clinicalSurfaceShortCode(36, ToothSurface.OCCLUSAL))
        assertEquals("B", DentalChartMapper.clinicalSurfaceShortCode(36, ToothSurface.BUCCAL))
        assertEquals("L", DentalChartMapper.clinicalSurfaceShortCode(36, ToothSurface.LINGUAL))
        // Primary anterior (51): Incisal (I), Labial (La), Palatal (P)
        assertEquals("I", DentalChartMapper.clinicalSurfaceShortCode(51, ToothSurface.OCCLUSAL))
        assertEquals("La", DentalChartMapper.clinicalSurfaceShortCode(51, ToothSurface.BUCCAL))
        assertEquals("P", DentalChartMapper.clinicalSurfaceShortCode(51, ToothSurface.LINGUAL))
    }
}
