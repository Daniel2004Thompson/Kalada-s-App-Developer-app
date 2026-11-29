package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BuildRun
import com.example.data.model.BuildStatus
import com.example.data.model.BuildType
import com.example.data.model.ChatEditMessage
import com.example.data.model.ProjectDetail
import com.example.data.model.UserPlan
import com.example.ui.ProjectDetailUiState
import com.example.ui.components.BuildStatusPill
import com.example.ui.components.FrameworkBadge
import com.example.ui.components.RepoVisibilityChip
import com.example.ui.components.StudioCard
import com.example.ui.components.TerminalLogBox
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: String,
    uiState: ProjectDetailUiState,
    userPlan: UserPlan,
    onLoadProject: (String) -> Unit,
    onStopPolling: () -> Unit,
    onBack: () -> Unit,
    onToggleDeveloperMode: (Boolean) -> Unit,
    onSelectFile: (String) -> Unit,
    onSendChatEdit: (String, String) -> Unit,
    onTriggerBuild: (String, BuildType) -> Unit,
    onExportZip: (String) -> Unit,
    onOpenRepo: (String) -> Unit,
    onDownloadApk: (BuildRun, String) -> Unit,
    onCodeCopied: () -> Unit,
    onUnlockProPreview: () -> Unit
) {
    LaunchedEffect(projectId) {
        onLoadProject(projectId)
    }
    DisposableEffect(projectId) {
        onDispose { onStopPolling() }
    }

    var activeSectionTab by remember { mutableIntStateOf(0) }
    var showReleaseConfirmDialog by remember { mutableStateOf(false) }

    val project = uiState.project

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = project?.appName ?: "Project Workspace",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (project != null) {
                            Text(
                                text = "v${project.version} · ${project.latestCommitSha} · ${project.packageId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("project_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (project != null) {
                        IconButton(
                            onClick = { onExportZip(project.id) },
                            enabled = !uiState.isExportingZip,
                            modifier = Modifier.testTag("export_zip_action")
                        ) {
                            Icon(Icons.Filled.FolderZip, contentDescription = "Export ZIP")
                        }
                        if (!project.repoUrl.isNullOrBlank()) {
                            IconButton(
                                onClick = { onOpenRepo(project.repoUrl) },
                                modifier = Modifier.testTag("open_repo_action")
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = "Open GitHub Repo")
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading && project == null) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (project == null) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(uiState.errorMessage ?: "Project unavailable")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Simple Mode vs Developer Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = !uiState.isDeveloperMode,
                            onClick = { onToggleDeveloperMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("mode_simple_button")
                        ) {
                            Text("Simple Mode")
                        }
                        SegmentedButton(
                            selected = uiState.isDeveloperMode,
                            onClick = { onToggleDeveloperMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("mode_developer_button")
                        ) {
                            Text("Developer Mode")
                        }
                    }
                }

                // Workspace Sections
                val sectionTitles = listOf("Overview", "Previews", "Edit Chat", "Builds & APK")
                PrimaryTabRow(selectedTabIndex = activeSectionTab) {
                    sectionTitles.forEachIndexed { idx, label ->
                        Tab(
                            selected = activeSectionTab == idx,
                            onClick = { activeSectionTab = idx },
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("workspace_tab_$idx")
                        )
                    }
                }

                when (activeSectionTab) {
                    0 -> OverviewSection(
                        project = project,
                        isDeveloperMode = uiState.isDeveloperMode,
                        selectedFilePath = uiState.selectedFilePath,
                        isExportingZip = uiState.isExportingZip,
                        onSelectFile = onSelectFile,
                        onCodeCopied = onCodeCopied,
                        onJumpToPreviews = { activeSectionTab = 1 },
                        onJumpToChat = { activeSectionTab = 2 },
                        onJumpToBuilds = { activeSectionTab = 3 },
                        onExportZip = { onExportZip(project.id) },
                        onOpenRepo = { project.repoUrl?.let(onOpenRepo) }
                    )
                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        PreviewsSection(
                            project = project,
                            selectedFilePath = uiState.selectedFilePath,
                            userPlan = userPlan,
                            onSelectFile = onSelectFile,
                            onCodeCopied = onCodeCopied,
                            onUnlockProPreview = onUnlockProPreview
                        )
                    }
                    2 -> EditByChatSection(
                        project = project,
                        isSendingEdit = uiState.isSendingEdit,
                        onSendEdit = { instruction -> onSendChatEdit(project.id, instruction) }
                    )
                    3 -> BuildsAndReleaseSection(
                        project = project,
                        isTriggeringBuild = uiState.isTriggeringBuild,
                        onTriggerDebugPreview = { onTriggerBuild(project.id, BuildType.DEBUG_PREVIEW) },
                        onRequestReleaseApk = { showReleaseConfirmDialog = true },
                        onDownloadApk = { run -> onDownloadApk(run, project.appName) },
                        onLogsCopied = onCodeCopied
                    )
                }
            }
        }
    }

    if (showReleaseConfirmDialog && project != null) {
        AlertDialog(
            onDismissRequest = { showReleaseConfirmDialog = false },
            icon = { Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = EmeraldForge) },
            title = { Text("Confirm Release APK Build") },
            text = {
                Text(
                    "Have you checked your app in Previews? Confirming will trigger the GitHub Actions release workflow (${if (project.framework.apiValue == "kotlin") "./gradlew assembleRelease" else "flutter build apk --release"}) and use 6 credits."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReleaseConfirmDialog = false
                        onTriggerBuild(project.id, BuildType.RELEASE_APK)
                    },
                    modifier = Modifier.testTag("confirm_release_apk_button")
                ) {
                    Text("Build Release APK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReleaseConfirmDialog = false }) {
                    Text("Back to Preview")
                }
            }
        )
    }
}

