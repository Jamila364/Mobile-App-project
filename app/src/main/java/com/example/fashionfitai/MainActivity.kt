
package com.example.fashionfitai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private val Pink = Color(0xFFB85C78)
private val LightPink = Color(0xFFFCEEF2)
private val Cream = Color(0xFFFFFAF7)
private val Dark = Color(0xFF382A30)

data class OutfitRecommendation(
    val top: String,
    val bottom: String,
    val shoes: String,
    val occasion: String
)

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

    val vm: AuthViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var backStack by remember {
        mutableStateOf(listOf("Splash"))
    }

    var clothes by remember {
        mutableStateOf(
            listOf(
                "White Shirt",
                "Blue Jeans",
                "Black Shoes"
            )
        )
    }

    var categoryByItem by remember {
        mutableStateOf(
            mapOf(
                "White Shirt" to "Shirt",
                "Blue Jeans" to "Jeans",
                "Black Shoes" to "Shoes"
            )
        )
    }

    var favorites by remember {
        mutableStateOf(listOf<String>())
    }

    var clothingName by remember {
        mutableStateOf("")
    }

    var clothingCategory by remember {
        mutableStateOf("Shirt")
    }

    var selectedOccasion by remember {
        mutableStateOf("Casual")
    }

    var selectedPhotoPath by remember {
        mutableStateOf<String?>(null)
    }

    var photoPaths by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }

    var selectedClothing by remember {
        mutableStateOf<String?>(null)
    }

    var aiResults by remember {
        mutableStateOf<List<Pair<String, Float>>>(emptyList())
    }

    var aiLoading by remember {
        mutableStateOf(false)
    }

    var aiError by remember {
        mutableStateOf<String?>(null)
    }

    var recommendationItems by remember {
        mutableStateOf<List<OutfitRecommendation>>(emptyList())
    }

    var activeAiItem by remember {
        mutableStateOf<String?>(null)
    }

    // Load classifier only when needed.
    val classifier = remember {
        FashionClassifier(context)
    }

    DisposableEffect(classifier) {
        onDispose {
            classifier.close()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->

        bitmap?.let {
            selectedPhotoPath = saveBitmapToStorage(context, it)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        uri?.let {
            selectedPhotoPath = saveGalleryImage(context, it)
        }
    }

    val screen = backStack.last()

    val rootScreens = setOf(
        "Home", "Wardrobe", "Outfits", "Profile"
    )

    fun navigateTo(route: String) {

        if (route in rootScreens) {
            backStack = listOf(route)
        } else if (backStack.last() != route) {
            backStack = backStack + route
        }
    }

    fun goBack() {

        if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        } else if (screen != "Home") {
            backStack = listOf("Home")
        }
    }

    // AI clothing recognition

    fun classifyClothing(item: String) {

        val path = photoPaths[item]

        if (path == null) {
            aiError = "Please add a photo for this clothing item."
            return
        }

        scope.launch {

            aiLoading = true
            aiError = null
            aiResults = emptyList()
            activeAiItem = item

            try {

                val results = withContext(Dispatchers.Default) {

                    val bitmap = BitmapFactory.decodeFile(path)
                        ?: throw Exception("Unable to load image.")

                    classifier.predict(bitmap)
                }

                aiResults = results

            } catch (e: Exception) {

                aiError = e.message ?: "AI recognition failed."

            } finally {

                aiLoading = false
            }
        }
    }

    // Complete outfit recommendation generator

    fun generateRecommendations() {

        aiLoading = true
        aiError = null
        recommendationItems = emptyList()

        val tops = clothes.filter { item ->

            categoryByItem[item] in listOf(
                "Shirt",
                "T-Shirt"
            )
        }

        val bottoms = clothes.filter { item ->

            categoryByItem[item] in listOf(
                "Jeans",
                "Trousers"
            )
        }

        val availableShoes = clothes.filter { item ->

            categoryByItem[item] in listOf(
                "Shoes",
                "Sneakers",
                "Heels"
            )
        }

        val occasionShoes = when (selectedOccasion) {

            "Casual" -> availableShoes.filter {
                categoryByItem[it] in listOf(
                    "Sneakers", "Shoes"
                )
            }

            "Party" -> availableShoes.filter {
                categoryByItem[it] in listOf(
                    "Heels", "Shoes"
                )
            }

            "Wedding" -> availableShoes.filter {
                categoryByItem[it] in listOf(
                    "Heels", "Shoes"
                )
            }

            "Office" -> availableShoes.filter {
                categoryByItem[it] == "Shoes"
            }

            "Formal" -> availableShoes.filter {
                categoryByItem[it] in listOf(
                    "Shoes", "Heels"
                )
            }

            else -> availableShoes
        }

        if (tops.isEmpty()) {

            aiError = "Please add a Shirt or T-Shirt to your wardrobe."
            aiLoading = false
            return
        }

        if (bottoms.isEmpty()) {

            aiError = "Please add Jeans or Trousers to your wardrobe."
            aiLoading = false
            return
        }

        if (occasionShoes.isEmpty()) {

            aiError = "Please add suitable shoes for $selectedOccasion."
            aiLoading = false
            return
        }

        val combinations = mutableListOf<OutfitRecommendation>()

        for (top in tops) {

            for (bottom in bottoms) {

                for (shoe in occasionShoes) {

                    combinations.add(
                        OutfitRecommendation(
                            top = top,
                            bottom = bottom,
                            shoes = shoe,
                            occasion = selectedOccasion
                        )
                    )
                }
            }
        }

        recommendationItems = combinations
            .distinct()
            .shuffled()
            .take(3)

        aiLoading = false

        if (recommendationItems.isEmpty()) {
            aiError = "No outfit combinations available."
        }
    }

    BackHandler(enabled = screen != "Home") {

        if (screen == "Login") {
            backStack = listOf("Home")
        } else {
            goBack()
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pink,
            secondary = Color(0xFFD89BAE),
            background = Cream,
            surface = Color.White
        )
    ) {

        when (screen) {

            "Splash" -> {

                SplashScreen {

                    backStack = listOf(
                        if (vm.isLoggedIn) "Home" else "Login"
                    )
                }
            }

            "Login" -> {

                LoginScreen(
                    vm = vm,
                    onLoggedIn = {
                        backStack = listOf("Home")
                    },
                    onGoSignUp = {
                        vm.clearMessages()
                        navigateTo("Signup")
                    }
                )
            }

            "Signup" -> {

                SignUpScreen(
                    vm = vm,
                    onSignedUp = {
                        backStack = listOf("Home")
                    },
                    onGoLogin = {
                        vm.clearMessages()
                        goBack()
                    }
                )
            }

            else -> {

                MainAppScreen(
                    screen = screen,
                    onNavigate = { navigateTo(it) },
                    onBack = { goBack() },

                    clothes = clothes,
                    favorites = favorites,

                    photoPath = selectedPhotoPath,
                    photoPaths = photoPaths,

                    selectedClothing = selectedClothing,

                    onDetailsClick = {
                        selectedClothing = it
                        navigateTo("Clothing Details")
                    },

                    onCameraClick = {
                        cameraLauncher.launch(null)
                    },

                    onGalleryClick = {
                        galleryLauncher.launch("image/*")
                    },

                    onAddClothes = {

                        if (clothingName.isNotBlank()) {

                            val name = clothingName.trim()

                            if (name !in clothes) {

                                clothes = clothes + name

                                categoryByItem =
                                    categoryByItem + (
                                            name to clothingCategory
                                            )

                                selectedPhotoPath?.let { path ->

                                    photoPaths =
                                        photoPaths + (name to path)
                                }

                                clothingName = ""
                                selectedPhotoPath = null

                                navigateTo("Wardrobe")

                            } else {

                                aiError = "This clothing item already exists."
                            }
                        }
                    },

                    onDelete = { item ->

                        photoPaths[item]?.let {
                            File(it).delete()
                        }

                        photoPaths = photoPaths - item
                        categoryByItem = categoryByItem - item
                        clothes = clothes - item
                        favorites = favorites - item

                        if (selectedClothing == item) {
                            selectedClothing = null
                        }
                    },

                    onFavorite = {

                        favorites = if (favorites.contains(it)) {
                            favorites - it
                        } else {
                            favorites + it
                        }
                    },

                    clothingName = clothingName,
                    onClothingName = {
                        clothingName = it
                    },

                    category = clothingCategory,
                    onCategory = {
                        clothingCategory = it
                    },

                    occasion = selectedOccasion,
                    onOccasion = {
                        selectedOccasion = it
                        aiError = null
                        recommendationItems = emptyList()
                    },

                    aiResults = aiResults,
                    aiLoading = aiLoading,
                    aiError = aiError,
                    recommendationItems = recommendationItems,
                    activeAiItem = activeAiItem,

                    onRecognize = {
                        classifyClothing(it)
                    },

                    onGenerate = {
                        generateRecommendations()
                    },

                    userName = vm.userName,
                    userEmail = vm.userEmail,

                    onLogout = {
                        vm.signOut()
                        vm.clearMessages()
                        backStack = listOf("Login")
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    screen: String,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,

    clothes: List<String>,
    favorites: List<String>,

    photoPath: String?,
    photoPaths: Map<String, String>,

    selectedClothing: String?,
    onDetailsClick: (String) -> Unit,

    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,

    onAddClothes: () -> Unit,
    onDelete: (String) -> Unit,
    onFavorite: (String) -> Unit,

    clothingName: String,
    onClothingName: (String) -> Unit,

    category: String,
    onCategory: (String) -> Unit,

    occasion: String,
    onOccasion: (String) -> Unit,

    aiResults: List<Pair<String, Float>>,
    aiLoading: Boolean,
    aiError: String?,
    recommendationItems: List<OutfitRecommendation>,
    activeAiItem: String?,

    onRecognize: (String) -> Unit,
    onGenerate: () -> Unit,

    userName: String,
    userEmail: String,
    onLogout: () -> Unit
) {

    val rootScreens = setOf(
        "Home", "Wardrobe", "Outfits", "Profile"
    )

    Scaffold(
        containerColor = Cream,

        topBar = {

            TopAppBar(

                navigationIcon = {

                    if (screen !in rootScreens) {

                        IconButton(onClick = onBack) {

                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Pink
                            )
                        }
                    }
                },

                title = {

                    Text(
                        "FashionFit AI",
                        color = Pink,
                        fontWeight = FontWeight.Bold
                    )
                },

                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Cream
                )
            )
        },

        bottomBar = {

            NavigationBar(containerColor = Color.White) {

                NavigationBarItem(
                    selected = screen == "Home",
                    onClick = { onNavigate("Home") },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Home") }
                )

                NavigationBarItem(
                    selected = screen == "Wardrobe",
                    onClick = { onNavigate("Wardrobe") },
                    icon = { Icon(Icons.Default.Checkroom, null) },
                    label = { Text("Wardrobe") }
                )

                NavigationBarItem(
                    selected = screen == "Outfits",
                    onClick = { onNavigate("Outfits") },
                    icon = { Icon(Icons.Default.AutoAwesome, null) },
                    label = { Text("Outfits") }
                )

                NavigationBarItem(
                    selected = screen == "Profile",
                    onClick = { onNavigate("Profile") },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("Profile") }
                )
            }
        }

    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp),

            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {

                when (screen) {

                    "Home" -> {

                        Heading(
                            "Hello, ${userName.ifBlank { "Fashion Lover" }}!"
                        )

                        Text("What would you like to wear today?")

                        FeatureCard(
                            "👗 My Wardrobe",
                            "Manage your clothing collection"
                        ) {
                            onNavigate("Wardrobe")
                        }

                        FeatureCard(
                            "✨ AI Outfit Generator",
                            "Get complete outfit recommendations"
                        ) {
                            onNavigate("AI Generator")
                        }

                        FeatureCard(
                            "📅 Outfit Planner",
                            "Plan your daily and weekly outfits"
                        ) {
                            onNavigate("Calendar")
                        }

                        FeatureCard(
                            "💬 AI Fashion Assistant",
                            "Get fashion tips and advice"
                        ) {
                            onNavigate("Assistant")
                        }

                        FeatureCard(
                            "❤️ Favorites",
                            "Your saved clothing items"
                        ) {
                            onNavigate("Favorites")
                        }

                        FeatureCard(
                            "🛍 Wishlist",
                            "Save your desired fashion ideas"
                        ) {
                            onNavigate("Wishlist")
                        }
                    }

                    "Wardrobe" -> {

                        Heading("My Wardrobe")

                        Text("Your personal clothing collection")

                        MainButton("＋ Add Clothes") {
                            onNavigate("Add Clothes")
                        }

                        if (clothes.isEmpty()) {
                            Text("Your wardrobe is empty.")
                        }
                    }

                    "Add Clothes" -> {

                        Heading("Add New Clothes")

                        OutlinedTextField(
                            value = clothingName,
                            onValueChange = onClothingName,
                            label = { Text("Clothing Name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Text(
                            "Select Category",
                            fontWeight = FontWeight.Bold
                        )

                        listOf(
                            "Shirt",
                            "T-Shirt",
                            "Jeans",
                            "Trousers",
                            "Dress",
                            "Traditional Dress",
                            "Shoes",
                            "Sneakers",
                            "Heels",
                            "Accessories"
                        ).forEach { option ->

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                RadioButton(
                                    selected = category == option,
                                    onClick = {
                                        onCategory(option)
                                    }
                                )

                                Text(option)
                            }
                        }

                        Text("Add Clothing Photo")

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {

                            OutlinedButton(
                                onClick = onCameraClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("📷 Camera")
                            }

                            OutlinedButton(
                                onClick = onGalleryClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🖼 Gallery")
                            }
                        }

                        photoPath?.let { path ->

                            val bitmap = remember(path) {
                                BitmapFactory.decodeFile(path)
                            }

                            bitmap?.let {

                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = "Selected photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        MainButton("Save Clothing") {
                            onAddClothes()
                        }
                    }

                    "Clothing Details" -> {

                        Heading("Clothing Details")

                        val item = selectedClothing

                        if (item != null && clothes.contains(item)) {

                            photoPaths[item]?.let { path ->

                                val bitmap = remember(path) {
                                    BitmapFactory.decodeFile(path)
                                }

                                bitmap?.let {

                                    Image(
                                        bitmap = it.asImageBitmap(),
                                        contentDescription = item,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(250.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }

                            Text(
                                item,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )

                            MainButton(
                                if (favorites.contains(item))
                                    "Remove from Favorites"
                                else
                                    "Add to Favorites"
                            ) {
                                onFavorite(item)
                            }

                            MainButton("Recognize with AI") {
                                onRecognize(item)
                                onNavigate("Recognition")
                            }

                            MainButton("Delete Clothing") {
                                onDelete(item)
                                onBack()
                            }

                        } else {

                            Text("Clothing item not found.")
                        }
                    }

                    "Recognition" -> {

                        Heading("AI Clothing Recognition")

                        Text("Model prediction for: $activeAiItem")

                        if (aiLoading) {
                            CircularProgressIndicator()
                            Text("Analyzing image...")
                        }

                        aiError?.let {
                            Text(it, color = Color.Red)
                        }

                        aiResults.forEach { (label, confidence) ->

                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                Column(
                                    Modifier.padding(15.dp)
                                ) {

                                    Text(
                                        label,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "Confidence: ${
                                            String.format(
                                                Locale.US,
                                                "%.2f",
                                                confidence * 100
                                            )
                                        }%"
                                    )
                                }
                            }
                        }
                    }

                    "Outfits" -> {

                        Heading("Outfit Creator")

                        Text("Create your own clothing combinations.")

                        Text("Your Wardrobe Items:")

                        clothes.forEach {
                            Text("👗 $it")
                        }

                        MainButton("Preview Outfit") {
                            onNavigate("Outfit Preview")
                        }
                    }

                    "Outfit Preview" -> {

                        Heading("Outfit Preview")

                        clothes.forEach {
                            Text("👗 $it")
                        }

                        MainButton("Save to Favorites") {
                            clothes.forEach {
                                onFavorite(it)
                            }

                            onNavigate("Favorites")
                        }
                    }

                    "AI Generator" -> {

                        Heading("AI Outfit Generator")

                        Text("Choose an occasion:")

                        listOf(
                            "Casual",
                            "Party",
                            "Wedding",
                            "Office",
                            "Formal"
                        ).forEach { option ->

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                RadioButton(
                                    selected = occasion == option,
                                    onClick = {
                                        onOccasion(option)
                                    }
                                )

                                Text(option)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        MainButton("Generate Complete Outfit") {
                            onGenerate()
                            onNavigate("AI Recommendations")
                        }
                    }

                    "AI Recommendations" -> {

                        Heading("AI Outfit Recommendations")

                        Text("Selected Occasion: $occasion")

                        if (aiLoading) {

                            CircularProgressIndicator()

                            Text("Generating outfit combinations...")
                        }

                        aiError?.let {

                            Text(
                                it,
                                color = Color.Red,
                                fontSize = 16.sp
                            )
                        }

                        if (recommendationItems.isNotEmpty()) {

                            Text(
                                "Your Complete Outfit Suggestions",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            recommendationItems.forEachIndexed {
                                    index, outfit ->

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = LightPink
                                    )
                                ) {

                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {

                                        Text(
                                            "✨ Outfit ${index + 1}",
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Pink
                                        )

                                        Divider()

                                        Text(
                                            "👚 Shirt: ${outfit.top}",
                                            fontSize = 17.sp
                                        )

                                        Text(
                                            "👖 Trousers: ${outfit.bottom}",
                                            fontSize = 17.sp
                                        )

                                        Text(
                                            "👟 Shoes: ${outfit.shoes}",
                                            fontSize = 17.sp
                                        )

                                        Text(
                                            "Occasion: ${outfit.occasion}",
                                            fontWeight = FontWeight.Bold,
                                            color = Dark
                                        )
                                    }
                                }
                            }

                            MainButton("Generate More Outfits") {
                                onGenerate()
                            }
                        }
                    }

                    "Calendar" -> {

                        Heading("Outfit Planner")

                        listOf(
                            "Monday - Casual Outfit",
                            "Tuesday - Office Outfit",
                            "Wednesday - Party Outfit",
                            "Thursday - Formal Outfit",
                            "Friday - Favorite Outfit"
                        ).forEach {
                            Text(it)
                        }
                    }

                    "Favorites" -> {

                        Heading("My Favorites")

                        if (favorites.isEmpty()) {
                            Text("No favorites saved yet.")
                        }

                        favorites.forEach {
                            Text("❤️ $it")
                        }
                    }

                    "Wishlist" -> {

                        Heading("My Wishlist")

                        Text("Your wishlist is currently empty.")
                    }

                    "Assistant" -> {

                        Heading("AI Fashion Assistant")

                        Text(
                            "Fashion advice assistant will be added separately."
                        )
                    }

                    "Profile" -> {

                        Heading("My Profile")

                        Text(
                            "Name: ${userName.ifBlank { "Fashion Lover" }}"
                        )

                        Text("Email: $userEmail")

                        MainButton("Logout") {
                            onLogout()
                        }
                    }

                    else -> {

                        Heading("Screen Not Found")

                        MainButton("Go Home") {
                            onNavigate("Home")
                        }
                    }
                }
            }

            if (screen == "Wardrobe") {

                items(clothes) { item ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {

                        Column(Modifier.padding(15.dp)) {

                            photoPaths[item]?.let { path ->

                                val bitmap = remember(path) {
                                    BitmapFactory.decodeFile(path)
                                }

                                bitmap?.let {

                                    Image(
                                        bitmap = it.asImageBitmap(),
                                        contentDescription = item,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }

                            Text(
                                item,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row {

                                TextButton(
                                    onClick = {
                                        onDetailsClick(item)
                                    }
                                ) {
                                    Text("Details")
                                }

                                TextButton(
                                    onClick = {
                                        onFavorite(item)
                                    }
                                ) {
                                    Text(
                                        if (favorites.contains(item))
                                            "♥ Saved"
                                        else
                                            "♡ Favorite"
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        onDelete(item)
                                    }
                                ) {
                                    Text("Delete", color = Color.Red)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(25.dp))
            }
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

        Text(
            title,
            fontSize = 16.sp,
            color = Color.White
        )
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

        Column(Modifier.padding(20.dp)) {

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

private fun saveBitmapToStorage(
    context: Context,
    bitmap: Bitmap
): String {

    val file = File(
        context.filesDir,
        "clothing_${System.currentTimeMillis()}.jpg"
    )

    FileOutputStream(file).use { output ->

        bitmap.compress(
            Bitmap.CompressFormat.JPEG,
            90,
            output
        )
    }

    return file.absolutePath
}

private fun saveGalleryImage(
    context: Context,
    uri: Uri
): String? {

    return try {

        val file = File(
            context.filesDir,
            "clothing_${System.currentTimeMillis()}.jpg"
        )

        val input = context.contentResolver.openInputStream(uri)
            ?: return null

        input.use { source ->

            FileOutputStream(file).use { output ->
                source.copyTo(output)
            }
        }

        file.absolutePath

    } catch (e: Exception) {

        null
    }
}
