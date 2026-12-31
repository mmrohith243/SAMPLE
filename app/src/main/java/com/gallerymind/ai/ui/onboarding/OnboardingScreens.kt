package com.gallerymind.ai.ui.onboarding

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.gallerymind.ai.R
import com.gallerymind.ai.core.permissions.MediaAccessLevel
import com.gallerymind.ai.core.permissions.PermissionHelper
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.ButtonVisualState
import com.gallerymind.ai.ui.components.CalendarComponent
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.GalleryMindLogo
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientAIButton
import com.gallerymind.ai.ui.components.LoadingDots
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.theme.BluePrimaryLight
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.CyanAccent
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * SCREEN 01 — SPLASH SCREEN
 */
@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateNext: (destinationIsHome: Boolean) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "splashPulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulseScale"
    )
    LaunchedEffect(Unit) {
        visible = true
        delay(1400L)
        onNavigateNext(onboardingCompleted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGradientBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // 4 concentric transparent circles matching Figma
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center.copy(y = size.height * 0.41f)
            listOf(112.dp, 178.dp, 244.dp, 310.dp).forEach { radius ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.13f),
                    radius = radius.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.weight(0.32f))
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = GmIcons.Scan,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(32.dp)
                        .offset(x = 76.dp, y = (-56).dp)
                        .alpha(0.92f)
                )
                Icon(
                    imageVector = GmIcons.Scan,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(20.dp)
                        .offset(x = (-82).dp, y = 44.dp)
                        .alpha(0.8f)
                )
                GalleryMindLogo(
                    size = 92.dp,
                    cornerRadius = 26.dp,
                    iconSize = 58.dp,
                    showShadow = false,
                    modifier = Modifier
                        .scale(if (visible) pulse else 0.7f)
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                )
            }
            Spacer(Modifier.height(34.dp))
            Text(
                text = "GalleryMind AI",
                style = GmType.SplashTitle,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = GmType.BodyLarge,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.weight(0.45f))
            LoadingDots(dotColor = Color.White)
            Spacer(Modifier.height(48.dp))
        }
    }
}

/**
 * SCREENS 02, 03, 04 — SWIPEABLE ONBOARDING
 */
@Composable
fun OnboardingPagerScreen(
    initialPage: Int = 0,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })
    val scope = rememberCoroutineScope()

    val titles = listOf(
        "Your Memories,\nIntelligently Organised",
        "Turn Screenshots into\nSmart Actions",
        "Never Miss an\nImportant Deadline"
    )
    val descriptions = listOf(
        "Explore your photos, notes and screenshots in collections organised by subject.",
        "Scan an image to find dates and instructions. Review each suggestion before saving it.",
        "Choose when to be reminded and spot calendar conflicts before they interrupt your plans."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        CustomTopAppBar(
            title = "GalleryMind AI",
            onBack = if (pagerState.currentPage > 0) {
                { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }
            } else null,
            trailingText = "Skip",
            onTrailingClick = onSkip
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 10.dp)
            ) {
                // Illustration Card (398dp in Figma scaled nicely for phones)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(372.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(colors.tintBlue)
                ) {
                    when (page) {
                        0 -> SmartGalleryIllustration()
                        1 -> ScreenshotAnalysisIllustration()
                        else -> SmartRemindersIllustration()
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = titles[page],
                    style = GmType.LargeHeading,
                    color = colors.ink
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = descriptions[page],
                    style = GmType.BodyLarge.copy(fontSize = 15.sp),
                    color = colors.caption
                )
                Spacer(Modifier.height(24.dp))
            }
        }

        // Indicator dots & CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding)
                .padding(bottom = 24.dp, top = 8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .width(if (active) 28.dp else 18.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) colors.primaryBlue else colors.disabledBg)
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            GradientAIButton(
                text = if (pagerState.currentPage == 2) "Get Started" else "Next",
                onClick = {
                    if (pagerState.currentPage < 2) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                }
            )
        }
    }
}

