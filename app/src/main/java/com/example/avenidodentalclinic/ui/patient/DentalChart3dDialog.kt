package com.example.avenidodentalclinic.ui.patient

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.avenidodentalclinic.domain.model.DentitionMode
import com.example.avenidodentalclinic.domain.model.FdiToothRecord
import com.example.avenidodentalclinic.util.DentalChart3dSerializer
import com.example.avenidodentalclinic.util.DentalChartMapper
import org.json.JSONObject

private enum class CameraPreset(val jsName: String, val label: String) {
    FRONT("FRONT", "Front"),
    UPPER("UPPER", "Upper Arch"),
    LOWER("LOWER", "Lower Arch")
}

private enum class ViewerMode(val jsName: String, val label: String) {
    TURN("TURN", "Turn"),
    MOVE("MOVE", "Move")
}

private const val ASSET_BASE_URL = "file:///android_asset/dental3d/"
private const val VIEWER_ENTRY_URL = "file:///android_asset/dental3d/index.html"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DentalChart3dDialog(
    fdiTeeth: Map<Int, FdiToothRecord>,
    initialDentitionMode: DentitionMode,
    readOnly: Boolean,
    onDismiss: () -> Unit,
    onEditToothIn2d: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.background.luminance() < 0.5f

    var active3dDentition by remember(initialDentitionMode) {
        mutableStateOf(
            if (initialDentitionMode == DentitionMode.PRIMARY) DentitionMode.PRIMARY else DentitionMode.PERMANENT
        )
    }
    var activePreset by remember { mutableStateOf(CameraPreset.FRONT) }
    var activeMode by remember { mutableStateOf(ViewerMode.TURN) }
    var selectedFdi by remember { mutableStateOf<Int?>(null) }
    var isViewerReady by remember { mutableStateOf(false) }
    var viewerError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val chartJson = remember(fdiTeeth, active3dDentition) {
        DentalChart3dSerializer.toJson(fdiTeeth, active3dDentition)
    }
    val latestChartJson by rememberUpdatedState(chartJson)
    val latestIsDarkTheme by rememberUpdatedState(isDarkTheme)

    // Push updated chart JSON & theme whenever viewer is ready or data changes
    LaunchedEffect(isViewerReady, chartJson, isDarkTheme) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isViewerReady) {
            val quotedJson = JSONObject.quote(chartJson)
            wv.evaluateJavascript("window.setTheme($isDarkTheme); window.updateDentalChart($quotedJson);", null)
        }
    }

    // Clean up WebView safely on exit
    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.removeJavascriptInterface("AndroidBridge")
                wv.onPause()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                @Suppress("DEPRECATION")
                dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                val controller = WindowCompat.getInsetsController(dialogWindow, dialogView)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
        ) {
            if (viewerError != null) {
                // Graceful fallback UI when WebGL or WebView fails
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = null,
                                tint = colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "3D Viewer Unavailable",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = viewerError ?: "WebGL is unavailable on this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Return to 2D Chart")
                            }
                        }
                    }
                }
            } else {
                // Interactive Three.js WebGL WebView
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = true
                            settings.allowContentAccess = false
                            settings.domStorageEnabled = false
                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                            settings.builtInZoomControls = false
                            settings.displayZoomControls = false

                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onViewerReady() {
                                        mainHandler.post {
                                            isViewerReady = true
                                            val quotedJson = JSONObject.quote(latestChartJson)
                                            webViewRef?.evaluateJavascript(
                                                "window.setTheme($latestIsDarkTheme); window.updateDentalChart($quotedJson);",
                                                null
                                            )
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onToothSelected(fdiNumber: Int) {
                                        if (DentalChartMapper.isValidFdiNumber(fdiNumber)) {
                                            mainHandler.post { selectedFdi = fdiNumber }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onWebGlError(message: String) {
                                        mainHandler.post { viewerError = message }
                                    }
                                },
                                "AndroidBridge"
                            )

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return true
                                    return !url.startsWith(ASSET_BASE_URL)
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        mainHandler.post {
                                            viewerError = "Could not load offline 3D dental viewer assets."
                                        }
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    mainHandler.post {
                                        viewerError = "3D graphics renderer stopped unexpectedly."
                                    }
                                    return true
                                }
                            }

                            webViewRef = this
                            loadUrl(VIEWER_ENTRY_URL)
                        }
                    }
                )

                if (!isViewerReady) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }

                // Top HUD: Arch mode switcher + Reset Camera + Done
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Dentition toggle when viewing Mixed or switching arches
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 3.dp
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf(DentitionMode.PERMANENT, DentitionMode.PRIMARY).forEach { mode ->
                                val isSel = active3dDentition == mode
                                Surface(
                                    onClick = {
                                        active3dDentition = mode
                                        selectedFdi = null
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSel) colorScheme.primary else Color.Transparent
                                ) {
                                    Text(
                                        text = mode.label,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                activePreset = CameraPreset.FRONT
                                webViewRef?.evaluateJavascript("window.resetCamera();", null)
                            },
                            shape = CircleShape,
                            color = colorScheme.surface.copy(alpha = 0.94f),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset Camera", tint = colorScheme.onSurface)
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surface.copy(alpha = 0.94f),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Done",
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Selected Tooth Banner (links 3D selection -> existing 2D Tooth Editor!)
                selectedFdi?.let { fdi ->
                    val rec = fdiTeeth[fdi] ?: FdiToothRecord(fdiNumber = fdi)
                    val badge = rec.primaryBadgeCode()
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 68.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Tooth $fdi" + if (badge.isNotBlank()) " • $badge" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                val subtitle = if (rec.notes.isNotBlank()) {
                                    rec.notes
                                } else {
                                    rec.parsedStatus().label
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (!readOnly) {
                                Button(
                                    onClick = { onEditToothIn2d(fdi) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Chart in 2D", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Bottom-Right Floating Turn / Move / Directional / Zoom Control Pad (matching Image 4!)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 78.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Turn | Move Toggle
                        Surface(
                            color = colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(modifier = Modifier.padding(2.dp)) {
                                ViewerMode.entries.forEach { mode ->
                                    val isSel = activeMode == mode
                                    Surface(
                                        onClick = {
                                            activeMode = mode
                                            webViewRef?.evaluateJavascript("window.setInteractionMode('${mode.jsName}');", null)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) colorScheme.surface else Color.Transparent,
                                        shadowElevation = if (isSel) 1.dp else 0.dp
                                    ) {
                                        Text(
                                            text = mode.label,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) colorScheme.onSurface else colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Up arrow
                        IconButton(
                            onClick = { webViewRef?.evaluateJavascript("window.nudgeCamera('UP');", null) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up")
                        }

                        // Left & Right arrows
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("window.nudgeCamera('LEFT');", null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Left")
                            }
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("window.nudgeCamera('RIGHT');", null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Right")
                            }
                        }

                        // Down arrow
                        IconButton(
                            onClick = { webViewRef?.evaluateJavascript("window.nudgeCamera('DOWN');", null) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down")
                        }

                        HorizontalDivider(modifier = Modifier.width(88.dp))

                        // Zoom - / +
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("window.zoomCamera(-1);", null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
                            }
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("window.zoomCamera(1);", null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In")
                            }
                        }
                    }
                }

                // Bottom-Center Camera Presets Pill Bar: Front | Upper Arch | Lower Arch
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CameraPreset.entries.forEach { preset ->
                            val isSel = activePreset == preset
                            Surface(
                                onClick = {
                                    activePreset = preset
                                    webViewRef?.evaluateJavascript("window.setCameraPreset('${preset.jsName}');", null)
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSel) colorScheme.primaryContainer else Color.Transparent
                            ) {
                                Text(
                                    text = preset.label,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
