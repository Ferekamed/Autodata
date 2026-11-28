package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.localization.biText
import com.example.model.SkeletonPartSpec
import com.example.model.SkeletonSection
import com.example.model.VehicleTechnicalData
import com.example.ui.components.TechSpecRow
import com.example.ui.components.VehicleSkeletonExplorer
import com.example.ui.theme.DiagnosticCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ProAmber
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TitaniumWhite
import com.example.ui.theme.WorkshopOrange
import com.example.ui.theme.WorkshopOrangeGlow
import com.example.viewmodel.VehicleDetailTab

@Composable
fun VehicleDetailScreen(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
    activeTab: VehicleDetailTab,
    mileageInput: String,
    skeletonSection: SkeletonSection,
    skeletonSearchQuery: String,
    selectedSkeletonPartKey: String?,
    resolvePartSpec: (VehicleTechnicalData, String) -> SkeletonPartSpec,
    onBack: () -> Unit,
    onRefreshLive: () -> Unit,
    onSelectTab: (VehicleDetailTab) -> Unit,
    onMileageChange: (String) -> Unit,
    onSkeletonSectionSelected: (SkeletonSection) -> Unit,
    onSkeletonSearchChange: (String) -> Unit,
    onSkeletonPartSelected: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onReverseLookupOem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Back + Title Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("vehicle_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TitaniumWhite,
                        )
                    }
                    Column {
                        Text(
                            text = "${vehicle.make} ${vehicle.model}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TitaniumWhite,
                        )
                        Text(
                            text = "${vehicle.year} • ${vehicle.trim.ifBlank { vehicle.engineCode }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WorkshopOrangeGlow,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GraphiteCard,
                        border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = vehicle.cacheSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVerified,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onRefreshLive,
                        modifier = Modifier.testTag("vehicle_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Live",
                            tint = DiagnosticCyan,
                        )
                    }
                }
            }

            // 1) Vehicle Photo Gallery Card (Exterior & Interior with fallback silhouette)
            VehiclePhotoGalleryCard(
                vehicle = vehicle,
                languageMode = languageMode,
            )

            // 4-Module Tab Selector
            val tabs = listOf(
                VehicleDetailTab.OVERVIEW_TIRES to AppStrings.tabOverviewTires(languageMode),
                VehicleDetailTab.FLUIDS to AppStrings.tabFluids(languageMode),
                VehicleDetailTab.MAINTENANCE to AppStrings.tabMaintenance(languageMode),
                VehicleDetailTab.SKELETON to AppStrings.tabSkeleton(languageMode),
            )
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
                containerColor = SlateSurface,
                contentColor = WorkshopOrange,
                edgePadding = 4.dp,
                indicator = { tabPositions ->
                    val idx = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                        color = WorkshopOrange,
                        height = 3.dp,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                tabs.forEach { (tab, title) ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("vehicle_tab_${tab.name.lowercase()}"),
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            }

            // Tab Content
            when (activeTab) {
                VehicleDetailTab.OVERVIEW_TIRES -> {
                    VehicleIdentityAndTiresSection(vehicle = vehicle, languageMode = languageMode)
                }
                VehicleDetailTab.FLUIDS -> {
                    VehicleFluidsSection(vehicle = vehicle, languageMode = languageMode)
                }
                VehicleDetailTab.MAINTENANCE -> {
                    VehicleMaintenanceSection(
                        vehicle = vehicle,
                        languageMode = languageMode,
                        mileageInput = mileageInput,
                        onMileageChange = onMileageChange,
                        onCopyCode = onCopyCode,
                    )
                }
                VehicleDetailTab.SKELETON -> {
                    VehicleSkeletonExplorer(
                        vehicle = vehicle,
                        languageMode = languageMode,
                        section = skeletonSection,
                        searchQuery = skeletonSearchQuery,
                        selectedPartKey = selectedSkeletonPartKey,
                        resolvePartSpec = resolvePartSpec,
                        onSectionSelected = onSkeletonSectionSelected,
                        onSearchQueryChange = onSkeletonSearchChange,
                        onPartSelected = onSkeletonPartSelected,
                        onCopyOemCode = onCopyCode,
                        onReverseLookupOem = onReverseLookupOem,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun VehiclePhotoGalleryCard(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SteelBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = biText("Dış Görünüm & Kokpit Görselleri", "Exterior & Interior Cockpit Photos", languageMode),
                    style = MaterialTheme.typography.labelLarge,
                    color = TitaniumWhite,
                )
                Text(
                    text = vehicle.vin,
                    style = MaterialTheme.typography.labelSmall,
                    color = DiagnosticCyan,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VehicleImageTile(
                    imageUrl = vehicle.exteriorImageUrl,
                    label = biText("Dış Tasarım", "Exterior", languageMode),
                )
                VehicleImageTile(
                    imageUrl = vehicle.interiorImageUrl,
                    label = biText("İç Kokpit", "Interior Cockpit", languageMode),
                )
            }
        }
    }
}

@Composable
private fun VehicleImageTile(
    imageUrl: String,
    label: String,
) {
    Box(
        modifier = Modifier
            .width(240.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg),
    ) {
        if (imageUrl.startsWith("https://")) {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Image(
                        painter = painterResource(id = R.drawable.img_vehicle_fallback),
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
                error = {
                    Image(
                        painter = painterResource(id = R.drawable.img_vehicle_fallback),
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_vehicle_fallback),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Surface(
            color = ObsidianBg.copy(alpha = 0.82f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WorkshopOrangeGlow,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun VehicleIdentityAndTiresSection(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Identity Card
        Card(
            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
            border = BorderStroke(1.dp, SteelBorder),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = WorkshopOrange)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = biText("Araç Kimliği", "Vehicle Identity", languageMode),
                        style = MaterialTheme.typography.titleMedium,
                        color = TitaniumWhite,
                    )
                }
                Spacer(Modifier.height(10.dp))
                TechSpecRow(biText("Marka / Model", "Make / Model", languageMode), "${vehicle.make} ${vehicle.model}")
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Model Yılı & Paket", "Year & Trim", languageMode), "${vehicle.year} ${vehicle.trim}".trim())
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Motor Kodu & Güç", "Engine Code & Power", languageMode), "${vehicle.engineCode} (${vehicle.horsepower})", WorkshopOrangeGlow)
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Yakıt Tipi", "Fuel Type", languageMode), vehicle.fuelType)
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Şanzıman & Çekiş", "Transmission & Drive", languageMode), "${vehicle.transmission} • ${vehicle.driveType}".trim(' ', '•'))
                if (vehicle.sourceNote.isNotBlank()) {
                    HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                    TechSpecRow(
                        biText("Açık Kaynak Doğrulama", "Open-Source Verification", languageMode),
                        vehicle.sourceNote,
                        DiagnosticCyan,
                    )
                }
            }
        }

        // Tire & Wheel Specs Card
        Card(
            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
            border = BorderStroke(1.dp, SteelBorder),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TireRepair, contentDescription = null, tint = DiagnosticCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = biText("Lastik ve Jant Bilgileri", "Tire & Wheel Specifications", languageMode),
                        style = MaterialTheme.typography.titleMedium,
                        color = TitaniumWhite,
                    )
                }
                Spacer(Modifier.height(10.dp))
                val t = vehicle.tireSpecs
                TechSpecRow(biText("Ön Lastik Ebadı", "Front Tire Size", languageMode), t.frontTire)
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Arka Lastik Ebadı", "Rear Tire Size", languageMode), t.rearTire)
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Jant Ölçüsü", "Wheel Rim Size", languageMode), t.rimSize)
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("Bijon Aralığı & Göbek", "Bolt Pattern & Bore", languageMode), "${t.boltPattern} • ${t.centerBore}".trim(' ', '•'))
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(
                    biText("Yüksüz Basınç (Ön/Arka)", "Unloaded Pressure (F/R)", languageMode),
                    "${t.pressureUnloadedFront} / ${t.pressureUnloadedRear}",
                    DiagnosticCyan,
                )
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(
                    biText("Yüklü Basınç (Ön/Arka)", "Loaded Pressure (F/R)", languageMode),
                    "${t.pressureLoadedFront} / ${t.pressureLoadedRear}",
                    WorkshopOrangeGlow,
                )
            }
        }
    }
}

