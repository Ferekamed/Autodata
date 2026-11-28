package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.remote.ChassisFormatType
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.localization.biText
import com.example.model.OemPartLookupResult
import com.example.model.SubscriptionStatus
import com.example.model.UserLicenseProfile
import com.example.model.VehicleTechnicalData
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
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
import com.example.viewmodel.UiState

@Composable
fun HomeScreen(
    languageMode: LanguageMode,
    profile: UserLicenseProfile?,
    vinInput: String,
    vinPreview: com.example.data.remote.OpenVinDecodePreview,
    selectedCycleYear: Int?,
    oemInput: String,
    vehicleState: UiState<VehicleTechnicalData>,
    oemState: UiState<OemPartLookupResult>,
    recentVehicles: List<VehicleTechnicalData>,
    recentOemParts: List<OemPartLookupResult>,
    onVinInputChange: (String) -> Unit,
    onSelectCycleYear: (Int?) -> Unit,
    onOemInputChange: (String) -> Unit,
    onSubmitVin: () -> Unit,
    onSubmitOem: () -> Unit,
    onSelectRecentVehicle: (VehicleTechnicalData) -> Unit,
    onSelectRecentOem: (OemPartLookupResult) -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVinLoading = vehicleState is UiState.Loading
    val isOemLoading = oemState is UiState.Loading
    val accessAllowed = profile?.isAccessActive() ?: true

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // License Expiry Warning Banner if Expired
            if (profile?.subscriptionStatus == SubscriptionStatus.EXPIRED || !accessAllowed) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                    border = BorderStroke(1.dp, CrimsonAlert),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = ProAmber,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = biText(
                                    "Ticari lisans süresi doldu. Devam etmek için Pro'ya yükseltin.",
                                    "Commercial license expired. Upgrade to Pro to continue.",
                                    languageMode,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumWhite,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onOpenPaywall,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProAmber,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("PRO", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 1) VIN Search Card
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.5.dp, WorkshopOrange.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = WorkshopOrange,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.vinSearchTitle(languageMode),
                                style = MaterialTheme.typography.titleMedium,
                                color = TitaniumWhite,
                            )
                        }
                        val badgeText = when (vinPreview.formatType) {
                            ChassisFormatType.ISO_3779_17 -> "ISO-17 • 17/17"
                            ChassisFormatType.PRE_ISO_CLASSIC -> biText(
                                "KLASİK ${vinInput.length}/6–16",
                                "CLASSIC ${vinInput.length}/6–16",
                                languageMode,
                            )
                            ChassisFormatType.INCOMPLETE -> "${vinInput.length}/6–17"
                        }
                        val badgeColor = when (vinPreview.formatType) {
                            ChassisFormatType.ISO_3779_17 -> EmeraldVerified
                            ChassisFormatType.PRE_ISO_CLASSIC -> DiagnosticCyan
                            ChassisFormatType.INCOMPLETE -> SilverSecondary
                        }
                        val badgeBg = when (vinPreview.formatType) {
                            ChassisFormatType.ISO_3779_17 -> EmeraldVerified.copy(alpha = 0.2f)
                            ChassisFormatType.PRE_ISO_CLASSIC -> DiagnosticCyan.copy(alpha = 0.2f)
                            ChassisFormatType.INCOMPLETE -> GraphiteCard
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = vinInput,
                        onValueChange = onVinInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vin_search_input"),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.1.spOrDefault(),
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = WorkshopOrange,
                            )
                        },
                        placeholder = {
                            Text(
                                text = AppStrings.vinPlaceholder(languageMode),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverSecondary,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { if (accessAllowed) onSubmitVin() else onOpenPaywall() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = WorkshopOrange,
                            unfocusedBorderColor = SteelBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                            focusedTextColor = TitaniumWhite,
                            unfocusedTextColor = TitaniumWhite,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )

                    // Live Open-Source ISO 3779 / Pre-ISO Classic Chassis Preview (1980 - Present & Future)
                    if (vinPreview.detectedMake != null || vinPreview.wmi.length >= 3) {
                        Surface(
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, DiagnosticCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_vin_iso_preview"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val formatLabel = if (vinPreview.formatType == ChassisFormatType.PRE_ISO_CLASSIC) {
                                        biText(
                                            "Klasik Şasi (1980–1996 • Pre-ISO)",
                                            "Classic Chassis (1980–1996 • Pre-ISO)",
                                            languageMode,
                                        )
                                    } else {
                                        "ISO 3779 • WMI: ${vinPreview.wmi}"
                                    }
                                    Text(
                                        text = formatLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DiagnosticCyan,
                                    )
                                    val originText = biText(
                                        vinPreview.originCountryTr ?: "Bilinmeyen Menşei",
                                        vinPreview.originCountryEn ?: "Unknown Origin",
                                        languageMode,
                                    )
                                    Text(
                                        text = originText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverSecondary,
                                    )
                                }

                                val makeSummary = vinPreview.detectedMake ?: biText(
                                    "Üretici canlı kaynaklardan çözümlenecek",
                                    "Manufacturer will be decoded live",
                                    languageMode,
                                )
                                Text(
                                    text = if (vinPreview.marketNote.isNotBlank()) {
                                        "$makeSummary (${vinPreview.marketNote})"
                                    } else {
                                        makeSummary
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TitaniumWhite,
                                )

                                if (vinPreview.eraModelsByYearHint.isNotBlank() &&
                                    vinPreview.eraModelsByYearHint != vinPreview.marketNote
                                ) {
                                    Text(
                                        text = biText(
                                            "Yıl Modelleri: ${vinPreview.eraModelsByYearHint}",
                                            "Year Models: ${vinPreview.eraModelsByYearHint}",
                                            languageMode,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldVerified,
                                    )
                                }

                                if (vinPreview.primaryYear != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = biText("Model Yılı (10. Hane):", "Model Year (Pos 10):", languageMode),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilverSecondary,
                                        )
                                        val activeYear = selectedCycleYear ?: vinPreview.primaryYear
                                        val years = listOfNotNull(vinPreview.primaryYear, vinPreview.alternateYear).distinct()
                                        years.forEach { yr ->
                                            val isSelected = activeYear == yr
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSelected) WorkshopOrange else GraphiteCard,
                                                border = BorderStroke(1.dp, if (isSelected) WorkshopOrange else SteelBorder),
                                                modifier = Modifier
                                                    .clickable { onSelectCycleYear(yr) }
                                                    .testTag("vin_cycle_year_$yr"),
                                            ) {
                                                Text(
                                                    text = yr.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) ObsidianBg else TitaniumWhite,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                } else if (vinPreview.formatType == ChassisFormatType.PRE_ISO_CLASSIC) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = biText("Klasik Yıl:", "Classic Year:", languageMode),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilverSecondary,
                                        )
                                        val autoSelected = selectedCycleYear == null
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (autoSelected) DiagnosticCyan else GraphiteCard,
                                            border = BorderStroke(1.dp, if (autoSelected) DiagnosticCyan else SteelBorder),
                                            modifier = Modifier
                                                .clickable { onSelectCycleYear(null) }
                                                .testTag("vin_cycle_year_auto"),
                                        ) {
                                            Text(
                                                text = biText("Oto", "Auto", languageMode),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (autoSelected) ObsidianBg else TitaniumWhite,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        listOf(1982, 1986, 1990, 1993, 1995).forEach { yr ->
                                            val isSelected = selectedCycleYear == yr
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSelected) WorkshopOrange else GraphiteCard,
                                                border = BorderStroke(1.dp, if (isSelected) WorkshopOrange else SteelBorder),
                                                modifier = Modifier
                                                    .clickable { onSelectCycleYear(yr) }
                                                    .testTag("vin_cycle_year_$yr"),
                                            ) {
                                                Text(
                                                    text = yr.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) ObsidianBg else TitaniumWhite,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (vehicleState is UiState.Error) {
                        Surface(
                            color = CrimsonContainer,
                            border = BorderStroke(1.dp, CrimsonAlert),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = vehicleState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumWhite,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = { if (accessAllowed) onSubmitVin() else onOpenPaywall() },
                        enabled = !isVinLoading && vinInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("vin_search_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopOrange,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (isVinLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianBg,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = biText("Araç Verisi Taranıyor...", "Fetching Vehicle Data...", languageMode),
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.searchAction(languageMode),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 2) Reverse OEM Part Code Search Card
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.5.dp, DiagnosticCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = DiagnosticCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = AppStrings.oemSearchTitle(languageMode),
                            style = MaterialTheme.typography.titleMedium,
                            color = TitaniumWhite,
                        )
                    }

                    OutlinedTextField(
                        value = oemInput,
                        onValueChange = onOemInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oem_search_input"),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = DiagnosticCyan,
                            )
                        },
                        placeholder = {
                            Text(
                                text = AppStrings.oemPlaceholder(languageMode),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverSecondary,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { if (accessAllowed) onSubmitOem() else onOpenPaywall() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DiagnosticCyan,
                            unfocusedBorderColor = SteelBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                            focusedTextColor = TitaniumWhite,
                            unfocusedTextColor = TitaniumWhite,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )

                    if (oemState is UiState.Error) {
                        Surface(
                            color = CrimsonContainer,
                            border = BorderStroke(1.dp, CrimsonAlert),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = oemState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumWhite,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { if (accessAllowed) onSubmitOem() else onOpenPaywall() },
                        enabled = !isOemLoading && oemInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("oem_search_button"),
                        border = BorderStroke(1.5.dp, DiagnosticCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DiagnosticCyan),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (isOemLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = DiagnosticCyan,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = biText("OEM Parça Taranıyor...", "Fetching OEM Part...", languageMode),
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.searchAction(languageMode),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Cache-First Architecture Info Pill
            Surface(
                color = GraphiteCard,
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Cached,
                        contentDescription = null,
                        tint = EmeraldVerified,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = AppStrings.cacheFirstHint(languageMode),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverSecondary,
                    )
                }
            }

            // Show ONLY user's previously queried & cached VINs / OEMs (no cluttered dummy catalog)
            if (recentVehicles.isNotEmpty() || recentOemParts.isNotEmpty()) {
                Text(
                    text = AppStrings.recentQueries(languageMode),
                    style = MaterialTheme.typography.titleSmall,
                    color = TitaniumWhite,
                )
            }

            if (recentVehicles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    recentVehicles.forEach { v ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                            border = BorderStroke(1.dp, SteelBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(210.dp)
                                .clickable { onSelectRecentVehicle(v) }
                                .testTag("recent_vehicle_${v.vin}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${v.make} ${v.model}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TitaniumWhite,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${v.year} • ${v.engineCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WorkshopOrange,
                                    maxLines = 1,
                                )
                                Text(
                                    text = v.vin,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverSecondary,
                                )
                            }
                        }
                    }
                }
            }

            if (recentOemParts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    recentOemParts.forEach { oem ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GraphiteCard,
                            border = BorderStroke(1.dp, DiagnosticCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { onSelectRecentOem(oem) }
                                .testTag("recent_oem_${oem.oemCode}"),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = oem.oemCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DiagnosticCyan,
                                )
                                Text(
                                    text = biText(oem.partNameTr, oem.partNameEn, languageMode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TitaniumWhite,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Number.spOrDefault() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
