package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FrameworkType
import com.example.data.model.ProjectDetail
import com.example.data.model.ScreenshotPreview
import com.example.data.model.UserPlan
import com.example.ui.components.CodeViewerBlock
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewsSection(
    project: ProjectDetail,
    selectedFilePath: String?,
    userPlan: UserPlan,
    onSelectFile: (String) -> Unit,
    onCodeCopied: () -> Unit,
    onUnlockProPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPreviewTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Code", "Screenshots", "Web", "Emulator")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SecondaryTabRow(selectedTabIndex = selectedPreviewTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedPreviewTab == idx,
                    onClick = { selectedPreviewTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("preview_tab_${title.lowercase()}")
                )
            }
        }

        when (selectedPreviewTab) {
            0 -> CodePreviewTab(
                project = project,
                selectedFilePath = selectedFilePath,
                onSelectFile = onSelectFile,
                onCodeCopied = onCodeCopied
            )
            1 -> ScreenshotsPreviewTab(project = project)
            2 -> WebPreviewTab(project = project)
            3 -> EmulatorPreviewTab(
                project = project,
                userPlan = userPlan,
                onUnlockProPreview = onUnlockProPreview
            )
        }
    }
}

@Composable
fun CodePreviewTab(
    project: ProjectDetail,
    selectedFilePath: String?,
    onSelectFile: (String) -> Unit,
    onCodeCopied: () -> Unit
) {
    val activeFile = project.files.find { it.path == selectedFilePath } ?: project.files.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldForge.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Code,
                        contentDescription = null,
                        tint = EmeraldForge,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Code Preview · No build needed (0 credits)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = project.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(project.files, key = { it.path }) { file ->
                val shortName = file.path.substringAfterLast('/')
                FilterChip(
                    selected = activeFile?.path == file.path,
                    onClick = { onSelectFile(file.path) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (file.isReadOnly) Icons.Filled.Lock else Icons.Filled.Description,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(shortName) },
                    modifier = Modifier.testTag("file_chip_$shortName")
                )
            }
        }

        if (activeFile != null) {
            CodeViewerBlock(
                filePath = activeFile.path,
                code = activeFile.content,
                isReadOnly = activeFile.isReadOnly,
                onCopied = onCodeCopied
            )
        }
    }
}

@Composable
private fun ScreenshotsPreviewTab(project: ProjectDetail) {
    var zoomedShot by remember { mutableStateOf<ScreenshotPreview?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CyanPulse.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = CyanPulse)
                Column {
                    Text(
                        text = stringResource(R.string.screenshots_static_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanPulse
                    )
                    Text(
                        text = "Artifacts expire automatically after ${project.previews.previewRetentionDays} days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (project.previews.screenshots.isEmpty()) {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No screenshots rendered yet. Run a Debug & Previews build to generate screen snapshots.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(project.previews.screenshots, key = { it.id }) { shot ->
                    StudioCard(
                        onClick = { zoomedShot = shot },
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .width(214.dp)
                            .testTag("screenshot_card_${shot.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF090D14))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                                    .padding(6.dp)
                            ) {
                                ScreenshotImage(
                                    shot = shot,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(3f / 4f)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Column {
                                Text(
                                    text = shot.screenTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Static Image · ${shot.toolUsed}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (zoomedShot != null) {
        Dialog(onDismissRequest = { zoomedShot = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${zoomedShot?.screenTitle} (Static PNG)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    ScreenshotImage(
                        shot = zoomedShot!!,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    TextButton(
                        onClick = { zoomedShot = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenshotImage(shot: ScreenshotPreview, modifier: Modifier = Modifier) {
    if (!shot.imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = shot.imageUrl,
            contentDescription = "${shot.screenTitle} static screenshot preview",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = CyanPulse,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Awaiting screenshot artifact",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPreviewTab(project: ProjectDetail) {
    if (project.framework != FrameworkType.FLUTTER) {
        StudioCard(
            cornerRadius = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Web Preview is for Flutter Projects Only",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Kotlin Jetpack Compose projects generate native Android APKs and Paparazzi static screenshots. Use Screenshots or Emulator preview to inspect your app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberBuild.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, AmberBuild.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = AmberBuild)
                Text(
                    text = stringResource(R.string.web_preview_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberBuild
                )
            }
        }

        val html = project.previews.webPreviewHtml
        val url = project.previews.webPreviewUrl
        if (html.isNullOrBlank() && url.isNullOrBlank()) {
            StudioCard(
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Web preview is not ready yet. Trigger a Debug & Previews build to generate Flutter web output.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = Color(0xFF090D14),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF111827))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldForge))
                        Text(
                            text = "flutter build web",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    webViewClient = WebViewClient()
                                    if (!html.isNullOrBlank()) {
                                        loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                                    } else if (!url.isNullOrBlank()) {
                                        loadUrl(url)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmulatorPreviewTab(
    project: ProjectDetail,
    userPlan: UserPlan,
    onUnlockProPreview: () -> Unit
) {
    val capMinutes = project.previews.emulatorSessionCapMinutes
    var remainingSeconds by remember(project.id, userPlan) {
        mutableIntStateOf(capMinutes * 60)
    }

    if (userPlan == UserPlan.PRO) {
        LaunchedEffect(project.id, userPlan) {
            while (remainingSeconds > 0) {
                delay(1000)
                remainingSeconds--
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard(
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = EmeraldForge)
                    Column {
                        Text(
                            text = "Appetize Emulator Stream (${project.framework.displayName})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Session cap: ${capMinutes}m · ${project.previews.emulatorRemainingMinutesToday}m left today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (userPlan == UserPlan.PRO) {
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldForge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldForge.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (userPlan != UserPlan.PRO) {
            StudioCard(
                cornerRadius = 18.dp,
                borderColor = AmberBuild.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = AmberBuild)
                        Text(
                            text = "Pro Plan Feature · Interactive Android Emulator",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "The backend uploads your debug APK to the emulator streaming service (API key stored only on the server) and embeds the live stream here with per-session minute caps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onUnlockProPreview,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_pro_emulator_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Upgrade to Pro Builder")
                    }
                }
            }
        } else {
            val streamUrl = project.previews.emulatorStreamUrl
            if (streamUrl.isNullOrBlank()) {
                StudioCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Emulator stream is not active yet. Trigger a Debug & Previews build to start an Appetize stream.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF090D14))
                        .border(1.dp, EmeraldForge.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                webViewClient = WebViewClient()
                                loadUrl(streamUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
