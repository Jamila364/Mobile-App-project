package com.example.fashionfitai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.UUID

private val Pink = Color(0xFFB85C78)
private val Purple = Color(0xFF382A30)

private val GradientBrush = Brush.verticalGradient(
    listOf(Pink, Pink)
)

// ---------------- AI IMAGE GENERATOR HELPER ----------------

private suspend fun generateAIOutfitImageUrl(prompt: String): String =
    withContext(Dispatchers.IO) {
        val fullPrompt =
            "Full-body fashion lookbook photo of $prompt, clean studio lighting, modern editorial style"
        val encoded = URLEncoder.encode(fullPrompt, "UTF-8")
        val seed = (1000..999999).random()
        "https://image.pollinations.ai/p/$encoded?width=600&height=800&model=flux&seed=$seed"
    }

// ---------------- SPLASH SCREEN ----------------

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3000)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.fashion_splash),
            contentDescription = "FashionFit AI Splash Screen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
    }
}

// ---------------- APP LOGO ----------------

@Composable
fun AppLogo(size: androidx.compose.ui.unit.Dp) {
    Text("👗", fontSize = size.value.sp)
}

// ---------------- COMMON AUTH UI ----------------

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            AppLogo(size = 80.dp)
            Spacer(Modifier.height(16.dp))

            Text(
                title,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(24.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AppField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false
) {
    val visible = remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = if (password) {
            {
                IconButton(onClick = { visible.value = !visible.value }) {
                    Icon(
                        if (visible.value) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            }
        } else null,
        visualTransformation = if (password && !visible.value) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else keyboard
        ),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Messages(vm: AuthViewModel) {
    vm.error?.let {
        Text(it, color = Color(0xFFD32F2F), fontSize = 13.sp)
    }
    vm.info?.let {
        Text(it, color = Color(0xFF2E7D32), fontSize = 13.sp)
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !loading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Pink),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OrDivider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text("  OR  ", color = Color.Gray, fontSize = 12.sp)
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun GoogleButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.LightGray),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(
            "G",
            color = Color(0xFFDB4437),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        Spacer(Modifier.width(10.dp))
        Text(text, color = Color.DarkGray, fontSize = 15.sp)
    }
}

// ---------------- LOGIN ----------------

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    onLoggedIn: () -> Unit,
    onGoSignUp: () -> Unit
) {
    val context = LocalContext.current
    val email = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }

    AuthScaffold("Welcome Back", "Log in to your account") {
        AppField(email.value, { email.value = it }, "Email", Icons.Filled.Email, KeyboardType.Email)
        AppField(password.value, { password.value = it }, "Password", Icons.Filled.Lock, password = true)

        Text(
            "Forgot password?",
            color = Pink,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.End)
                .clickableNoRipple { vm.resetPassword(email.value) }
        )

        Messages(vm)

        PrimaryButton("Login", vm.loading) { vm.login(email.value, password.value, onLoggedIn) }
        OrDivider()
        GoogleButton("Continue with Google", !vm.loading) {
            vm.signInWithGoogle(context, onLoggedIn)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text("Don't have an account? ", color = Color.Gray, fontSize = 14.sp)
            Text(
                "Sign Up",
                color = Pink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple(onGoSignUp)
            )
        }
    }
}

// ---------------- SIGN UP ----------------

@Composable
fun SignUpScreen(
    vm: AuthViewModel,
    onSignedUp: () -> Unit,
    onGoLogin: () -> Unit
) {
    val context = LocalContext.current
    val name = remember { mutableStateOf("") }
    val email = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }
    val confirm = remember { mutableStateOf("") }

    AuthScaffold("Create Account", "Sign up to get started") {
        AppField(name.value, { name.value = it }, "Full name", Icons.Filled.Person)
        AppField(email.value, { email.value = it }, "Email", Icons.Filled.Email, KeyboardType.Email)
        AppField(password.value, { password.value = it }, "Password", Icons.Filled.Lock, password = true)
        AppField(confirm.value, { confirm.value = it }, "Confirm password", Icons.Filled.Lock, password = true)

        Messages(vm)

        PrimaryButton("Sign Up", vm.loading) {
            vm.signUp(name.value, email.value, password.value, confirm.value, onSignedUp)
        }
        OrDivider()
        GoogleButton("Sign up with Google", !vm.loading) {
            vm.signInWithGoogle(context, onSignedUp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text("Already have an account? ", color = Color.Gray, fontSize = 14.sp)
            Text(
                "Login",
                color = Pink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple(onGoLogin)
            )
        }
    }
}

// ---------------- AI OUTFIT RECOMMENDATIONS ----------------

data class AIOutfitItem(
    val id: String,
    val title: String,
    val occasion: String,
    val description: String,
    val imageUrl: String
)

private val outfitPrompts = listOf(
    Triple("Smart Casual Trench", "Casual • Brunch", "Camel trench coat, cream knit top, straight blue jeans, tan boots"),
    Triple("Sage Linen Workwear", "Office • Meeting", "Sage green tailored blazer, ivory top, pleated trousers, loafers"),
    Triple("Evening Satin Chic", "Dinner • Party", "Burgundy satin midi skirt, soft cream sweater, minimalist heels"),
    Triple("Streetwear Contrast", "Weekend", "Oversized hoodie, cargo pants, clean white sneakers, cap"),
    Triple("Monochrome Minimal", "Everyday", "Soft blush-beige co-ord set with structured shoulder bag")
)

