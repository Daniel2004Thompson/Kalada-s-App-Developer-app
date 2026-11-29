package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FrameworkType
import com.example.data.model.GitHubConnection
import com.example.data.model.ProjectSummary
import com.example.ui.ProjectsUiState
import com.example.ui.components.BuildStatusPill
import com.example.ui.components.FrameworkBadge
import com.example.ui.components.FrameworkMonogram
import com.example.ui.components.RepoVisibilityChip
import com.example.ui.components.StageBadge
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.EmeraldForge

@Composable
fun ProjectsListScreen(
    uiState: ProjectsUiState,
    githubConnection: GitHubConnection,
    creditsBalance: Int,
    onRefresh: () -> Unit,
    onFilterChange: (FrameworkType?, String?) -> Unit,
    onOpenProject: (String) -> Unit,
    onCreateNewProject: () -> Unit,
    onConnectGitHub: () -> Unit,
    onOpenCredits: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = uiState.projects.filter { project ->
        val matchesFramework = uiState.selectedFrameworkFilter == null ||
            project.framework == uiState.selectedFrameworkFilter
        val q = uiState.searchQuery.trim()
        val matchesQuery = q.isBlank() ||
            project.appName.contains(q, ignoreCase = true) ||
            project.summary.contains(q, ignoreCase = true) ||
            project.packageId.contains(q, ignoreCase = true)
        matchesFramework && matchesQuery
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 740.dp)
                .fillMaxSize()
        ) {
            // Top Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    com.example.ui.components.KaladaLogoMark(size = 44.dp)
                    Column {
                        Text(
                            text = "KALADA STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = com.example.ui.theme.ElectricBlueBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "My Projects",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onOpenCredits,
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("credits_pill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Credits",
                                tint = EmeraldForge,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$creditsBalance cr",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_projects_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh projects")
                    }
                }
            }

            // Compact Studio Status Bar
            StudioCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                cornerRadius = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = if (githubConnection.connected) EmeraldForge else AmberBuild,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (githubConnection.connected) {
                                "GitHub @${githubConnection.username ?: "connected"}"
                            } else {
                                "GitHub disconnected"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (githubConnection.connected) EmeraldForge else AmberBuild
                        )
                    }
                    Text(
                        text = "${uiState.projects.size} apps · ${uiState.projects.count { it.hasReleaseApk }} release APKs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Connect GitHub nudge if disconnected
            if (!githubConnection.connected) {
                Surface(
                    onClick = onConnectGitHub,
                    shape = RoundedCornerShape(14.dp),
                    color = AmberBuild.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = AmberBuild)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Connect GitHub to push & build APKs",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberBuild
                            )
                            Text(
                                text = "Tap to authorize repos & Actions via Chrome Custom Tab.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Search + Framework Filter Chips
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { onFilterChange(uiState.selectedFrameworkFilter, it) },
                placeholder = { Text("Search apps by name or package...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onFilterChange(uiState.selectedFrameworkFilter, "") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("projects_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedFrameworkFilter == null,
                        onClick = { onFilterChange(null, null) },
                        label = { Text("All (${uiState.projects.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedFrameworkFilter == FrameworkType.KOTLIN,
                        onClick = { onFilterChange(FrameworkType.KOTLIN, null) },
                        label = { Text("Kotlin Compose") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedFrameworkFilter == FrameworkType.FLUTTER,
                        onClick = { onFilterChange(FrameworkType.FLUTTER, null) },
                        label = { Text("Flutter") }
                    )
                }
            }

            if (uiState.isLoading && uiState.projects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (filtered.isEmpty()) {
                EmptyProjectsState(
                    onCreateNewProject = onCreateNewProject,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { project ->
                        ProjectSummaryCard(
                            project = project,
                            onClick = { onOpenProject(project.id) }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onCreateNewProject,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("New App") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_new_project")
        )
    }
}

@Composable
private fun ProjectSummaryCard(
    project: ProjectSummary,
    onClick: () -> Unit
) {
    StudioCard(
        onClick = onClick,
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrameworkMonogram(framework = project.framework)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.appName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = project.packageId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BuildStatusPill(status = project.latestBuildStatus)
            }

            Text(
                text = project.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!project.isPrivateRepo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberBuild.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Public repo warning",
                        tint = AmberBuild,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Public GitHub repo · Do not store secrets in code",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberBuild
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrameworkBadge(framework = project.framework)
                RepoVisibilityChip(isPrivate = project.isPrivateRepo)
                StageBadge(stage = project.stage)
                Spacer(Modifier.weight(1f))
                if (project.hasReleaseApk) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = "Release APK ready",
                        tint = EmeraldForge,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = project.updatedAtLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyProjectsState(
    onCreateNewProject: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_projects_art),
            contentDescription = "Empty projects workspace",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(220.dp, 160.dp)
                .clip(RoundedCornerShape(18.dp))
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "No apps built yet",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Describe your app idea in plain English and Kalada will generate Kotlin or Flutter code, push to GitHub, and build an APK.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onCreateNewProject) {
            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Build Your First App")
        }
    }
}
