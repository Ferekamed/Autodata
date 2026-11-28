package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.localization.biText
import com.example.model.SkeletonPartSpec
import com.example.model.SkeletonSection
import com.example.model.VehicleTechnicalData
import com.example.ui.theme.DiagnosticCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TitaniumWhite
import com.example.ui.theme.WorkshopOrange
import com.example.ui.theme.WorkshopOrangeGlow
import com.example.viewmodel.SkeletonCatalog
import kotlin.math.hypot

private data class DiagramRegion(
    val partKey: String,
    val number: Int,
    val normRect: Rect,
    val nodeCenter: Offset,
)

private val exteriorRegions = listOf(
    DiagramRegion("front_bumper", 1, Rect(0.24f, 0.04f, 0.76f, 0.11f), Offset(0.50f, 0.075f)),
    DiagramRegion("hood", 2, Rect(0.29f, 0.12f, 0.71f, 0.29f), Offset(0.50f, 0.205f)),
    DiagramRegion("front_left_fender", 3, Rect(0.14f, 0.12f, 0.28f, 0.30f), Offset(0.21f, 0.21f)),
    DiagramRegion("front_right_fender", 4, Rect(0.72f, 0.12f, 0.86f, 0.30f), Offset(0.79f, 0.21f)),
    DiagramRegion("windshield_a_pillars", 5, Rect(0.26f, 0.30f, 0.74f, 0.42f), Offset(0.50f, 0.36f)),
    DiagramRegion("roof_b_pillars", 6, Rect(0.28f, 0.43f, 0.72f, 0.69f), Offset(0.50f, 0.56f)),
    DiagramRegion("front_left_door", 7, Rect(0.14f, 0.33f, 0.27f, 0.54f), Offset(0.205f, 0.435f)),
    DiagramRegion("front_right_door", 8, Rect(0.73f, 0.33f, 0.86f, 0.54f), Offset(0.795f, 0.435f)),
    DiagramRegion("rear_left_door", 9, Rect(0.14f, 0.55f, 0.27f, 0.74f), Offset(0.205f, 0.645f)),
    DiagramRegion("rear_right_door", 10, Rect(0.73f, 0.55f, 0.86f, 0.74f), Offset(0.795f, 0.645f)),
    DiagramRegion("c_pillars_quarter", 11, Rect(0.15f, 0.75f, 0.85f, 0.86f), Offset(0.22f, 0.80f)),
    DiagramRegion("rear_bumper_tailgate", 12, Rect(0.23f, 0.87f, 0.77f, 0.96f), Offset(0.50f, 0.915f)),
    DiagramRegion("chassis_rails", 13, Rect(0.35f, 0.14f, 0.65f, 0.86f), Offset(0.37f, 0.49f)),
)

private val interiorRegions = listOf(
    DiagramRegion("dashboard_torpido", 14, Rect(0.17f, 0.12f, 0.83f, 0.26f), Offset(0.64f, 0.19f)),
    DiagramRegion("steering_column", 15, Rect(0.22f, 0.25f, 0.42f, 0.38f), Offset(0.31f, 0.30f)),
    DiagramRegion("center_console", 16, Rect(0.44f, 0.27f, 0.56f, 0.68f), Offset(0.50f, 0.47f)),
    DiagramRegion("front_left_seat", 17, Rect(0.20f, 0.40f, 0.42f, 0.62f), Offset(0.31f, 0.51f)),
    DiagramRegion("front_right_seat", 18, Rect(0.58f, 0.40f, 0.80f, 0.62f), Offset(0.69f, 0.51f)),
    DiagramRegion("rear_seat_bench", 19, Rect(0.20f, 0.67f, 0.80f, 0.86f), Offset(0.50f, 0.765f)),
    DiagramRegion("door_trim_panels", 20, Rect(0.08f, 0.28f, 0.16f, 0.76f), Offset(0.12f, 0.52f)),
)

