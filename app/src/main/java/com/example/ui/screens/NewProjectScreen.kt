package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FrameworkType
import com.example.data.model.StarterTemplate
import com.example.ui.NewProjectUiState
import com.example.ui.components.FrameworkMonogram
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge

@Composable
fun NewProjectScreen(
    uiState: NewProjectUiState,
    creditsBalance: Int,
    onUpdate: (
        appName: String?,
        description: String?,
        framework: FrameworkType?,
        starterTemplate: StarterTemplate?,
        isPrivateRepo: Boolean?
    ) -> Unit,
    onGenerateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1080p HD Hero Showcase Banner
            com.example.ui.components.HeroShowcaseBanner(
                badgeText = "AI APP GENERATOR",
                titleTop = "Describe Your Idea",
                titleHighlight = "Build a Real APK",
                subtitle = "Generates Kotlin or Flutter, pushes to GitHub, and builds with Actions."
            )

            // App Identity & Prompt Card
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StudioSectionHeader(
                        title = "1. App Brief",
                        subtitle = "Pick a starter template or describe your custom app"
                    )

                    OutlinedTextField(
                        value = uiState.appName,
                        onValueChange = { onUpdate(it, null, null, null, null) },
                        label = { Text("App Name") },
                        placeholder = { Text("e.g. Pocket Ledger, Neighborhood Market") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_project_name_input")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(StarterTemplate.entries) { template ->
                            val icon = when (template) {
                                StarterTemplate.NONE -> Icons.Filled.AutoAwesome
                                StarterTemplate.STORE -> Icons.Filled.ShoppingBag
                                StarterTemplate.CHAT -> Icons.Filled.ChatBubbleOutline
                                StarterTemplate.BILL_PAYMENT -> Icons.Filled.ReceiptLong
                                StarterTemplate.NOTES -> Icons.Filled.NoteAlt
                            }
                            FilterChip(
                                selected = uiState.starterTemplate == template,
                                onClick = { onUpdate(null, null, null, template, null) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(template.title) },
                                modifier = Modifier.testTag("template_chip_${template.apiValue}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = { onUpdate(null, it, null, null, null) },
                        label = { Text("Describe your app in plain language") },
                        placeholder = {
                            Text("Describe screens, core actions, and user flow. Avoid pasting secrets or API keys.")
                        },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_project_description_input")
                    )
                }
            }

            // Framework Picker
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(
                    title = "2. Target Stack",
                    subtitle = "Built on pinned server templates with GitHub Actions CI"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrameworkType.entries.forEach { fw ->
                        val selected = uiState.framework == fw
                        val accent = if (fw == FrameworkType.KOTLIN) EmeraldForge else CyanPulse
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onUpdate(null, null, fw, null, null) }
                                .testTag("framework_option_${fw.apiValue}"),
                            color = if (selected) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FrameworkMonogram(framework = fw)
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = fw.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = fw.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = fw.templateName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Repo Privacy & Security Rule
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        (if (uiState.isPrivateRepo) EmeraldForge else AmberBuild).copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPrivateRepo) Icons.Filled.Lock else Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = if (uiState.isPrivateRepo) EmeraldForge else AmberBuild,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (uiState.isPrivateRepo) "Private GitHub Repo" else "Public GitHub Repo",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (uiState.isPrivateRepo) {
                                        "Recommended · Only you can see generated code"
                                    } else {
                                        "Anyone on GitHub can view generated code"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = uiState.isPrivateRepo,
                            onCheckedChange = { onUpdate(null, null, null, null, it) },
                            modifier = Modifier.testTag("repo_private_switch")
                        )
                    }

                    if (!uiState.isPrivateRepo) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberBuild.copy(alpha = 0.14f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = AmberBuild,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.public_repo_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberBuild
                            )
                        }
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Generate Action Bar
            com.example.ui.components.GradientPrimaryButton(
                text = "Generate & Build App · 10 credits ($creditsBalance left)",
                onClick = onGenerateClick,
                enabled = !uiState.isSubmitting,
                isLoading = uiState.isSubmitting,
                trailingArrow = true,
                leadingIcon = {
                    Icon(
                        Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_app_button")
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
