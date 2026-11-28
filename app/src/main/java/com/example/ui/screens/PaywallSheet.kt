package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.billing.CommercialPlan
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.localization.biText
import com.example.model.SubscriptionStatus
import com.example.model.UserLicenseProfile
import com.example.ui.theme.DiagnosticCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ProAmber
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TitaniumWhite
import com.example.ui.theme.WorkshopOrange
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallSheet(
    languageMode: LanguageMode,
    profile: UserLicenseProfile?,
    plans: List<CommercialPlan>,
    isBusy: Boolean,
    statusMessage: String?,
    onSelectPlan: (CommercialPlan) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val expiryText = profile?.licenseExpiryDate?.toDate()?.let { dateFormat.format(it) } ?: "—"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        contentColor = TitaniumWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = ProAmber,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = AppStrings.paywallTitle(languageMode),
                        style = MaterialTheme.typography.titleLarge,
                        color = TitaniumWhite,
                    )
                    Text(
                        text = biText(
                            "Google Play Billing / Stripe / Iyzico hazır modüler lisans",
                            "Modular license ready for Play Billing / Stripe / Iyzico",
                            languageMode,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverSecondary,
                    )
                }
            }

            // Current account & license metadata
            Surface(
                color = GraphiteCard,
                border = BorderStroke(1.dp, SteelBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = biText("Lisans Durumu", "Subscription Status", languageMode),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverSecondary,
                        )
                        val statusLabel = when (profile?.subscriptionStatus) {
                            SubscriptionStatus.ACTIVE_PRO -> "active_pro"
                            SubscriptionStatus.EXPIRED -> "expired"
                            else -> "trial"
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (profile?.subscriptionStatus == SubscriptionStatus.ACTIVE_PRO) ProAmber else DiagnosticCyan,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = biText("Bitiş Tarihi", "License Expiry Date", languageMode),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverSecondary,
                        )
                        Text(
                            text = "$expiryText (${profile?.remainingDays() ?: 0}g)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TitaniumWhite,
                        )
                    }
                    if (profile?.isEmailVerified == true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = EmeraldVerified,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = biText("E-posta Onaylandı: ${profile.email}", "Email Verified: ${profile.email}", languageMode),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldVerified,
                            )
                        }
                    }
                }
            }

            // Pro Benefits
            val benefits = listOf(
                biText("Sınırsız Şasi (VIN) & Canlı Web Araması", "Unlimited VIN Decode & Live Web Search", languageMode),
                biText("Etkileşimli İç/Dış İskelet & OEM Kodları", "Interactive Body/Cabin Skeleton & OEM Codes", languageMode),
                biText("Çoklu Cihaz Bulut Önbellek Senkronizasyonu", "Multi-Device Cloud Cache Synchronization", languageMode),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                benefits.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldVerified,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TitaniumWhite,
                        )
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldVerified),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = TitaniumWhite,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Plans
            plans.forEach { plan ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    border = BorderStroke(1.dp, if (plan.durationDays >= 365) ProAmber else SteelBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = biText(plan.titleTr, plan.titleEn, languageMode),
                                style = MaterialTheme.typography.titleMedium,
                                color = TitaniumWhite,
                            )
                            Text(
                                text = "${plan.priceDisplay} • ${biText(plan.badgeTr, plan.badgeEn, languageMode)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ProAmber,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onSelectPlan(plan) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorkshopOrange,
                                contentColor = ObsidianBg,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("plan_buy_${plan.id}"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ObsidianBg,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = biText("Aktif Et", "Activate", languageMode),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