@Composable
fun VehicleSkeletonExplorer(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
    section: SkeletonSection,
    searchQuery: String,
    selectedPartKey: String?,
    resolvePartSpec: (VehicleTechnicalData, String) -> SkeletonPartSpec,
    onSectionSelected: (SkeletonSection) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPartSelected: (String) -> Unit,
    onCopyOemCode: (String) -> Unit,
    onReverseLookupOem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeKey = selectedPartKey ?: if (section == SkeletonSection.EXTERIOR) "front_left_fender" else "dashboard_torpido"
    val selectedSpec = resolvePartSpec(vehicle, activeKey)
    val selectedNode = SkeletonCatalog.allNodes.firstOrNull { it.partKey == activeKey }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Search-to-Highlight input ("Parça Adı Yaz (TR / EN)")
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("skeleton_part_search_input"),
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search part",
                    tint = WorkshopOrange,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = SilverSecondary,
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = AppStrings.partSearchPlaceholder(languageMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverSecondary,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = WorkshopOrange,
                unfocusedBorderColor = SteelBorder,
                focusedContainerColor = SlateSurface,
                unfocusedContainerColor = SlateSurface,
                focusedTextColor = TitaniumWhite,
                unfocusedTextColor = TitaniumWhite,
            ),
            shape = RoundedCornerShape(14.dp),
        )

        // Quick-jump part suggestion chips (bilingual)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val quickParts = listOf(
                "front_left_fender" to biText("Sol Ön Çamurluk", "Front Left Fender", languageMode),
                "front_bumper" to biText("Ön Tampon", "Front Bumper", languageMode),
                "hood" to biText("Kaput", "Hood", languageMode),
                "dashboard_torpido" to biText("Torpido", "Dashboard", languageMode),
                "steering_column" to biText("Direksiyon", "Steering", languageMode),
            )
            quickParts.forEach { (key, label) ->
                val isSelected = activeKey == key
                FilterChip(
                    selected = isSelected,
                    onClick = { onPartSelected(key) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WorkshopOrange.copy(alpha = 0.22f),
                        selectedLabelColor = WorkshopOrangeGlow,
                        containerColor = GraphiteCard,
                        labelColor = SilverSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = SteelBorder,
                        selectedBorderColor = WorkshopOrange,
                    ),
                )
            }
        }

        // Two sub-tabs: Exterior Body Skeleton vs Interior Cabin Skeleton
        TabRow(
            selectedTabIndex = if (section == SkeletonSection.EXTERIOR) 0 else 1,
            containerColor = SlateSurface,
            contentColor = WorkshopOrange,
            indicator = { tabPositions ->
                SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(
                        tabPositions[if (section == SkeletonSection.EXTERIOR) 0 else 1]
                    ),
                    color = WorkshopOrange,
                    height = 3.dp,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
        ) {
            Tab(
                selected = section == SkeletonSection.EXTERIOR,
                onClick = { onSectionSelected(SkeletonSection.EXTERIOR) },
                modifier = Modifier.testTag("skeleton_tab_exterior"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = AppStrings.exteriorTab(languageMode),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )
            Tab(
                selected = section == SkeletonSection.INTERIOR,
                onClick = { onSectionSelected(SkeletonSection.INTERIOR) },
                modifier = Modifier.testTag("skeleton_tab_interior"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EventSeat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = AppStrings.interiorTab(languageMode),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )
        }

        // Interactive CAD Blueprint Canvas
        SkeletonBlueprintCanvas(
            section = section,
            selectedPartKey = activeKey,
            onPartTapped = onPartSelected,
        )

        // Interactive Part Index Pills (for quick one-handed thumb access)
        val sectionNodes = SkeletonCatalog.allNodes.filter { it.section == section }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sectionNodes.forEach { node ->
                val selected = node.partKey == activeKey
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) WorkshopOrange else GraphiteCard,
                    border = BorderStroke(1.dp, if (selected) WorkshopOrangeGlow else SteelBorder),
                    modifier = Modifier
                        .clickable { onPartSelected(node.partKey) }
                        .testTag("skeleton_node_chip_${node.partKey}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "%02d".format(node.number),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) ObsidianBg else WorkshopOrange,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = biText(node.defaultNameTr, node.defaultNameEn, languageMode),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ObsidianBg else TitaniumWhite,
                        )
                    }
                }
            }
        }

        // Selected Part OEM Detail Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("selected_skeleton_part_card"),
            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
            border = BorderStroke(1.5.dp, WorkshopOrange),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(WorkshopOrange),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "%02d".format(selectedNode?.number ?: 1),
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = biText(
                                    selectedSpec.nameTr.ifBlank { selectedNode?.defaultNameTr ?: "" },
                                    selectedSpec.nameEn.ifBlank { selectedNode?.defaultNameEn ?: "" },
                                    languageMode,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = TitaniumWhite,
                            )
                            Text(
                                text = "${vehicle.make} ${vehicle.model} (${vehicle.year})",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverSecondary,
                            )
                        }
                    }
                }

                // OEM Code Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = biText("OEM PARÇA KODU", "OEM PART NUMBER", languageMode),
                                style = MaterialTheme.typography.labelSmall,
                                color = DiagnosticCyan,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = selectedSpec.oemCode.ifBlank { "N/A" },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                color = WorkshopOrangeGlow,
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = SilverSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (selectedSpec.notesTr.isNotBlank() || selectedSpec.notesEn.isNotBlank()) {
                    Text(
                        text = biText(selectedSpec.notesTr, selectedSpec.notesEn, languageMode),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverSecondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onCopyOemCode(selectedSpec.oemCode) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_oem_code_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopOrange,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = AppStrings.copyCode(languageMode),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = { onReverseLookupOem(selectedSpec.oemCode) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reverse_lookup_from_skeleton_button"),
                        border = BorderStroke(1.dp, DiagnosticCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DiagnosticCyan),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = biText("OEM Sorgula", "OEM Check", languageMode),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonBlueprintCanvas(
    section: SkeletonSection,
    selectedPartKey: String,
    onPartTapped: (String) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val regions = if (section == SkeletonSection.EXTERIOR) exteriorRegions else interiorRegions

    val infiniteTransition = rememberInfiniteTransition(label = "highlightPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .testTag("skeleton_blueprint_canvas"),
        colors = CardDefaults.cardColors(containerColor = ObsidianBg),
        border = BorderStroke(1.dp, SteelBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(section, regions) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nx = tapOffset.x / w
                            val ny = tapOffset.y / h

                            // First check exact numbered node proximity
                            val closestNode = regions.minByOrNull { r ->
                                hypot((nx - r.nodeCenter.x).toDouble(), (ny - r.nodeCenter.y).toDouble())
                            }
                            val nodeHit = regions.firstOrNull { r ->
                                hypot((nx - r.nodeCenter.x).toDouble(), (ny - r.nodeCenter.y).toDouble()) < 0.065
                            }
                            if (nodeHit != null) {
                                onPartTapped(nodeHit.partKey)
                                return@detectTapGestures
                            }

                            // Fallback to region bounding box hit
                            val rectHit = regions.firstOrNull { r ->
                                nx >= r.normRect.left && nx <= r.normRect.right &&
                                    ny >= r.normRect.top && ny <= r.normRect.bottom
                            }
                            if (rectHit != null) {
                                onPartTapped(rectHit.partKey)
                            } else if (closestNode != null) {
                                onPartTapped(closestNode.partKey)
                            }
                        }
                    },
            ) {
                drawBlueprintGrid()
                if (section == SkeletonSection.EXTERIOR) {
                    drawExteriorSkeleton(selectedPartKey, pulse)
                } else {
                    drawInteriorSkeleton(selectedPartKey, pulse)
                }
                drawNumberedNodes(regions, selectedPartKey, pulse, textMeasurer)
            }

            // Corner HUD calibration label
            Text(
                text = if (section == SkeletonSection.EXTERIOR) "CAD // EXT-BODY-01" else "CAD // INT-CABIN-02",
                style = MaterialTheme.typography.labelSmall,
                color = DiagnosticCyan.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
            )
            Text(
                text = "TAP NODE",
                style = MaterialTheme.typography.labelSmall,
                color = SilverSecondary.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
            )
        }
    }
}

