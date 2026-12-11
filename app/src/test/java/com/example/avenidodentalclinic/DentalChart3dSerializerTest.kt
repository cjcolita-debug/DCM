package com.example.avenidodentalclinic

import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.util.DentalChart3dSerializer
import com.example.avenidodentalclinic.util.DentalChartMapper
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DentalChart3dSerializerTest {

    @Test
    fun buildPayload_includesExactPermanentAndPrimaryFdiCountsWithoutInventingFindings() {
        val emptyChart = DentalChartMapper.resolveFdiTeeth(null)

        val permPayload = DentalChart3dSerializer.buildPayload(emptyChart, DentitionMode.PERMANENT)
        assertEquals("PERMANENT", permPayload.dentitionMode)
        assertEquals(32, permPayload.teeth.size)
        assertTrue(permPayload.teeth.all { it.badge.isEmpty() && it.colorHex == DentalChart3dSerializer.COLOR_IVORY })

        val primPayload = DentalChart3dSerializer.buildPayload(emptyChart, DentitionMode.PRIMARY)
        assertEquals("PRIMARY", primPayload.dentitionMode)
        assertEquals(20, primPayload.teeth.size)
        assertTrue(primPayload.teeth.all { DentalChartMapper.isPrimaryTooth(it.fdiNumber) })
        assertTrue(primPayload.teeth.all { it.badge.isEmpty() })
    }

    @Test
    fun serializer_synchronizesClinicalConditionsFindingsAndSurfacesAccurately() {
        val teeth = DentalChartMapper.resolveFdiTeeth(null).toMutableMap()
        teeth[36] = FdiToothRecord(
            fdiNumber = 36,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.COMPOSITE.name)
        )
        teeth[16] = FdiToothRecord(
            fdiNumber = 16,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.DISTAL.name to SurfaceCondition.CARIES.name)
        )
        teeth[11] = FdiToothRecord(
            fdiNumber = 11,
            status = FdiToothStatus.PRESENT_SOUND.name,
            findings = listOf(ToothFinding.ROOT_CANAL.name)
        )
        teeth[18] = FdiToothRecord(
            fdiNumber = 18,
            status = FdiToothStatus.MISSING_CARIES.name
        )
        teeth[26] = FdiToothRecord(
            fdiNumber = 26,
            status = FdiToothStatus.IMPLANT.name
        )
        teeth[48] = FdiToothRecord(
            fdiNumber = 48,
            status = FdiToothStatus.IMPACTED.name
        )

        val payload = DentalChart3dSerializer.buildPayload(teeth, DentitionMode.PERMANENT)
        val byFdi = payload.teeth.associateBy { it.fdiNumber }

        assertEquals(DentalChart3dSerializer.COLOR_SKY_BLUE, byFdi[36]!!.colorHex)
        assertEquals("Co", byFdi[36]!!.badge)

        assertEquals(DentalChart3dSerializer.COLOR_CARIES_RED, byFdi[16]!!.colorHex)
        assertEquals("C", byFdi[16]!!.badge)

        assertEquals(DentalChart3dSerializer.COLOR_RCT_INDIGO, byFdi[11]!!.colorHex)
        assertEquals("RCT", byFdi[11]!!.badge)

        assertEquals("MISSING", byFdi[18]!!.visualStyle)
        assertEquals("M", byFdi[18]!!.badge)

        assertEquals("IMPLANT", byFdi[26]!!.visualStyle)
        assertEquals("Imp", byFdi[26]!!.badge)

        assertEquals("IMPACTED", byFdi[48]!!.visualStyle)
        assertEquals("Im", byFdi[48]!!.badge)

        val json = DentalChart3dSerializer.toJson(teeth, DentitionMode.PERMANENT)
        assertTrue(json.contains("\"fdiNumber\":36"))
        assertTrue(json.contains("\"badge\":\"Co\""))
    }

    @Test
    fun offline3dAssets_existLocallyAndHaveNoRemoteCdnDependencies() {
        val assetDir = File("src/main/assets/dental3d")
        val threeJs = File(assetDir, "three.min.js")
        val indexHtml = File(assetDir, "index.html")
        val viewerJs = File(assetDir, "dental3d.js")

        assertTrue("three.min.js must be bundled locally", threeJs.exists() && threeJs.length() > 100_000L)
        assertTrue("index.html must exist locally", indexHtml.exists() && indexHtml.length() > 100L)
        assertTrue("dental3d.js must exist locally", viewerJs.exists() && viewerJs.length() > 1_000L)

        val htmlContent = indexHtml.readText()
        assertFalse("index.html must not depend on remote HTTP URLs", htmlContent.contains("http://"))
        assertFalse("index.html must not depend on remote HTTPS URLs", htmlContent.contains("https://"))
        assertTrue(htmlContent.contains("three.min.js"))
        assertTrue(htmlContent.contains("dental3d.js"))
    }
}
