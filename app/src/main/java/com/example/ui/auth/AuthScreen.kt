package com.example.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AuthErrorCode
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings

private val PurpleVoid = Color(0xFF1A0736)
private val PurpleRoyal = Color(0xFF4C1D95)
private val PurplePrism = Color(0xFF7C3AED)
private val PurpleDeepBottom = Color(0xFF2E1065)
private val PrismLavender = Color(0xFFC4B5FD)
private val PrismAmber = Color(0xFFF5C451)

// Sleek Telegram-fintech midnight-navy & emerald-violet login palette
private val LoginNightTop = Color(0xFF0B132B)
private val LoginNightMid = Color(0xFF13223F)
private val LoginNightBottom = Color(0xFF0E3436)
private val LoginCardSurface = Color(0xFF152036)
private val LoginInputSurface = Color(0xFF1E2B45)
private val LoginAccentCyan = Color(0xFF2AABEE)
private val LoginAccentEmerald = Color(0xFF10B981)
private val LoginSoftSlate = Color(0xFFB4C5DC)

private enum class AuthPortalSection {
    NEW_ACCOUNT,
    STAFF_PORTAL
}

private fun DrawScope.drawIsometricPrism(
    center: Offset,
    radius: Float,
    topColor: Color,
    leftColor: Color,
    rightColor: Color,
    edgeGlow: Color
) {
    val dx = radius * 0.866f
    val dy = radius * 0.5f

    val top = Offset(center.x, center.y - radius)
    val upperLeft = Offset(center.x - dx, center.y - dy)
    val upperRight = Offset(center.x + dx, center.y - dy)
    val mid = Offset(center.x, center.y)
    val lowerLeft = Offset(center.x - dx, center.y + dy)
    val lowerRight = Offset(center.x + dx, center.y + dy)
    val bottom = Offset(center.x, center.y + radius)

    val topFace = Path().apply {
        moveTo(top.x, top.y)
        lineTo(upperRight.x, upperRight.y)
        lineTo(mid.x, mid.y)
        lineTo(upperLeft.x, upperLeft.y)
        close()
    }
    val leftFace = Path().apply {
        moveTo(upperLeft.x, upperLeft.y)
        lineTo(mid.x, mid.y)
        lineTo(bottom.x, bottom.y)
        lineTo(lowerLeft.x, lowerLeft.y)
        close()
    }
    val rightFace = Path().apply {
        moveTo(mid.x, mid.y)
        lineTo(upperRight.x, upperRight.y)
        lineTo(lowerRight.x, lowerRight.y)
        lineTo(bottom.x, bottom.y)
        close()
    }

    drawPath(topFace, color = topColor)
    drawPath(leftFace, color = leftColor)
    drawPath(rightFace, color = rightColor)

    val stroke = Stroke(width = 1.3.dp.toPx())
    drawPath(topFace, color = edgeGlow, style = stroke)
    drawPath(leftFace, color = edgeGlow.copy(alpha = 0.65f), style = stroke)
    drawPath(rightFace, color = edgeGlow.copy(alpha = 0.5f), style = stroke)
}

@Composable
private fun Purple3DPrismBackdrop(animatedOffset: Float = 0f) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9333EA).copy(alpha = 0.42f),
                    Color(0xFF6D28D9).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.minDimension * 0.72f
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * 0.5f, size.height * 0.42f)
        )

        val cubes = listOf(
            Triple(Offset(size.width * 0.16f, size.height * 0.18f + animatedOffset), 54.dp.toPx(), 0.30f),
            Triple(Offset(size.width * 0.84f, size.height * 0.22f - animatedOffset), 66.dp.toPx(), 0.26f),
            Triple(Offset(size.width * 0.22f, size.height * 0.78f - animatedOffset * 0.8f), 74.dp.toPx(), 0.25f),
            Triple(Offset(size.width * 0.82f, size.height * 0.75f + animatedOffset * 0.9f), 58.dp.toPx(), 0.32f),
            Triple(Offset(size.width * 0.52f, size.height * 0.11f + animatedOffset * 0.5f), 34.dp.toPx(), 0.22f),
            Triple(Offset(size.width * 0.48f, size.height * 0.89f - animatedOffset * 0.5f), 42.dp.toPx(), 0.22f)
        )
        cubes.forEach { (center, rad, alpha) ->
            drawIsometricPrism(
                center = center,
                radius = rad,
                topColor = Color(0xFFC084FC).copy(alpha = alpha + 0.12f),
                leftColor = Color(0xFF7E22CE).copy(alpha = alpha),
                rightColor = Color(0xFF4C1D95).copy(alpha = alpha + 0.08f),
                edgeGlow = Color.White.copy(alpha = 0.34f)
            )
        }
    }
}

/**
 * Dedicated 3D Purple Opening Splash Screen displaying ONLY "Hares-co" on launch.
 */