private fun DrawScope.drawBlueprintGrid() {
    val stepX = size.width / 12f
    val stepY = size.height / 14f
    val gridColor = DiagnosticCyan.copy(alpha = 0.08f)
    for (i in 1..11) {
        drawLine(
            color = gridColor,
            start = Offset(i * stepX, 0f),
            end = Offset(i * stepX, size.height),
            strokeWidth = 1f,
        )
    }
    for (j in 1..13) {
        drawLine(
            color = gridColor,
            start = Offset(0f, j * stepY),
            end = Offset(size.width, j * stepY),
            strokeWidth = 1f,
        )
    }
    // Center symmetry axis
    drawLine(
        color = DiagnosticCyan.copy(alpha = 0.22f),
        start = Offset(size.width * 0.5f, size.height * 0.02f),
        end = Offset(size.width * 0.5f, size.height * 0.98f),
        strokeWidth = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
    )
}

private fun DrawScope.drawPartBox(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    isHighlighted: Boolean,
    pulse: Float,
    cornerDp: Float = 10f,
    baseColor: Color = GraphiteElevated,
    strokeColor: Color = DiagnosticCyan.copy(alpha = 0.65f),
) {
    val l = size.width * left
    val t = size.height * top
    val r = size.width * right
    val b = size.height * bottom
    val fill = if (isHighlighted) WorkshopOrange.copy(alpha = 0.30f + 0.18f * pulse) else baseColor.copy(alpha = 0.52f)
    val stroke = if (isHighlighted) WorkshopOrange else strokeColor
    val width = if (isHighlighted) 5.5f else 2.2f

    if (isHighlighted) {
        drawRoundRect(
            color = WorkshopOrange.copy(alpha = 0.25f * pulse),
            topLeft = Offset(l - 6f, t - 6f),
            size = Size((r - l) + 12f, (b - t) + 12f),
            cornerRadius = CornerRadius(cornerDp + 4f, cornerDp + 4f),
        )
    }

    drawRoundRect(
        color = fill,
        topLeft = Offset(l, t),
        size = Size(r - l, b - t),
        cornerRadius = CornerRadius(cornerDp, cornerDp),
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(l, t),
        size = Size(r - l, b - t),
        cornerRadius = CornerRadius(cornerDp, cornerDp),
        style = Stroke(width = width),
    )
}