@Composable
private fun SmartGalleryIllustration() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.onboard_blossoms),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(136.dp)
                .height(210.dp)
                .offset(x = (-92).dp, y = 26.dp)
                .rotate(-9f)
                .clip(RoundedCornerShape(16.dp))
        )
        Image(
            painter = painterResource(R.drawable.onboard_sunset),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(134.dp)
                .height(222.dp)
                .offset(x = 92.dp, y = (-12).dp)
                .rotate(9f)
                .clip(RoundedCornerShape(16.dp))
        )
        Image(
            painter = painterResource(R.drawable.onboard_lake),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(214.dp)
                .height(254.dp)
                .offset(y = 14.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(5.dp, Color.White, RoundedCornerShape(20.dp))
        )
        Box(
            modifier = Modifier
                .offset(x = 92.dp, y = 112.dp)
                .size(62.dp)
                .clip(CircleShape)
                .background(BrandGradientBrush)
                .border(3.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(GmIcons.Scan, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun ScreenshotAnalysisIllustration() {
    val colors = GalleryMindTokens.colors
    val scanOffset by rememberInfiniteTransition(label = "scanLine").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanY"
    )
    Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        // Notice mockup card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .offset(y = 32.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.docBlueBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BluePrimaryLight)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("CS  •  Vision", style = GmType.Label, color = Color.White)
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Computer Vision  /  Assignment", style = GmType.CardTitle, color = colors.ink)
                Spacer(Modifier.height(10.dp))
                Text("Submit the Computer Vision assignment on or before", style = GmType.Body, color = colors.ink)
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.highlightBlueStrong)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("18 January 2027 at 5 PM.", style = GmType.Label, color = colors.primaryBlue)
                }
            }
        }
        // Animated cyan scanning line (lambda offset avoids recomposition per frame)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .offset { IntOffset(0, (74.dp + (120.dp * scanOffset)).roundToPx()) }
                .clip(RoundedCornerShape(2.dp))
                .background(CyanAccent)
        )
        // Extracted suggested task card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(GmIcons.Tasks, null, tint = colors.positive, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Suggested task", style = GmType.Caption, color = colors.aiPurple)
                    Spacer(Modifier.height(2.dp))
                    Text("Computer Vision Assignment", style = GmType.CardTitle, color = colors.ink)
                }
            }
        }
    }
}

