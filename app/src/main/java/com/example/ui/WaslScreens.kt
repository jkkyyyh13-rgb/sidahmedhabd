package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaslAppContent(viewModel: WaslViewModel) {
    val session by viewModel.currentSession.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()

    var isDarkTheme by remember { mutableStateOf(false) }

    WaslTheme(darkTheme = isDarkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val destination = viewModel.currentScreen

            Box(modifier = Modifier.fillMaxSize()) {
                if (session == null || destination == "AUTH") {
                    LoginRegisterScreen(viewModel = viewModel)
                } else {
                    Scaffold(
                        bottomBar = {
                            WaslBottomNavigation(
                                currentScreen = viewModel.currentScreen,
                                onScreenSelected = { screen ->
                                    viewModel.currentScreen = screen
                                    if (screen == "FEED") {
                                        viewModel.selectedCircleId = 0 // Global Circle
                                    }
                                },
                                t = { en, ar -> viewModel.t(en, ar) }
                            )
                        },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (destination) {
                                "CIRCLES" -> CirclesScreen(viewModel = viewModel)
                                "FEED" -> FeedScreen(viewModel = viewModel)
                                "SNIPPETS" -> SnippetsScreen(viewModel = viewModel)
                                "EVENTS" -> EventsScreen(viewModel = viewModel)
                                "DM_LIST" -> DMListScreen(viewModel = viewModel)
                                "DM" -> DirectChatScreen(viewModel = viewModel)
                                "PROFILE" -> ProfileViewEditScreen(viewModel = viewModel)
                                "SETTINGS" -> SettingsManagerScreen(viewModel = viewModel)
                                else -> CirclesScreen(viewModel = viewModel)
                            }
                        }
                    }
                }

                // Global Top-Right Language and Theme Toggles (Floating floating over top app area safely)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { isDarkTheme = !isDarkTheme },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.Home else Icons.Default.Star,
                            contentDescription = "Theme",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = { viewModel.isArabic = !viewModel.isArabic },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .widthIn(min = 52.dp)
                    ) {
                        Text(
                            text = if (viewModel.isArabic) "EN" else "عربي",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WaslBottomNavigation(
    currentScreen: String,
    onScreenSelected: (String) -> Unit,
    t: (String, String) -> String
) {
    NavigationBar(
        modifier = Modifier.testTag("wasl_navigation_bar")
    ) {
        val navItems = listOf(
            Triple("CIRCLES", Icons.Default.Home, t("Circles", "الحلقات")),
            Triple("FEED", Icons.Default.List, t("Feed", "المنشورات")),
            Triple("SNIPPETS", Icons.Default.PlayArrow, t("Snippets", "مقتطفات")),
            Triple("EVENTS", Icons.Default.Search, t("Events", "اللقاءات")),
            Triple("DM_LIST", Icons.Default.MailOutline, t("Messages", "الرسائل")),
            Triple("PROFILE", Icons.Default.Person, t("Profile", "الحساب")),
            Triple("SETTINGS", Icons.Default.Settings, t("Settings", "الإعدادات"))
        )

        navItems.forEach { (route, icon, label) ->
            NavigationBarItem(
                selected = currentScreen == route || (route == "CIRCLES" && currentScreen == "CIRCLES"),
                onClick = { onScreenSelected(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = TealDark,
                    selectedTextColor = TealDark,
                    indicatorColor = TealSecondary.copy(alpha = 0.25f)
                ),
                modifier = Modifier.testTag("nav_btn_$route")
            )
        }
    }
}

// --- SCREEN 1: LOGIN & REGISTRATION ---

@Composable
fun LoginRegisterScreen(viewModel: WaslViewModel) {
    var isRegisterMode by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    // Register Fields
    var city by remember { mutableStateOf("Riyadh") }
    var fieldOfStudy by remember { mutableStateOf("") }
    var interests by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }

    var localEmailVerifiedSimulation by remember { mutableStateOf(true) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        item {
            Spacer(modifier = Modifier.height(60.dp))
            // Wasl App Logo
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Wasl Logo",
                tint = TealPrimary,
                modifier = Modifier
                    .size(80.dp)
                    .background(TealSecondary.copy(alpha = 0.15f), CircleShape)
                    .padding(16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = t("وصل", "وَصْل"),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TealPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = t("Networking platform for collaboration, study, and volunteering.", "منصّة تواصل هادفة للتعاون، الدراسة، والأعمال التطوعيّة للشباب"),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRegisterMode) t("Create Account", "إنشاء حساب جديد") else t("Welcome Back", "تسجيل الدخول"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (authErrorMessage != null) {
                        Text(
                            text = authErrorMessage!!,
                            color = Color.Red,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    // Common Inputs
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(t("Email Address", "البريد الإلكتروني")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(t("Password", "كلمة المرور")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                        singleLine = true
                    )

                    if (isRegisterMode) {
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(t("Full Name", "الاسم الكامل")) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Cities Selector (Riyadh, Jeddah, Dammam, Mecca, Medina)
                        var expandedCity by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = {},
                                label = { Text(t("City", "المدينة")) },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { expandedCity = true }) {
                                        Icon(Icons.Default.Home, contentDescription = "City Dropdown")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = expandedCity,
                                onDismissRequest = { expandedCity = false }
                            ) {
                                listOf("Riyadh", "Jeddah", "Dammam", "Mecca", "Medina").forEach { cName ->
                                    DropdownMenuItem(
                                        text = { Text(cName) },
                                        onClick = {
                                            city = cName
                                            expandedCity = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = fieldOfStudy,
                            onValueChange = { fieldOfStudy = it },
                            label = { Text(t("Field of Study", "التخصص الدراسي / العمل")) },
                            placeholder = { Text("e.g. Computer Science") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = interests,
                            onValueChange = { interests = it },
                            label = { Text(t("Interests", "الاهتمامات والهوايات")) },
                            placeholder = { Text("e.g. Mobile Dev, Tajweed, Hiking") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it },
                            label = { Text(t("Your Goals on Wasl", "أهدافك في منصة وصل")) },
                            placeholder = { Text("e.g. Collaborate on charities, revision companion") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = localEmailVerifiedSimulation,
                                onCheckedChange = { localEmailVerifiedSimulation = it }
                            )
                            Text(
                                text = t("Verify Email immediately (Mock Verification Link)", "تأكيد فوري للبريد الإلكتروني (لتفعيل الحساب)"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (email.trim().isEmpty() || password.trim().isEmpty()) {
                                authErrorMessage = t("Please fill in email and password", "الرجاء كشط البريد الإلكتروني وكلمة المرور")
                                return@Button
                            }
                            if (isRegisterMode) {
                                if (name.trim().isEmpty() || fieldOfStudy.trim().isEmpty()) {
                                    authErrorMessage = t("Please provide name and field of study.", "الرجاء كتابة الاسم الكامل والتخصص الدراسي")
                                    return@Button
                                }
                                if (!localEmailVerifiedSimulation) {
                                    authErrorMessage = t("You must agree to verify your email first.", "يجب عليك تأكيد بريدك الإلكتروني للإنضمام")
                                    return@Button
                                }
                                viewModel.onRegister(
                                    email = email,
                                    name = name,
                                    city = city,
                                    study = fieldOfStudy,
                                    interests = interests,
                                    goal = goal
                                )
                            } else {
                                // Default simulation login
                                val simulatedName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                                viewModel.onLogin(email = email, name = simulatedName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_submit_button")
                    ) {
                        Text(
                            text = if (isRegisterMode) t("Sign Up & Verify", "إنشاء حساب وتفعيل") else t("Secure Login", "تسجيل دخول آمن"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = {
                            isRegisterMode = !isRegisterMode
                            authErrorMessage = null
                        }
                    ) {
                        Text(
                            text = if (isRegisterMode)
                                t("Already have an account? Log In", "لديك حساب بالفعل؟ سجل دخولك")
                            else
                                t("New to Wasl? Create an Account", "مستخدم جديد؟ أنشئ حساباً هادفا الآن"),
                            color = TealPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}


// --- SCREEN 2: CIRCLES OVERVIEW & MATCH CONNECTIONS ---

@Composable
fun CirclesScreen(viewModel: WaslViewModel) {
    val circlesList by viewModel.circles.collectAsStateWithLifecycle()
    val joinedIds by viewModel.joinedCircleIds.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI Connections Card - Incorporates Task 1 matching algorithm beautifully
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        AmberAccent.copy(alpha = 0.25f),
                        RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = TealPrimary.copy(alpha = 0.08f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "AI Matches",
                            tint = AmberAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = t("Wasl AI Matchmaker (Task 1)", "موفِّق وصل بالذكاء الاصطناعي (تطابق)"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = t(
                            "Find brothers / sisters in your city with overlapping goals, study fields, and interests using Gemini.",
                            "ابحث عن صلات مطابقة في مدينتك ممن يشاركونك تخصصك وبحوثك واهتماماتك باستعمال الذكاء الاصطناعي."
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (viewModel.isAIOperationRunning) {
                        CircularProgressIndicator(
                            color = TealSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                    } else {
                        Button(
                            onClick = { viewModel.findMatches() },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberAccent),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = t("Match Compatibility", "ابحث عن صلات مطابقة"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    if (viewModel.matchSearchRunOnce && viewModel.activeMatches.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("No matches found in your region yet.", "لا توجد حسابات مطابقة مسجلة في مدينتك حالياً."),
                            fontSize = 12.sp,
                            color = Color.Red,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (viewModel.activeMatches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = t("Top Recommended Compatibilities:", "أفضل التوصيات المطابقة لك تقنياً وروحيّاً:"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        viewModel.activeMatches.forEach { match ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = match.email,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        Text(
                                            text = match.reason,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = TealSecondary.copy(alpha = 0.2f))
                                    ) {
                                        Text(
                                            text = "%${match.match_score}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            viewModel.startChat(match.email, match.email.substringBefore("@"))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MailOutline,
                                            contentDescription = "Contact Match",
                                            tint = TealPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = t("Join Active Study & Volunteer Circles", "انضمّ إلى الحلقات الدراسيّة والتطوعيّة والمجتمعية"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                textAlign = TextAlign.Start
            )
        }

        if (circlesList.isEmpty()) {
            item {
                Text(
                    text = "Loading circles...",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        } else {
            items(circlesList) { circle ->
                val isJoined = joinedIds.contains(circle.id)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.selectedCircleId = circle.id
                            viewModel.currentScreen = "FEED"
                        }
                        .border(
                            1.dp,
                            if (isJoined) TealPrimary.copy(alpha = 0.4f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = circle.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AssistChip(
                                onClick = {},
                                label = { Text(circle.category, fontSize = 10.sp) }
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = circle.description,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isJoined) t("✓ Active Joined member", "✓ عضو منضمّ نشط") else t("Tap to open Circle feed", "اضغط لفتح المنشورات"),
                                fontSize = 11.sp,
                                color = if (isJoined) TealPrimary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )

                            Button(
                                onClick = {
                                    if (isJoined) {
                                        viewModel.leaveCircle(circle.id)
                                    } else {
                                        viewModel.joinCircle(circle.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isJoined) Color.Red.copy(alpha = 0.1f) else TealPrimary,
                                    contentColor = if (isJoined) Color.Red else Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = if (isJoined) t("Leave", "غادر") else t("Join Circle", "انضمّ"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- SCREEN 3: FEEDS & SKILL EXPRESS REQUESTS ---

@Composable
fun FeedScreen(viewModel: WaslViewModel) {
    val postsList by viewModel.postsState.collectAsStateWithLifecycle()
    val currentCircleId = viewModel.selectedCircleId
    val circlesList by viewModel.circles.collectAsStateWithLifecycle()
    val session by viewModel.currentSession.collectAsStateWithLifecycle()
    val joinedCircleIds by viewModel.joinedCircleIds.collectAsStateWithLifecycle()

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    var filterType by remember { mutableStateOf("ALL") } // ALL, HELP, TEACH

    // Post Composer state
    var isComposerOpen by remember { mutableStateOf(false) }
    var postContent by remember { mutableStateOf("") }
    var postRequestType by remember { mutableStateOf("NONE") } // NONE, HELP, TEACH

    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isErrorType by remember { mutableStateOf(false) }

    val activeCircle = circlesList.find { it.id == currentCircleId }

    // Filtered posts based on request type
    val matchedFilteredList = postsList.filter {
        when (filterType) {
            "HELP" -> it.requestType == "HELP"
            "TEACH" -> it.requestType == "TEACH"
            else -> true
        }
    }

    // Task 3: Feed Ranking Ordering
    val finalOrderedPostsList = if (viewModel.isFeedRankedByAI && viewModel.aiRankedPostIds.isNotEmpty()) {
        matchedFilteredList.sortedBy { post ->
            val index = viewModel.aiRankedPostIds.indexOf(post.id)
            if (index != -1) index else Int.MAX_VALUE
        }
    } else {
        matchedFilteredList
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header panel showing active circle name
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = activeCircle?.name ?: t("Global Community Index", "منتدى الشباب العام"),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            Text(
                                text = activeCircle?.description ?: t("Feed aggregating all collaborative project requests.", "موقع جامع لجميع الحلقات، الدراسات، وطلبات المتطوعين"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Filters Toolbar (Skill exchange toggle)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            Triple("ALL", t("All Streams", "الكل"), TealPrimary),
                            Triple("HELP", t("Needs Help (Skill)", "طلبات مساعدة"), AmberAccent),
                            Triple("TEACH", t("Can Teach (Offer)", "عروض تدريب"), TealSecondary)
                        ).forEach { (type, label, color) ->
                            val selected = filterType == type
                            FilterChip(
                                selected = selected,
                                onClick = { filterType = type },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = color.copy(alpha = 0.25f),
                                    selectedLabelColor = color
                                )
                            )
                        }
                    }
                }
            }

            // AI Ranking Widget Status (Task 3)
            if (viewModel.isFeedRankedByAI && viewModel.aiRankingReason != null) {
                val reasonAr = viewModel.aiRankingReason!!
                Card(
                    colors = CardDefaults.cardColors(containerColor = AmberAccent.copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = "AI Rank", tint = AmberAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = t("Ranked by Interest Compatibility: ", "مُرتب بالذكاء الاصطناعي لمطابقة اهتمامك: ") + reasonAr,
                                fontSize = 11.sp,
                                color = AmberAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { viewModel.clearFeedRanking() }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Central feed area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(12.dp)) }

                if (finalOrderedPostsList.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = t("No posts in this stream yet.", "لا توجد مشاركات في هذا القسم حالياً."),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(finalOrderedPostsList) { post ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (post.requestType == "HELP") AmberAccent.copy(alpha = 0.2f)
                                    else if (post.requestType == "TEACH") TealSecondary.copy(alpha = 0.2f)
                                    else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                ),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = post.authorName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        Text(
                                            text = post.authorStudy,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (post.requestType != "NONE") {
                                            SuggestionChip(
                                                onClick = {},
                                                label = {
                                                    Text(
                                                        if (post.requestType == "HELP") t("Needs Help", "طلب مساعدة") else t("Can Teach", "جاهز للتعليم"),
                                                        fontSize = 9.sp
                                                    )
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }

                                        // DM Action (Direct 1 on 1 simulation chat trigger)
                                        if (post.authorEmail != session?.email) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.startChat(post.authorEmail, post.authorName)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Send,
                                                    contentDescription = "DM author",
                                                    tint = TealPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = post.content,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 18.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Footer with localized block actions
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = t("Youth aged 18+ safe network", "منصة وصل المحافظة +18"),
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                                    )

                                    if (post.authorEmail != session?.email) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = t("Block", "حظر"),
                                                fontSize = 10.sp,
                                                color = Color.Red.copy(alpha = 0.6f),
                                                modifier = Modifier
                                                    .clickable {
                                                        viewModel.blockUser(post.authorEmail)
                                                    }
                                                    .padding(2.dp)
                                            )
                                            Text(
                                                text = t("Report", "إبلاغ"),
                                                fontSize = 10.sp,
                                                color = Color.Red.copy(alpha = 0.6f),
                                                modifier = Modifier
                                                    .clickable {
                                                        viewModel.submitReport(post.authorEmail, "Violation of platform guidelines in post content.")
                                                    }
                                                    .padding(2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Aesthetic "Load More" indicator representing scope guidelines (no infinite scroll)
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { /* Demo pagination click */ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = TealPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, TealPrimary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    ) {
                        Text(t("Load More Posts (Pure/No Scroll Hack)", "تحميل المزيد (لا يوجد استدراج للتصفح المفرط)"), fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // Action Toolbar: Floating Trigger buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Task 3: Feed Ranking via AI trigger button
            if (postsList.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { viewModel.triggerFeedRanking() },
                    containerColor = AmberAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("ai_rank_fab")
                ) {
                    if (viewModel.isAIOperationRunning) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(imageVector = Icons.Default.Star, contentDescription = "Rank with AI")
                    }
                }
            }

            // Create Post Trigger FAB
            // Only allowed inside a circle if joined, or always if global selection
            val isEligibleToPost = currentCircleId == 0 || joinedCircleIds.contains(currentCircleId)
            if (isEligibleToPost) {
                FloatingActionButton(
                    onClick = {
                        isComposerOpen = true
                        feedbackMsg = null
                    },
                    containerColor = TealPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("new_post_fab")
                ) {
                    Icon(imageVector = Icons.Default.Create, contentDescription = "Compose Post")
                }
            }
        }

        // POPUP: Composer dialog for writing posts
        if (isComposerOpen) {
            Dialog(onDismissRequest = { isComposerOpen = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = t("Express Intent (Max 500 Chars)", "اكتب مشاركتك (بحد أقصى 500 حرف)"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Request type selector
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Pair("NONE", t("Standard Post", "منشور عادي")),
                                Pair("HELP", t("Help request...", "طلب مساعدة")),
                                Pair("TEACH", t("Teach offer...", "عرض تعليمي"))
                            ).forEach { (type, label) ->
                                FilterChip(
                                    selected = postRequestType == type,
                                    onClick = { postRequestType = type },
                                    label = { Text(label, fontSize = 10.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = postContent,
                            onValueChange = { if (it.length <= 500) postContent = it },
                            label = { Text(t("Write post safely...", "شارك أصدقاءك بادب...")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .testTag("post_content_input"),
                            maxLines = 6
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = t("AI scan on submit", "فحص بالذكاء الاصطناعي للمحتوى"),
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                            )
                            Text(
                                text = "${postContent.length}/500",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (postContent.length > 450) Color.Red else TealPrimary
                            )
                        }

                        if (feedbackMsg != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = feedbackMsg!!,
                                color = if (isErrorType) Color.Red else TealPrimary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { isComposerOpen = false }) {
                                Text(t("Cancel", "إلغاء"))
                            }
                            Spacer(modifier = Modifier.width(12.dp))

                            if (viewModel.isAIOperationRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                Button(
                                    onClick = {
                                        if (postContent.trim().isEmpty()) return@Button
                                        viewModel.createPost(
                                            circleId = currentCircleId,
                                            content = postContent,
                                            requestType = postRequestType
                                        ) { success, msg ->
                                            feedbackMsg = msg
                                            isErrorType = !success
                                            if (success) {
                                                postContent = ""
                                                isComposerOpen = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    modifier = Modifier.testTag("submit_post_btn")
                                ) {
                                    Text(t("Publish Safely", "نشر محمي"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- SCREEN 4: LOCAL MEETUPS / EVENTS ---

@Composable
fun EventsScreen(viewModel: WaslViewModel) {
    val eventsList by viewModel.events.collectAsStateWithLifecycle()
    val session by viewModel.currentSession.collectAsStateWithLifecycle()

    var isCreatorOpen by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var loc by remember { mutableStateOf("") }

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = t("Local Study Halaqas & Meetups", "اللقاءات والمجالس الدراسية والأنشطة المحلية"),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
            Text(
                text = t(
                    "Participate in physical circles, cleaning actions, and local studying groups.",
                    "بادر بحضور الأنشطة الواقعية، ومجالس الذكر والمذاكرة وتقديم المساعدة بالمسجد."
                ),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (eventsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t("No upcoming events logged yet.", "لا توجد لقاءات مجدولة قريباً."))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(eventsList) { event ->
                        val guestsState by viewModel.dao.getGuestsForEventFlow(event.id).collectAsStateWithLifecycle(initialValue = emptyList())
                        val myRsvp by viewModel.dao.hasRsvpedFlow(event.id, session?.email ?: "").collectAsStateWithLifecycle(initialValue = null)
                        val isAttending = myRsvp != null

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = event.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary
                                )
                                Text(
                                    text = t("Organized by: ", "المنظِّم: ") + event.creatorName,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(text = event.description, fontSize = 13.sp)

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = "Date", tint = TealPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = event.dateText, fontSize = 11.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Home, contentDescription = "Location", tint = AmberAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = event.locationText, fontSize = 11.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = t("Attendees: ", "المسجلون: ") + guestsState.size,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )

                                    Button(
                                        onClick = {
                                            viewModel.toggleRsvp(event.id, isAttending)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isAttending) Color.Red.copy(alpha = 0.15f) else TealPrimary,
                                            contentColor = if (isAttending) Color.Red else Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(
                                            text = if (isAttending) t("Cancel RSVP", "إلغاء حضور") else t("RSVP / I'm Attending", "تسجيل الحضور"),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { isCreatorOpen = true },
            containerColor = TealPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create Event")
        }

        if (isCreatorOpen) {
            Dialog(onDismissRequest = { isCreatorOpen = false }) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = t("Post Local Event", "إنشاء لقاء محلي جديدة"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(t("Event Title", "عنوان اللقاء")) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = desc,
                            onValueChange = { desc = it },
                            label = { Text(t("Description (Goal, Program)", "الوصف والتفاصيل والأهداف")) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text(t("Date & Time", "الوقت والتاريخ")) },
                            placeholder = { Text("e.g. Next Friday after Asr") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = loc,
                            onValueChange = { loc = it },
                            label = { Text(t("Location Address (Mosque, Park)", "الموقع تفصيليا (مثال: المسجد المجاور)")) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { isCreatorOpen = false }) {
                                Text(t("Cancel", "إلغاء"))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (title.isEmpty() || loc.isEmpty()) return@Button
                                    viewModel.createEvent(title, desc, date, loc)
                                    title = ""
                                    desc = ""
                                    date = ""
                                    loc = ""
                                    isCreatorOpen = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text(t("Build Event", "إنشاء"))
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- SCREEN 5: PRIVATE DMS ---

@Composable
fun DMListScreen(viewModel: WaslViewModel) {
    val session by viewModel.currentSession.collectAsStateWithLifecycle()
    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    // Display a list of candidate users with whom we can start DMs directly
    var candidateChats by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    LaunchedEffect(session) {
        if (session != null) {
            withContext(Dispatchers.IO) {
                val matches = viewModel.dao.getCandidatePoolSync(session!!.email)
                candidateChats = matches
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = t("Direct 1-on-1 Messages", "مراسلات خاصة وآمنة ثنائية"),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TealDark
        )
        Text(
            text = t(
                "Establish private text conversations with youth in your circle securely.",
                "لا يجوز إفشاء الأسرار وتواصل بأدب وإحسان مع زملائك بالمنصة"
            ),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (candidateChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(t("No other active profiles found yet.", "لا يوجد مستخدمون آخرون مسجلون حالياً."))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(candidateChats) { user ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.startChat(user.email, user.name)
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile placeholder",
                                tint = TealSecondary,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(TealSecondary.copy(alpha = 0.15f), CircleShape)
                                    .padding(8.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = user.fieldOfStudy + " • " + user.city,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.startChat(user.email, user.name) }
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Message", tint = TealPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DirectChatScreen(viewModel: WaslViewModel) {
    val messages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val session by viewModel.currentSession.collectAsStateWithLifecycle()

    var chatText by remember { mutableStateOf("") }
    val partnerName = viewModel.activeChatPartnerName ?: "User"

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Header
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                IconButton(onClick = { viewModel.currentScreen = "DM_LIST" }) {
                    Icon(Icons.Default.Home, contentDescription = "Go back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = partnerName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    Text(
                        text = viewModel.activeChatPartnerEmail ?: "",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // Messages scrolling log
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                val isMyMessage = msg.senderEmail == session?.email
                val alignment = if (isMyMessage) Alignment.End else Alignment.Start
                val chipColor = if (isMyMessage) TealPrimary else MaterialTheme.colorScheme.surface
                val textColor = if (isMyMessage) Color.White else MaterialTheme.colorScheme.onSurface

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
                    Card(
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (isMyMessage) 12.dp else 0.dp,
                            bottomEnd = if (isMyMessage) 0.dp else 12.dp
                        ),
                        colors = CardDefaults.cardColors(containerColor = chipColor),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.content,
                            fontSize = 13.sp,
                            color = textColor,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Chat Input Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatText,
                onValueChange = { chatText = it },
                placeholder = { Text(t("Type DM...", "اكتب رسالة خاصة هادفة...")) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dm_input_field"),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (chatText.trim().isNotEmpty()) {
                        viewModel.sendDirectMessage(chatText)
                        chatText = ""
                    }
                },
                modifier = Modifier
                    .background(TealPrimary, CircleShape)
                    .testTag("dm_send_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}


// --- SCREEN 6: PROFILE DETAILS ---

@Composable
fun ProfileViewEditScreen(viewModel: WaslViewModel) {
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val session by viewModel.currentSession.collectAsStateWithLifecycle()

    var city by remember { mutableStateOf("") }
    var fieldOfStudy by remember { mutableStateOf("") }
    var interests by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }

    var feedbackUpdated by remember { mutableStateOf(false) }

    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    LaunchedEffect(profile) {
        profile?.let {
            city = it.city
            fieldOfStudy = it.fieldOfStudy
            interests = it.interests
            goal = it.goal
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "User Avatar",
                tint = TealPrimary,
                modifier = Modifier
                    .size(90.dp)
                    .background(TealPrimary.copy(alpha = 0.1f), CircleShape)
                    .padding(20.dp)
            )

            Text(
                text = profile?.name ?: "User Profile",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
            Text(
                text = session?.email ?: "",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = t("Edit Identity Values", "تعديل بيانات الحساب"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(t("City", "المدينة")) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = fieldOfStudy,
                        onValueChange = { fieldOfStudy = it },
                        label = { Text(t("Field of Study", "المجال والتخصص الدراسي")) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = interests,
                        onValueChange = { interests = it },
                        label = { Text(t("Interests", "الاهتمامات والهوايات والمهارات")) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = goal,
                        onValueChange = { goal = it },
                        label = { Text(t("Networking Goals", "أهداف الانضمام والتعاون")) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (feedbackUpdated) {
                        Text(
                            text = t("✓ Profile database updated!", "✓ تم تحديث بياناتك بنجاح!"),
                            color = TealPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.updateProfile(city, fieldOfStudy, interests, goal)
                            feedbackUpdated = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(t("Save Profile", "حفظ البيانات"))
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("DANGER ZONE", "قسم المخاطر"),
                        color = Color.Red,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = t("Sign out from your Wasl session safely.", "تسجيل الخروج من الحساب وإلغاء الجلسة المشفرة"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.onLogout() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(t("Log Out Session", "تسجيل الخروج الآمن"))
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}


// --- SCREEN 7: SETTINGS & POLITE COMPLAINTS ---

@Composable
fun SettingsManagerScreen(viewModel: WaslViewModel) {
    val blocked by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val t = { en: String, ar: String -> viewModel.t(en, ar) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = t("Wasl Safety & Moderation Settings", "إعدادات الأمان ومراجعة البلاغات"),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
            Text(
                text = t(
                    "Ensure a completely peaceful, non-distracting study environment.",
                    "بناء بيئة دراسية محترمة خالية من لفت الانتباه والبرمجة النفسية المفرطة"
                ),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Blocked Directory (${blocked.size} Users)", "دليل المحظورين (${blocked.size} مستخدمين)"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (blocked.isEmpty()) {
                        Text(
                            text = t("You haven't blocked any users yet.", "لم تقم بحظر أي حسابات بعد."),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    } else {
                        blocked.forEach { bEmail ->
                            ListItem(
                                headlineContent = { Text(bEmail, fontSize = 12.sp) },
                                leadingContent = { Icon(Icons.Default.Warning, contentDescription = "Blocked") }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Wasl Platform Ethos & Principles", "ميثاق ومبادئ وصل"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = t(
                            "1. Respectful Environment: Safe interaction of adult Muslim brothers & sisters.\n" +
                            "2. Anti-Attention-Hacking: No infinity scrolls, no like counts, minimal layouts.\n" +
                            "3. Privacy-Minded: Direct REST securely with mock simulation in sandbox.\n" +
                            "4. Local Action: Rooted in city studying, masjid circles and volunteering.",
                            "١. بيئة محترمة وآمنة تماماً للمسلمين والمسلمات البالغين.\n" +
                            "٢. حماية الانتباه: لا يوجد تمرير لانهائي، ولا عدادات إعجاب للتفاخر، التصاميم يسيرة.\n" +
                            "٣. حفظ الخصوصية: الاتصال بالذكاء الاصطناعي للمراجعة الأمنية والترتيب الآمن.\n" +
                            "٤. الترابط المحلي: دراسة جماعية، حلقات مسجد، مبادرات تطوعية."
                        ),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}


// --- SCREEN 8: SNIPPETS (مقتطفات - الفيديوهات القصيرة) ---

@Composable
fun SnippetsScreen(viewModel: WaslViewModel) {
    val snippetsList by viewModel.snippets.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSnippetIds.collectAsStateWithLifecycle()
    val t = { en: String, ar: String -> viewModel.t(en, ar) }
    val context = LocalContext.current

    var isComposerOpen by remember { mutableStateOf(false) }
    var snippetTitle by remember { mutableStateOf("") }
    var snippetDesc by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tech") } // Tech, Quran, Volunteer, Academic

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Knowledge Snippets", "مقتطفات المعرفة والعمل"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    Text(
                        text = t(
                            "Short knowledge videos & student thoughts in your neighborhood.",
                            "مقاطع معرفية وتوجيهية ملهمة يشاركها شباب منطقتك لتبادل الفائدة والمعرفة."
                        ),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }

            // Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (snippetsList.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "No clips",
                                    tint = TealSecondary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = t("No snippets posted yet. Be the first to share!", "لا توجد مقتطفات منشورة بعد. كن الأول لمشاركة فائدة!"),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(snippetsList) { snippet ->
                        val isLiked = likedIds.contains(snippet.id)
                        SnippetCard(
                            snippet = snippet,
                            isLiked = isLiked,
                            onLikeToggle = { viewModel.toggleSnippetLike(snippet.id) },
                            onContactCreator = { viewModel.startChat(snippet.creatorEmail, snippet.creatorName) },
                            t = t
                        )
                    }
                }
            }
        }

        // Floating Action Button to post snippet
        FloatingActionButton(
            onClick = { isComposerOpen = true },
            containerColor = AmberAccent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 24.dp, end = 16.dp)
                .testTag("publish_snippet_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Snippet")
        }

        // Composer / Publish Dialog
        if (isComposerOpen) {
            Dialog(onDismissRequest = { isComposerOpen = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = t("Publish Knowledge Snippet", "نشر مقتطف معرفي جديد"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TealDark
                        )

                        Text(
                            text = t(
                                "Share a concise, engaging summary of knowledge, Tajweed correction, or tech insight.",
                                "شارك زملائك ملخص فائدة علمية، تلميحة تقنية، أو توجيه تطوعي في ثوانٍ."
                            ),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )

                        OutlinedTextField(
                            value = snippetTitle,
                            onValueChange = { snippetTitle = it },
                            label = { Text(t("Snippet Title", "عنوان المقتطف")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("snippet_title_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = snippetDesc,
                            onValueChange = { snippetDesc = it },
                            label = { Text(t("Brief Insight / Lesson Summary", "الشرح أو ملخص المحتوى")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .testTag("snippet_desc_input")
                        )

                        Text(
                            text = t("Category:", "التصنيف:"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val categories = listOf("Tech", "Quran", "Volunteer", "Academic")
                            categories.forEach { cat ->
                                val selected = selectedCategory == cat
                                val label = when (cat) {
                                    "Tech" -> t("Tech", "تقنيات")
                                    "Quran" -> t("Quran", "قرآنيات")
                                    "Volunteer" -> t("Volunteer", "تطوع")
                                    else -> t("Academic", "أكاديمي")
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(label, fontSize = 10.sp) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { isComposerOpen = false }) {
                                Text(t("Cancel", "إلغاء"), color = Color.Gray)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (snippetTitle.isBlank() || snippetDesc.isBlank()) {
                                        android.widget.Toast.makeText(context, t("Please fill all fields", "الرجاء تعبئة الحقول كاملة"), android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.publishSnippet(snippetTitle, snippetDesc, selectedCategory)
                                        snippetTitle = ""
                                        snippetDesc = ""
                                        isComposerOpen = false
                                        android.widget.Toast.makeText(context, t("Snippet Published successfully!", "تم نشر مقتطفك بنجاح!"), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text(t("Publish", "نشر"), color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SnippetCard(
    snippet: Snippet,
    isLiked: Boolean,
    onLikeToggle: () -> Unit,
    onContactCreator: () -> Unit,
    t: (String, String) -> String
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var playPercent by remember { mutableFloatStateOf(0f) }

    // Simulating progress bar fill when 'playing' is active
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            playPercent = 0f
            while (playPercent < 1f) {
                kotlinx.coroutines.delay(100)
                playPercent += 0.05f
            }
            isPlaying = false
            playPercent = 0f
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("snippet_card_${snippet.id}")
            .border(
                1.dp,
                if (isPlaying) TealPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Category tag and header strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = when (snippet.category) {
                                "Tech" -> listOf(TealPrimary, TealSecondary)
                                "Quran" -> listOf(AmberAccent, Color(0xFFD97706))
                                "Volunteer" -> listOf(Color(0xFF0F766E), Color(0xFF0D9488))
                                else -> listOf(Color(0xFF4B5563), Color(0xFF374151))
                            }
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (snippet.category) {
                            "Tech" -> t("Tech Study Clip", "مقتطف تقني ودراسي")
                            "Quran" -> t("Quran Tajweed Lesson", "مقتطف تصحيح وتلاوة")
                            "Volunteer" -> t("Volunteer Outreach Guide", "مقتطف تطوعي وتوجيهي")
                            else -> t("Academic Insight", "مقتطف نقاش علمي")
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = snippet.creatorName,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Mock video player view area!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color(0xFF1E293B)) // Deep dark screen background
                    .clickable { isPlaying = !isPlaying }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background visual style representations or simple grid
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val barsCount = 24
                    val barWidth = size.width / (barsCount * 2).toFloat()
                    (0 until barsCount).forEach { i ->
                        // Wave animation height
                        val seedIdx = if (isPlaying) (System.currentTimeMillis() / 150 + i) % 10 else (i % 4).toLong()
                        val heightMultiplier = if (isPlaying) 0.2f + (seedIdx.toFloat() * 0.08f) else 0.1f + (seedIdx.toFloat() * 0.05f)
                        val barHeight = size.height * heightMultiplier
                        drawRect(
                            color = if (isPlaying) TealSecondary.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.25f),
                            topLeft = androidx.compose.ui.geometry.Offset(
                                x = i.toFloat() * barWidth * 2f + barWidth / 2f,
                                y = (size.height - barHeight) / 2f
                            ),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                        )
                    }
                }

                // Play / Pause Icon
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                if (isPlaying) TealPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.2f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                            contentDescription = "Control Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isPlaying) t("Playing Video Snippet...", "جاري تشغيل المقطع المرئي...") else t("Tap to watch/listen", "اضغط للمشاهدة والاستماع"),
                        fontSize = 11.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Simulated video horizontal seek bar at the very bottom of the player area
                if (isPlaying || playPercent > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                            .align(Alignment.BottomCenter)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(playPercent)
                                .background(TealSecondary)
                        )
                    }
                }
            }

            // Description block
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = snippet.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = snippet.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Action row, containing Likes toggling, Contact and Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Likes
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onLikeToggle() }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${snippet.likes}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }

                    // Send Direct Message
                    TextButton(
                        onClick = onContactCreator,
                        colors = ButtonDefaults.textButtonColors(contentColor = TealPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MailOutline,
                            contentDescription = "Message",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Discuss Insight", "ناقش صاحب المقتطف"), fontSize = 11.sp)
                    }

                    // Share clip button
                    IconButton(
                        onClick = {
                            android.widget.Toast.makeText(context, t("Clip link copied safely to clipboard!", "تم نسخ رابط المقتطف لمشاركته بنجاح!"), android.widget.Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

