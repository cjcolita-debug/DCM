package com.example.avenidodentalclinic.ui.patient

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.ui.theme.SkyBlue
import com.example.avenidodentalclinic.util.DentalChartMapper
import com.example.avenidodentalclinic.util.VisualSurfacePosition
import kotlin.math.abs

object OdontogramColors {
    val Composite = Color(0xFF2196F3)        // Sky Blue
    val Caries = Color(0xFFE53935)           // Clinical Red
    val Amalgam = Color(0xFF546E7A)          // Slate Gray
    val Sealant = Color(0xFF00897B)          // Clinical Teal
    val TempFilling = Color(0xFFFB8C00)      // Amber
    val SoundGreen = Color(0xFF2E7D32)       // Healthy Green
    val MissingFill = Color(0xFFE5E7EB)
    val RootFragmentFill = Color(0xFFD1D5DB)
    val ProsthesisFill = Color(0xFFDBEAFE)
    val ClinicalOutline = Color(0xFF6B7280)
    val FractureStroke = Color(0xFF1F2937)
}

fun surfaceConditionColor(condition: SurfaceCondition): Color = when (condition) {
    SurfaceCondition.NONE -> Color.Transparent
    SurfaceCondition.COMPOSITE -> OdontogramColors.Composite
    SurfaceCondition.CARIES -> OdontogramColors.Caries
    SurfaceCondition.AMALGAM -> OdontogramColors.Amalgam
    SurfaceCondition.SEALANT -> OdontogramColors.Sealant
    SurfaceCondition.TEMPORARY_FILLING -> OdontogramColors.TempFilling
}

/**
 * Pure Compose Canvas 5-surface clinical odontogram tooth diagram.
 * Supports optional direct tap hit-testing on each of the 5 surfaces when [onSurfaceTap] is provided.
 */
@Composable
fun OdontogramToothCanvas(
    fdiNumber: Int,
    record: FdiToothRecord,
    modifier: Modifier = Modifier,
    surfaceBgColor: Color = Color.White,
    outlineColor: Color = OdontogramColors.ClinicalOutline,
    isSelected: Boolean = false,
    onSurfaceTap: ((ToothSurface) -> Unit)? = null
) {
    val interactiveModifier = if (onSurfaceTap != null) {
        modifier.pointerInput(fdiNumber) {
            detectTapGestures { offset ->
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val pad = w * 0.08f
                val innerInset = pad + (w - 2f * pad) * 0.27f
                val pos = when {
                    offset.x in innerInset..(w - innerInset) && offset.y in innerInset..(h - innerInset) ->
                        VisualSurfacePosition.CENTER
                    else -> {
                        val dx = offset.x - w / 2f
                        val dy = offset.y - h / 2f
                        if (abs(dy) >= abs(dx)) {
                            if (dy < 0f) VisualSurfacePosition.TOP else VisualSurfacePosition.BOTTOM
                        } else {
                            if (dx < 0f) VisualSurfacePosition.LEFT else VisualSurfacePosition.RIGHT
                        }
                    }
                }
                onSurfaceTap(DentalChartMapper.visualPositionToSurface(fdiNumber, pos))
            }
        }
    } else modifier

    Canvas(modifier = interactiveModifier) {
        drawToothDiagram(
            fdiNumber = fdiNumber,
            record = record,
            surfaceBgColor = surfaceBgColor,
            outlineColor = outlineColor,
            isSelected = isSelected
        )
    }
}

