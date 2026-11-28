package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.localization.biText
import com.example.model.OemPartLookupResult
import com.example.ui.theme.DiagnosticCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TitaniumWhite
import com.example.ui.theme.WorkshopOrange
import com.example.ui.theme.WorkshopOrangeGlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OemLookupResultScreen(
    result: OemPartLookupResult,
    languageMode: LanguageMode,
    onBack: () -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("oem_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TitaniumWhite,
                        )
                    }
                    Column {
                        Text(
                            text = result.oemCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = DiagnosticCyan,
                        )
                        Text(
                            text = result.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverSecondary,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GraphiteCard,
                    border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = result.cacheSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldVerified,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Part Summary Card
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.5.dp, DiagnosticCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = WorkshopOrange)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = biText(result.partNameTr, result.partNameEn, languageMode),
                            style = MaterialTheme.typography.titleLarge,
                            color = TitaniumWhite,
                        )
                    }
                    if (result.descriptionTr.isNotBlank() || result.descriptionEn.isNotBlank()) {
                        Text(
                            text = biText(result.descriptionTr, result.descriptionEn, languageMode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverSecondary,
                        )
                    }

                    Button(
                        onClick = { onCopyCode(result.oemCode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("oem_result_copy_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorkshopOrange,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = AppStrings.copyCode(languageMode),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Cross References
            if (result.crossReferences.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    border = BorderStroke(1.dp, SteelBorder),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = AppStrings.crossReferencesTitle(languageMode),
                            style = MaterialTheme.typography.titleMedium,
                            color = TitaniumWhite,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            result.crossReferences.forEach { ref ->
                                Surface(
                                    color = ObsidianBg,
                                    border = BorderStroke(1.dp, SteelBorder),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = ref,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WorkshopOrangeGlow,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compatible Vehicles (Turkey Market)
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = DiagnosticCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = AppStrings.compatibleVehiclesTitle(languageMode),
                            style = MaterialTheme.typography.titleMedium,
                            color = TitaniumWhite,
                        )
                    }
                    result.compatibleVehicles.forEachIndexed { index, cv ->
                        if (index > 0) HorizontalDivider(color = SteelBorder.copy(alpha = 0.5f))
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${cv.make} ${cv.model}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TitaniumWhite,
                            )
                            Text(
                                text = "${cv.years} • ${cv.engine}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DiagnosticCyan,
                            )
                        }
                    }
                }
            }
        }
    }
}