@Composable
fun PurpleSplashScreen() {
    val infinite = rememberInfiniteTransition(label = "purple_3d_splash")
    val floatY by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_float"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(PurpleVoid, PurpleRoyal, PurplePrism, PurpleDeepBottom),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 1900f)
                )
            )
            .testTag("purple_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Purple3DPrismBackdrop(animatedOffset = floatY * 2f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.offset(y = (floatY * 0.45f).dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIsometricPrism(
                        center = Offset(size.width / 2f, size.height / 2f + 10.dp.toPx()),
                        radius = 68.dp.toPx(),
                        topColor = Color(0xFF581C87).copy(alpha = 0.7f),
                        leftColor = Color(0xFF2E1065).copy(alpha = 0.85f),
                        rightColor = Color(0xFF1A0736).copy(alpha = 0.9f),
                        edgeGlow = PrismLavender.copy(alpha = 0.2f)
                    )
                    drawIsometricPrism(
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = 64.dp.toPx(),
                        topColor = Color(0xFFD8B4FE),
                        leftColor = Color(0xFF9333EA),
                        rightColor = Color(0xFF5B21B6),
                        edgeGlow = Color.White.copy(alpha = 0.78f)
                    )
                }
                Text(
                    text = "H",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Hares-co",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFF1A0736).copy(alpha = 0.65f),
                    modifier = Modifier.offset(x = 3.dp, y = 4.dp)
                )
                Text(
                    text = "Hares-co",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp,
                    color = Color.White,
                    modifier = Modifier.testTag("splash_brand_title")
                )
            }
        }
    }
}

/**
 * Sleek Telegram-inspired midnight-fintech Authentication Screen with:
 * 1) Open self-registration ("New Account" + personal sign-in switch)
 * 2) Dedicated Admin & Accountant portal for assigned staff & initial Main Admin setup.
 */