private fun DrawScope.drawToothDiagram(
    fdiNumber: Int,
    record: FdiToothRecord,
    surfaceBgColor: Color,
    outlineColor: Color,
    isSelected: Boolean
) {
    val w = size.width
    val h = size.height
    val pad = w * 0.09f
    val left = pad
    val top = pad
    val right = w - pad
    val bottom = h - pad
    val side = right - left
    val inset = side * 0.27f

    val iLeft = left + inset
    val iTop = top + inset
    val iRight = right - inset
    val iBottom = bottom - inset

    val status = record.parsedStatus()
    val findings = record.parsedFindings()
    val surfaces = record.parsedSurfaces()

    val baseFill = when (status) {
        FdiToothStatus.MISSING_CARIES, FdiToothStatus.MISSING_OTHER -> OdontogramColors.MissingFill
        FdiToothStatus.ROOT_FRAGMENT -> OdontogramColors.RootFragmentFill
        FdiToothStatus.BRIDGE_PONTIC, FdiToothStatus.REMOVABLE_DENTURE -> OdontogramColors.ProsthesisFill
        else -> surfaceBgColor
    }

    // 1. Base background fill
    drawRect(
        color = baseFill,
        topLeft = Offset(left, top),
        size = Size(side, side)
    )

    // Build 5 geometric paths
    val topPath = Path().apply {
        moveTo(left, top)
        lineTo(right, top)
        lineTo(iRight, iTop)
        lineTo(iLeft, iTop)
        close()
    }
    val bottomPath = Path().apply {
        moveTo(left, bottom)
        lineTo(right, bottom)
        lineTo(iRight, iBottom)
        lineTo(iLeft, iBottom)
        close()
    }
    val leftPath = Path().apply {
        moveTo(left, top)
        lineTo(iLeft, iTop)
        lineTo(iLeft, iBottom)
        lineTo(left, bottom)
        close()
    }
    val rightPath = Path().apply {
        moveTo(right, top)
        lineTo(right, bottom)
        lineTo(iRight, iBottom)
        lineTo(iRight, iTop)
        close()
    }
    val centerPath = Path().apply {
        moveTo(iLeft, iTop)
        lineTo(iRight, iTop)
        lineTo(iRight, iBottom)
        lineTo(iLeft, iBottom)
        close()
    }

    // 2. Per-surface fills (independent per surface!)
    fun fillForPosition(pos: VisualSurfacePosition): Color? {
        val surface = DentalChartMapper.visualPositionToSurface(fdiNumber, pos)
        val cond = surfaces[surface] ?: return null
        return if (cond != SurfaceCondition.NONE) surfaceConditionColor(cond) else null
    }

    fillForPosition(VisualSurfacePosition.TOP)?.let { drawPath(topPath, color = it) }
    fillForPosition(VisualSurfacePosition.BOTTOM)?.let { drawPath(bottomPath, color = it) }
    fillForPosition(VisualSurfacePosition.LEFT)?.let { drawPath(leftPath, color = it) }
    fillForPosition(VisualSurfacePosition.RIGHT)?.let { drawPath(rightPath, color = it) }
    fillForPosition(VisualSurfacePosition.CENTER)?.let { drawPath(centerPath, color = it) }

    // Veneer finding fills the buccal trapezoid in Sky Blue
    if (ToothFinding.VENEER in findings) {
        val veneerPath = if (DentalChartMapper.isUpperArch(fdiNumber)) topPath else bottomPath
        drawPath(veneerPath, color = SkyBlue)
    }

    // 3. Structural 5-surface lines
    val thinStroke = (w * 0.032f).coerceAtLeast(1.4f)
    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.09f, w * 0.06f), 0f)
    val outerColor = when {
        isSelected -> SkyBlue
        status == FdiToothStatus.REMOVABLE_DENTURE -> SkyBlue
        else -> outlineColor
    }
    val isDashedOuter = status == FdiToothStatus.IMPACTED ||
        status == FdiToothStatus.UNERUPTED ||
        status == FdiToothStatus.REMOVABLE_DENTURE

    // Diagonal connectors + inner box
    val innerLineColor = outlineColor.copy(alpha = 0.85f)
    drawLine(innerLineColor, Offset(left, top), Offset(iLeft, iTop), strokeWidth = thinStroke)
    drawLine(innerLineColor, Offset(right, top), Offset(iRight, iTop), strokeWidth = thinStroke)
    drawLine(innerLineColor, Offset(left, bottom), Offset(iLeft, iBottom), strokeWidth = thinStroke)
    drawLine(innerLineColor, Offset(right, bottom), Offset(iRight, iBottom), strokeWidth = thinStroke)
    drawRect(
        color = innerLineColor,
        topLeft = Offset(iLeft, iTop),
        size = Size(iRight - iLeft, iBottom - iTop),
        style = Stroke(width = thinStroke)
    )

    // Outer square border
    drawRect(
        color = outerColor,
        topLeft = Offset(left, top),
        size = Size(side, side),
        style = Stroke(
            width = if (isSelected) thinStroke * 1.8f else thinStroke,
            pathEffect = if (isDashedOuter) dashedEffect else null
        )
    )

    // 4. Whole-tooth clinical status overlays
    when (status) {
        FdiToothStatus.MISSING_CARIES, FdiToothStatus.MISSING_OTHER -> {
            val crossStroke = (w * 0.055f).coerceAtLeast(2.2f)
            drawLine(OdontogramColors.FractureStroke, Offset(left - 2f, top - 2f), Offset(right + 2f, bottom + 2f), strokeWidth = crossStroke, cap = StrokeCap.Round)
            drawLine(OdontogramColors.FractureStroke, Offset(right + 2f, top - 2f), Offset(left - 2f, bottom + 2f), strokeWidth = crossStroke, cap = StrokeCap.Round)
        }
        FdiToothStatus.IMPLANT -> {
            val cx = w / 2f
            val screwStroke = (w * 0.05f).coerceAtLeast(2f)
            drawLine(SkyBlue, Offset(cx, top + side * 0.22f), Offset(cx, bottom - side * 0.22f), strokeWidth = screwStroke, cap = StrokeCap.Round)
            listOf(0.34f, 0.50f, 0.66f).forEach { yFrac ->
                val y = top + side * yFrac
                drawLine(SkyBlue, Offset(cx - side * 0.16f, y), Offset(cx + side * 0.16f, y), strokeWidth = screwStroke, cap = StrokeCap.Round)
            }
        }
        FdiToothStatus.BRIDGE_PONTIC -> {
            val cy = h / 2f
            val barStroke = (w * 0.07f).coerceAtLeast(2.6f)
            drawLine(SkyBlue, Offset(left - pad * 0.4f, cy), Offset(right + pad * 0.4f, cy), strokeWidth = barStroke, cap = StrokeCap.Round)
        }
        else -> Unit
    }

    // 5. Clinical Findings overlays
    if (ToothFinding.CROWN in findings || ToothFinding.BRIDGE_ABUTMENT in findings) {
        val frameStroke = (w * 0.06f).coerceAtLeast(2.4f)
        drawRect(
            color = SkyBlue,
            topLeft = Offset(left - frameStroke * 0.5f, top - frameStroke * 0.5f),
            size = Size(side + frameStroke, side + frameStroke),
            style = Stroke(width = frameStroke, join = StrokeJoin.Round)
        )
        if (ToothFinding.BRIDGE_ABUTMENT in findings) {
            drawRect(
                color = SkyBlue.copy(alpha = 0.55f),
                topLeft = Offset(left + frameStroke * 0.8f, top + frameStroke * 0.8f),
                size = Size(side - frameStroke * 1.6f, side - frameStroke * 1.6f),
                style = Stroke(width = thinStroke)
            )
        }
    }

    if (ToothFinding.ROOT_CANAL in findings) {
        val cx = w / 2f
        val rctStroke = (w * 0.065f).coerceAtLeast(2.4f)
        drawLine(
            color = SkyBlue,
            start = Offset(cx, top - pad * 0.25f),
            end = Offset(cx, h / 2f),
            strokeWidth = rctStroke,
            cap = StrokeCap.Round
        )
    }

    if (ToothFinding.FRACTURED in findings) {
        val fxStroke = (w * 0.055f).coerceAtLeast(2f)
        val fxPath = Path().apply {
            moveTo(left + side * 0.08f, top + side * 0.18f)
            lineTo(left + side * 0.42f, top + side * 0.42f)
            lineTo(left + side * 0.30f, top + side * 0.58f)
            lineTo(left + side * 0.85f, bottom - side * 0.14f)
        }
        drawPath(
            path = fxPath,
            color = OdontogramColors.FractureStroke,
            style = Stroke(width = fxStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // 6. Subtle green indicator for explicitly marked Sound teeth (with no other findings)
    if (status == FdiToothStatus.PRESENT_SOUND && findings.isEmpty() && surfaces.isEmpty()) {
        drawCircle(
            color = OdontogramColors.SoundGreen,
            radius = (w * 0.055f).coerceAtLeast(2.5f),
            center = Offset(right - side * 0.12f, top + side * 0.12f)
        )
    }
}
