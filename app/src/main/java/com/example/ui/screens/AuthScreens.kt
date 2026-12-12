package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ForgeBackground
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppForgeExtras
import com.example.ui.viewmodel.AuthStep
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
) {
    val pages = remember {
        listOf(
            Triple(
                "Describe. Forge. Ship.",
                "Transform natural-language prompts into structured Android Kotlin & modern Web codebases in seconds.",
                R.drawable.img_hero_forge,
            ),
            Triple(
                "Mobile & Web Live Preview",
                "Inspect your Android screens interactively and test responsive Websites across Desktop, Tablet, and Mobile.",
                R.drawable.img_template_mobile,
            ),
            Triple(
                "Edit Code & Export Builds",
                "Syntax-highlighted IDE editor, version snapshots, pre-flight Gradle verifier, and real ZIP project exports.",
                R.drawable.img_template_web,
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val extras = LocalAppForgeExtras.current

    ForgeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GoldBadge("APPFORGE AI")
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("skip_onboarding_button"),
                ) {
                    Text("Skip")
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val (title, subtitle, imageRes) = pages[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp),
                        cornerRadius = 26.dp,
                    ) {
                        Image(
                            painter = painterResource(id = imageRes),
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            ForgeGradientButton(
                text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Continue",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .testTag("onboarding_next_button"),
            )
        }
    }
}

@Composable
fun AuthFlowHost(
    viewModel: AuthViewModel,
    uiState: AuthUiState,
) {
    BackHandler(enabled = uiState.step != AuthStep.WELCOME) {
        when (uiState.step) {
            AuthStep.VERIFY_EMAIL -> viewModel.navigateTo(AuthStep.SIGN_UP)
            AuthStep.RESET_PASSWORD -> viewModel.navigateTo(AuthStep.FORGOT_PASSWORD)
            AuthStep.FORGOT_PASSWORD -> viewModel.navigateTo(AuthStep.LOGIN)
            else -> viewModel.navigateTo(AuthStep.WELCOME)
        }
    }

    ForgeBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = uiState.step,
                label = "authStep",
            ) { step ->
                when (step) {
                    AuthStep.WELCOME -> WelcomeAuthScreen(
                        onCreateAccount = { viewModel.navigateTo(AuthStep.SIGN_UP) },
                        onLogin = { viewModel.navigateTo(AuthStep.LOGIN) },
                    )
                    AuthStep.SIGN_UP -> SignUpScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AuthStep.WELCOME) },
                        onSignUp = viewModel::signUp,
                        onGoToLogin = { viewModel.navigateTo(AuthStep.LOGIN) },
                    )
                    AuthStep.VERIFY_EMAIL -> VerifyEmailScreen(
                        uiState = uiState,
                        onVerify = viewModel::verifyEmail,
                        onResend = viewModel::resendCode,
                        onBack = { viewModel.navigateTo(AuthStep.SIGN_UP) },
                    )
                    AuthStep.ACCOUNT_CREATED -> AccountCreatedScreen(
                        email = uiState.pendingEmail,
                        onContinueToLogin = { viewModel.navigateTo(AuthStep.LOGIN) },
                    )
                    AuthStep.LOGIN -> LoginScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AuthStep.WELCOME) },
                        onLogin = viewModel::login,
                        onForgotPassword = { viewModel.navigateTo(AuthStep.FORGOT_PASSWORD) },
                        onGoToSignUp = { viewModel.navigateTo(AuthStep.SIGN_UP) },
                    )
                    AuthStep.MFA_CHALLENGE -> MfaChallengeScreen(
                        uiState = uiState,
                        onVerifyMfa = viewModel::verifyMfa,
                        onBack = { viewModel.navigateTo(AuthStep.LOGIN) },
                    )
                    AuthStep.FORGOT_PASSWORD -> ForgotPasswordScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AuthStep.LOGIN) },
                        onRequestReset = viewModel::requestPasswordReset,
                    )
                    AuthStep.RESET_PASSWORD -> ResetPasswordScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AuthStep.FORGOT_PASSWORD) },
                        onResetPassword = viewModel::resetPassword,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeAuthScreen(
    onCreateAccount: () -> Unit,
    onLogin: () -> Unit,
) {
    val extras = LocalAppForgeExtras.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_art),
            contentDescription = "APPFORGE AI emblem",
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(18.dp))
        GoldBadge("APPFORGE AI STUDIO", icon = Icons.Default.AutoAwesome)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Build Your Dream App with AI",
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Create Android apps & responsive websites, edit full source code, preview live, and export ready-to-build Gradle bundles.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 460.dp),
        )
        Spacer(Modifier.height(28.dp))

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Text(
                text = "Local Encrypted Workspace",
                style = MaterialTheme.typography.titleMedium,
                color = extras.goldAccent,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Accounts are secured on-device with PBKDF2-SHA256 salted password hashing. Connect Firebase anytime for cloud sync.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            ForgeGradientButton(
                text = "Create Account",
                onClick = onCreateAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_create_account_button"),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onLogin,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("welcome_login_button"),
            ) {
                Text("Sign In to Existing Account", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SignUpScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onSignUp: (String, String, String, String, Boolean) -> Unit,
    onGoToLogin: () -> Unit,
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val strength = remember(password) {
        var score = 0f
        if (password.length >= 10) score += 0.25f
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score += 0.25f
        if (password.any { it.isDigit() }) score += 0.25f
        if (password.any { !it.isLetterOrDigit() }) score += 0.25f
        score.coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Create Account", style = MaterialTheme.typography.headlineMedium)
        }

        Spacer(Modifier.height(12.dp))

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
        ) {
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Default.Person, null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_name_input"),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Default.Email, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_email_input"),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Create Password (10+ chars, upper/lower/digit/symbol)") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Toggle password")
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_password_input"),
            )
            if (password.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { strength },
                    color = when {
                        strength < 0.4f -> CrimsonError
                        strength < 0.75f -> AmberWarning
                        else -> EmeraldSuccess
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Confirm Password") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_confirm_password_input"),
            )
            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = acceptedTerms,
                    onCheckedChange = { acceptedTerms = it },
                    modifier = Modifier.testTag("signup_terms_checkbox"),
                )
                Text(
                    text = "I accept the Terms of Service & Privacy Policy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { showTermsDialog = true },
                )
            }

            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Create Account",
                isLoading = uiState.isLoading,
                onClick = { onSignUp(fullName, email, password, confirmPassword, acceptedTerms) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_submit_button"),
            )
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onGoToLogin,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Already have an account? Sign In")
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms & Privacy Policy") },
            text = {
                Text(
                    "APPFORGE AI stores your local profile, projects, and build logs privately in encrypted-hash local storage on your device. Passwords are never stored in plain text. You retain 100% ownership of all exported source code.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    acceptedTerms = true
                    showTermsDialog = false
                }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun VerifyEmailScreen(
    uiState: AuthUiState,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    val extras = LocalAppForgeExtras.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text("Verify Email", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(8.dp))
            Icon(
                imageVector = Icons.Default.MarkEmailRead,
                contentDescription = null,
                tint = extras.goldAccent,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Enter the 6-digit verification code for ${uiState.pendingEmail}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            if (uiState.devVerificationCodeHint.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extras.goldSubtle)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "Local Verification Code (no cloud email server connected): ${uiState.devVerificationCodeHint}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.goldAccent,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)

            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 6) code = it },
                label = { Text("6-Digit Verification Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_code_input"),
            )
            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Verify Email",
                isLoading = uiState.isLoading,
                onClick = { onVerify(code) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_submit_button"),
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onResend,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Generate New Code")
            }
        }
    }
}

