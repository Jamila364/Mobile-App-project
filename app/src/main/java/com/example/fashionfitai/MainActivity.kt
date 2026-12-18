
package com.example.fashionfitai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar

private val Pink = Color(0xFFB85C78)
private val LightPink = Color(0xFFFCEEF2)
private val Cream = Color(0xFFFFFAF7)
private val Dark = Color(0xFF382A30)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StyleSenseApp()
        }
    }
}

@Composable
fun StyleSenseApp() {
    var screen by remember { mutableStateOf("Splash") }
    var loggedIn by remember { mutableStateOf(false) }

    var clothes by remember {
        mutableStateOf(listOf("White Shirt", "Blue Jeans", "Black Shoes"))
    }

    var favorites by remember {
        mutableStateOf(listOf<String>())
    }

    var clothingName by remember { mutableStateOf("") }
    var clothingCategory by remember { mutableStateOf("Shirt") }
    var selectedOccasion by remember { mutableStateOf("Casual") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pink,
            secondary = Color(0xFFD89BAE),
            background = Cream,
            surface = Color.White
        )
    ) {
        LaunchedEffect(Unit) {
            delay(2000)
            screen = "Welcome"
        }

        if (screen == "Splash") {
            SplashScreen()
        } else if (screen == "Welcome") {
            WelcomeScreen(
                onLogin = { screen = "Login" },
                onSignup = { screen = "Signup" }
            )
        } else if (screen == "Login") {
            LoginScreen(
                email = email,
                onEmail = { email = it },
                password = password,
                onPassword = { password = it },
                onLogin = {
                    loggedIn = true
                    screen = "Home"
                },
                onSignup = { screen = "Signup" },
                onForgot = { screen = "Forgot" }
            )
        } else if (screen == "Signup") {
            SignupScreen(
                name = userName,
                onName = { userName = it },
                email = email,
                onEmail = { email = it },
                password = password,
                onPassword = { password = it },
                onCreate = {
                    loggedIn = true
                    screen = "Home"
                },
                onLogin = { screen = "Login" }
            )
        } else if (screen == "Forgot") {
            SimpleFormScreen(
                title = "Forgot Password",
                description = "Enter your email to reset your password.",
                field = "Email Address",
                onBack = { screen = "Login" }
            )
        } else {
            MainAppScreen(
                screen = screen,
                onNavigate = { screen = it },
                clothes = clothes,
                favorites = favorites,
                onAddClothes = {
                    clothes = clothes + clothingName
                    clothingName = ""
                    screen = "Wardrobe"
                },
                onDelete = {
                    clothes = clothes - it
                },
                onFavorite = {
                    favorites = if (favorites.contains(it)) {
                        favorites - it
                    } else {
                        favorites + it
                    }
                },
                clothingName = clothingName,
                onClothingName = { clothingName = it },
                category = clothingCategory,
                onCategory = { clothingCategory = it },
                occasion = selectedOccasion,
                onOccasion = { selectedOccasion = it },
                userName = userName,
                onLogout = {
                    loggedIn = false
                    screen = "Welcome"
                }
            )
        }
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Pink),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("👗", fontSize = 75.sp)
            Spacer(Modifier.height(15.dp))
            Text(
                "StyleSense AI",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                "Your Personal Virtual Outfit Planner",
                color = Color.White,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(35.dp))
            CircularProgressIndicator(color = Color.White)
        }
    }
}

@Composable
fun WelcomeScreen(
    onLogin: () -> Unit,
    onSignup: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("👗", fontSize = 90.sp)
        Text(
            "StyleSense AI",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = Pink
        )
        Text(
            "Discover Your Style",
            fontSize = 18.sp,
            color = Dark
        )
        Spacer(Modifier.height(15.dp))
        Text(
            "Organize your wardrobe and create beautiful outfits.",
            color = Dark
        )
        Spacer(Modifier.height(40.dp))

        MainButton("Login", onLogin)
        Spacer(Modifier.height(12.dp))
        MainButton("Create Account", onSignup)
    }
}

