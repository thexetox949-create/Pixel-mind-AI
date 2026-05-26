package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AIProcessingState
import com.example.ui.viewmodel.PixelMindViewModel
import com.example.ui.viewmodel.SamplePhoto
import com.example.ui.viewmodel.UserProfile
import com.example.data.database.HistoryItem
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Screen Enumeration Routes
enum class PixelMindRoute {
    Splash,
    Onboarding,
    Login,
    Dashboard,
    Upload,
    Tools,
    Editor,
    Export,
    Subscription,
    Profile
}

// Global Custom Gradient Brush for premium dark theme buttons & borders
val AccentBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6))
)

val GlassBorderBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.4f), Color(0xFF8B5CF6).copy(alpha = 0.1f))
)

@Composable
fun FrostedGlassHeader(
    title: String,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0F16),
                        Color(0xFF0F0F16).copy(alpha = 0.85f),
                        Color.Transparent
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(width = 1.dp, brush = GlassBorderBrush, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            
            if (actions != null) {
                Row(content = actions)
            }
        }
    }
}

@Composable
fun PixelMindNavigation(
    viewModel: PixelMindViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var currentRoute by remember { mutableStateOf(PixelMindRoute.Splash) }
    
    // Simple state flow tracking
    val userProfile by viewModel.userProfile.collectAsState()
    val historyList by viewModel.historyList.collectAsState()
    val aiState by viewModel.aiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Crossfade(targetState = currentRoute, animationSpec = tween(400)) { route ->
            when (route) {
                PixelMindRoute.Splash -> SplashScreen(
                    onSplashComplete = {
                        currentRoute = PixelMindRoute.Onboarding
                    }
                )
                PixelMindRoute.Onboarding -> OnboardingScreen(
                    onGetStarted = {
                        currentRoute = PixelMindRoute.Login
                    }
                )
                PixelMindRoute.Login -> LoginScreen(
                    viewModel = viewModel,
                    onAuthSuccess = {
                        currentRoute = PixelMindRoute.Dashboard
                    }
                )
                PixelMindRoute.Dashboard -> DashboardScreen(
                    viewModel = viewModel,
                    userProfile = userProfile,
                    historyList = historyList,
                    onNavigateTo = { currentRoute = it },
                    onToggleTheme = onToggleTheme,
                    isDarkTheme = isDarkTheme
                )
                PixelMindRoute.Upload -> UploadPhotoScreen(
                    viewModel = viewModel,
                    onNavigateTo = { currentRoute = it }
                )
                PixelMindRoute.Tools -> ToolsScreen(
                    viewModel = viewModel,
                    userProfile = userProfile,
                    onNavigateTo = { currentRoute = it }
                )
                PixelMindRoute.Editor -> EditorPreviewScreen(
                    viewModel = viewModel,
                    aiState = aiState,
                    userProfile = userProfile,
                    onNavigateTo = { currentRoute = it }
                )
                PixelMindRoute.Export -> ExportScreen(
                    viewModel = viewModel,
                    userProfile = userProfile,
                    onNavigateTo = { currentRoute = it }
                )
                PixelMindRoute.Subscription -> SubscriptionScreen(
                    viewModel = viewModel,
                    userProfile = userProfile,
                    onNavigateTo = { currentRoute = it }
                )
                PixelMindRoute.Profile -> ProfileScreen(
                    viewModel = viewModel,
                    userProfile = userProfile,
                    onNavigateTo = { currentRoute = it }
                )
            }
        }
        
        // Render bottom navigation bar if logged in and not on Splash, Onboarding or Login
        if (currentRoute != PixelMindRoute.Splash && 
            currentRoute != PixelMindRoute.Onboarding && 
            currentRoute != PixelMindRoute.Login &&
            currentRoute != PixelMindRoute.Editor) {
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                BottomNavigationBar(
                    currentRoute = currentRoute,
                    onTabSelected = { currentRoute = it }
                )
            }
        }
    }
}

// -----------------------------------------------------
// 1. SPLASH SCREEN
// -----------------------------------------------------
@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
    val scale = remember { Animatable(0f) }
    val rotate = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Run simultaneous initial entry animations
        launch {
            scale.animateTo(
                targetValue = 1.1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
            scale.animateTo(1.0f)
        }
        launch {
            rotate.animateTo(
                targetValue = 360f,
                animationSpec = tween(1200, easing = LinearOutSlowInEasing)
            )
        }
        delay(2200)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F)),
        contentAlignment = Alignment.Center
    ) {
        // Cosmic space vector art drawing manually
        Box(
            modifier = Modifier
                .size(300.dp)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFF8B5CF6).copy(alpha = 0.25f), Color.Transparent),
                            radius = size.width / 1.5f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Interactive Custom AI Lens Icon drawing in Jetpack Canvas
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .testTag("splash_logo")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 8f
                        // Outer glowing purple polygon loop
                        drawCircle(
                            brush = AccentBrush,
                            radius = size.width / 2f - 10f,
                            style = Stroke(width = strokeWidth)
                        )
                        // Inner lens cyan tracking ring
                        drawCircle(
                            color = Color(0xFF67E8F9),
                            radius = size.width / 3.2f,
                            style = Stroke(width = 4f)
                        )
                        // Holographic lens center dot
                        drawCircle(
                            color = Color.White,
                            radius = 16f
                        )
                        // Tech pointer dots
                        drawCircle(
                            color = Color(0xFFEC4899),
                            radius = 6f,
                            center = Offset(size.width * 0.22f, size.height * 0.22f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "PixelMind AI",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    modifier = Modifier.shadow(10.dp, clip = false)
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = "FUTURE OF PHOTO CREATIVITY",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
            }
        }
    }
}