@Composable
fun AuthScreen(
    isFirstSetup: Boolean,
    currentLanguage: AppLanguage,
    strings: AppStrings,
    isBusy: Boolean,
    errorCode: AuthErrorCode?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onClearError: () -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onSetupMainAdmin: (username: String, displayName: String, password: String) -> Unit,
    onRegisterAccount: (
        username: String,
        displayName: String,
        workspaceName: String,
        password: String,
        confirmPassword: String
    ) -> Unit
) {
    var activeSection by remember { mutableStateOf(AuthPortalSection.STAFF_PORTAL) }
    var isCreateAccountMode by remember { mutableStateOf(true) }

    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var workspaceName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    val errorMessage = when (errorCode) {
        AuthErrorCode.EMPTY_FIELDS -> strings.loginErrorEmpty
        AuthErrorCode.INVALID_CREDENTIALS -> strings.loginErrorInvalid
        AuthErrorCode.USER_DISABLED -> strings.loginErrorDisabled
        AuthErrorCode.USERNAME_EXISTS -> strings.usernameExistsError
        AuthErrorCode.PASSWORD_MISMATCH -> strings.passwordMismatchError
        AuthErrorCode.ACCESS_DENIED,
        AuthErrorCode.CANNOT_MODIFY_MAIN_ADMIN -> strings.accessDeniedAdminsOnly
        null -> null
    }

    val isRegistrationForm = activeSection == AuthPortalSection.NEW_ACCOUNT && isCreateAccountMode
    val isMainAdminSetupForm = activeSection == AuthPortalSection.STAFF_PORTAL && isFirstSetup

    fun submitCurrentForm() {
        if (isBusy) return
        when {
            isRegistrationForm -> onRegisterAccount(
                username,
                displayName,
                workspaceName,
                password,
                confirmPassword
            )
            isMainAdminSetupForm -> onSetupMainAdmin(username, displayName, password)
            else -> onLogin(username, password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LoginNightTop, LoginNightMid, LoginNightBottom)
                )
            )
    ) {
        // Soft ambient glow orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LoginAccentCyan.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.2f, size.height * 0.16f),
                    radius = size.minDimension * 0.55f
                ),
                center = Offset(size.width * 0.2f, size.height * 0.16f),
                radius = size.minDimension * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LoginAccentEmerald.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.82f),
                    radius = size.minDimension * 0.6f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.82f),
                radius = size.minDimension * 0.6f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Telegram-pill language strip
            Surface(
                color = Color.White.copy(alpha = 0.07f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = LoginAccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == currentLanguage
                        Surface(
                            color = if (selected) LoginAccentCyan else Color.Transparent,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .testTag("lang_chip_${lang.code}")
                                .clip(RoundedCornerShape(50))
                                .clickable { onLanguageSelected(lang) }
                        ) {
                            Text(
                                text = lang.nativeName,
                                color = if (selected) Color.White else LoginSoftSlate,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clean Circular Telegram-Fintech Badge + Brand Title
            Surface(
                shape = CircleShape,
                color = LoginAccentCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.5.dp, LoginAccentCyan.copy(alpha = 0.45f)),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = LoginAccentCyan,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "H",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.appBrand,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.brandSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = LoginSoftSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Sleek Elevated Auth Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = LoginCardSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Two-Section Portal Switcher: (1) New Account vs (2) Admin & Accountant
                    Surface(
                        color = LoginInputSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val newSelected = activeSection == AuthPortalSection.NEW_ACCOUNT
                            Surface(
                                color = if (newSelected) LoginAccentCyan else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeSection = AuthPortalSection.NEW_ACCOUNT
                                        isCreateAccountMode = true
                                        onClearError()
                                    }
                                    .testTag("auth_section_new_account")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = if (newSelected) Color.White else LoginSoftSlate,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.authSectionCreateAccount,
                                        color = if (newSelected) Color.White else LoginSoftSlate,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (newSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val staffSelected = activeSection == AuthPortalSection.STAFF_PORTAL
                            Surface(
                                color = if (staffSelected) LoginAccentEmerald else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeSection = AuthPortalSection.STAFF_PORTAL
                                        onClearError()
                                    }
                                    .testTag("auth_section_staff_portal")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (staffSelected) Color.White else LoginSoftSlate,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.authSectionStaffPortal,
                                        color = if (staffSelected) Color.White else LoginSoftSlate,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (staffSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Active Section Header
                    val headerIcon = when {
                        isRegistrationForm -> Icons.Rounded.PersonAdd
                        isMainAdminSetupForm -> Icons.Rounded.Shield
                        activeSection == AuthPortalSection.STAFF_PORTAL -> Icons.Rounded.AdminPanelSettings
                        else -> Icons.Rounded.Person
                    }
                    val headerAccent = if (activeSection == AuthPortalSection.NEW_ACCOUNT) {
                        LoginAccentCyan
                    } else {
                        LoginAccentEmerald
                    }
                    val headerTitle = when {
                        isRegistrationForm -> strings.registerAccountTitle
                        activeSection == AuthPortalSection.NEW_ACCOUNT -> strings.loginTitle
                        isFirstSetup -> strings.setupMainAdminTitle
                        else -> strings.staffLoginTitle
                    }
                    val headerSubtitle = when {
                        isRegistrationForm -> strings.registerAccountSubtitle
                        activeSection == AuthPortalSection.NEW_ACCOUNT -> strings.registerAccountSubtitle
                        isFirstSetup -> strings.setupMainAdminSubtitle
                        else -> strings.staffLoginSubtitle
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = headerAccent.copy(alpha = 0.18f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = headerIcon,
                                    contentDescription = null,
                                    tint = headerAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = LoginSoftSlate
                            )
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = headerAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = headerAccent,
                        unfocusedLabelColor = LoginSoftSlate,
                        cursorColor = headerAccent,
                        focusedContainerColor = LoginInputSurface,
                        unfocusedContainerColor = LoginInputSurface.copy(alpha = 0.78f)
                    )

                    if (isRegistrationForm || isMainAdminSetupForm) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it
                                onClearError()
                            },
                            label = { Text(strings.displayNameLabel) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = headerAccent)
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(
                                    if (isRegistrationForm) "register_display_name_input"
                                    else "setup_display_name_input"
                                )
                        )
                    }

                    if (isRegistrationForm) {
                        OutlinedTextField(
                            value = workspaceName,
                            onValueChange = {
                                workspaceName = it.take(80)
                                onClearError()
                            },
                            label = { Text(strings.workspaceNameOptionalLabel) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Business, contentDescription = null, tint = headerAccent)
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_workspace_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            onClearError()
                        },
                        label = { Text(strings.usernameLabel) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = headerAccent)
                        },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            onClearError()
                        },
                        label = { Text(strings.passwordLabel) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = headerAccent)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_password_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (passwordVisible) {
                                        strings.hidePasswordDesc
                                    } else {
                                        strings.showPasswordDesc
                                    },
                                    tint = LoginSoftSlate
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        colors = fieldColors,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isRegistrationForm) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isRegistrationForm) submitCurrentForm() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    if (isRegistrationForm) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                onClearError()
                            },
                            label = { Text(strings.confirmPasswordLabel) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = headerAccent)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_confirm_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (confirmPasswordVisible) {
                                            strings.hidePasswordDesc
                                        } else {
                                            strings.showPasswordDesc
                                        },
                                        tint = LoginSoftSlate
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitCurrentForm() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input")
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = Color(0xFFDC2626).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner")
                        ) {
                            Text(
                                text = errorMessage,
                                color = Color(0xFFFECACA),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    val buttonLabel = when {
                        isRegistrationForm -> strings.createAccountButton
                        isMainAdminSetupForm -> strings.createMainAdminButton
                        else -> strings.loginButton
                    }

                    Button(
                        onClick = { submitCurrentForm() },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = headerAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isRegistrationForm) Icons.Rounded.PersonAdd else Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (activeSection == AuthPortalSection.NEW_ACCOUNT) {
                        TextButton(
                            onClick = {
                                isCreateAccountMode = !isCreateAccountMode
                                onClearError()
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .minimumInteractiveComponentSize()
                                .testTag("auth_toggle_personal_mode")
                        ) {
                            Text(
                                text = if (isCreateAccountMode) {
                                    strings.personalLoginModeLabel
                                } else {
                                    strings.backToRegisterModeLabel
                                },
                                color = LoginAccentCyan,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact offline guarantee pill
            Surface(
                color = Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = LoginAccentEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.offlineBannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = LoginSoftSlate
                    )
                }
            }
        }
    }
}

