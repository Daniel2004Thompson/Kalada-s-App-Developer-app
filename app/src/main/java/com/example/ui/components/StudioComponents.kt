package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BuildStatus
import com.example.data.model.FrameworkType
import com.example.data.model.GenerationStage
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CodeEditorBg
import com.example.ui.theme.CodeEditorLineNumber
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EmeraldForge
import com.example.ui.theme.IndigoSpark
import com.example.util.AndroidHelpers

@Composable
fun KaladaLogoMark(
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF061226), Color(0xFF0A1D3D))
                )
            )
            .border(
                width = 2.5.dp,
                brush = Brush.linearGradient(
                    listOf(EmeraldForge, CyanPulse, ElectricBlue)
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Code,
            contentDescription = "Kalada App Developer emblem",
            tint = Color(0xFF1CC8FF),
            modifier = Modifier.size(size * 0.58f)
        )
    }
}

@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    trailingArrow: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(Color(0xFF0B84FF), Color(0xFF28EBA8)))
    } else {
        Brush.horizontalGradient(
            listOf(
                ElectricBlue.copy(alpha = 0.4f),
                EmeraldForge.copy(alpha = 0.4f)
            )
        )
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(gradient)
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = Color.White
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                Text(
                    text = if (trailingArrow) "$text  →" else text,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun HeroShowcaseBanner(
    badgeText: String = "MOBILE APP DEVELOPMENT",
    titleTop: String = "Turning Ideas Into",
    titleHighlight: String = "Powerful Apps",
    subtitle: String = "Custom mobile apps, modern UI/UX, fast and reliable.",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 176.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF092A68),
                        Color(0xFF0A57B3),
                        Color(0xFF062152)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ElectricBlueBright.copy(alpha = 0.5f),
                        EmeraldForge.copy(alpha = 0.3f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_studio_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.24f)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xEE071F4B),
                            Color(0xB8093B80),
                            Color(0x28061C47)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFFE0F0FF),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFF1063C6).copy(alpha = 0.72f))
                        .border(1.dp, ElectricBlueBright.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append(titleTop)
                            append("\n")
                        }
                        withStyle(SpanStyle(color = EmeraldForge, fontWeight = FontWeight.ExtraBold)) {
                            append(titleHighlight)
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        lineHeight = 23.sp
                    )
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = Color(0xFFD6E2F0),
                    maxLines = 3
                )
            }

            // Crisp vector-sharp tilted phone + Android, Code & Flutter tiles
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .heightIn(min = 144.dp),
                contentAlignment = Alignment.Center
            ) {
                // Tilted phone screen with syntax lines
                Box(
                    modifier = Modifier
                        .offset(x = 8.dp)
                        .size(width = 82.dp, height = 132.dp)
                        .rotate(12f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xCC061630), Color(0xE6040D1E))
                            )
                        )
                        .border(1.5.dp, CyanPulse.copy(alpha = 0.5f), RoundedCornerShape(15.dp))
                        .padding(9.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColors = listOf(
                            CyanPulse,
                            EmeraldForge,
                            Color.White.copy(alpha = 0.7f),
                            ElectricBlueBright,
                            EmeraldForge.copy(alpha = 0.8f),
                            Color.White.copy(alpha = 0.45f),
                            CyanPulse.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.6f)
                        )
                        val widths = listOf(0.55f, 0.85f, 0.65f, 0.9f, 0.5f, 0.78f, 0.6f, 0.45f)
                        lineColors.forEachIndexed { idx, col ->
                            val y = 8f + idx * 24f
                            if (y < size.height - 6f) {
                                drawLine(
                                    color = col.copy(alpha = 0.75f),
                                    start = Offset(4f, y),
                                    end = Offset(size.width * widths[idx], y),
                                    strokeWidth = 4.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                // Green Android tile (top-left)
                Box(
                    modifier = Modifier
                        .offset(x = (-24).dp, y = (-26).dp)
                        .size(40.dp)
                        .rotate(-8f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF28EEAE), Color(0xFF00B87C))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Android,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }

                // Blue Flutter wing tile (right)
                Box(
                    modifier = Modifier
                        .offset(x = 34.dp, y = 4.dp)
                        .size(44.dp)
                        .rotate(10f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF29B6FF), Color(0xFF006AE6))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val w = size.width
                        val h = size.height
                        val upper = Path().apply {
                            moveTo(w * 0.62f, h * 0.08f)
                            lineTo(w * 0.90f, h * 0.08f)
                            lineTo(w * 0.34f, h * 0.64f)
                            lineTo(w * 0.20f, h * 0.50f)
                            close()
                        }
                        val lower = Path().apply {
                            moveTo(w * 0.62f, h * 0.46f)
                            lineTo(w * 0.90f, h * 0.46f)
                            lineTo(w * 0.56f, h * 0.80f)
                            lineTo(w * 0.90f, h * 0.92f)
                            lineTo(w * 0.62f, h * 0.92f)
                            lineTo(w * 0.38f, h * 0.68f)
                            close()
                        }
                        drawPath(upper, color = Color.White)
                        drawPath(lower, color = Color.White.copy(alpha = 0.88f))
                    }
                }

                // Dark-cyan </> tile (bottom-left)
                Box(
                    modifier = Modifier
                        .offset(x = (-14).dp, y = 32.dp)
                        .size(38.dp)
                        .rotate(-6f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0E478A), Color(0xFF07234C))
                            )
                        )
                        .border(1.dp, CyanPulse.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = CyanPulse,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 18.dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            modifier = modifier
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ElectricBlueBright,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FrameworkMonogram(framework: FrameworkType, modifier: Modifier = Modifier) {
    val isKotlin = framework == FrameworkType.KOTLIN
    val accent = if (isKotlin) IndigoSpark else ElectricBlueBright
    val label = if (isKotlin) "KT" else "FL"

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FrameworkBadge(framework: FrameworkType, modifier: Modifier = Modifier) {
    val bg = if (framework == FrameworkType.KOTLIN) {
        IndigoSpark.copy(alpha = 0.14f)
    } else {
        ElectricBlueBright.copy(alpha = 0.14f)
    }
    val fg = if (framework == FrameworkType.KOTLIN) IndigoSpark else ElectricBlueBright
    val label = if (framework == FrameworkType.KOTLIN) "Kotlin Compose" else "Flutter"

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Code,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun BuildStatusPill(status: BuildStatus, modifier: Modifier = Modifier) {
    val targetColor = when (status) {
        BuildStatus.SUCCEEDED -> EmeraldForge
        BuildStatus.FAILED -> CoralError
        BuildStatus.FIXING -> AmberBuild
        BuildStatus.IN_PROGRESS, BuildStatus.QUEUED -> CyanPulse
    }
    val color by animateColorAsState(targetValue = targetColor, label = "build_status_color")
    val icon = when (status) {
        BuildStatus.SUCCEEDED -> Icons.Filled.CheckCircle
        BuildStatus.FAILED -> Icons.Filled.Error
        BuildStatus.FIXING -> Icons.Filled.Bolt
        BuildStatus.IN_PROGRESS, BuildStatus.QUEUED -> Icons.Filled.Schedule
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(99.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = status.label,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun StageBadge(stage: GenerationStage, modifier: Modifier = Modifier) {
    val color = when (stage) {
        GenerationStage.DONE -> EmeraldForge
        GenerationStage.FAILED -> CoralError
        GenerationStage.FIXING -> AmberBuild
        else -> CyanPulse
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = stage.label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun RepoVisibilityChip(isPrivate: Boolean, modifier: Modifier = Modifier) {
    val color = if (isPrivate) EmeraldForge else AmberBuild
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Filled.Public,
            contentDescription = if (isPrivate) "Private repo" else "Public repo",
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = if (isPrivate) "Private" else "Public",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun TerminalLogBox(
    title: String,
    logs: String,
    onCopied: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CodeEditorBg,
        border = BorderStroke(1.dp, Color(0xFF1E3256))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C1526))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = CyanPulse,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
                if (onCopied != null) {
                    IconButton(
                        onClick = {
                            AndroidHelpers.copyToClipboard(context, title, logs)
                            onCopied()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy logs",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Text(
                text = logs,
                style = CodeTextStyle,
                color = Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
    }
}

@Composable
fun CodeViewerBlock(
    filePath: String,
    code: String,
    isReadOnly: Boolean,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lines = code.lines()
    val ext = filePath.substringAfterLast('.', "").uppercase()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CodeEditorBg,
        border = BorderStroke(1.dp, Color(0xFF1E3256))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C1526))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ext.isNotBlank()) {
                        Text(
                            text = ext,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(CyanPulse.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = filePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isReadOnly) {
                        Text(
                            text = "LOCKED CI",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberBuild,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(AmberBuild.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        AndroidHelpers.copyToClipboard(context, filePath, code)
                        onCopied()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy file source",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                lines.forEachIndexed { idx, line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = (idx + 1).toString().padStart(3, ' '),
                            style = CodeTextStyle,
                            color = CodeEditorLineNumber,
                            modifier = Modifier.width(34.dp)
                        )
                        Text(
                            text = line.ifEmpty { " " },
                            style = CodeTextStyle,
                            color = when {
                                line.trimStart().startsWith("//") || line.trimStart().startsWith("#") -> Color(0xFF64748B)
                                line.trimStart().startsWith("import ") || line.trimStart().startsWith("package ") -> CyanPulse
                                line.contains("class ") || line.contains("fun ") || line.contains("Widget ") -> EmeraldForge
                                else -> Color(0xFFE2E8F0)
                            }
                        )
                    }
                }
            }
        }
    }
}
