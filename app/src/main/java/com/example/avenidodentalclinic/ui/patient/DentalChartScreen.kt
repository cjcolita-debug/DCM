package com.example.avenidodentalclinic.ui.patient

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.util.DentalChartMapper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DentalChartSection(
    fdiTeeth: Map<Int, FdiToothRecord>,
    dentitionMode: DentitionMode,
    onSelectDentitionMode: (DentitionMode) -> Unit,
    onSaveTeeth: (Map<Int, FdiToothRecord>) -> Unit,
    onMarkUnchartedSound: () -> Unit,
    readOnly: Boolean = false
) {
    var selectedSide by remember { mutableStateOf(ChartSide.RIGHT) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedTeethNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var editingTeethNumbers by remember { mutableStateOf<List<Int>>(emptyList()) }
    var showLegendSheet by remember { mutableStateOf(false) }
    var show3dViewer by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val activeDentitionTeeth = remember(dentitionMode) {
        DentalChartMapper.teethForDentitionMode(dentitionMode)
    }

    val soundCount = remember(fdiTeeth, activeDentitionTeeth) {
        activeDentitionTeeth.count { fdi ->
            val rec = fdiTeeth[fdi]
            rec != null &&
                rec.parsedStatus() == FdiToothStatus.PRESENT_SOUND &&
                rec.parsedFindings().isEmpty() &&
                rec.parsedSurfaces().isEmpty()
        }
    }
    val findingsCount = remember(fdiTeeth, activeDentitionTeeth) {
        activeDentitionTeeth.count { fdi ->
            val rec = fdiTeeth[fdi]
            rec != null && (
                rec.parsedFindings().isNotEmpty() ||
                    rec.parsedSurfaces().isNotEmpty() ||
                    (rec.parsedStatus() != FdiToothStatus.UNCHARTED && rec.parsedStatus() != FdiToothStatus.PRESENT_SOUND)
                )
        }
    }
    val unchartedCount = remember(fdiTeeth, activeDentitionTeeth) {
        activeDentitionTeeth.count { fdi -> fdiTeeth[fdi]?.isCharted() != true }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Legend info button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dental Chart (FDI)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                Text(
                    text = if (readOnly) {
                        "View-only clinical odontogram."
                    } else {
                        "Tap a tooth to chart it. Every save is kept; charting again corrects it."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showLegendSheet = true }) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Clinical Legend",
                    tint = colorScheme.primary
                )
            }
        }

        // Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChartSummaryPill("Sound", soundCount.toString(), OdontogramColors.SoundGreen, Modifier.weight(1f))
            ChartSummaryPill("Findings", findingsCount.toString(), colorScheme.primary, Modifier.weight(1f))
            ChartSummaryPill("Uncharted", unchartedCount.toString(), colorScheme.onSurfaceVariant, Modifier.weight(1f))
        }

        // Main Odontogram Container Card (matching reference layout)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Dentition Segmented Selector: Permanent | Mixed | Primary
                SegmentedPillBar(
                    options = DentitionMode.entries,
                    selected = dentitionMode,
                    labelOf = { it.label },
                    onSelect = { newMode ->
                        selectedTeethNumbers = emptySet()
                        onSelectDentitionMode(newMode)
                    }
                )

                // 2. Productivity Controls: Select Several + Mark Uncharted Sound
                if (!readOnly) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = multiSelectMode,
                            onClick = {
                                multiSelectMode = !multiSelectMode
                                if (!multiSelectMode) selectedTeethNumbers = emptySet()
                            },
                            label = {
                                Text(
                                    if (multiSelectMode) "Selecting (${selectedTeethNumbers.size})" else "Select Several",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = if (multiSelectMode) {
                                { Icon(Icons.Default.CheckBox, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else {
                                { Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            },
                            shape = RoundedCornerShape(20.dp)
                        )

                        OutlinedButton(
                            onClick = onMarkUnchartedSound,
                            enabled = unchartedCount > 0,
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Uncharted Sound", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }

                    // Active multi-select action bar
                    if (multiSelectMode && selectedTeethNumbers.isNotEmpty()) {
                        Surface(
                            color = colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedTeethNumbers.size} teeth selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { selectedTeethNumbers = emptySet() }) {
                                        Text("Clear")
                                    }
                                    Button(
                                        onClick = { editingTeethNumbers = selectedTeethNumbers.sorted() },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("Chart Selected")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Side Selector (Patient's Right | Patient's Left) + 3D Viewer Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SegmentedPillBar(
                            options = ChartSide.entries,
                            selected = selectedSide,
                            labelOf = { it.label },
                            onSelect = { selectedSide = it }
                        )
                    }
                    OutlinedButton(
                        onClick = { show3dViewer = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = "Open 3D Dental Viewer",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("3D", fontWeight = FontWeight.Bold)
                    }
                }

                // 4. Inner Odontogram Arch Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.background,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Upper",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurfaceVariant
                        )

                        val upperPerm = if (selectedSide == ChartSide.RIGHT) {
                            DentalChartMapper.UPPER_RIGHT_PERMANENT
                        } else {
                            DentalChartMapper.UPPER_LEFT_PERMANENT
                        }
                        val upperPrim = if (selectedSide == ChartSide.RIGHT) {
                            DentalChartMapper.UPPER_RIGHT_PRIMARY
                        } else {
                            DentalChartMapper.UPPER_LEFT_PRIMARY
                        }
                        val lowerPrim = if (selectedSide == ChartSide.RIGHT) {
                            DentalChartMapper.LOWER_RIGHT_PRIMARY
                        } else {
                            DentalChartMapper.LOWER_LEFT_PRIMARY
                        }
                        val lowerPerm = if (selectedSide == ChartSide.RIGHT) {
                            DentalChartMapper.LOWER_RIGHT_PERMANENT
                        } else {
                            DentalChartMapper.LOWER_LEFT_PERMANENT
                        }

                        val handleToothTap: (Int) -> Unit = { fdi ->
                            if (!readOnly) {
                                if (multiSelectMode) {
                                    selectedTeethNumbers = if (fdi in selectedTeethNumbers) {
                                        selectedTeethNumbers - fdi
                                    } else {
                                        selectedTeethNumbers + fdi
                                    }
                                } else {
                                    editingTeethNumbers = listOf(fdi)
                                }
                            }
                        }

                        if (dentitionMode == DentitionMode.PERMANENT || dentitionMode == DentitionMode.MIXED) {
                            FdiToothRow(
                                toothNumbers = upperPerm,
                                fdiTeeth = fdiTeeth,
                                labelAbove = true,
                                selectedTeeth = selectedTeethNumbers,
                                onToothClick = handleToothTap
                            )
                        }

                        if (dentitionMode == DentitionMode.PRIMARY || dentitionMode == DentitionMode.MIXED) {
                            FdiToothRow(
                                toothNumbers = upperPrim,
                                fdiTeeth = fdiTeeth,
                                labelAbove = true,
                                selectedTeeth = selectedTeethNumbers,
                                onToothClick = handleToothTap,
                                isPrimaryRow = true
                            )
                        }

                        // Dashed occlusal plane midline divider
                        val dividerColor = colorScheme.outlineVariant
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .height(1.dp)
                        ) {
                            drawLine(
                                color = dividerColor,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        }

                        if (dentitionMode == DentitionMode.PRIMARY || dentitionMode == DentitionMode.MIXED) {
                            FdiToothRow(
                                toothNumbers = lowerPrim,
                                fdiTeeth = fdiTeeth,
                                labelAbove = false,
                                selectedTeeth = selectedTeethNumbers,
                                onToothClick = handleToothTap,
                                isPrimaryRow = true
                            )
                        }

                        if (dentitionMode == DentitionMode.PERMANENT || dentitionMode == DentitionMode.MIXED) {
                            FdiToothRow(
                                toothNumbers = lowerPerm,
                                fdiTeeth = fdiTeeth,
                                labelAbove = false,
                                selectedTeeth = selectedTeethNumbers,
                                onToothClick = handleToothTap
                            )
                        }

                        Text(
                            text = "Lower",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Bottom-right Legend Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showLegendSheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Legend", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recorded Clinical Findings List
        val chartedFindings = remember(fdiTeeth, activeDentitionTeeth) {
            activeDentitionTeeth.mapNotNull { fdi ->
                val rec = fdiTeeth[fdi] ?: return@mapNotNull null
                val hasNotableContent =
                    (rec.parsedStatus() != FdiToothStatus.UNCHARTED && rec.parsedStatus() != FdiToothStatus.PRESENT_SOUND) ||
                        rec.parsedFindings().isNotEmpty() ||
                        rec.parsedSurfaces().isNotEmpty() ||
                        rec.notes.isNotBlank()
                if (hasNotableContent) rec else null
            }
        }

        if (chartedFindings.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Charted Findings (${chartedFindings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    chartedFindings.forEachIndexed { idx, record ->
                        if (idx > 0) HorizontalDivider(color = colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !readOnly) { editingTeethNumbers = listOf(record.fdiNumber) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OdontogramToothCanvas(
                                fdiNumber = record.fdiNumber,
                                record = record,
                                surfaceBgColor = colorScheme.surface,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Tooth ${record.fdiNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                    val badge = record.primaryBadgeCode()
                                    if (badge.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                val summaryParts = buildList {
                                    val st = record.parsedStatus()
                                    if (st != FdiToothStatus.UNCHARTED && st != FdiToothStatus.PRESENT_SOUND) {
                                        add(st.label)
                                    }
                                    record.parsedFindings().forEach { add("${it.code} (${it.label})") }
                                    record.parsedSurfaces().forEach { (surf, cond) ->
                                        val surfCode = DentalChartMapper.clinicalSurfaceShortCode(record.fdiNumber, surf)
                                        add("$surfCode: ${cond.label}")
                                    }
                                }
                                if (summaryParts.isNotEmpty()) {
                                    Text(
                                        text = summaryParts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                if (record.notes.isNotBlank()) {
                                    Text(
                                        text = "Note: ${record.notes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Clinical Legend Modal Bottom Sheet
    if (showLegendSheet) {
        ClinicalLegendBottomSheet(
            onDismiss = { showLegendSheet = false }
        )
    }

    // Interactive 3D WebGL Dental Arch Viewer
    if (show3dViewer) {
        DentalChart3dDialog(
            fdiTeeth = fdiTeeth,
            initialDentitionMode = dentitionMode,
            readOnly = readOnly,
            onDismiss = { show3dViewer = false },
            onEditToothIn2d = { fdi ->
                show3dViewer = false
                selectedSide = if (DentalChartMapper.isRightSide(fdi)) ChartSide.RIGHT else ChartSide.LEFT
                if (DentalChartMapper.isPrimaryTooth(fdi) && dentitionMode == DentitionMode.PERMANENT) {
                    onSelectDentitionMode(DentitionMode.PRIMARY)
                }
                editingTeethNumbers = listOf(fdi)
            }
        )
    }

    // Tooth Charting Editor Modal Bottom Sheet (Single or Multi-Select)
    if (editingTeethNumbers.isNotEmpty()) {
        val initialRecord = if (editingTeethNumbers.size == 1) {
            fdiTeeth[editingTeethNumbers.first()] ?: FdiToothRecord(fdiNumber = editingTeethNumbers.first())
        } else {
            FdiToothRecord(fdiNumber = editingTeethNumbers.first())
        }

        ToothChartEditorSheet(
            targetFdiNumbers = editingTeethNumbers,
            initialRecord = initialRecord,
            onDismiss = { editingTeethNumbers = emptyList() },
            onSave = { template, applyNotes, isReset ->
                val isBatch = editingTeethNumbers.size > 1
                val updates = editingTeethNumbers.associateWith { fdi ->
                    if (!isBatch || isReset) {
                        template.copy(fdiNumber = fdi)
                    } else {
                        // In multi-select batch mode, safely merge selected changes onto each tooth's existing record
                        val existing = fdiTeeth[fdi] ?: FdiToothRecord(fdiNumber = fdi)
                        val mergedStatus = if (template.parsedStatus() != FdiToothStatus.UNCHARTED) {
                            template.status
                        } else {
                            existing.status
                        }
                        val mergedFindings = (existing.parsedFindings() + template.parsedFindings()).map { it.name }
                        val mergedSurfaces = existing.surfaces.toMutableMap().apply {
                            putAll(template.surfaces)
                        }
                        existing.copy(
                            fdiNumber = fdi,
                            status = mergedStatus,
                            findings = mergedFindings,
                            surfaces = mergedSurfaces,
                            notes = if (applyNotes) template.notes else existing.notes
                        )
                    }
                }
                onSaveTeeth(updates)
                editingTeethNumbers = emptyList()
                if (multiSelectMode) {
                    selectedTeethNumbers = emptySet()
                    multiSelectMode = false
                }
            }
        )
    }
}

@Composable
private fun <T> SegmentedPillBar(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    onClick = { onSelect(option) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FdiToothRow(
    toothNumbers: List<Int>,
    fdiTeeth: Map<Int, FdiToothRecord>,
    labelAbove: Boolean,
    selectedTeeth: Set<Int>,
    onToothClick: (Int) -> Unit,
    isPrimaryRow: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isPrimaryRow) 28.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        toothNumbers.forEach { fdi ->
            val record = fdiTeeth[fdi] ?: FdiToothRecord(fdiNumber = fdi)
            val isSelected = fdi in selectedTeeth
            val badge = record.primaryBadgeCode()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent)
                    .clickable { onToothClick(fdi) }
                    .padding(vertical = 4.dp, horizontal = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (labelAbove) {
                    Text(
                        text = fdi.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    OdontogramToothCanvas(
                        fdiNumber = fdi,
                        record = record,
                        surfaceBgColor = colorScheme.surface,
                        isSelected = isSelected,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (record.notes.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary)
                        )
                    }
                }

                if (badge.isNotBlank()) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (!labelAbove) {
                    Text(
                        text = fdi.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ToothChartEditorSheet(
    targetFdiNumbers: List<Int>,
    initialRecord: FdiToothRecord,
    onDismiss: () -> Unit,
    onSave: (FdiToothRecord, Boolean, Boolean) -> Unit
) {
    val isBatch = targetFdiNumbers.size > 1
    val primaryFdi = targetFdiNumbers.first()
    val colorScheme = MaterialTheme.colorScheme

    var status by remember(targetFdiNumbers) { mutableStateOf(initialRecord.parsedStatus()) }
    var findings by remember(targetFdiNumbers) { mutableStateOf(initialRecord.parsedFindings()) }
    var surfaces by remember(targetFdiNumbers) { mutableStateOf(initialRecord.parsedSurfaces()) }
    var activeBrush by remember { mutableStateOf(SurfaceCondition.COMPOSITE) }
    var notes by remember(targetFdiNumbers) { mutableStateOf(if (isBatch) "" else initialRecord.notes) }
    var didExplicitReset by remember(targetFdiNumbers) { mutableStateOf(false) }

    val previewRecord = remember(primaryFdi, status, findings, surfaces, notes) {
        FdiToothRecord(
            fdiNumber = primaryFdi,
            status = status.name,
            findings = findings.map { it.name },
            surfaces = surfaces.mapKeys { it.key.name }.mapValues { it.value.name },
            notes = notes
        )
    }

    val toggleSurface: (ToothSurface) -> Unit = { surface ->
        didExplicitReset = false
        val next = surfaces.toMutableMap()
        if (activeBrush == SurfaceCondition.NONE || next[surface] == activeBrush) {
            next.remove(surface)
        } else {
            next[surface] = activeBrush
            if (status == FdiToothStatus.UNCHARTED) {
                status = FdiToothStatus.PRESENT_SOUND
            }
        }
        surfaces = next
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isBatch) {
                            "Chart ${targetFdiNumbers.size} Teeth"
                        } else {
                            "Chart Tooth $primaryFdi"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBatch) {
                            "Selected: ${targetFdiNumbers.joinToString(", ")}"
                        } else {
                            val arch = if (DentalChartMapper.isUpperArch(primaryFdi)) "Upper" else "Lower"
                            val side = if (DentalChartMapper.isRightSide(primaryFdi)) "Right" else "Left"
                            val dent = if (DentalChartMapper.isPrimaryTooth(primaryFdi)) "Primary" else "Permanent"
                            "$dent • $arch $side"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        status = FdiToothStatus.UNCHARTED
                        findings = emptySet()
                        surfaces = emptyMap()
                        notes = ""
                        didExplicitReset = true
                    }
                ) {
                    Text("Reset", color = colorScheme.error)
                }
            }

            // Interactive 5-Surface Diagram + Brush Picker
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.background),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Tap Surfaces Directly (5-Surface Diagram)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )

                    // Surface Condition Brush Selector
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            SurfaceCondition.COMPOSITE,
                            SurfaceCondition.CARIES,
                            SurfaceCondition.AMALGAM,
                            SurfaceCondition.SEALANT,
                            SurfaceCondition.TEMPORARY_FILLING,
                            SurfaceCondition.NONE
                        ).forEach { brush ->
                            FilterChip(
                                selected = activeBrush == brush,
                                onClick = { activeBrush = brush },
                                leadingIcon = if (brush != SurfaceCondition.NONE) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(surfaceConditionColor(brush))
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        if (brush == SurfaceCondition.NONE) "Eraser" else "${brush.code} ${brush.label}",
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                    }

                    // Enlarged Tappable Canvas
                    OdontogramToothCanvas(
                        fdiNumber = primaryFdi,
                        record = previewRecord,
                        surfaceBgColor = colorScheme.surface,
                        modifier = Modifier.size(156.dp),
                        onSurfaceTap = toggleSurface
                    )

                    // Explicit Labeled Surface Toggle Chips (clinical labels per tooth anatomy)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToothSurface.entries.forEach { surface ->
                            val assigned = surfaces[surface]
                            val surfaceCode = if (isBatch) {
                                surface.shortCode
                            } else {
                                DentalChartMapper.clinicalSurfaceShortCode(primaryFdi, surface)
                            }
                            FilterChip(
                                selected = assigned != null,
                                onClick = {
                                    didExplicitReset = false
                                    toggleSurface(surface)
                                },
                                label = {
                                    Text(
                                        if (assigned != null) "$surfaceCode: ${assigned.code}" else surfaceCode,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Tooth Status Section
            Text("Tooth Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FdiToothStatus.entries
                    .filter { it != FdiToothStatus.UNCHARTED }
                    .forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = {
                                didExplicitReset = false
                                status = if (status == st) FdiToothStatus.UNCHARTED else st
                            },
                            label = {
                                val text = if (st == FdiToothStatus.PRESENT_SOUND) "Sound" else "${st.code} • ${st.label}"
                                Text(text, fontSize = 12.sp)
                            }
                        )
                    }
            }

            // Tooth Findings Section
            Text("Clinical Findings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToothFinding.entries.forEach { finding ->
                    val selected = finding in findings
                    FilterChip(
                        selected = selected,
                        onClick = {
                            didExplicitReset = false
                            findings = if (selected) findings - finding else findings + finding
                            if (!selected && status == FdiToothStatus.UNCHARTED) {
                                status = FdiToothStatus.PRESENT_SOUND
                            }
                        },
                        label = { Text("${finding.code} • ${finding.label}", fontSize = 12.sp) }
                    )
                }
            }

            // Clinical Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = {
                    Text(if (isBatch) "Notes (Optional — leave blank to keep existing notes)" else "Clinical Notes")
                },
                placeholder = { Text("e.g., Disto-occlusal composite, patient reports sensitivity") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Save / Cancel Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val applyNotes = !isBatch || notes.isNotBlank() || didExplicitReset
                        onSave(previewRecord.copy(notes = notes.trim()), applyNotes, didExplicitReset)
                    },
                    modifier = Modifier.weight(1.4f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (isBatch) "Save ${targetFdiNumbers.size} Teeth" else "Save Tooth", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicalLegendBottomSheet(
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Legend", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Legend")
                }
            }

            // Section 1: Tooth Status
            Text("Tooth Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FdiToothStatus.entries
                .filter { it != FdiToothStatus.UNCHARTED }
                .forEach { st ->
                    LegendItemRow(
                        previewRecord = FdiToothRecord(fdiNumber = 11, status = st.name),
                        code = if (st == FdiToothStatus.PRESENT_SOUND) "" else st.code,
                        title = if (st == FdiToothStatus.PRESENT_SOUND) "Present" else st.label,
                        subtitle = if (st == FdiToothStatus.PRESENT_SOUND) st.description else null
                    )
                }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Section 2: Tooth Findings
            Text("Tooth Findings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ToothFinding.entries.forEach { finding ->
                LegendItemRow(
                    previewRecord = FdiToothRecord(
                        fdiNumber = 11,
                        status = FdiToothStatus.PRESENT_SOUND.name,
                        findings = listOf(finding.name)
                    ),
                    code = finding.code,
                    title = finding.label
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Section 3: Surface Restorations & Caries
            Text("Surface Conditions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            listOf(
                SurfaceCondition.COMPOSITE,
                SurfaceCondition.CARIES,
                SurfaceCondition.AMALGAM,
                SurfaceCondition.SEALANT,
                SurfaceCondition.TEMPORARY_FILLING
            ).forEach { cond ->
                LegendItemRow(
                    previewRecord = FdiToothRecord(
                        fdiNumber = 36,
                        status = FdiToothStatus.PRESENT_SOUND.name,
                        surfaces = mapOf(ToothSurface.OCCLUSAL.name to cond.name)
                    ),
                    code = cond.code,
                    title = cond.label
                )
            }
        }
    }
}

@Composable
private fun LegendItemRow(
    previewRecord: FdiToothRecord,
    code: String,
    title: String,
    subtitle: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OdontogramToothCanvas(
            fdiNumber = previewRecord.fdiNumber,
            record = previewRecord,
            surfaceBgColor = colorScheme.surface,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = code,
            modifier = Modifier.width(42.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ChartSummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}