@Composable
private fun AccountCreatedScreen(
    email: String,
    onContinueToLogin: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Account created",
                tint = EmeraldSuccess,
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Account Created Successfully",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your APPFORGE AI account ($email) is verified and ready. Sign in to launch your studio dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            ForgeGradientButton(
                text = "Continue to Login",
                onClick = onContinueToLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_created_login_button"),
            )
        }
    }
}

@Composable
private fun LoginScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onLogin: (String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onGoToSignUp: () -> Unit,
) {
    var email by rememberSaveable(uiState.pendingEmail) { mutableStateOf(uiState.pendingEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
            Text("Sign In", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Default.Email, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_email_input"),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Toggle password")
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onForgotPassword,
                    modifier = Modifier.testTag("forgot_password_button"),
                ) {
                    Text("Forgot Password?")
                }
            }
            Spacer(Modifier.height(8.dp))
            ForgeGradientButton(
                text = "Open Studio Dashboard",
                isLoading = uiState.isLoading,
                onClick = { onLogin(email, password) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_submit_button"),
            )
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onGoToSignUp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("New to APPFORGE AI? Create Account")
            }
        }
    }
}

@Composable
private fun MfaChallengeScreen(
    uiState: AuthUiState,
    onVerifyMfa: (String) -> Unit,
    onBack: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    val extras = LocalAppForgeExtras.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text("Two-Factor Verification", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Enter the 6-digit security verification code for ${uiState.pendingEmail}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (uiState.devVerificationCodeHint.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(extras.goldSubtle)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "Local 2FA Code (no external SMS/Email server connected): ${uiState.devVerificationCodeHint}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.goldAccent,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 6) code = it },
                label = { Text("6-Digit 2FA Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mfa_code_input"),
            )
            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Verify & Open Studio",
                isLoading = uiState.isLoading,
                onClick = { onVerifyMfa(code) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mfa_submit_button"),
            )
        }
    }
}

@Composable
private fun ForgotPasswordScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onRequestReset: (String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text("Forgot Password", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Enter your registered email address to issue a password reset code.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Send Reset Code",
                isLoading = uiState.isLoading,
                onClick = { onRequestReset(email) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ResetPasswordScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onResetPassword: (String, String, String) -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    val extras = LocalAppForgeExtras.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text("Reset Password", style = MaterialTheme.typography.headlineMedium)
            }
            if (uiState.devVerificationCodeHint.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(extras.goldSubtle)
                        .padding(10.dp),
                ) {
                    Text(
                        "Local Reset Code: ${uiState.devVerificationCodeHint}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.goldAccent,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            AuthMessageBanner(uiState.errorMessage, uiState.infoMessage)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Reset Code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("New Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Confirm New Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            ForgeGradientButton(
                text = "Update Password",
                isLoading = uiState.isLoading,
                onClick = { onResetPassword(code, newPassword, confirmPassword) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AuthMessageBanner(errorMessage: String?, infoMessage: String?) {
    if (!errorMessage.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CrimsonError.copy(alpha = 0.16f))
                .padding(10.dp),
        ) {
            Text(errorMessage, color = CrimsonError, style = MaterialTheme.typography.bodyMedium)
        }
    } else if (!infoMessage.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(EmeraldSuccess.copy(alpha = 0.16f))
                .padding(10.dp),
        ) {
            Text(infoMessage, color = EmeraldSuccess, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