@Composable
private fun OverviewSection(
    project: ProjectDetail,
    isDeveloperMode: Boolean,
    selectedFilePath: String?,
    isExportingZip: Boolean,
    onSelectFile: (String) -> Unit,
    onCodeCopied: () -> Unit,
    onJumpToPreviews: () -> Unit,
    onJumpToChat: () -> Unit,
    onJumpToBuilds: () -> Unit,
    onExportZip: () -> Unit,
    onOpenRepo: () -> Unit
) {
    val latestBuild = project.builds.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(label = "VERSION", value = "v${project.version}", modifier = Modifier.weight(1f))
            MetricTile(label = "COMMIT", value = project.latestCommitSha, modifier = Modifier.weight(1f))
            MetricTile(label = "FILES", value = "${project.files.size}", modifier = Modifier.weight(1f))
            MetricTile(label = "BUILDS", value = "${project.builds.size}", modifier = Modifier.weight(1f))
        }

        // Summary Card
        StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrameworkBadge(framework = project.framework)
                    RepoVisibilityChip(isPrivate = project.isPrivateRepo)
                    Spacer(Modifier.weight(1f))
                    if (latestBuild != null) {
                        BuildStatusPill(status = latestBuild.status)
                    }
                }

                Text(
                    text = if (isDeveloperMode) "Developer Overview" else "Plain-Language Summary",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = project.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                project.plainLanguageHighlights.forEach { bullet ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldForge,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Quick Action Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onJumpToChat,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_edit_chat_button")
            ) {
                Text("Edit by Chat")
            }
            Button(
                onClick = onJumpToPreviews,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_previews_button")
            ) {
                Text("Preview App")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExportZip,
                enabled = !isExportingZip,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overview_export_zip_button")
            ) {
                Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isExportingZip) "Zipping..." else "Export ZIP")
            }
            OutlinedButton(
                onClick = onOpenRepo,
                enabled = !project.repoUrl.isNullOrBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overview_open_repo_button")
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Repo")
            }
        }

        if (!isDeveloperMode) {
            StudioCard(
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, tint = CyanPulse)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Source code hidden in Simple Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${project.files.size} generated files are synced to GitHub. Switch to Developer Mode anytime to inspect code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = onJumpToBuilds,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Builds & Download APK")
            }
        } else {
            Text(
                text = "Generated File Tree (${project.files.size} files)",
                style = MaterialTheme.typography.titleMedium
            )
            CodePreviewTab(
                project = project,
                selectedFilePath = selectedFilePath,
                onSelectFile = onSelectFile,
                onCodeCopied = onCodeCopied
            )
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    StudioCard(
        modifier = modifier,
        cornerRadius = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldForge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditByChatSection(
    project: ProjectDetail,
    isSendingEdit: Boolean,
    onSendEdit: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val suggestions = remember {
        listOf(
            "Add dark mode toggle in settings",
            "Add search bar filter at top",
            "Add pull-to-refresh feedback"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(project.chatHistory, key = { it.id }) { msg ->
                ChatMessageBubble(msg)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { suggestion ->
                SuggestionChip(
                    onClick = { draft = suggestion },
                    label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Describe a change in plain language...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_edit_input")
                )
                Button(
                    onClick = {
                        val text = draft
                        draft = ""
                        onSendEdit(text)
                    },
                    enabled = !isSendingEdit && draft.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("chat_edit_send_button")
                ) {
                    if (isSendingEdit) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send edit")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatEditMessage) {
    val isUser = msg.sender == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isUser) "You" else "Kalada AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) EmeraldForge else CyanPulse,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = msg.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (msg.affectedFiles.isNotEmpty()) {
                    Text(
                        text = "Modified: ${msg.affectedFiles.joinToString()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!msg.commitSha.isNullOrBlank()) {
                        Text(
                            text = "commit ${msg.commitSha}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldForge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildsAndReleaseSection(
    project: ProjectDetail,
    isTriggeringBuild: Boolean,
    onTriggerDebugPreview: () -> Unit,
    onRequestReleaseApk: () -> Unit,
    onDownloadApk: (BuildRun) -> Unit,
    onLogsCopied: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "GitHub Actions Cloud Builds",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Debug builds run first for screenshot, web, and emulator previews. Confirm below when you are ready to build the Release APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTriggerDebugPreview,
                        enabled = !isTriggeringBuild,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_debug_build_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Debug (3 cr)")
                    }
                    Button(
                        onClick = onRequestReleaseApk,
                        enabled = !isTriggeringBuild,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("build_release_apk_button")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Release (6 cr)")
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = EmeraldForge,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.apk_download_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        project.builds.forEach { build ->
            BuildRunCard(
                build = build,
                onDownloadApk = { onDownloadApk(build) },
                onLogsCopied = onLogsCopied
            )
        }
    }
}

@Composable
private fun BuildRunCard(
    build: BuildRun,
    onDownloadApk: () -> Unit,
    onLogsCopied: () -> Unit
) {
    var expandedLogs by remember { mutableStateOf(false) }

    StudioCard(
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("build_card_${build.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${build.buildType.label} · #${build.runId}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Commit ${build.commitSha} · Attempt ${build.attemptNumber}/${build.maxAttempts} · ${build.durationLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BuildStatusPill(status = build.status)
            }

            if (build.status == BuildStatus.SUCCEEDED && !build.apkUrl.isNullOrBlank()) {
                Button(
                    onClick = onDownloadApk,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_apk_button_${build.id}")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download APK (${build.apkSizeMb ?: "Ready"})")
                }
            }

            TextButton(
                onClick = { expandedLogs = !expandedLogs },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = if (expandedLogs) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (expandedLogs) "Hide Build Logs" else "View Build Logs")
            }

            if (expandedLogs) {
                TerminalLogBox(
                    title = "BUILD RUN #${build.runId}",
                    logs = build.logExcerpt,
                    onCopied = onLogsCopied
                )
            }
        }
    }
}
