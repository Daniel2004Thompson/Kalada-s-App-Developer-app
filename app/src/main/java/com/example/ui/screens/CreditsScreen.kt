package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserPlan
import com.example.ui.CreditsUiState
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge

@Composable
fun CreditsScreen(
    uiState: CreditsUiState,
    onSwitchPlan: (UserPlan) -> Unit,
    modifier: Modifier = Modifier
) {
    val overview = uiState.overview

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (uiState.isLoading && overview == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        if (overview == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.errorMessage ?: "Sign in to view your credit balance and ledger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "BILLING & QUOTA",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldForge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Credits & Usage",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Balance Card
            item {
                StudioCard(
                    cornerRadius = 22.dp,
                    borderColor = EmeraldForge.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Available Credits",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${overview.balance} credits",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = EmeraldForge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        (if (overview.plan == UserPlan.PRO) AmberBuild else CyanPulse).copy(alpha = 0.14f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (overview.plan == UserPlan.PRO) AmberBuild else CyanPulse,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = overview.plan.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (overview.plan == UserPlan.PRO) AmberBuild else CyanPulse
                                )
                            }
                        }

                        if (overview.plan == UserPlan.PRO) {
                            val ratio = if (overview.emulatorMinutesLimitToday > 0) {
                                overview.emulatorMinutesUsedToday.toFloat() / overview.emulatorMinutesLimitToday
                            } else 0f
                            Text(
                                text = "Emulator streaming used today: ${overview.emulatorMinutesUsedToday} / ${overview.emulatorMinutesLimitToday} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = CyanPulse
                            )
                        }

                        if (overview.plan == UserPlan.FREE) {
                            Button(
                                onClick = { onSwitchPlan(UserPlan.PRO) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("upgrade_pro_plan_button")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Upgrade to Pro Builder")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onSwitchPlan(UserPlan.FREE) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Switch to Free Starter")
                            }
                        }
                    }
                }
            }

            // Pricing Guide
            item {
                StudioCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioSectionHeader(title = "Credit Cost Breakdown")
                        Spacer(Modifier.height(2.dp))
                        CostLine("New App Generation + Initial Build", "10 credits")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        CostLine("AI Chat Edit + Commit", "4 credits")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        CostLine("Debug & Screenshot / Web Preview Run", "3 credits")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        CostLine("Release APK Build (after preview)", "6 credits")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        CostLine("Code Preview & ZIP Export", "Free (0 credits)")
                    }
                }
            }

            item {
                StudioSectionHeader(title = "Credit Ledger")
            }

            items(overview.ledger, key = { it.id }) { entry ->
                val isPositive = entry.deltaCredits > 0
                val deltaColor = if (isPositive) EmeraldForge else CoralError

                StudioCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(deltaColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Filled.Add else Icons.Filled.Remove,
                                contentDescription = null,
                                tint = deltaColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${entry.subtitle} · ${entry.timestampLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isPositive) "+${entry.deltaCredits}" else "${entry.deltaCredits}",
                            style = MaterialTheme.typography.titleMedium,
                            color = deltaColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CostLine(label: String, cost: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = cost,
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldForge
        )
    }
}