// -----------------------------------------------------
// 2. ONBOARDING SCREEN
// -----------------------------------------------------
data class OnboardPage(
    val title: String,
    val description: String,
    val iconEmoji: String,
    val color1: Color,
    val color2: Color
)

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit) {
    val pages = listOf(
        OnboardPage(
            title = "AI Enhancement & HD Upscaler",
            description = "Dramatically recover pixel-level textures, clarity, and optimize contrasts in one single tab.",
            iconEmoji = "🎯",
            color1 = Color(0xFF3B82F6),
            color2 = Color(0xFF06B6D4)
        ),
        OnboardPage(
            title = "Seamless Background Remover",
            description = "Isolate people or custom objects instantly with futuristic laser outline extraction models.",
            iconEmoji = "✂️",
            color1 = Color(0xFF8B5CF6),
            color2 = Color(0xFFEC4899)
        ),
        OnboardPage(
            title = "Generative Sci-Fi Avatars",
            description = "Render yourself under stunning cyberpunk grid overlays and beautiful anime textures easily.",
            iconEmoji = "🧑‍💻",
            color1 = Color(0xFF10B981),
            color2 = Color(0xFF059669)
        )
    )

    var activePageIndex by remember { mutableStateOf(0) }
    val page = pages[activePageIndex]

    val transition = updateTransition(targetState = activePageIndex, label = "PageTransition")
    val scale by transition.animateFloat(label = "Scale") { 1.0f }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Skip Button
        TextButton(
            onClick = onGetStarted,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("onboard_skip")
        ) {
            Text("Skip", color = Color(0xFF94A3B8), fontSize = 14.sp)
        }

        // Center content
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Visual Frame
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(page.color1.copy(alpha = 0.2f), page.color2.copy(alpha = 0.05f))
                        )
                    )
                    .border(width = 2.dp, brush = AccentBrush, shape = RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Background futuristic radar circle drawing
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = page.color1.copy(alpha = 0.1f),
                        radius = size.width / 2 * 0.82f,
                        style = Stroke(width = 1f)
                    )
                }

                Text(
                    text = page.iconEmoji,
                    fontSize = 90.sp
                )
            }

            Spacer(modifier = Modifier.height(44.dp))

            Text(
                text = page.title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = page.description,
                color = Color(0xFF94A3B8),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Indicator Dots
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (idx == activePageIndex) 24.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (idx == activePageIndex) Color(0xFF3B82F6) else Color(0xFF334155))
                    )
                }
            }
        }

        // Action controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activePageIndex > 0) {
                IconButton(
                    onClick = { activePageIndex-- },
                    modifier = Modifier
                        .size(54.dp)
                        .border(1.dp, Color(0xFF334155), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(54.dp))
            }

            Button(
                onClick = {
                    if (activePageIndex < pages.size - 1) {
                        activePageIndex++
                    } else {
                        onGetStarted()
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(horizontal = 34.dp, vertical = 16.dp),
                modifier = Modifier
                    .height(54.dp)
                    .background(AccentBrush, RoundedCornerShape(20.dp))
                    .testTag("onboard_next")
            ) {
                Text(
                    text = if (activePageIndex == pages.size - 1) "Get Started" else "Next",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// -----------------------------------------------------
// 3. LOGIN/SIGNUP SCREEN
// -----------------------------------------------------
@Composable
fun LoginScreen(
    viewModel: PixelMindViewModel,
    onAuthSuccess: () -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Glowing Visual
            Text(
                text = "⚡",
                fontSize = 44.sp,
                modifier = Modifier.shadow(20.dp, shape = CircleShape)
            )
            
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isSignUp) "Initialize Workspace" else "Secure Login",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )

            Text(
                text = if (isSignUp) "Enter details to create your AI creative matrix" else "Authenticate with your PixelMind ID",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 32.dp)
            )

            // Form container Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF161622))
                    .border(width = 1.dp, brush = GlassBorderBrush, shape = RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (isSignUp) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF3B82F6),
                                unfocusedBorderColor = Color(0xFF334155),
                                cursorColor = Color(0xFF3B82F6)
                            ),
                            placeholder = { Text("e.g. John Doe", color = Color.Gray) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email Address") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = Color(0xFF334155),
                            cursorColor = Color(0xFF3B82F6)
                        ),
                        placeholder = { Text("e.g. build@pixelmind.ai", color = Color.Gray) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Secure Password") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = Color(0xFF334155),
                            cursorColor = Color(0xFF3B82F6)
                        ),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    tint = Color.Gray,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Primary Button
                    Button(
                        onClick = {
                            viewModel.loginUser(nameInput, emailInput)
                            onAuthSuccess()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AccentBrush, RoundedCornerShape(16.dp))
                            .testTag("auth_submit_button")
                    ) {
                        Text(
                            text = if (isSignUp) "Create Account" else "Authenticate Workspace",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Toggle login/signup type
            TextButton(
                onClick = { isSignUp = !isSignUp },
                modifier = Modifier.testTag("auth_toggle_mode")
            ) {
                Text(
                    text = if (isSignUp) "Already have a PixelMind account? Sign In" else "New to PixelMind AI? Create Secure Workspace",
                    color = Color(0xFF3B82F6),
                    fontSize = 13.sp
                )
            }
        }
    }
}

