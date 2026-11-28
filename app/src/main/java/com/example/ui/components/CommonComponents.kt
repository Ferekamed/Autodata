package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LanguageMode
import com.example.model.SubscriptionStatus
import com.example.model.UserLicenseProfile
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DiagnosticCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ProAmber
import com.example.ui.theme.SilverSecondary
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TitaniumWhite
import com.example.ui.theme.WorkshopOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoDataTopBar(
    languageMode: LanguageMode,
    profile: UserLicenseProfile?,
    onLanguageSelected: (LanguageMode) -> Unit,
    onLicenseClick: () -> Unit,
    onSignOutClick: () -> Unit,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SlateSurface,
            titleContentColor = TitaniumWhite,
        ),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(WorkshopOrange),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PrecisionManufacturing,
                        contentDescription = null,
                        tint = ObsidianBg,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "AUTO DATA PRO",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TitaniumWhite,
                    )
                    if (profile != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (profile.isEmailVerified) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = EmeraldVerified,
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = profile.email.ifBlank { profile.displayName },
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
        actions = {
            LanguageSwitchPill(
                currentMode = languageMode,
                onSelect = onLanguageSelected,
            )
            Spacer(Modifier.width(6.dp))
            LicenseStatusChip(
                profile = profile,
                onClick = onLicenseClick,
            )
            IconButton(
                onClick = onSignOutClick,
                modifier = Modifier.testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = SilverSecondary,
                )
            }
        },
    )
}

@Composable
fun LanguageSwitchPill(
    currentMode: LanguageMode,
    onSelect: (LanguageMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, SteelBorder),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LanguageMode.entries.forEach { mode ->
                val selected = mode == currentMode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) WorkshopOrange else Color.Transparent)
                        .clickable { onSelect(mode) }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .testTag("lang_switch_${mode.code}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) ObsidianBg else SilverSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun LicenseStatusChip(
    profile: UserLicenseProfile?,
    onClick: () -> Unit,
) {
    val status = profile?.subscriptionStatus ?: SubscriptionStatus.TRIAL
    val (bg, fg, label) = when (status) {
        SubscriptionStatus.ACTIVE_PRO -> Triple(
            ProAmber.copy(alpha = 0.2f),
            ProAmber,
            "PRO",
        )
        SubscriptionStatus.TRIAL -> Triple(
            DiagnosticCyan.copy(alpha = 0.16f),
            DiagnosticCyan,
            "TRIAL",
        )
        SubscriptionStatus.EXPIRED -> Triple(
            CrimsonAlert.copy(alpha = 0.2f),
            CrimsonAlert,
            "EXP",
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("license_status_chip"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = "Subscription",
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
        }
    }
}

@Composable
fun TechSpecRow(
    label: String,
    value: String,
    valueColor: Color = TitaniumWhite,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SilverSecondary,
            modifier = Modifier.weight(0.46f),
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.weight(0.54f),
        )
    }
}
