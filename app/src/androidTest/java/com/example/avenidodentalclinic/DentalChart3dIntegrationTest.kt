package com.example.avenidodentalclinic

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.ui.patient.DentalChartSection
import com.example.avenidodentalclinic.ui.theme.AvenidoDentalClinicTheme
import com.example.avenidodentalclinic.util.DentalChartMapper
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * End-to-end Android instrumentation test suite for Phase 3 (Three.js WebGL 3D Dental Viewer).
 * Uses strictly in-memory state — never writes to or modifies Firebase data.
 */
@RunWith(AndroidJUnit4::class)
class DentalChart3dIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildSampleFdiChart(): Map<Int, FdiToothRecord> {
        val map = DentalChartMapper.resolveFdiTeeth(null).toMutableMap()
        map[36] = FdiToothRecord(
            fdiNumber = 36,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.COMPOSITE.name),
            notes = "Occlusal composite restoration"
        )
        map[16] = FdiToothRecord(
            fdiNumber = 16,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.DISTAL.name to SurfaceCondition.CARIES.name),
            notes = "Distal caries"
        )
        map[11] = FdiToothRecord(
            fdiNumber = 11,
            status = FdiToothStatus.PRESENT_SOUND.name,
            findings = listOf(ToothFinding.ROOT_CANAL.name),
            notes = "Root canal treated"
        )
        map[18] = FdiToothRecord(
            fdiNumber = 18,
            status = FdiToothStatus.MISSING_CARIES.name
        )
        map[26] = FdiToothRecord(
            fdiNumber = 26,
            status = FdiToothStatus.IMPLANT.name
        )
        map[55] = FdiToothRecord(
            fdiNumber = 55,
            status = FdiToothStatus.PRESENT_SOUND.name,
            surfaces = mapOf(ToothSurface.OCCLUSAL.name to SurfaceCondition.CARIES.name),
            notes = "Primary molar caries"
        )
        return map
    }

    private fun saveScreenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap: Bitmap? = instrumentation.uiAutomation.takeScreenshot()
        if (bitmap != null) {
            val dir = File(instrumentation.targetContext.externalCacheDir, "phase3_shots")
            dir.mkdirs()
            FileOutputStream(File(dir, "$name.png")).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
        }
    }

    private fun findWebViewInAllWindows(): WebView? {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var found: WebView? = null
        instrumentation.runOnMainSync {
            try {
                val wmGlobalClass = Class.forName("android.view.WindowManagerGlobal")
                val wmGlobal = wmGlobalClass.getMethod("getInstance").invoke(null)
                val viewsField = wmGlobalClass.getDeclaredField("mViews")
                viewsField.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val rootViews = viewsField.get(wmGlobal) as List<View>
                for (root in rootViews.reversed()) {
                    val wv = findWebViewRecursive(root)
                    if (wv != null) {
                        found = wv
                        break
                    }
                }
            } catch (_: Exception) {
                // Fallback ignored
            }
        }
        return found
    }

    private fun findWebViewRecursive(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val childResult = findWebViewRecursive(view.getChildAt(i))
                if (childResult != null) return childResult
            }
        }
        return null
    }

    private fun evalJsSync(webView: WebView, script: String): String? {
        val latch = CountDownLatch(1)
        val resultRef = AtomicReference<String?>(null)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            webView.evaluateJavascript(script) { value ->
                resultRef.set(value)
                latch.countDown()
            }
        }
        assertTrue("JS evaluation timed out for: $script", latch.await(8, TimeUnit.SECONDS))
        return resultRef.get()
    }

    @Test
    fun offlineAssetsAreBundledInApk() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val assets = context.assets.list("dental3d")?.toSet() ?: emptySet()
        assertTrue("Missing three.min.js in assets/dental3d", "three.min.js" in assets)
        assertTrue("Missing index.html in assets/dental3d", "index.html" in assets)
        assertTrue("Missing dental3d.js in assets/dental3d", "dental3d.js" in assets)
    }

    @Test
    fun full3dViewerWorkflow_renderPresetsSelection2dSyncDentitionAndFallback() {
        var saveCallCount = 0
        var lastSavedMap: Map<Int, FdiToothRecord> = emptyMap()

        composeRule.setContent {
            var fdiTeeth by remember { mutableStateOf(buildSampleFdiChart()) }
            var dentitionMode by remember { mutableStateOf(DentitionMode.PERMANENT) }

            AvenidoDentalClinicTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    DentalChartSection(
                        fdiTeeth = fdiTeeth,
                        dentitionMode = dentitionMode,
                        onSelectDentitionMode = { dentitionMode = it },
                        onSaveTeeth = { updates ->
                            saveCallCount++
                            val merged = fdiTeeth.toMutableMap()
                            merged.putAll(updates)
                            fdiTeeth = merged
                            lastSavedMap = merged
                        },
                        onMarkUnchartedSound = {},
                        readOnly = false
                    )
                }
            }
        }

        // Confirm zero unexpected data writes on initial load
        composeRule.waitForIdle()
        assertEquals(0, saveCallCount)

        // 1. Tap "3D" button to launch the Three.js WebGL viewer
        composeRule.onNodeWithText("3D").performClick()
        composeRule.waitUntil(timeoutMillis = 12_000L) {
            findWebViewInAllWindows() != null &&
                composeRule.onAllNodesWithText("Done").fetchSemanticsNodes().isNotEmpty()
        }

        val webView = findWebViewInAllWindows()
        assertNotNull("Expected active WebView inside DentalChart3dDialog", webView)

        // Wait for WebGL canvas & 32 Permanent FDI labels to finish rendering
        composeRule.waitUntil(timeoutMillis = 12_000L) {
            val countStr = evalJsSync(webView!!, "document.querySelectorAll('.tooth-label').length")
            countStr == "32"
        }
        SystemClock.sleep(600)

        // Verify offline URL loaded, WebGL canvas present, and no fallback error
        val loadedUrl = evalJsSync(webView!!, "window.location.href")
        assertTrue("Expected offline file:///android_asset URL, got $loadedUrl", loadedUrl?.contains("file:///android_asset/dental3d/index.html") == true)

        val canvasInfo = evalJsSync(
            webView,
            "(function(){ var c = document.querySelector('#canvas-container canvas'); return c ? (c.width + 'x' + c.height) : 'none'; })()"
        )
        assertNotEquals("\"none\"", canvasInfo)
        assertTrue("WebGL canvas must have non-zero size, got $canvasInfo", canvasInfo?.contains("0x0") == false)
        assertTrue(
            "Fallback error should not be shown on WebGL-capable device",
            composeRule.onAllNodesWithText("3D Viewer Unavailable").fetchSemanticsNodes().isEmpty()
        )

        // Verify Tooth 36 badge 'Co' and Tooth 16 badge 'C' are rendered in 3D overlay
        val tooth36Badge = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"] .finding-badge'); return el ? el.textContent : ''; })()"
        )
        assertEquals("\"Co\"", tooth36Badge)

        val tooth16Badge = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"16\"] .finding-badge'); return el ? el.textContent : ''; })()"
        )
        assertEquals("\"C\"", tooth16Badge)

        // Verify posterior teeth (18, 28, 36, 48) project INSIDE the portrait viewport without cropping
        val posteriorInBounds = evalJsSync(
            webView,
            "(function(){ var w = window.innerWidth, h = window.innerHeight; var ids = ['18','28','36','48']; return ids.every(function(id){ var el = document.querySelector('.tooth-label[data-fdi=\"' + id + '\"]'); if(!el) return false; var x = parseFloat(el.style.left); var y = parseFloat(el.style.top); return x > 0 && x < w && y > 0 && y < h; }); })()"
        )
        assertEquals("Expected posterior teeth 18, 28, 36, 48 to stay within portrait viewport", "true", posteriorInBounds)

        saveScreenshot("shot_1_3d_front")

        // 2. Test Orbit (Turn) + Pan (Move) + Zoom + Camera Presets + Reset & verify projected 3D coords actually change
        val beforeOrbitPos = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"]'); return el ? (el.style.left + ',' + el.style.top) : ''; })()"
        )
        composeRule.onNodeWithContentDescription("Right").performClick()
        composeRule.onNodeWithContentDescription("Right").performClick()
        composeRule.onNodeWithContentDescription("Up").performClick()
        composeRule.onNodeWithContentDescription("Zoom In").performClick()
        SystemClock.sleep(500)
        val afterOrbitPos = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"]'); return el ? (el.style.left + ',' + el.style.top) : ''; })()"
        )
        assertNotEquals("Expected 3D orbit/zoom to move projected tooth 36 coordinates", beforeOrbitPos, afterOrbitPos)

        composeRule.onNodeWithText("Move").performClick()
        composeRule.onNodeWithContentDescription("Left").performClick()
        composeRule.onNodeWithContentDescription("Zoom Out").performClick()
        SystemClock.sleep(400)

        composeRule.onNodeWithText("Upper Arch").performClick()
        SystemClock.sleep(700)
        // Lower arch labels must hide in Upper Arch preset
        val lowerHiddenInUpper = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"]'); return el ? el.style.display : ''; })()"
        )
        assertEquals("\"none\"", lowerHiddenInUpper)
        saveScreenshot("shot_2_3d_upper_arch")

        composeRule.onNodeWithText("Lower Arch").performClick()
        SystemClock.sleep(700)
        val upperHiddenInLower = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"16\"]'); return el ? el.style.display : ''; })()"
        )
        assertEquals("\"none\"", upperHiddenInLower)
        saveScreenshot("shot_3_3d_lower_arch")

        composeRule.onNodeWithContentDescription("Reset Camera").performClick()
        SystemClock.sleep(600)
        val lowerVisibleAfterReset = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"]'); return el ? el.style.display : ''; })()"
        )
        assertEquals("\"flex\"", lowerVisibleAfterReset)

        // 3. Test Primary Dentition (20 FDI teeth: 55-81, with 55 C badge)
        // Use onLast() because the 3D Dialog sits on top of the underlying 2D screen's Permanent/Primary bar
        composeRule.onAllNodesWithText("Primary").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            evalJsSync(webView, "document.querySelectorAll('.tooth-label').length") == "20"
        }
        SystemClock.sleep(600)
        val tooth55Badge = evalJsSync(
            webView,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"55\"] .finding-badge'); return el ? el.textContent : ''; })()"
        )
        assertEquals("\"C\"", tooth55Badge)
        saveScreenshot("shot_4_3d_primary")

        // Switch back to Permanent (32 teeth)
        composeRule.onAllNodesWithText("Permanent").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            evalJsSync(webView, "document.querySelectorAll('.tooth-label').length") == "32"
        }
        SystemClock.sleep(400)

        // 4. Test Selecting 3D Tooth 36 -> Banner appears -> Opens existing 2D Tooth Editor for Tooth 36
        evalJsSync(webView, "document.querySelector('.tooth-label[data-fdi=\"36\"]').click();")
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithText("Tooth 36 • Co").fetchSemanticsNodes().isNotEmpty()
        }
        SystemClock.sleep(350)
        saveScreenshot("shot_5_3d_selected_36")

        composeRule.onNodeWithText("Chart in 2D").performClick()
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithText("Chart Tooth 36").fetchSemanticsNodes().isNotEmpty()
        }
        SystemClock.sleep(350)
        saveScreenshot("shot_6_2d_editor_36")

        // 5. Update finding in 2D (add Crown JC on Tooth 36) -> Save -> Reopen 3D -> Verify 3D synced!
        composeRule.onNodeWithText("JC • Crown").performScrollTo().performClick()
        composeRule.onNodeWithText("Save Tooth").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) { saveCallCount == 1 }
        assertEquals(1, saveCallCount)
        assertTrue(ToothFinding.CROWN in lastSavedMap[36]!!.parsedFindings())

        // Reopen 3D viewer (also verifies WebView lifecycle recreate after destroy!)
        val heapBeforeReopenMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)
        composeRule.onNodeWithText("3D").performClick()
        composeRule.waitUntil(timeoutMillis = 12_000L) {
            val wv2 = findWebViewInAllWindows()
            wv2 != null && evalJsSync(
                wv2,
                "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"] .finding-badge'); return el ? el.textContent : ''; })()"
            ) == "\"JC\""
        }
        val webView2 = findWebViewInAllWindows()!!
        SystemClock.sleep(600)

        val updatedTooth36Badge = evalJsSync(
            webView2,
            "(function(){ var el = document.querySelector('.tooth-label[data-fdi=\"36\"] .finding-badge'); return el ? el.textContent : ''; })()"
        )
        assertEquals("\"JC\"", updatedTooth36Badge)
        saveScreenshot("shot_7_3d_synced_36_jc")

        // 6. Verify Graceful WebGL Unavailable Fallback
        evalJsSync(webView2, "window.AndroidBridge.onWebGlError('Simulated WebGL unavailable');")
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("3D Viewer Unavailable").fetchSemanticsNodes().isNotEmpty()
        }
        SystemClock.sleep(300)
        saveScreenshot("shot_8_webgl_fallback")

        composeRule.onNodeWithText("Return to 2D Chart").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Dental Chart (FDI)").fetchSemanticsNodes().isNotEmpty()
        }
        val heapAfterDisposeMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)
        assertTrue("Unexpected Java heap spike after WebView dispose: before=${heapBeforeReopenMb}MB after=${heapAfterDisposeMb}MB", heapAfterDisposeMb < 256)
        // Confirm no extra unexpected saves occurred during 3D viewing or fallback exit
        assertEquals(1, saveCallCount)
    }
}