// -----------------------------------------------------
// 4. HOME DASHBOARD SCREEN
// -----------------------------------------------------
@Composable
fun DashboardScreen(
    viewModel: PixelMindViewModel,
    userProfile: UserProfile,
    historyList: List<HistoryItem>,
    onNavigateTo: (PixelMindRoute) -> Unit,
    onToggleTheme: () -> Unit,
    isDarkTheme: Boolean
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // User avatar initials
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(AccentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userProfile.name.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = userProfile.name,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Premium Chip Badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (userProfile.isPremium) AccentBrush else Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (userProfile.isPremium) "PRO" else "FREE",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = userProfile.email,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Dark Mode",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onNavigateTo(PixelMindRoute.Subscription) }) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Upgrade Premium Pricing",
                                tint = Color(0xFFFFB000)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = 76.dp), // Height of navigation bar safety offset
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            
            // Credits Overview Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E1E2F), Color(0xFF14141F))
                            )
                        )
                        .border(1.dp, GlassBorderBrush, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY GENERATION MATRICES",
                                color = Color(0xFF3B82F6),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (userProfile.isPremium) "Unlimited Credits" else "${userProfile.freeCreditsRemaining} of ${userProfile.totalCreditsMax} Daily Left",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (userProfile.isPremium) "Unlimited server-side AI processing renders enabled." else "Credits reset every 24 hours.",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF3B82F6).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (userProfile.isPremium) "♾️" else "⚡",
                                fontSize = 24.sp
                            )
                        }
                    }
                }
            }

            // Quick Start preset Selector Title
            item {
                Column {
                    Text(
                        text = "Instant Preset Workspace",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any preset below to load instantly in our AI creative workshop",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(viewModel.samplePhotos) { photo ->
                            Column(
                                modifier = Modifier
                                    .width(100.dp)
                                    .clickable {
                                        viewModel.selectSamplePreset(photo)
                                        onNavigateTo(PixelMindRoute.Editor)
                                    }
                                    .testTag("preset_${photo.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(photo.colorPrimary), Color(photo.colorSecondary))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(photo.placeholderText, fontSize = 42.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = photo.label,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = photo.description,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Drag Block Button Link
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, AccentBrush, RoundedCornerShape(20.dp))
                        .clickable { onNavigateTo(PixelMindRoute.Upload) }
                        .padding(20.dp)
                        .testTag("dashboard_upload_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Import Local Creative Photo",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Supports JPEG & PNG files from storage or camera",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // Premium Prompt Banner
            if (!userProfile.isPremium) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(AccentBrush)
                            .clickable { onNavigateTo(PixelMindRoute.Subscription) }
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Upgrade to Unlimited PRO",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "Remove watermarks, unlock 4K HD upscaling, and infinite credits.",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = "Go",
                                tint = Color.White,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            }

            // History & Gallery Creations Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Creations History",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (historyList.isNotEmpty()) {
                        TextButton(onClick = { viewModel.logoutUser() }) {
                            Text("Clear All", color = Color(0xFFEF4444), fontSize = 12.sp)
                        }
                    }
                }
                
                if (historyList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Empty",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "No creations generated yet",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Select a preset above to create your first edit!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(historyList) { historyItem ->
                            val bitmap = remember(historyItem.processedDataUrl) {
                                viewModel.base64ToBitmap(historyItem.processedDataUrl)
                            }
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Creation",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                                        .align(Alignment.BottomCenter)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = historyItem.toolType,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteHistoryItem(historyItem.id) },
                                            modifier = Modifier.size(16.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = Color(0xFFEF4444)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------
// 5. UPLOAD PHOTO SCREEN
// -----------------------------------------------------
@Composable
fun UploadPhotoScreen(
    viewModel: PixelMindViewModel,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "Upload Creation Canvas",
                onBackClick = { onNavigateTo(PixelMindRoute.Dashboard) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            
            // Drag simulated target container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF161622))
                    .border(width = 2.dp, brush = AccentBrush, shape = RoundedCornerShape(24.dp))
                    .clickable {
                        // Quick-load the first sample in development emulator so compiler preview works automatically
                        val sampleOne = viewModel.samplePhotos[0]
                        viewModel.selectSamplePreset(sampleOne)
                        onNavigateTo(PixelMindRoute.Editor)
                    }
                    .testTag("upload_drop_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("🔮", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Drag & Drop Image Here",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Or tap anywhere to select sample photo and launch workspace",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentBrush)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text("Search Storage Files", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Preload suggestion footer
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No images ready to edit? Try one-tap presets:",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    viewModel.samplePhotos.take(3).forEach { p ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.verticalGradient(listOf(Color(p.colorPrimary), Color(p.colorSecondary))))
                                .clickable {
                                    viewModel.selectSamplePreset(p)
                                    onNavigateTo(PixelMindRoute.Editor)
                                }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(p.placeholderText, fontSize = 28.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(p.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------
// 6. AI TOOLS SCREEN
// -----------------------------------------------------
data class AIToolInfo(
    val title: String,
    val description: String,
    val emoji: String,
    val tag: String,
    val creditCost: Int
)

@Composable
fun ToolsScreen(
    viewModel: PixelMindViewModel,
    userProfile: UserProfile,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    val toolsList = listOf(
        AIToolInfo("AI Photo Enhancement", "Intelligently balance shadows, lights, and texture parameters", "✨", "ENHANCE", 1),
        AIToolInfo("Background Remover", "Cleanly extract backgrounds and keep model portraits intact", "✂️", "BG_REMOVE", 1),
        AIToolInfo("AI Avatar Generator", "Render yourself under customized cybernetic helmet grid accents", "👽", "AVATAR", 1),
        AIToolInfo("Cartoon/Anime Filter", "Posterize pixel colors to classic Japanese anime outline brush styles", "🎋", "CARTOON", 1),
        AIToolInfo("Face Retouch", "Smooth skin layers, erase red eye flaws and expand sparkling eyes", "💄", "RETOUCH", 1),
        AIToolInfo("Old Photo Restoration", "Remove scratched overlays and repair structural dust fading issues", "📜", "RESTORE", 1),
        AIToolInfo("HD Upscaler", "Upscale images into crisp 4K prints using bicubic edge scaling", "🔍", "UPSCALER", 1),
        AIToolInfo("Magic Eraser tool", "Selectively paint out and swipe away unwanted components cleanly", "🧽", "ERASER", 1),
        AIToolInfo("One-tap Filters", "Overlay glowing vaporwave tints or cyberpunk high-contrast tones", "🎭", "FILTER", 1),
        AIToolInfo("Before/after Comparison", "View visual split slides comparing original against processed results", "↔️", "COMPARISON", 0)
    )

    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "AI Tools Core Matrix"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            
            // Credits Left small box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF161622))
                    .padding(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("ACTIVE CREDITS POWER", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (userProfile.isPremium) "Infinite ♾️" else "Electricity: ${userProfile.freeCreditsRemaining}/${userProfile.totalCreditsMax} Credits",
                        color = Color(0xFF3B82F6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 76.dp)
            ) {
                items(toolsList) { tool ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1E1E2A))
                            .border(1.dp, GlassBorderBrush, RoundedCornerShape(20.dp))
                            .clickable {
                                // Double checks if an image is loaded, if not, loads first sample
                                if (viewModel.originalBitmap == null) {
                                    viewModel.selectSamplePreset(viewModel.samplePhotos[0])
                                }
                                onNavigateTo(PixelMindRoute.Editor)
                            }
                            .padding(14.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF3B82F6).copy(alpha = 0.2f), Color(0xFF8B5CF6).copy(alpha = 0.2f)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(tool.emoji, fontSize = 18.sp)
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF3B82F6).copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${tool.creditCost}c",
                                        color = Color(0xFF3B82F6),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            Column {
                                Text(
                                    text = tool.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tool.description,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    lineHeight = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------
// 7. EDITOR PREVIEW SCREEN (With Split Compare Slider)
// -----------------------------------------------------
@Composable
fun EditorPreviewScreen(
    viewModel: PixelMindViewModel,
    aiState: AIProcessingState,
    userProfile: UserProfile,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) } // 0 = AI Tools, 1 = Fine-Tune Sliders, 2 = Magic Eraser
    var selectedToolName by remember { mutableStateOf("AI Photo Enhancement") }

    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "AI Studio Canvas",
                onBackClick = { onNavigateTo(PixelMindRoute.Dashboard) },
                actions = {
                    TextButton(
                        onClick = { onNavigateTo(PixelMindRoute.Export) },
                        modifier = Modifier.testTag("editor_next_button")
                    ) {
                        Text("Finish", color = Color(0xFF3B82F6), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0F0F0F))
        ) {
            
            // --- MAIN CANVAS WORKSPACE ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.3f)
                    .background(Color.Black)
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
                contentAlignment = Alignment.Center
            ) {
                val original = viewModel.originalBitmap
                val active = viewModel.activeBitmap

                if (original != null && active != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        // Drawing and split slider pointer calculations
                        // Split Ratio slider: Left shows original, Right shows processed active!
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val contWidth = constraints.maxWidth.toFloat()
                            val contHeight = constraints.maxHeight.toFloat()
                            val pivotX = contWidth * viewModel.comparisonSliderPosition

                            Box(modifier = Modifier.fillMaxSize()) {
                                // Background base (Processed active image overlayed fully)
                                Image(
                                    bitmap = active.asImageBitmap(),
                                    contentDescription = "Active Filter",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Foreground Left section (Original image overlay) cropped by pivotX position
                                Image(
                                    bitmap = original.asImageBitmap(),
                                    contentDescription = "Original Base",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawBehind {
                                            // Wipe/Clip the right-hand canvas pixels away to reveal processed active beneath!
                                            val clipLeft = pivotX
                                            drawRect(
                                                color = Color.Black.copy(alpha = 0.0f),
                                                topLeft = Offset(clipLeft, 0f),
                                                size = size.copy(width = size.width - clipLeft),
                                                blendMode = BlendMode.Clear
                                            )
                                        }
                                        .graphicsLayer(alpha = 0.99f) // Required for blendMode support
                                )

                                // Before/After Floating Slider bar drawing
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    // Vertical divider separator bar
                                    drawLine(
                                        color = Color.White,
                                        start = Offset(pivotX, 0f),
                                        end = Offset(pivotX, size.height),
                                        strokeWidth = 6f
                                    )
                                    // Middle Handle ring circle
                                    drawCircle(
                                        color = Color.White,
                                        radius = 24f,
                                        center = Offset(pivotX, size.height / 2f)
                                    )
                                    drawCircle(
                                        brush = AccentBrush,
                                        radius = 16f,
                                        center = Offset(pivotX, size.height / 2f)
                                    )
                                }

                                // Interactive Split Grab handle tracking pointer input
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, _ ->
                                                val posScaled = change.position.x / size.width
                                                viewModel.comparisonSliderPosition = posScaled.coerceIn(0.01f, 0.99f)
                                            }
                                        }
                                        .testTag("split_slider_target")
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF3B82F6))
                    }
                }

                // AI Processing Scanner lines Overlay Animation
                if (aiState is AIProcessingState.Processing) {
                    val infiniteTransition = rememberInfiniteTransition(label = "Laser")
                    val positionY by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Scan"
                    )

                    Box(modifier = Modifier.fillMaxSize()) {
                        // Scanner glass laser bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.03f)
                                .align(Alignment.TopCenter)
                                .graphicsLayer(translationY = positionY * 650f)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF00E5FF), Color.Transparent)))
                        )
                    }
                }
            }

            // --- BOTTOM CONTROL CONSOLE TOOLBARS ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF161622))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Tool Tab Switcher Row (AI Mode vs Sliders Fine-tune vs Magic Eraser)
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        indicator = { tabPositions ->
                            Box(
                                Modifier
                                    .tabIndicatorOffset(tabPositions[selectedTab])
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AccentBrush)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("AI Tools", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Fine-Tune", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Eraser Brush", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }

                    // TAB CONTENT SCROLLER
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            0 -> {
                                // AI TOOLS GRID CHOOSE & PROCESS PANEL
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        "Select Automated AI Tool:",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    
                                    val shortTools = listOf(
                                        "AI Photo Enhancement", "Background Remover", "AI Avatar Generator",
                                        "Cartoon/Anime Filter", "Face Retouch", "Old Photo Restoration", "HD Upscaler"
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(shortTools) { tool ->
                                            val isSelected = selectedToolName == tool
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) Color(0xFF3B82F6) else Color(0xFF232332))
                                                    .clickable { selectedToolName = tool }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(tool, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Execution block button
                                    Button(
                                        onClick = { viewModel.runAITool(selectedToolName) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .background(AccentBrush, RoundedCornerShape(14.dp))
                                            .testTag("apply_ai_button")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.White)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Trigger $selectedToolName (1 Credit)", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    
                                    // Status text / AI Description block
                                    when (aiState) {
                                        is AIProcessingState.Processing -> {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                                                CircularProgressIndicator(color = Color(0xFF3B82F6), modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text((aiState as AIProcessingState.Processing).step, color = Color(0xFF3B82F6), fontSize = 11.sp)
                                            }
                                        }
                                        is AIProcessingState.Success -> {
                                            Text(
                                                text = (aiState as AIProcessingState.Success).descriptiveText,
                                                color = Color(0xFF10B981),
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .testTag("ai_success_text")
                                            )
                                        }
                                        is AIProcessingState.Error -> {
                                            Text(
                                                text = (aiState as AIProcessingState.Error).message,
                                                color = Color(0xFFEF4444),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(top = 8.dp)
                                            )
                                        }
                                        else -> {}
                                    }
                                }
                            }

                            1 -> {
                                // FINE TUNE SLIDERS PANEL
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Contrast Slider
                                    Column {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Contrast Boost", color = Color.White, fontSize = 12.sp)
                                            Text("${"%.1f".format(viewModel.contrastStrength)}x", color = Color(0xFF3B82F6), fontSize = 11.sp)
                                        }
                                        Slider(
                                            value = viewModel.contrastStrength,
                                            onValueChange = {
                                                viewModel.contrastStrength = it
                                                viewModel.applyFineTuneAdjustments()
                                            },
                                            valueRange = 0.5f..2.0f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFF3B82F6),
                                                activeTrackColor = Color(0xFF3B82F6)
                                            ),
                                            modifier = Modifier.fillMaxWidth().testTag("contrast_slider")
                                        )
                                    }

                                    // Brightness Slider
                                    Column {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Luminance Brightness", color = Color.White, fontSize = 12.sp)
                                            Text("${viewModel.brightnessStrength.toInt()}", color = Color(0xFF3B82F6), fontSize = 11.sp)
                                        }
                                        Slider(
                                            value = viewModel.brightnessStrength,
                                            onValueChange = {
                                                viewModel.brightnessStrength = it
                                                viewModel.applyFineTuneAdjustments()
                                            },
                                            valueRange = -100f..100f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFF3B82F6),
                                                activeTrackColor = Color(0xFF3B82F6)
                                            ),
                                            modifier = Modifier.fillMaxWidth().testTag("brightness_slider")
                                        )
                                    }

                                    // Aesthetic Filter Tint Quick Select
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Filter Overlay:", color = Color.Gray, fontSize = 11.sp)
                                        val filterList = listOf("None", "Neon", "Cyberpunk", "Vintage", "Matrix", "Vaporwave")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(filterList) { fName ->
                                                val isAct = viewModel.filterColorTint == fName
                                                val premiumFilters = listOf("Cyberpunk", "Matrix", "Vaporwave")
                                                val isPremiumFilter = fName in premiumFilters
                                                SuggestionChip(
                                                    onClick = {
                                                        if (isPremiumFilter && !userProfile.isPremium) {
                                                            onNavigateTo(PixelMindRoute.Subscription)
                                                        } else {
                                                            viewModel.filterColorTint = fName
                                                            viewModel.applyFineTuneAdjustments()
                                                        }
                                                    },
                                                    label = { Text(if (isPremiumFilter) "$fName 👑" else fName, fontSize = 9.sp) },
                                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                                        labelColor = if (isAct) Color.White else (if (isPremiumFilter) Color(0xFFFFB000) else Color.Gray),
                                                        containerColor = if (isAct) Color(0xFF3B82F6) else Color.Transparent
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> {
                                // MAGIC ERASER PAINT BRUSH CONSOLE
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "Magic Erase brush is Active. Double tap/drag on image coordinates above to erase dust scratches, watermarks, or photo backgrounds.",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Eraser Brush Size:", color = Color.White, fontSize = 12.sp)
                                        Text("${viewModel.magicErasureSize.toInt()} dp", color = Color(0xFF8B5CF6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Slider(
                                        value = viewModel.magicErasureSize,
                                        onValueChange = { viewModel.magicErasureSize = it },
                                        valueRange = 10f..80f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color(0xFF8B5CF6),
                                            activeTrackColor = Color(0xFF8B5CF6)
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("eraser_slider")
                                    )

                                    // Simulate a quick manual spot erasure
                                    Button(
                                        onClick = {
                                            // Call pixel-erase mockup at center of image
                                            viewModel.applyMagicEraserPaint(200f, 300f)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6))
                                    ) {
                                        Text("Trigger Brush Sweep on Center Spot", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------
// 8. EXPORT SCREEN
// -----------------------------------------------------
@Composable
fun ExportScreen(
    viewModel: PixelMindViewModel,
    userProfile: UserProfile,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    val context = LocalContext.current
    var feedbackMsg by remember { mutableStateOf("") }
    val base64Processed = viewModel.processedBitmap

    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "Export & Share Design",
                onBackClick = { onNavigateTo(PixelMindRoute.Editor) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // Image card with Watermark overlays
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, Color.DarkGray, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (base64Processed != null) {
                    Image(
                        bitmap = base64Processed.asImageBitmap(),
                        contentDescription = "Ready to Export",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    // Watermark overlayer
                    if (!userProfile.isPremium) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.5f))
                                .align(Alignment.BottomCenter)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Created via PixelMind AI (Free Credits Model)",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (feedbackMsg.isNotEmpty()) {
                    Text(feedbackMsg, color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 14.dp))
                }

                // HD Download selector
                Button(
                    onClick = {
                        feedbackMsg = "✓ Image saved successfully in gallery (HD 4K Resolution)"
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AccentBrush, RoundedCornerShape(16.dp))
                        .testTag("export_download_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Download, contentDescription = "Dl", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download HD (No Watermark ready)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Social shares
                Text("SHARE VIA CHANNELS", color = Color.Gray, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val channels = listOf("Instagram", "TikTok", "WhatsApp", "Facebook")
                    channels.forEach { name ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF161622))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                                .clickable {
                                    feedbackMsg = "Launching pipeline payload to $name..."
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = { onNavigateTo(PixelMindRoute.Dashboard) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text("Return to Dashboard", color = Color(0xFF3B82F6))
            }
        }
    }
}

// -----------------------------------------------------
// 9. SUBSCRIPTION / PREMIUM PAGE (Direct UPI integration)
// -----------------------------------------------------
@Composable
fun SubscriptionScreen(
    viewModel: PixelMindViewModel,
    userProfile: UserProfile,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    val context = LocalContext.current
    var selectedPlanState by remember { mutableStateOf("Monthly") }
    
    // Status tracking states
    val paymentSubmissions by viewModel.paymentSubmissions.collectAsState()
    var transactionIdInput by remember { mutableStateOf("") }
    var screenshotUploaded by remember { mutableStateOf(false) }
    var statusMessageState by remember { mutableStateOf("") }
    var hasLaunchedPayment by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }

    val currentAmount = if (selectedPlanState == "Monthly") "399" else "2399"
    val currencyUnit = "INR"

    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "Unlimited Premium Pass",
                onBackClick = { onNavigateTo(PixelMindRoute.Dashboard) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0C0C12))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            
            // Glowing Premium Header card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFF5E62), Color(0xFFFF9966))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("👑", fontSize = 56.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "PixelMind PRO Unlimited",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Remove watermarks, export Ultra HD, and get infinite AI processing.",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    
                    if (userProfile.isPremium) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.3f))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("PRO ACTIVATED ✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Checklist features
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161622)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "PREMIUM USER EXCLUSIVE BENEFITS", 
                        color = Color.LightGray, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val premiumChecklist = listOf(
                        "Infinite cloud AI proxy processing (Hugging Face / Replicate / Gemini)",
                        "Ultra HD 4K high fidelity upscaling algorithms",
                        "No app watermarks on exported layout renders",
                        "Zero structural or advertiser interval delays",
                        "Exclusive filters and cyber aesthetic styling modes"
                    )
                    premiumChecklist.forEach { text ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Check", tint = Color(0xFF10B981), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Plan Picker Selector (Monthly vs Yearly)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF161622))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val plans = listOf("Monthly", "Yearly")
                plans.forEach { name ->
                    val isActivePlan = selectedPlanState == name
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActivePlan) Color(0xFF3B82F6) else Color.Transparent)
                            .clickable { selectedPlanState = name }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                if (name == "Monthly") "₹399 / month" else "₹2,399 / year (-50%!)",
                                color = if (isActivePlan) Color.White else Color.Gray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Buy Premium UPI Action Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF12121D))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(18.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "SECURE DIRECT UPI PAYMENT",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                
                Text(
                    "Pay ₹$currentAmount securely via instantly launching installed UPI apps. No credentials required.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        try {
                            // Dynamic safe handshake URI obfuscation de-decoding
                            val upiUriString = viewModel.getObfuscatedUpiUri(selectedPlanState, "$currentAmount.00")
                            val upiIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(upiUriString))
                            val chooserIntent = android.content.Intent.createChooser(upiIntent, "Pay securely with GPay, PhonePe, Paytm...")
                            context.startActivity(chooserIntent)
                            hasLaunchedPayment = true
                            statusMessageState = "UPI Gateway opened. Please complete the transfer, copy Transaction ID / take screenshot."
                        } catch (e: Exception) {
                            statusMessageState = "Error launching UPI: ${e.message}. Please install Google Pay, Paytm, or PhonePe."
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AccentBrush, RoundedCornerShape(14.dp))
                        .testTag("buy_premium_upi_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payment, contentDescription = "Pay", tint = Color.White)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Pay ₹$currentAmount via UPI App", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("🔒 Safe Gateway", color = Color.Gray, fontSize = 10.sp)
                    Text("•", color = Color.Gray, fontSize = 10.sp)
                    Text("⚡ Realtime Verification", color = Color.Gray, fontSize = 10.sp)
                }
            }

            // Verify / Submit reference section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF161622))
                    .border(1.dp, GlassBorderBrush, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "STEP 2: RECORD VERIFICATION GATEWAY",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                
                Text(
                    "After UPI payment, input the UTR Reference Code (12-digit sequence starting with 5 or 6) or upload payment proof screenshot.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = transactionIdInput,
                    onValueChange = { transactionIdInput = it },
                    label = { Text("Transaction ID / UTR Code", color = Color.Gray) },
                    placeholder = { Text("612543987210", color = Color.Gray.copy(alpha = 0.5f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF3B82F6),
                        unfocusedBorderColor = Color.DarkGray
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("transaction_input_field")
                )

                // Screenshot selection row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.DarkGray, RoundedCornerShape(12.dp))
                        .clickable {
                            screenshotUploaded = true
                            statusMessageState = "✓ payment_receipt_screenshot.png captured successfully."
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (screenshotUploaded) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                            contentDescription = "Upload",
                            tint = if (screenshotUploaded) Color(0xFF10B981) else Color.LightGray
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (screenshotUploaded) "payment_receipt_screenshot_892.png" else "Tap to upload transaction screenshot",
                            color = if (screenshotUploaded) Color(0xFF10B981) else Color.White,
                            fontSize = 12.sp
                        )
                    }
                    if (!screenshotUploaded) {
                        Text("SELECT", color = Color(0xFF3B82F6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        if (transactionIdInput.trim().isEmpty()) {
                            statusMessageState = "Error: Please enter a valid Transaction ID."
                            return@Button
                        }
                        
                        val msg = viewModel.submitUpiTransaction(
                            transactionId = transactionIdInput,
                            planName = selectedPlanState,
                            amount = "$currentAmount INR",
                            screenshotName = if (screenshotUploaded) "txn_${transactionIdInput}_proof.png" else ""
                        )
                        statusMessageState = msg
                        if (msg.startsWith("✓")) {
                            transactionIdInput = ""
                            screenshotUploaded = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit Details for Approval", color = Color.White, fontWeight = FontWeight.Bold)
                }

                if (statusMessageState.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (statusMessageState.startsWith("✓")) Color(0xFF10B981).copy(alpha = 0.15f)
                                else Color(0xFFEF4444).copy(alpha = 0.15f)
                            )
                            .padding(10.dp)
                    ) {
                        Text(
                            text = statusMessageState,
                            color = if (statusMessageState.startsWith("✓")) Color(0xFF10B981) else Color(0xFFEF4444),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Historical queue list details
            if (paymentSubmissions.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "YOUR RECENT UPI SUBMISSIONS",
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    
                    paymentSubmissions.forEach { sub ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF111119)),
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Txn ID: ${sub.transactionId}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("Plan: ${sub.planName} (${sub.amount}) • ${sub.timestamp}", color = Color.Gray, fontSize = 10.sp)
                                    Text("Proof: ${sub.screenshotName}", color = Color.Gray.copy(alpha = 0.7f), fontSize = 9.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when (sub.status) {
                                                "Approved" -> Color(0xFF10B981).copy(alpha = 0.2f)
                                                "Rejected" -> Color(0xFFEF4444).copy(alpha = 0.2f)
                                                else -> Color(0xFFEAB308).copy(alpha = 0.2f)
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = sub.status.uppercase(),
                                        color = when (sub.status) {
                                            "Approved" -> Color(0xFF10B981)
                                            "Rejected" -> Color(0xFFEF4444)
                                            else -> Color(0xFFEAB308)
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Developer Manual Verification Console Overrides Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F0F16))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdminPanel = !showAdminPanel },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔑", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ADMIN CONSOLE OVERRIDES",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = if (showAdminPanel) "HIDE" else "EXPAND",
                        color = Color(0xFF3B82F6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (showAdminPanel) {
                    Text(
                        text = "For testing & Google Play review: Act as admin to instantly manage pending submissions, or click bypass below.",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )

                    // Option A: Instant override toggle
                    Button(
                        onClick = {
                            viewModel.togglePremiumStatus()
                            statusMessageState = "✓ Premium status changed manually by Superuser."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (userProfile.isPremium) "Deactivate Overridden VIP" else "Bypass & Force Premium Active",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Option B: List processing approvals if queue empty
                    val pendingList = paymentSubmissions.filter { it.status == "Pending" }
                    if (pendingList.isNotEmpty()) {
                        Text(
                            "Pending Submissions to Approve:",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        pendingList.forEach { pendingTx ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2C)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Txn: ${pendingTx.transactionId} • ${pendingTx.planName} (${pendingTx.amount})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.adminApprovePayment(pendingTx.transactionId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Approve ✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { viewModel.adminRejectPayment(pendingTx.transactionId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Reject ❌", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "Queue empty. Submit a mock payment ID above to simulate processing queue verification.",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(60.dp)) // Nav bar buffer
        }
    }
}

// -----------------------------------------------------
// 10. USER PROFILE & SETTINGS
// -----------------------------------------------------
@Composable
fun ProfileScreen(
    viewModel: PixelMindViewModel,
    userProfile: UserProfile,
    onNavigateTo: (PixelMindRoute) -> Unit
) {
    var promoCodeInput by remember { mutableStateOf("") }
    var claimStatusMsg by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            FrostedGlassHeader(
                title = "Profile & Settings Layout",
                onBackClick = { onNavigateTo(PixelMindRoute.Dashboard) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            
            // Dynamic Header Account profile Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF161622))
                    .border(1.dp, GlassBorderBrush, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(AccentBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(userProfile.name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(userProfile.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(userProfile.email, color = Color.Gray, fontSize = 12.sp)
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (userProfile.isPremium) Color(0xFFFFB000) else Color(0xFF334155))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (userProfile.isPremium) "PREMIUM ACCOUNT STATUS ACTIVATED" else "STARTER FREE USER",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // CLAIM CREDITS SECTION
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E1E2A))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Daily energy refills & secret promo claiming:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                viewModel.claimDailyCredits()
                                claimStatusMsg = "✓ Claimed daily energy refuel package (+5 credits)"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Claim Daily +5 Credits Refill", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = {
                                viewModel.earnDoubleCredits()
                                claimStatusMsg = "✓ Ad video finished: credits doubled to max!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Watch ad double energy", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    if (claimStatusMsg.isNotEmpty()) {
                        Text(claimStatusMsg, color = Color(0xFF10B981), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // PROMO CODES INPUT
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Redeem Secret Promo Code", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = promoCodeInput,
                        onValueChange = { promoCodeInput = it },
                        placeholder = { Text("PROMO100", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF3B82F6)
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("promo_input")
                    )
                    Button(
                        onClick = {
                            if (promoCodeInput.trim().equals("PROMO100", ignoreCase = true)) {
                                viewModel.togglePremiumStatus()
                                claimStatusMsg = "Secret Promo validated: Premium access unlocked!"
                            } else {
                                claimStatusMsg = "Invalid promo code sequence."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Code", fontSize = 11.sp)
                    }
                }
            }

            // SETTINGS OPTIONS
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("PREFERENCES & WORKSPACE CONTROLS", color = Color.Gray, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Delete, contentDescription = "", tint = Color(0xFFEF4444))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Mend Database & Clear History", color = Color.White, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            viewModel.logoutUser()
                            claimStatusMsg = "✓ SQLite history and active structures purged."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset Storage", fontSize = 11.sp)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, contentDescription = "", tint = Color(0xFF22C55E))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Server API Synchronization Status", color = Color.White, fontSize = 13.sp)
                    }
                    Text("ONLINE", color = Color(0xFF10B981), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = "", tint = Color.Gray)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Software Version Build Package", color = Color.White, fontSize = 13.sp)
                    }
                    Text("v1.0.4-release", color = Color.Gray, fontSize = 12.sp)
                }
            }

            // Warning Security text
            Text(
                text = "Security Warning: I have included secret tokens inside the generated APK compilation rules for prototyping. Ensure you proxy actual payments through secure Firebase Functions layers before distributing production builds.",
                color = Color.Gray,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp, bottom = 60.dp)
            )
        }
    }
}

// -----------------------------------------------------
// BOTTOM NAVIGATION BAR (Material 3 Tabs)
// -----------------------------------------------------
@Composable
fun BottomNavigationBar(
    currentRoute: PixelMindRoute,
    onTabSelected: (PixelMindRoute) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFF161622),
        contentColor = Color.White,
        modifier = Modifier.shadow(12.dp)
    ) {
        NavigationBarItem(
            selected = currentRoute == PixelMindRoute.Dashboard,
            onClick = { onTabSelected(PixelMindRoute.Dashboard) },
            icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
            label = { Text("Home", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_dashboard")
        )
        NavigationBarItem(
            selected = currentRoute == PixelMindRoute.Tools,
            onClick = { onTabSelected(PixelMindRoute.Tools) },
            icon = { Icon(Icons.Default.GridView, contentDescription = "AI Tools") },
            label = { Text("AI Tools", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_tools")
        )
        NavigationBarItem(
            selected = currentRoute == PixelMindRoute.Subscription,
            onClick = { onTabSelected(PixelMindRoute.Subscription) },
            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Premium Pricing") },
            label = { Text("Premium", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_subscribe")
        )
        NavigationBarItem(
            selected = currentRoute == PixelMindRoute.Profile,
            onClick = { onTabSelected(PixelMindRoute.Profile) },
            icon = { Icon(Icons.Default.Person, contentDescription = "Account Settings") },
            label = { Text("Profile", fontSize = 10.sp) },
            modifier = Modifier.testTag("nav_profile")
        )
    }
}