@Composable
fun RecommendationsScreen() {
    val scope = rememberCoroutineScope()
    val outfits = remember { mutableStateListOf<AIOutfitItem>() }
    val isGenerating = remember { mutableStateOf(false) }
    val promptCursor = remember { mutableIntStateOf(0) }

    fun generateBatch(count: Int = 2) {
        if (isGenerating.value) return
        scope.launch {
            isGenerating.value = true
            repeat(count) {
                val (title, occasion, desc) = outfitPrompts[promptCursor.intValue % outfitPrompts.size]
                promptCursor.intValue++
                val url = generateAIOutfitImageUrl(desc)
                outfits.add(
                    AIOutfitItem(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        occasion = occasion,
                        description = desc,
                        imageUrl = url
                    )
                )
            }
            isGenerating.value = false
        }
    }

    LaunchedEffect(Unit) {
        if (outfits.isEmpty()) generateBatch(2)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8FA))
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            "AI Outfit Recommendations",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Purple
        )
        Text(
            "Images generated on the fly by AI",
            fontSize = 13.sp,
            color = Color.Gray
        )

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(outfits, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = item.imageUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        )
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(item.occasion, color = Pink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(item.title, color = Purple, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(item.description, color = Color.DarkGray, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (isGenerating.value) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = Pink, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("AI is generating outfit images...", color = Purple)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = { generateBatch(2) },
            enabled = !isGenerating.value,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isGenerating.value) "Generating..." else "Generate More Outfits")
        }
    }
}

// ---------------- AI FASHION ASSISTANT ----------------

private data class AssistantMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val imageUrl: String? = null
)

@Composable
fun AIFashionAssistantScreen() {
    val scope = rememberCoroutineScope()
    val input = remember { mutableStateOf("") }
    val isThinking = remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            AssistantMessage(
                id = UUID.randomUUID().toString(),
                text = "Hi! Ask me for outfit advice—for example, an evening dinner, university look, or wedding guest style—and I will generate both advice and an AI outfit image.",
                isUser = false
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDF8FA))
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            "AI Fashion Assistant",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Purple
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Column(modifier = Modifier.widthIn(max = 290.dp)) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (msg.isUser) Pink else Color.White,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = msg.text,
                                color = if (msg.isUser) Color.White else Purple,
                                fontSize = 14.sp
                            )
                        }

                        if (msg.imageUrl != null) {
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(
                                model = msg.imageUrl,
                                contentDescription = "AI generated advice outfit",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
            }

            if (isThinking.value) {
                item {
                    Text(
                        "AI Assistant is styling & generating image...",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input.value,
                onValueChange = { input.value = it },
                placeholder = { Text("Ask fashion advice...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                enabled = !isThinking.value,
                onClick = {
                    val prompt = input.value.trim()
                    if (prompt.isEmpty()) return@IconButton
                    input.value = ""
                    messages.add(AssistantMessage(UUID.randomUUID().toString(), prompt, true))
                    isThinking.value = true
                    scope.launch {
                        val advice = buildStylingAdvice(prompt)
                        val imageUrl = generateAIOutfitImageUrl(prompt)
                        messages.add(
                            AssistantMessage(
                                id = UUID.randomUUID().toString(),
                                text = advice,
                                isUser = false,
                                imageUrl = imageUrl
                            )
                        )
                        isThinking.value = false
                    }
                }
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Pink
                )
            }
        }
    }
}

private fun buildStylingAdvice(query: String): String {
    val q = query.lowercase()
    return when {
        "wedding" in q || "party" in q ->
            "For \"$query\", balance a rich focal shade with clean accessories and keep footwear structured so the look stays refined."
        "office" in q || "work" in q || "interview" in q ->
            "For \"$query\", pair tailored lines with a neutral base palette and minimal jewelry."
        else ->
            "For \"$query\", stick to 2–3 coordinated tones, contrast textures (like knit + satin or denim), and let one piece lead."
    }
}

// ---------------- HOME WITH TAB SWITCHING ----------------

private enum class HomeTab { Home, Recommendations, Assistant }

@Composable
fun HomeScreen(
    vm: AuthViewModel,
    onSignOut: () -> Unit
) {
    val currentTab = remember { mutableStateOf(HomeTab.Home) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = currentTab.value == HomeTab.Home,
                    onClick = { currentTab.value = HomeTab.Home },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentTab.value == HomeTab.Recommendations,
                    onClick = { currentTab.value = HomeTab.Recommendations },
                    icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                    label = { Text("Outfits") }
                )
                NavigationBarItem(
                    selected = currentTab.value == HomeTab.Assistant,
                    onClick = { currentTab.value = HomeTab.Assistant },
                    icon = { Icon(Icons.Filled.Chat, contentDescription = null) },
                    label = { Text("Assistant") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab.value) {
                HomeTab.Home -> HomeOverview(vm = vm, onSignOut = onSignOut)
                HomeTab.Recommendations -> RecommendationsScreen()
                HomeTab.Assistant -> AIFashionAssistantScreen()
            }
        }
    }
}

@Composable
private fun HomeOverview(
    vm: AuthViewModel,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            AppLogo(size = 100.dp)
            Spacer(Modifier.height(24.dp))
            Text(
                "Welcome, ${vm.userName}!",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                vm.userEmail,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Purple
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------- HELPER ----------------

private fun Modifier.clickableNoRipple(
    onClick: () -> Unit
): Modifier = this.clickable(onClick = onClick)