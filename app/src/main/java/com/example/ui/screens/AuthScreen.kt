package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.StudioSettingsSnapshot
import com.example.data.model.GitHubConnection
import com.example.data.model.OtpFlowMode
import com.example.ui.AuthUiState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.HeroShowcaseBanner
import com.example.ui.components.KaladaLogoMark
import com.example.ui.components.StudioCard
import com.example.ui.navigation.Routes
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EmeraldForge
import com.example.ui.theme.IndigoSpark

@Composable
fun AuthScreen(
    authState: AuthUiState,
    githubConnection: GitHubConnection,
    settings: StudioSettingsSnapshot,
    onUpdateFields: (
        email: String?,
        password: String?,
        displayName: String?,
        isRegister: Boolean?,
        otpCode: String?,
        newPasswordForReset: String?
    ) -> Unit,
    onToggleOtpLoginMode: () -> Unit,
    onStartPasswordReset: () -> Unit,
    onResendOtp: () -> Unit,
    onCancelOtpFlow: () -> Unit,
    onSwitchToEmailOtpSignIn: () -> Unit = {},
    onSubmitAuth: () -> Unit,
    onQuickEnterDestination: (String) -> Unit,
    onConnectGitHub: () -> Unit,
    onUpdateBaseUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBaseUrlDialog by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var resetPasswordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

    val clearTextControls = {
        if (textToolbar.status == TextToolbarStatus.Shown) {
            textToolbar.hide()
        }
        focusManager.clearFocus(force = true)
    }

    LaunchedEffect(authState.activeOtpFlow, authState.isRegisterMode, authState.isOtpLoginMode) {
        if (textToolbar.status == TextToolbarStatus.Shown) {
            textToolbar.hide()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.06f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldForge.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.width * 0.65f
                    )
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Studio Header matching picture 1:1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    KaladaLogoMark(size = 44.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold
                                    )
                                ) {
                                    append("Kalada App ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = ElectricBlueBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                ) {
                                    append("Developer")
                                }
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Build   •   Create   •   Innovate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Bell icon with status indicator dot
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { showBaseUrlDialog = true }
                            .testTag("backend_url_banner"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Backend environment status",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 7.dp, end = 7.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (settings.baseUrl.isBlank()) AmberBuild else EmeraldForge)
                        )
                    }

                    // Circular Hamburger Menu button
                    Surface(
                        onClick = { showBaseUrlDialog = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Configure BASE_URL",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Hero Showcase Banner
            HeroShowcaseBanner()

            // Auth Glassmorphic Card
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Pill Switch (Sign In | Create Account)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthTabPill(
                            label = "Sign In",
                            icon = Icons.Filled.Person,
                            selected = !authState.isRegisterMode,
                            onClick = {
                                clearTextControls()
                                onUpdateFields(null, null, null, false, null, null)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_sign_in")
                        )
                        AuthTabPill(
                            label = "Create Account",
                            icon = Icons.Filled.PersonAdd,
                            selected = authState.isRegisterMode,
                            onClick = {
                                clearTextControls()
                                onUpdateFields(null, null, null, true, null, null)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_register")
                        )
                    }

                    val activeOtp = authState.activeOtpFlow
                    if (activeOtp != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldForge.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, EmeraldForge.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = activeOtp.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldForge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = authState.statusMessage
                                        ?: "Enter the 6-digit OTP sent to ${authState.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        StudioFieldWell(
                            label = "6-Digit OTP Code",
                            value = authState.otpCode,
                            onValueChange = { code ->
                                onUpdateFields(null, null, null, null, code.filter { it.isDigit() }.take(8), null)
                            },
                            leadingIcon = Icons.Filled.Pin,
                            placeholder = "Enter 6-digit code",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.testTag("input_otp_code")
                        )

                        if (activeOtp == OtpFlowMode.PASSWORD_RESET) {
                            StudioFieldWell(
                                label = "New Password",
                                value = authState.newPasswordForReset,
                                onValueChange = { onUpdateFields(null, null, null, null, null, it) },
                                leadingIcon = Icons.Filled.Lock,
                                placeholder = "Minimum 6 characters",
                                visualTransformation = if (resetPasswordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = { resetPasswordVisible = !resetPasswordVisible },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (resetPasswordVisible) {
                                                Icons.Filled.VisibilityOff
                                            } else {
                                                Icons.Filled.Visibility
                                            },
                                            contentDescription = if (resetPasswordVisible) "Hide password" else "Show password",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("input_new_password_reset")
                            )
                        }

                        if (!authState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = authState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        GradientPrimaryButton(
                            text = if (activeOtp == OtpFlowMode.PASSWORD_RESET) {
                                "Reset Password & Sign In"
                            } else {
                                "Verify OTP Code"
                            },
                            trailingArrow = true,
                            isLoading = authState.isLoading,
                            onClick = {
                                clearTextControls()
                                onSubmitAuth()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_submit_button")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onResendOtp,
                                enabled = !authState.isLoading,
                                modifier = Modifier.testTag("resend_otp_button")
                            ) {
                                Text(
                                    text = "Resend OTP Code",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlueBright
                                )
                            }
                            TextButton(
                                onClick = {
                                    clearTextControls()
                                    onCancelOtpFlow()
                                },
                                enabled = !authState.isLoading,
                                modifier = Modifier.testTag("cancel_otp_button")
                            ) {
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (activeOtp == OtpFlowMode.SIGNUP) {
                            TextButton(
                                onClick = {
                                    clearTextControls()
                                    onSwitchToEmailOtpSignIn()
                                },
                                enabled = !authState.isLoading,
                                modifier = Modifier.testTag("switch_signup_to_email_otp_button")
                            ) {
                                Text(
                                    text = "Use Sign-In Email OTP instead",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldForge
                                )
                            }
                        }
                    } else {
                        if (authState.isRegisterMode) {
                            StudioFieldWell(
                                label = "Builder Name",
                                value = authState.displayName,
                                onValueChange = { onUpdateFields(null, null, it, null, null, null) },
                                leadingIcon = Icons.Filled.Person,
                                placeholder = "Your name",
                                modifier = Modifier.testTag("input_display_name")
                            )
                        }

                        StudioFieldWell(
                            label = "Email Address",
                            value = authState.email,
                            onValueChange = { onUpdateFields(it, null, null, null, null, null) },
                            leadingIcon = Icons.Filled.Email,
                            placeholder = "you@example.com",
                            keyboardType = KeyboardType.Email,
                            modifier = Modifier.testTag("input_email")
                        )

                        if (authState.isRegisterMode || !authState.isOtpLoginMode) {
                            StudioFieldWell(
                                label = "Password",
                                value = authState.password,
                                onValueChange = { onUpdateFields(null, it, null, null, null, null) },
                                leadingIcon = Icons.Filled.Lock,
                                placeholder = "Enter password",
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Filled.VisibilityOff
                                            } else {
                                                Icons.Filled.Visibility
                                            },
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("input_password")
                            )
                        }

                        if (!authState.isRegisterMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        clearTextControls()
                                        onToggleOtpLoginMode()
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (authState.isOtpLoginMode) {
                                        EmeraldForge.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (authState.isOtpLoginMode) {
                                            EmeraldForge.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier.testTag("toggle_otp_mode_button")
                                ) {
                                    Text(
                                        text = if (authState.isOtpLoginMode) {
                                            "Using Email OTP (Switch to Password)"
                                        } else {
                                            "Sign In with Email OTP"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldForge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Text(
                                    text = "Forgot Password?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlueBright,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            clearTextControls()
                                            onStartPasswordReset()
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("forgot_password_button")
                                )
                            }
                        }

                        if (!authState.statusMessage.isNullOrBlank()) {
                            Text(
                                text = authState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldForge
                            )
                        }

                        if (!authState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = authState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        GradientPrimaryButton(
                            text = when {
                                authState.isRegisterMode -> "Create Account"
                                authState.isOtpLoginMode -> "Send Email OTP Code"
                                else -> "Sign In to Studio"
                            },
                            trailingArrow = true,
                            isLoading = authState.isLoading,
                            onClick = {
                                clearTextControls()
                                onSubmitAuth()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_submit_button")
                        )
                    }
                }
            }

            // GitHub Integration Card matching picture 1:1
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            // Authentic GitHub Octocat inside circular dark frame
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A1426))
                                    .border(1.dp, Color(0xFF283D62), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_github_mark),
                                    contentDescription = "GitHub",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "GitHub Integration",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Build   •   Sync   •   Deploy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            onClick = onConnectGitHub,
                            shape = RoundedCornerShape(99.dp),
                            color = (if (githubConnection.connected) EmeraldForge else AmberBuild).copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                (if (githubConnection.connected) EmeraldForge else AmberBuild).copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (githubConnection.connected) EmeraldForge else AmberBuild)
                                )
                                Text(
                                    text = if (githubConnection.connected) "Connected" else "Connect",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (githubConnection.connected) EmeraldForge else AmberBuild,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = if (githubConnection.connected) EmeraldForge else AmberBuild,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // 4-item capability check strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CapabilityItem("Create Repos", Modifier.weight(1f))
                        CapabilityItem("Push Commits", Modifier.weight(1f))
                        CapabilityItem("Manage\nActions", Modifier.weight(1f))
                        CapabilityItem("Deploy\nProjects", Modifier.weight(1f))
                    }

                    // GitHub Connect Action Button
                    Surface(
                        onClick = onConnectGitHub,
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricBlue.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("connect_github_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (githubConnection.connected) "Reconnect" else "Connect",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricBlueBright
                                )
                                Text(
                                    text = "GitHub Account",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Bottom 4 Quick Access Studio Cards matching exact labels & colors in picture
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStudioTile(
                    title = "Projects",
                    subtitle = "Manage your apps",
                    icon = Icons.Filled.Code,
                    accent = ElectricBlueBright,
                    onClick = { onQuickEnterDestination(Routes.PROJECTS) },
                    modifier = Modifier.weight(1f)
                )
                QuickStudioTile(
                    title = "Builds",
                    subtitle = "View build status",
                    icon = Icons.Filled.Cloud,
                    accent = IndigoSpark,
                    onClick = { onQuickEnterDestination(Routes.NEW_PROJECT) },
                    modifier = Modifier.weight(1f)
                )
                QuickStudioTile(
                    title = "Analytics",
                    subtitle = "Track performance",
                    icon = Icons.Filled.BarChart,
                    accent = EmeraldForge,
                    onClick = { onQuickEnterDestination(Routes.CREDITS) },
                    modifier = Modifier.weight(1f)
                )
                QuickStudioTile(
                    title = "Settings",
                    subtitle = "App preferences",
                    icon = Icons.Filled.Settings,
                    accent = AmberBuild,
                    onClick = { onQuickEnterDestination(Routes.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showBaseUrlDialog) {
        BaseUrlConfigDialog(
            currentUrl = settings.baseUrl,
            onDismiss = { showBaseUrlDialog = false },
            onSave = { newUrl ->
                onUpdateBaseUrl(newUrl)
                showBaseUrlDialog = false
            }
        )
    }
}

@Composable
private fun AuthTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(ElectricBlue, Color(0xFF0077E6)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioFieldWell(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val textToolbar = LocalTextToolbar.current
    var isFocused by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isFocused && textToolbar.status == TextToolbarStatus.Shown) {
                textToolbar.hide()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotBlank()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(EmeraldForge),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }
                if (trailingContent != null) {
                    trailingContent()
                }
            }
        }
    }
}

@Composable
private fun CapabilityItem(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EmeraldForge,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            lineHeight = 12.sp
        )
    }
}

@Composable
private fun QuickStudioTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StudioCard(
        onClick = onClick,
        cornerRadius = 16.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun BaseUrlConfigDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val cleanup = {
        if (textToolbar.status == TextToolbarStatus.Shown) textToolbar.hide()
        focusManager.clearFocus(force = true)
    }

    AlertDialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        icon = { Icon(Icons.Filled.Cloud, contentDescription = null) },
        title = { Text("Configure Backend BASE_URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Configure your Supabase Edge Function (smooth-api) or custom backend REST endpoint.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("BASE_URL") },
                    placeholder = { Text("https://oghstklcbedhwynweteg.supabase.co/functions/v1/smooth-api/") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_base_url_input")
                )
                if (urlInput.trim() != BuildConfig.DEFAULT_BASE_URL) {
                    TextButton(onClick = { urlInput = BuildConfig.DEFAULT_BASE_URL }) {
                        Text("Restore Default Endpoint")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    cleanup()
                    onSave(urlInput)
                },
                modifier = Modifier.testTag("dialog_base_url_save")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                cleanup()
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}