@Composable
fun LoginScreen(
    email: String,
    onEmail: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    onLogin: () -> Unit,
    onSignup: () -> Unit,
    onForgot: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(25.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Heading("Welcome Back!")
        Text("Login to your StyleSense AI account.")
        Spacer(Modifier.height(25.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmail,
            label = { Text("Email Address") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPassword,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth()
        )

        TextButton(onClick = onForgot) {
            Text("Forgot Password?")
        }

        MainButton("Login", onLogin)

        TextButton(onClick = onSignup) {
            Text("Don't have an account? Sign Up")
        }
    }
}

@Composable
fun SignupScreen(
    name: String,
    onName: (String) -> Unit,
    email: String,
    onEmail: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    onCreate: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(25.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Heading("Create Account")
        Text("Join StyleSense AI today.")

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmail,
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPassword,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        MainButton("Sign Up", onCreate)

        TextButton(onClick = onLogin) {
            Text("Already have an account? Login")
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MainAppScreen(
    screen: String,
    onNavigate: (String) -> Unit,
    clothes: List<String>,
    favorites: List<String>,
    onAddClothes: () -> Unit,
    onDelete: (String) -> Unit,
    onFavorite: (String) -> Unit,
    clothingName: String,
    onClothingName: (String) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    occasion: String,
    onOccasion: (String) -> Unit,
    userName: String,
    onLogout: () -> Unit
) {
    Scaffold(
        containerColor = Cream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "StyleSense AI",
                        color = Pink,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White
            ) {
                listOf(
                    "Home",
                    "Wardrobe",
                    "Outfits",
                    "Profile"
                ).forEach { tab ->
                    NavigationBarItem(
                        selected = screen == tab,
                        onClick = { onNavigate(tab) },
                        icon = {},
                        label = { Text(tab) }
                    )
                }
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Spacer(Modifier.height(10.dp))
            }

            when (screen) {

                "Home" -> {
                    item {
                        Heading("Hello, ${userName.ifBlank { "Fashion Lover" }}!")
                        Text("What would you like to wear today?")
                    }

                    item {
                        FeatureCard(
                            "👗 My Wardrobe",
                            "Manage your clothing collection"
                        ) { onNavigate("Wardrobe") }
                    }

                    item {
                        FeatureCard(
                            "✨ AI Outfit Generator",
                            "Get outfit recommendations"
                        ) { onNavigate("AI Generator") }
                    }

                    item {
                        FeatureCard(
                            "📅 Outfit Planner",
                            "Plan your daily and weekly outfits"
                        ) { onNavigate("Calendar") }
                    }

                    item {
                        FeatureCard(
                            "💬 AI Fashion Assistant",
                            "Get fashion tips and advice"
                        ) { onNavigate("Assistant") }
                    }

                    item {
                        Heading("Explore More")
                    }

                    item {
                        FeatureCard("❤️ Favorites", "Your saved outfits") {
                            onNavigate("Favorites")
                        }
                    }

                    item {
                        FeatureCard("🛍 Wishlist", "Saved fashion ideas") {
                            onNavigate("Wishlist")
                        }
                    }
                }

                "Wardrobe" -> {
                    item {
                        Heading("My Wardrobe")
                        Text("Your personal clothing collection")
                        MainButton("＋ Add Clothes") {
                            onNavigate("Add Clothes")
                        }
                    }

                    items(clothes) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(Modifier.padding(15.dp)) {
                                Text("👕 $item", fontSize = 17.sp)
                                Row {
                                    TextButton(
                                        onClick = {
                                            onNavigate("Clothing Details")
                                        }
                                    ) {
                                        Text("Details")
                                    }
                                    TextButton(
                                        onClick = { onDelete(item) }
                                    ) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }

                "Add Clothes" -> {
                    item {
                        Heading("Add New Clothes")
                        OutlinedTextField(
                            value = clothingName,
                            onValueChange = onClothingName,
                            label = { Text("Clothing Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Select Category")
                        listOf("Shirt", "Pants", "Dress", "Shoes", "Accessories")
                            .forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = category == option,
                                        onClick = { onCategory(option) }
                                    )
                                    Text(option)
                                }
                            }
                        MainButton("Save Clothing") {
                            if (clothingName.isNotBlank()) {
                                onAddClothes()
                            }
                        }
                    }
                }

                "Clothing Details" -> {
                    item {
                        Heading("Clothing Details")
                        Text("View your selected wardrobe item.")
                        Text("Category: $category")
                        Text("Edit or delete your clothing from My Wardrobe.")
                    }
                }

                "Outfits" -> {
                    item {
                        Heading("Outfit Creator")
                        Text("Create your own clothing combinations.")
                        Text("Your Wardrobe Items:")
                    }
                    items(clothes) {
                        Text("👕 $it")
                    }
                    item {
                        MainButton("Preview Outfit") {
                            onNavigate("Outfit Preview")
                        }
                    }
                }

                "Outfit Preview" -> {
                    item {
                        Heading("Outfit Preview")
                        Text("Your selected outfit combination")
                        clothes.forEach {
                            Text("👗 $it", fontSize = 18.sp)
                        }
                        MainButton("Save to Favorites") {
                            clothes.forEach { onFavorite(it) }
                            onNavigate("Favorites")
                        }
                    }
                }

                "AI Generator" -> {
                    item {
                        Heading("AI Outfit Generator")
                        Text("Choose an occasion for your outfit.")
                        listOf("Casual", "Party", "Wedding", "Office", "Formal")
                            .forEach {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = occasion == it,
                                        onClick = { onOccasion(it) }
                                    )
                                    Text(it)
                                }
                            }
                        MainButton("Generate Outfit") {
                            onNavigate("AI Recommendations")
                        }
                    }
                }

                "AI Recommendations" -> {
                    item {
                        Heading("Outfit Recommendations")
                        Text("Selected Occasion: $occasion")
                        Text("Suggested items from your wardrobe:")
                        clothes.forEach { Text("✨ $it") }
                        Text("Basic demo suggestions only. AI integration is not connected yet.")
                    }
                }

                "Occasion" -> {
                    item {
                        Heading("Select Occasion")
                        listOf("Casual", "Party", "Wedding", "Office", "Formal")
                            .forEach {
                                TextButton(onClick = {
                                    onOccasion(it)
                                }) {
                                    Text(it)
                                }
                            }
                        Text("Selected: $occasion")
                    }
                }

                "Calendar" -> {
                    item {
                        Heading("Outfit Calendar")
                        Text("Plan your outfits.")
                        Text("Monday - Casual Outfit")
                        Text("Tuesday - Office Outfit")
                        Text("Wednesday - Party Outfit")
                        Text("Thursday - Formal Outfit")
                        Text("Friday - Favorite Outfit")
                    }
                }

                "Favorites" -> {
                    item {
                        Heading("My Favorites")
                        Text("Your saved clothing and outfit items.")
                    }
                    items(favorites) {
                        Text("❤️ $it")
                    }
                }

                "Wishlist" -> {
                    item {
                        Heading("My Wishlist")
                        Text("Save your desired clothing items here.")
                        Text("🛍 Your wishlist is currently empty.")
                    }
                }

                "Assistant" -> {
                    item {
                        Heading("AI Fashion Assistant")
                        Text("Ask fashion-related questions.")
                        Text("Example: What should I wear to a party?")
                        Text("Try color combinations and styling ideas.")
                        Text("AI chat integration will be added later.")
                    }
                }

                "Profile" -> {
                    item {
                        Heading("My Profile")
                        Text("Name: ${userName.ifBlank { "Fashion Lover" }}")
                        Text("Email: Your account email")
                        Text("Fashion Preferences")
                        Text("Account Settings")
                        MainButton("Logout", onLogout)
                    }
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun SimpleFormScreen(
    title: String,
    description: String,
    field: String,
    onBack: () -> Unit
) {
    var value by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(25.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Heading(title)
        Text(description)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text(field) },
            modifier = Modifier.fillMaxWidth()
        )
        MainButton("Submit") { onBack() }
        TextButton(onClick = onBack) {
            Text("Back to Login")
        }
    }
}

@Composable
fun Heading(title: String) {
    Text(
        title,
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold,
        color = Pink
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
fun MainButton(
    title: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Pink
        )
    ) {
        Text(title, fontSize = 16.sp, color = Color.White)
    }
}

@Composable
fun FeatureCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = LightPink
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Dark
            )
            Spacer(Modifier.height(5.dp))
            Text(description, color = Dark)
        }
    }
}