private fun DrawScope.drawExteriorSkeleton(selectedKey: String, pulse: Float) {
    // Wheel silhouettes (non-interactive visual anchors)
    val wheelColor = Color(0xFF334155)
    val wheels = listOf(
        Rect(0.11f, 0.17f, 0.16f, 0.28f),
        Rect(0.84f, 0.17f, 0.89f, 0.28f),
        Rect(0.11f, 0.72f, 0.16f, 0.83f),
        Rect(0.84f, 0.72f, 0.89f, 0.83f),
    )
    wheels.forEach { w ->
        drawRoundRect(
            color = wheelColor,
            topLeft = Offset(size.width * w.left, size.height * w.top),
            size = Size(size.width * (w.right - w.left), size.height * (w.bottom - w.top)),
            cornerRadius = CornerRadius(8f, 8f),
        )
    }

    // 13. Chassis Rails (underbody twin structural beams)
    val chassisHighlighted = selectedKey == "chassis_rails"
    val railColor = if (chassisHighlighted) WorkshopOrange else DiagnosticCyan.copy(alpha = 0.35f)
    val railStroke = if (chassisHighlighted) 6f else 2.5f
    val railEffect = if (chassisHighlighted) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    drawLine(
        color = railColor,
        start = Offset(size.width * 0.36f, size.height * 0.13f),
        end = Offset(size.width * 0.36f, size.height * 0.86f),
        strokeWidth = railStroke,
        pathEffect = railEffect,
    )
    drawLine(
        color = railColor,
        start = Offset(size.width * 0.64f, size.height * 0.13f),
        end = Offset(size.width * 0.64f, size.height * 0.86f),
        strokeWidth = railStroke,
        pathEffect = railEffect,
    )
    drawLine(
        color = railColor,
        start = Offset(size.width * 0.36f, size.height * 0.48f),
        end = Offset(size.width * 0.64f, size.height * 0.48f),
        strokeWidth = railStroke,
        pathEffect = railEffect,
    )

    // 1. Front Bumper
    drawPartBox(0.24f, 0.045f, 0.76f, 0.105f, selectedKey == "front_bumper", pulse, cornerDp = 18f)
    // 2. Hood
    drawPartBox(0.29f, 0.12f, 0.71f, 0.29f, selectedKey == "hood", pulse, cornerDp = 14f)
    // 3. Front Left Fender
    drawPartBox(0.15f, 0.12f, 0.275f, 0.30f, selectedKey == "front_left_fender", pulse)
    // 4. Front Right Fender
    drawPartBox(0.725f, 0.12f, 0.85f, 0.30f, selectedKey == "front_right_fender", pulse)
    // 5. Windshield & A-Pillars
    drawPartBox(0.26f, 0.305f, 0.74f, 0.415f, selectedKey == "windshield_a_pillars", pulse, cornerDp = 12f)
    // 6. Roof & B-Pillars
    drawPartBox(0.285f, 0.43f, 0.715f, 0.69f, selectedKey == "roof_b_pillars", pulse, cornerDp = 14f)
    // 7. Front Left Door
    drawPartBox(0.15f, 0.32f, 0.265f, 0.53f, selectedKey == "front_left_door", pulse)
    // 8. Front Right Door
    drawPartBox(0.735f, 0.32f, 0.85f, 0.53f, selectedKey == "front_right_door", pulse)
    // 9. Rear Left Door
    drawPartBox(0.15f, 0.545f, 0.265f, 0.74f, selectedKey == "rear_left_door", pulse)
    // 10. Rear Right Door
    drawPartBox(0.735f, 0.545f, 0.85f, 0.74f, selectedKey == "rear_right_door", pulse)
    // 11. C-Pillars & Rear Quarter
    drawPartBox(0.16f, 0.755f, 0.84f, 0.855f, selectedKey == "c_pillars_quarter", pulse, cornerDp = 12f)
    // 12. Rear Bumper & Tailgate
    drawPartBox(0.23f, 0.875f, 0.77f, 0.955f, selectedKey == "rear_bumper_tailgate", pulse, cornerDp = 18f)
}