@Composable
private fun VehicleFluidsSection(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
) {
    val f = vehicle.fluidSpecs
    Card(
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, SteelBorder),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = WorkshopOrange)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = biText("Motor Yağı, Antifriz ve Sıvılar", "Engine Oil, Coolant & Fluids", languageMode),
                    style = MaterialTheme.typography.titleMedium,
                    color = TitaniumWhite,
                )
            }
            Spacer(Modifier.height(10.dp))
            TechSpecRow(biText("Yağ Viskozitesi", "Oil Viscosity", languageMode), f.oilViscosity, WorkshopOrangeGlow)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("OEM Onay Kodu", "OEM Approval Code", languageMode), f.oilApproval, DiagnosticCyan)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Yağ Kapasitesi (Filtreli)", "Oil Capacity (With Filter)", languageMode), f.oilCapacityWithFilter)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Yağ Kapasitesi (Filtresiz)", "Oil Capacity (No Filter)", languageMode), f.oilCapacityWithoutFilter)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Antifriz Tipi & Rengi", "Coolant Type & Color", languageMode), f.coolantType, EmeraldVerified)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Soğutma Kapasitesi", "Cooling System Capacity", languageMode), f.coolantCapacity)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Şanzıman Yağı", "Transmission Fluid", languageMode), f.transmissionFluid)
            HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
            TechSpecRow(biText("Fren Hidroliği", "Brake Fluid", languageMode), f.brakeFluid)
            if (f.adBlueCapacity.isNotBlank()) {
                HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                TechSpecRow(biText("AdBlue Kapasitesi", "AdBlue / DEF Capacity", languageMode), f.adBlueCapacity)
            }
        }
    }
}

