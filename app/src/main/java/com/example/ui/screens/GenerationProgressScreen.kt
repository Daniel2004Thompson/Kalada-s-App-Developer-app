package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GenerationStage
import com.example.data.model.ProjectDetail
import com.example.ui.components.FrameworkBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.TerminalLogBox
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge

private data class PipelineStep(
    val title: String,
    val subtitle: String,
    val stepIndex: Int
)

private val PIPELINE_STEPS = listOf(
    PipelineStep("Generating", "Gemini JSON structured output from prompt", 1),
    PipelineStep("Validating", "Schema check, path allowlist & secret scan", 2),
    PipelineStep("Pushing to GitHub", "Single Git Data API commit to main", 3),
    PipelineStep("Building", "GitHub Actions debug APK + previews (max 3 auto-fixes)", 4),
    PipelineStep("Done", "Artifacts uploaded and ready for preview", 5)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerationProgressScreen(
    projectId: String,
    project: ProjectDetail?,
    onStartPolling: (String) -> Unit,
    onStopPolling: () -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onBackToProjects: () -> Unit
) {
    LaunchedEffect(projectId) {
        onStartPolling(projectId)
    }
    DisposableEffect(projectId) {
        onDispose { onStopPolling() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project?.appName ?: "Generating App") },
                navigationIcon = {
                    IconButton(onClick = onBackToProjects) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (project == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Box
            }

            val progressFraction = when (project.stage) {
                GenerationStage.QUEUED -> 0.1f
                GenerationStage.GENERATING -> 0.25f
                GenerationStage.VALIDATING -> 0.45f
                GenerationStage.PUSHING_GITHUB -> 0.65f
                GenerationStage.BUILDING, GenerationStage.FIXING -> 0.85f
                GenerationStage.DONE, GenerationStage.FAILED -> 1f
            }

            val stageAccent = when (project.stage) {
                GenerationStage.DONE -> EmeraldForge
                GenerationStage.FAILED -> CoralError
                GenerationStage.FIXING -> AmberBuild
                else -> CyanPulse
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StudioCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    borderColor = stageAccent.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FrameworkBadge(framework = project.framework)
                            Text(
                                text = "commit ${project.latestCommitSha}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = project.stage.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = stageAccent,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = project.stageDetailMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = stageAccent
                        )

                        if (project.fixAttempt > 0) {
                            Text(
                                text = "Auto-fix attempts used: ${project.fixAttempt} / ${project.maxFixAttempts}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberBuild
                            )
                        }
                    }
                }

                // Connected Vertical CI/CD Pipeline Stepper
                StudioCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            title = "Pipeline Stages",
                            subtitle = "Polled automatically every 2 seconds"
                        )
                        Spacer(Modifier.height(4.dp))

                        PIPELINE_STEPS.forEachIndexed { idx, step ->
                            val currentIdx = project.stage.stepIndex
                            val isFailedTerminal = project.stage == GenerationStage.FAILED && step.stepIndex == 5
                            val isCompleted = (currentIdx > step.stepIndex) ||
                                (project.stage == GenerationStage.DONE && step.stepIndex == 5)
                            val isActive = currentIdx == step.stepIndex &&
                                project.stage != GenerationStage.DONE &&
                                project.stage != GenerationStage.FAILED

                            val badgeColor = when {
                                isFailedTerminal -> CoralError
                                isCompleted -> EmeraldForge
                                isActive -> CyanPulse
                                else -> MaterialTheme.colorScheme.outline
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isFailedTerminal -> Icon(
                                                Icons.Filled.Error,
                                                contentDescription = "Failed",
                                                tint = CoralError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            isCompleted -> Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Completed",
                                                tint = EmeraldForge,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            isActive -> CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = CyanPulse
                                            )
                                            else -> Icon(
                                                when (step.stepIndex) {
                                                    2 -> Icons.Filled.VerifiedUser
                                                    3 -> Icons.Filled.CloudUpload
                                                    4 -> Icons.Filled.Build
                                                    else -> Icons.Filled.Schedule
                                                },
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    if (idx < PIPELINE_STEPS.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .padding(vertical = 3.dp)
                                                .background(
                                                    if (isCompleted) EmeraldForge.copy(alpha = 0.55f)
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                )
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (idx < PIPELINE_STEPS.lastIndex) 14.dp else 0.dp)
                                ) {
                                    Text(
                                        text = if (isFailedTerminal) "Failed" else step.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isActive || isCompleted) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = step.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Log Excerpt
                val latestLog = project.builds.firstOrNull()?.logExcerpt ?: ""
                if (latestLog.isNotBlank()) {
                    TerminalLogBox(
                        title = "GITHUB ACTIONS · UBUNTU-LATEST",
                        logs = latestLog
                    )
                }

                if (project.stage == GenerationStage.DONE) {
                    Button(
                        onClick = { onOpenWorkspace(project.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_generated_project_button")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Project & Previews")
                    }
                } else {
                    OutlinedButton(
                        onClick = { onOpenWorkspace(project.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("peek_workspace_button")
                    ) {
                        Text("Open Workspace While Building")
                    }
                }
            }
        }
    }
}