private fun DrawScope.drawInteriorSkeleton(selectedKey: String, pulse: Float) {
    // Outer cabin shell outline
    val shellPath = Path().apply {
        moveTo(size.width * 0.14f, size.height * 0.10f)
        lineTo(size.width * 0.86f, size.height * 0.10f)
        lineTo(size.width * 0.90f, size.height * 0.25f)
        lineTo(size.width * 0.90f, size.height * 0.88f)
        lineTo(size.width * 0.82f, size.height * 0.93f)
        lineTo(size.width * 0.18f, size.height * 0.93f)
        lineTo(size.width * 0.10f, size.height * 0.88f)
        lineTo(size.width * 0.10f, size.height * 0.25f)
        close()
    }
    drawPath(
        path = shellPath,
        color = SlateSurface.copy(alpha = 0.65f),
    )
    drawPath(
        path = shellPath,
        color = DiagnosticCyan.copy(alpha = 0.45f),
        style = Stroke(width = 2.5f),
    )

    // 20. Door Interior Trim Panels (both left and right)
    drawPartBox(0.08f, 0.27f, 0.15f, 0.77f, selectedKey == "door_trim_panels", pulse, cornerDp = 8f)
    drawPartBox(0.85f, 0.27f, 0.92f, 0.77f, selectedKey == "door_trim_panels", pulse, cornerDp = 8f)

    // 14. Dashboard / Torpido Console
    drawPartBox(0.17f, 0.12f, 0.83f, 0.25f, selectedKey == "dashboard_torpido", pulse, cornerDp = 16f)

    // 15. Steering Column & Airbag
    val steerSelected = selectedKey == "steering_column"
    val steerCenter = Offset(size.width * 0.31f, size.height * 0.30f)
    val steerRadius = size.minDimension * 0.085f
    if (steerSelected) {
        drawCircle(
            color = WorkshopOrange.copy(alpha = 0.35f * pulse),
            radius = steerRadius + 10f,
            center = steerCenter,
        )
    }
    drawCircle(
        color = if (steerSelected) WorkshopOrange.copy(alpha = 0.28f) else GraphiteElevated,
        radius = steerRadius,
        center = steerCenter,
    )
    drawCircle(
        color = if (steerSelected) WorkshopOrange else DiagnosticCyan,
        radius = steerRadius,
        center = steerCenter,
        style = Stroke(width = if (steerSelected) 5.5f else 3f),
    )

    // 16. Center Console & Shifter
    drawPartBox(0.44f, 0.27f, 0.56f, 0.66f, selectedKey == "center_console", pulse, cornerDp = 14f)

    // 17. Front Left Seat Frame
    drawPartBox(0.20f, 0.41f, 0.41f, 0.62f, selectedKey == "front_left_seat", pulse, cornerDp = 14f)

    // 18. Front Right Seat Frame
    drawPartBox(0.59f, 0.41f, 0.80f, 0.62f, selectedKey == "front_right_seat", pulse, cornerDp = 14f)

    // 19. Rear Seat Bench
    drawPartBox(0.20f, 0.68f, 0.80f, 0.86f, selectedKey == "rear_seat_bench", pulse, cornerDp = 16f)
}

private fun DrawScope.drawNumberedNodes(
    regions: List<DiagramRegion>,
    selectedPartKey: String,
    pulse: Float,
    textMeasurer: TextMeasurer,
) {
    regions.forEach { region ->
        val isSelected = region.partKey == selectedPartKey
        val center = Offset(size.width * region.nodeCenter.x, size.height * region.nodeCenter.y)
        val radius = if (isSelected) 22f else 17f

        if (isSelected) {
            drawCircle(
                color = WorkshopOrange.copy(alpha = 0.32f * pulse),
                radius = radius + 12f * pulse,
                center = center,
            )
        }

        drawCircle(
            color = if (isSelected) WorkshopOrange else ObsidianBg,
            radius = radius,
            center = center,
        )
        drawCircle(
            color = if (isSelected) TitaniumWhite else DiagnosticCyan,
            radius = radius,
            center = center,
            style = Stroke(width = if (isSelected) 3f else 2f),
        )

        val label = "%02d".format(region.number)
        val measured = textMeasurer.measure(
            text = label,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isSelected) 11.sp else 10.sp,
                color = if (isSelected) ObsidianBg else TitaniumWhite,
            ),
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                center.x - measured.size.width / 2f,
                center.y - measured.size.height / 2f,
            ),
        )
    }
}