@Composable
private fun VehicleMaintenanceSection(
    vehicle: VehicleTechnicalData,
    languageMode: LanguageMode,
    mileageInput: String,
    onMileageChange: (String) -> Unit,
    onCopyCode: (String) -> Unit,
) {
    val currentKm = mileageInput.toIntOrNull() ?: 0
    val intervals = vehicle.maintenanceList.sortedBy { it.intervalKm }
    val nextDue = intervals.firstOrNull { it.intervalKm > currentKm } ?: intervals.lastOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KM Calculator Card
        Card(
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, WorkshopOrange.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = WorkshopOrange)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = biText("Periyodik Bakım & KM Hesaplayıcı", "Periodic Maintenance Calculator", languageMode),
                        style = MaterialTheme.typography.titleMedium,
                        color = TitaniumWhite,
                    )
                }

                OutlinedTextField(
                    value = mileageInput,
                    onValueChange = onMileageChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maintenance_km_input"),
                    singleLine = true,
                    label = { Text(AppStrings.enterCurrentKm(languageMode)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text("KM", color = WorkshopOrange) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorkshopOrange,
                        unfocusedBorderColor = SteelBorder,
                        focusedTextColor = TitaniumWhite,
                        unfocusedTextColor = TitaniumWhite,
                    ),
                    shape = RoundedCornerShape(12.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15000, 30000, 60000, 90000, 120000).forEach { km ->
                        FilterChip(
                            selected = currentKm == km,
                            onClick = { onMileageChange(km.toString()) },
                            label = { Text("${km / 1000}k km") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WorkshopOrange.copy(alpha = 0.2f),
                                selectedLabelColor = WorkshopOrangeGlow,
                            ),
                        )
                    }
                }

                if (nextDue != null) {
                    val remaining = (nextDue.intervalKm - currentKm).coerceAtLeast(0)
                    Surface(
                        color = GraphiteCard,
                        border = BorderStroke(1.dp, if (nextDue.isHeavy) ProAmber else DiagnosticCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = biText("Yaklaşan Bakım", "Next Due Service", languageMode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (nextDue.isHeavy) ProAmber else DiagnosticCyan,
                                )
                                Text(
                                    text = "${nextDue.intervalKm} KM • ${biText(nextDue.titleTr, nextDue.titleEn, languageMode)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TitaniumWhite,
                                )
                            }
                            Text(
                                text = "+$remaining km",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = WorkshopOrangeGlow,
                            )
                        }
                    }
                }
            }
        }

        // Intervals List
        intervals.forEach { item ->
            val isNext = nextDue?.intervalKm == item.intervalKm
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                border = BorderStroke(
                    width = if (isNext) 1.5.dp else 1.dp,
                    color = when {
                        isNext -> WorkshopOrange
                        item.isHeavy -> ProAmber.copy(alpha = 0.6f)
                        else -> SteelBorder
                    },
                ),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.intervalKm} KM — ${biText(item.titleTr, item.titleEn, languageMode)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TitaniumWhite,
                            )
                            if (item.isHeavy) {
                                Text(
                                    text = biText("Ağır Bakım Paketi", "Heavy Maintenance Package", languageMode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProAmber,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = DiagnosticCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = item.laborHours,
                                style = MaterialTheme.typography.labelMedium,
                                color = DiagnosticCyan,
                            )
                        }
                    }

                    item.parts.forEach { partLine ->
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyCode(partLine) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = null,
                                        tint = WorkshopOrange,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = partLine,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = TitaniumWhite,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = SilverSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