@Composable
private fun SmartRemindersIllustration() {
    Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        CalendarComponent(
            displayedMonth = YearMonth.of(2027, 1),
            selectedDate = LocalDate.of(2027, 1, 17),
            onSelectDate = {},
            onPrevMonth = {},
            onNextMonth = {},
            indicatorColors = mapOf(
                LocalDate.of(2027, 1, 18) to listOf(Color(0xFFEF4444)),
                LocalDate.of(2027, 1, 20) to listOf(Color(0xFF7C3AED)),
                LocalDate.of(2027, 1, 22) to listOf(Color(0xFF7C3AED)),
            ),
            modifier = Modifier
                .scale(0.88f)
                .offset(y = (-18).dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 6.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(BrandGradientBrush)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(GmIcons.Bell, null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Assignment due tomorrow", style = GmType.CardTitle.copy(fontSize = 16.sp), color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("18 January  •  5 PM", style = GmType.Body, color = Color.White.copy(alpha = 0.9f))
            }
            Icon(GmIcons.Check, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * SCREEN 05 — WELCOME AND PERSONALISATION
 */
@Composable
fun WelcomeScreen(
    initialName: String,
    initialRole: String,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onContinue: (name: String, role: String) -> Unit,
    onSkipPersonalisation: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var displayName by remember(initialName) { mutableStateOf(initialName) }
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole.ifBlank { "Student" }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        CustomTopAppBar(
            title = "Welcome",
            onBack = onBack,
            trailingIcon = GmIcons.Scan,
            onTrailingClick = onOpenScan
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 16.dp)
        ) {
            GalleryMindLogo()
            Spacer(Modifier.height(28.dp))
            Text("Welcome to\nGalleryMind AI", style = GmType.LargeHeading, color = colors.ink)
            Spacer(Modifier.height(12.dp))
            Text(
                "Personalise your gallery on this device.\nYou can use the app without an account.",
                style = GmType.Body,
                color = colors.caption
            )
            Spacer(Modifier.height(22.dp))
            CustomTextField(
                label = "Display name",
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = "Enter your name (e.g., Rohit)"
            )
            Spacer(Modifier.height(20.dp))
            Text("I’m a", style = GmType.SectionHeading, color = colors.ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = "Student",
                    selected = selectedRole == "Student",
                    onClick = { selectedRole = "Student" },
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Professional",
                    selected = selectedRole == "Professional",
                    onClick = { selectedRole = "Professional" },
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(36.dp))
            GradientAIButton(
                text = "Continue",
                onClick = { onContinue(displayName.trim(), selectedRole) }
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = "Continue without personalisation",
                onClick = onSkipPersonalisation
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Your preferences stay on this device.",
                style = GmType.Supporting,
                color = colors.caption
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * SCREEN 06 — PERMISSIONS
 */
@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onOpenPrivacyControls: () -> Unit,
    onMediaPermissionGranted: () -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors
    var refreshTick by remember { mutableIntStateOf(0) }

    val mediaAccess = remember(refreshTick) { PermissionHelper.getMediaAccessLevel(context) }
    val notifGranted = remember(refreshTick) { PermissionHelper.hasNotificationPermission(context) }
    val cameraGranted = remember(refreshTick) { PermissionHelper.hasCameraPermission(context) }

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
        if (PermissionHelper.getMediaAccessLevel(context) != MediaAccessLevel.NONE) {
            onMediaPermissionGranted()
        }
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        CustomTopAppBar(title = "Permissions", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp)
        ) {
            Text("You're in Control", style = GmType.LargeHeading, color = colors.ink)
            Spacer(Modifier.height(10.dp))
            Text(
                "Grant access only when you need it. You can change these choices later in Settings.",
                style = GmType.Body,
                color = colors.caption
            )
            Spacer(Modifier.height(22.dp))

            PermissionCard(
                title = "Selected photos and videos",
                subtitle = when (mediaAccess) {
                    MediaAccessLevel.FULL -> "Full gallery access granted"
                    MediaAccessLevel.LIMITED_SELECTED -> "Selected photos access granted"
                    MediaAccessLevel.NONE -> "Organise chosen images"
                },
                icon = GmIcons.Gallery,
                isGranted = mediaAccess != MediaAccessLevel.NONE,
                onAllow = { mediaLauncher.launch(PermissionHelper.mediaPermissions()) }
            )
            Spacer(Modifier.height(12.dp))
            PermissionCard(
                title = "Notifications",
                subtitle = if (notifGranted) "Deadline alerts enabled" else "Receive deadline alerts",
                icon = GmIcons.Bell,
                isGranted = notifGranted,
                onAllow = {
                    val perm = PermissionHelper.notificationPermission()
                    if (perm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(perm)
                    } else {
                        refreshTick++
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            PermissionCard(
                title = "Camera",
                subtitle = if (cameraGranted) "Ready to scan notices" else "Scan a new notice",
                icon = GmIcons.Camera,
                isGranted = cameraGranted,
                onAllow = { cameraLauncher.launch(android.Manifest.permission.CAMERA) }
            )
            Spacer(Modifier.height(18.dp))
            val summary = if (mediaAccess == MediaAccessLevel.NONE && !notifGranted && !cameraGranted) {
                "All permissions are optional and currently off. You can still use Photo Picker to scan individual images."
            } else {
                "You can revoke or refine permissions anytime from system Settings."
            }
            Text(summary, style = GmType.Supporting, color = colors.caption)
            if (mediaAccess == MediaAccessLevel.NONE || !notifGranted || !cameraGranted) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Denied a permission? Open app settings anytime →",
                    style = GmType.Label,
                    color = colors.primaryBlue,
                    modifier = Modifier.clickable { PermissionHelper.openAppSettings(context) }
                )
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(text = "Continue", onClick = onContinue)
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = "Manage later", onClick = onContinue)
            Spacer(Modifier.height(16.dp))
            ActionRow(
                title = "Privacy controls",
                subtitle = "Review how analysis works",
                icon = GmIcons.Shield,
                onClick = onOpenPrivacyControls
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isGranted: Boolean,
    onAllow: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    ActionRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = if (isGranted) colors.positive else colors.primaryBlue,
        iconBgColor = if (isGranted) colors.alertGreenBg else colors.tintBlue,
        showChevron = false,
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isGranted) colors.alertGreenBg else BluePrimaryLight)
                    .clickable(enabled = !isGranted, onClick = onAllow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isGranted) "Allowed" else "Allow",
                    style = GmType.Label,
                    color = if (isGranted) colors.positive else Color.White
                )
            }
        }
    )
}
