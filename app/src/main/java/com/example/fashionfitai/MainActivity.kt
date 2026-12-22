package com.example.fashionfitai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.FileProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

private val Pink = Color(0xFFB85C78)
private val LightPink = Color(0xFFFCEEF2)
private val Cream = Color(0xFFFFFAF7)
private val Dark = Color(0xFF382A30)

data class OutfitRecommendation(
    val top: String,
    val bottom: String,
    val shoes: String,
    val occasion: String,
    val imagePath: String? = null
)

data class AssistantChatItem(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val imageUrl: String? = null
)

// Virtual try-on: person photo + wardrobe garment photo -> backend -> IDM-VTON -> result saved to a file
private suspend fun generateTryOnImage(
    context: Context,
    personPath: String,
    garmentPath: String,
    description: String
): String = withContext(Dispatchers.IO) {
    val bytes = ApiClient.tryOn(personPath, garmentPath, description)
    val out = File(context.filesDir, "outfit_${System.currentTimeMillis()}.png")
    out.writeBytes(bytes)
    out.absolutePath
}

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

    val backStack = remember { mutableStateOf(listOf("Splash")) }
    val clothes = remember { mutableStateOf<List<String>>(emptyList()) }
    val categoryByItem = remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val favorites = remember { mutableStateOf<List<String>>(emptyList()) }
    val clothingName = remember { mutableStateOf("") }
    val clothingCategory = remember { mutableStateOf("Shirt") }
    val selectedOccasion = remember { mutableStateOf("Casual") }
    val selectedPhotoPath = remember { mutableStateOf<String?>(null) }
    val photoPaths = remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val personPhotoPath = remember { mutableStateOf<String?>(null) }

    // ---- Profile photo + account privacy (saved on this device, per account email) ----
    val prefs = remember { context.getSharedPreferences("profile_prefs", Context.MODE_PRIVATE) }
    val photoKey = "photo_${vm.userEmail}"
    val privacyKey = "private_${vm.userEmail}"
    val profilePhotoPath = remember(vm.userEmail) {
        mutableStateOf(prefs.getString(photoKey, null)?.takeIf { File(it).exists() })
    }
    val isPrivateAccount = remember(vm.userEmail) { mutableStateOf(prefs.getBoolean(privacyKey, false)) }

    fun setProfilePhoto(newPath: String?) {
        val old = profilePhotoPath.value
        if (old != null && old != newPath) File(old).delete()
        profilePhotoPath.value = newPath
        val editor = prefs.edit()
        if (newPath == null) editor.remove(photoKey) else editor.putString(photoKey, newPath)
        editor.apply()
    }
    val selectedClothing = remember { mutableStateOf<String?>(null) }
    val aiResults = remember { mutableStateOf<List<Pair<String, Float>>>(emptyList()) }
    val aiLoading = remember { mutableStateOf(false) }
    val aiError = remember { mutableStateOf<String?>(null) }
    val recommendationItems = remember { mutableStateOf<List<OutfitRecommendation>>(emptyList()) }
    val activeAiItem = remember { mutableStateOf<String?>(null) }

    val assistantMessages = remember {
        mutableStateListOf(
            AssistantChatItem(
                id = UUID.randomUUID().toString(),
                text = "Hi! Ask me for outfit advice—for example, wedding guest, office wear, or casual brunch.",
                isUser = false
            )
        )
    }

    val classifier = remember { FashionClassifier(context) }

    DisposableEffect(classifier) {
        onDispose { classifier.close() }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let { selectedPhotoPath.value = saveBitmapToStorage(context, it) }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedPhotoPath.value = saveGalleryImage(context, it) }
    }

    val personGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { personPhotoPath.value = saveGalleryImage(context, it) }
    }

    // Full-quality camera photo for the try-on person image (saved straight to a file via FileProvider)
    val pendingPersonPhoto = rememberSaveable { mutableStateOf<String?>(null) }
    val personCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPersonPhoto.value
        if (success && path != null) {
            personPhotoPath.value = path
        } else if (path != null) {
            File(path).delete()
        }
        pendingPersonPhoto.value = null
    }

    fun launchPersonCamera() {
        val file = File(context.filesDir, "person_${System.currentTimeMillis()}.jpg")
        pendingPersonPhoto.value = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        personCameraLauncher.launch(uri)
    }

    val profileGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { saveGalleryImage(context, it)?.let { path -> setProfilePhoto(path) } }
    }

    val pendingProfilePhoto = rememberSaveable { mutableStateOf<String?>(null) }
    val profileCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingProfilePhoto.value
        if (success && path != null) {
            setProfilePhoto(path)
        } else if (path != null) {
            File(path).delete()
        }
        pendingProfilePhoto.value = null
    }

    fun launchProfileCamera() {
        val file = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
        pendingProfilePhoto.value = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        profileCameraLauncher.launch(uri)
    }

    val screen = backStack.value.last()
    val rootScreens = setOf("Home", "Wardrobe", "Outfits", "Profile")

    fun navigateTo(route: String) {
        if (route in rootScreens) {
            backStack.value = listOf(route)
        } else if (backStack.value.last() != route) {
            backStack.value = backStack.value + route
        }
    }

    fun goBack() {
        if (backStack.value.size > 1) {
            backStack.value = backStack.value.dropLast(1)
        } else if (screen != "Home") {
            backStack.value = listOf("Home")
        }
    }

    fun classifyClothing(item: String) {
        val path = photoPaths.value[item]
        if (path == null) {
            aiError.value = "Please add a photo for this clothing item."
            return
        }

        scope.launch {
            aiLoading.value = true
            aiError.value = null
            aiResults.value = emptyList()
            activeAiItem.value = item

            try {
                val results = withContext(Dispatchers.Default) {
                    val bitmap = BitmapFactory.decodeFile(path)
                        ?: throw Exception("Unable to load image.")
                    classifier.predict(bitmap)
                }
                aiResults.value = results
            } catch (e: Exception) {
                aiError.value = e.message ?: "AI recognition failed."
            } finally {
                aiLoading.value = false
            }
        }
    }

    fun generateRecommendations(append: Boolean = false) {
        val currentClothes = clothes.value
        val currentCategories = categoryByItem.value
        val currentOccasion = selectedOccasion.value

        val tops = currentClothes.filter { currentCategories[it] in listOf("Shirt", "T-Shirt") }
        val bottoms = currentClothes.filter { currentCategories[it] in listOf("Jeans", "Trousers") }
        val availableShoes = currentClothes.filter {
            currentCategories[it] in listOf("Shoes", "Sneakers", "Heels")
        }

        val occasionShoes = when (currentOccasion) {
            "Casual" -> availableShoes.filter { currentCategories[it] in listOf("Sneakers", "Shoes") }
            "Party", "Wedding" -> availableShoes.filter { currentCategories[it] in listOf("Heels", "Shoes") }
            "Office" -> availableShoes.filter { currentCategories[it] == "Shoes" }
            "Formal" -> availableShoes.filter { currentCategories[it] in listOf("Shoes", "Heels") }
            else -> availableShoes
        }

        val fallbackTops = tops.ifEmpty { listOf("Classic Shirt") }
        val fallbackBottoms = bottoms.ifEmpty { listOf("Tailored Trousers") }
        val fallbackShoes = occasionShoes.ifEmpty { listOf("Clean Shoes") }

        val combinations = buildList {
            for (top in fallbackTops) {
                for (bottom in fallbackBottoms) {
                    for (shoe in fallbackShoes) {
                        add(OutfitRecommendation(top, bottom, shoe, currentOccasion))
                    }
                }
            }
        }.distinct()

        scope.launch {
            aiLoading.value = true
            aiError.value = null
            if (!append) recommendationItems.value = emptyList()

            val existingKeys = recommendationItems.value
                .map { "${it.top}|${it.bottom}|${it.shoes}|${it.occasion}" }
                .toSet()

            val pool = combinations.filter {
                "${it.top}|${it.bottom}|${it.shoes}|${it.occasion}" !in existingKeys
            }.ifEmpty { combinations }

            val personPath = personPhotoPath.value
            if (personPath == null) {
                aiError.value = "Please upload your full-body photo first (Outfits screen)."
                aiLoading.value = false
                return@launch
            }

            // Try-on needs a real photo of the garment, so only tops that have a photo qualify
            val withPhotos = pool.filter { photoPaths.value[it.top] != null }
            if (withPhotos.isEmpty()) {
                aiError.value = "Add a photo for at least one Shirt/T-Shirt in your wardrobe."
                aiLoading.value = false
                return@launch
            }

            for (item in withPhotos.shuffled().take(2)) {
                try {
                    val path = generateTryOnImage(
                        context = context,
                        personPath = personPath,
                        garmentPath = photoPaths.value.getValue(item.top),
                        description = item.top
                    )
                    // show each result as soon as it is ready (a try-on can take a while)
                    recommendationItems.value = recommendationItems.value + item.copy(imagePath = path)
                } catch (e: Exception) {
                    aiError.value = "Try-on failed: ${e.message}"
                }
            }
            aiLoading.value = false
        }
    }

    BackHandler(enabled = screen != "Home") {
        if (screen == "Login") {
            backStack.value = listOf("Home")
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
            "Splash" -> SplashScreen {
                backStack.value = listOf(if (vm.isLoggedIn) "Home" else "Login")
            }

            "Login" -> LoginScreen(
                vm = vm,
                onLoggedIn = { backStack.value = listOf("Home") },
                onGoSignUp = {
                    vm.clearMessages()
                    navigateTo("Signup")
                }
            )

            "Signup" -> SignUpScreen(
                vm = vm,
                onSignedUp = { backStack.value = listOf("Home") },
                onGoLogin = {
                    vm.clearMessages()
                    goBack()
                }
            )

            else -> MainAppScreen(
                screen = screen,
                onNavigate = { navigateTo(it) },
                onBack = { goBack() },
                clothes = clothes.value,
                categories = categoryByItem.value,
                favorites = favorites.value,
                photoPath = selectedPhotoPath.value,
                photoPaths = photoPaths.value,
                selectedClothing = selectedClothing.value,
                onDetailsClick = {
                    selectedClothing.value = it
                    navigateTo("Clothing Details")
                },
                onCameraClick = { cameraLauncher.launch(null) },
                onGalleryClick = { galleryLauncher.launch("image/*") },
                onAddClothes = {
                    if (clothingName.value.isNotBlank()) {
                        val name = clothingName.value.trim()
                        if (name !in clothes.value) {
                            clothes.value = clothes.value + name
                            categoryByItem.value =
                                categoryByItem.value + (name to clothingCategory.value)
                            selectedPhotoPath.value?.let { path ->
                                photoPaths.value = photoPaths.value + (name to path)
                            }
                            clothingName.value = ""
                            selectedPhotoPath.value = null
                            navigateTo("Wardrobe")
                        } else {
                            aiError.value = "This clothing item already exists."
                        }
                    }
                },
                onDelete = { item ->
                    photoPaths.value[item]?.let { path -> File(path).delete() }
                    photoPaths.value = photoPaths.value - item
                    categoryByItem.value = categoryByItem.value - item
                    clothes.value = clothes.value - item
                    favorites.value = favorites.value - item
                    if (selectedClothing.value == item) selectedClothing.value = null
                },
                onFavorite = { item ->
                    favorites.value = if (favorites.value.contains(item)) {
                        favorites.value - item
                    } else {
                        favorites.value + item
                    }
                },
                clothingName = clothingName.value,
                onClothingName = { clothingName.value = it },
                category = clothingCategory.value,
                onCategory = { clothingCategory.value = it },
                occasion = selectedOccasion.value,
                onOccasion = {
                    selectedOccasion.value = it
                    aiError.value = null
                    recommendationItems.value = emptyList()
                },
                aiResults = aiResults.value,
                aiLoading = aiLoading.value,
                aiError = aiError.value,
                recommendationItems = recommendationItems.value,
                activeAiItem = activeAiItem.value,
                assistantMessages = assistantMessages,
                onRecognize = { classifyClothing(it) },
                onGenerate = { generateRecommendations(append = false) },
                onGenerateMore = { generateRecommendations(append = true) },
                personPhotoPath = personPhotoPath.value,
                onPickPersonPhoto = { personGalleryLauncher.launch("image/*") },
                onTakePersonPhoto = { launchPersonCamera() },
                profilePhotoPath = profilePhotoPath.value,
                onPickProfilePhoto = { profileGalleryLauncher.launch("image/*") },
                onTakeProfilePhoto = { launchProfileCamera() },
                onRemoveProfilePhoto = { setProfilePhoto(null) },
                isPrivate = isPrivateAccount.value,
                onPrivacyChange = { value ->
                    isPrivateAccount.value = value
                    prefs.edit().putBoolean(privacyKey, value).apply()
                },
                onAsk = { q ->
                    // last message in the list is the question we just added, so leave it out of history
                    val history = assistantMessages.dropLast(1).takeLast(10).map {
                        ChatTurn(if (it.isUser) "user" else "assistant", it.text)
                    }
                    ApiClient.chat(history, q)
                },
                userName = vm.userName,
                userEmail = vm.userEmail,
                onLogout = {
                    vm.signOut()
                    vm.clearMessages()
                    backStack.value = listOf("Login")
                }
            )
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
    categories: Map<String, String>,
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
    assistantMessages: MutableList<AssistantChatItem>,
    onRecognize: (String) -> Unit,
    onGenerate: () -> Unit,
    onGenerateMore: () -> Unit,
    personPhotoPath: String?,
    onPickPersonPhoto: () -> Unit,
    onTakePersonPhoto: () -> Unit,
    profilePhotoPath: String?,
    onPickProfilePhoto: () -> Unit,
    onTakeProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    isPrivate: Boolean,
    onPrivacyChange: (Boolean) -> Unit,
    onAsk: suspend (String) -> String,
    userName: String,
    userEmail: String,
    onLogout: () -> Unit
) {
    val rootScreens = setOf("Home", "Wardrobe", "Outfits", "Profile")
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Cream,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (screen !in rootScreens) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Pink
                            )
                        }
                    }
                },
                title = {
                    Text("FashionFit AI", color = Pink, fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream)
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
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (screen) {
                        "Home" -> {
                            Heading("Hello, ${userName.ifBlank { "Fashion Lover" }}!")
                            FeatureCard("✨ AI Outfit Recommendations", "See how outfits look with photos") { onNavigate("AI Generator") }
                            FeatureCard("💬 AI Assistant", "Get fashion styling advice") { onNavigate("Assistant") }
                            FeatureCard("👗 My Wardrobe", "Manage your clothing items") { onNavigate("Wardrobe") }
                            FeatureCard("❤️ Favorites", "Saved items") { onNavigate("Favorites") }
                        }

                        "Wardrobe" -> {
                            Heading("My Wardrobe")
                            MainButton("＋ Add Clothes") { onNavigate("Add Clothes") }
                            if (clothes.isEmpty()) {
                                Text("Your wardrobe is empty. Tap Add Clothes to add your first item.", color = Color.Gray)
                            }
                            clothes.forEach { item ->
                                WardrobeItemCard(
                                    name = item,
                                    photoPath = photoPaths[item],
                                    category = categories[item],
                                    onClick = { onDetailsClick(item) },
                                    onDelete = { onDelete(item) }
                                )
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
                            listOf("Shirt", "T-Shirt", "Jeans", "Trousers", "Shoes", "Sneakers", "Heels").forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = category == option, onClick = { onCategory(option) })
                                    Text(option)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onCameraClick, modifier = Modifier.weight(1f)) { Text("📷 Camera") }
                                OutlinedButton(onClick = onGalleryClick, modifier = Modifier.weight(1f)) { Text("🖼 Gallery") }
                            }
                            photoPath?.let { path ->
                                remember(path) { BitmapFactory.decodeFile(path) }?.let { bitmap ->
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Selected photo",
                                        modifier = Modifier.fillMaxWidth().height(200.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            if (photoPath == null) {
                                Text(
                                    "Tip: add a photo with Camera or Gallery so this item shows in your wardrobe.",
                                    color = Color.Gray,
                                    fontSize = 13.sp
                                )
                            }
                            MainButton("Save Clothing") { onAddClothes() }
                        }

                        "Clothing Details" -> {
                            Heading("Clothing Details")
                            val item = selectedClothing
                            if (item != null && clothes.contains(item)) {
                                photoPaths[item]?.let { path ->
                                    remember(path) { BitmapFactory.decodeFile(path) }?.let { bitmap ->
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = item,
                                            modifier = Modifier.fillMaxWidth().height(250.dp),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                Text(item, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                MainButton(if (favorites.contains(item)) "Remove from Favorites" else "Add to Favorites") { onFavorite(item) }
                                MainButton("Recognize with AI") {
                                    onRecognize(item)
                                    onNavigate("Recognition")
                                }
                                MainButton("Delete Clothing") {
                                    onDelete(item)
                                    onBack()
                                }
                            }
                        }

                        "Recognition" -> {
                            Heading("AI Clothing Recognition")
                            Text("Prediction for: $activeAiItem")
                            if (aiLoading) CircularProgressIndicator()
                            aiError?.let { Text(it, color = Color.Red) }
                            aiResults.forEach { (label, confidence) ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(15.dp)) {
                                        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Text("Confidence: ${String.format(Locale.US, "%.2f", confidence * 100)}%")
                                    }
                                }
                            }
                        }

                        "Outfits", "AI Generator" -> {
                            Heading("AI Outfit Recommendations")
                            Text("Choose an occasion:")
                            listOf("Casual", "Party", "Wedding", "Office", "Formal").forEach { option ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = occasion == option, onClick = { onOccasion(option) })
                                    Text(option)
                                }
                            }
                            Text("Your photo (full body, standing straight, plain background works best):")
                            personPhotoPath?.let { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Your photo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onTakePersonPhoto, modifier = Modifier.weight(1f)) {
                                    Text("📷 Take Photo")
                                }
                                OutlinedButton(onClick = onPickPersonPhoto, modifier = Modifier.weight(1f)) {
                                    Text("🖼 Gallery")
                                }
                            }
                            MainButton("Generate Outfits") {
                                onGenerate()
                                onNavigate("AI Recommendations")
                            }
                        }

                        "AI Recommendations" -> {
                            Heading("AI Outfit Recommendations")
                            Text("Occasion: $occasion")
                            aiError?.let { Text(it, color = Color.Red) }

                            recommendationItems.forEachIndexed { index, outfit ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = LightPink)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        outfit.imagePath?.let { path ->
                                            AsyncImage(
                                                model = File(path),
                                                contentDescription = "Outfit ${index + 1}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(400.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                        Text("✨ Outfit ${index + 1}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Pink)
                                        HorizontalDivider()
                                        Text("Top: ${outfit.top}")
                                        Text("Bottom: ${outfit.bottom}")
                                        Text("Shoes: ${outfit.shoes}")
                                    }
                                }
                            }

                            if (aiLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Pink)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Generating try-on... (can take 1-2 minutes)")
                                }
                            }

                            MainButton(if (aiLoading) "Generating..." else "Generate More Outfits") {
                                if (!aiLoading) onGenerateMore()
                            }
                        }

                        "Assistant" -> {
                            val input = remember { mutableStateOf("") }
                            val thinking = remember { mutableStateOf(false) }

                            Heading("AI Fashion Assistant")

                            assistantMessages.forEach { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 290.dp)
                                            .background(
                                                color = if (msg.isUser) Pink else Color.White,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .padding(12.dp)
                                    ) {
                                        Text(msg.text, color = if (msg.isUser) Color.White else Dark)
                                    }
                                }
                            }

                            if (thinking.value) {
                                Text("AI Assistant is thinking...", color = Color.Gray, fontSize = 12.sp)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = input.value,
                                    onValueChange = { input.value = it },
                                    placeholder = { Text("Ask outfit advice...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    enabled = !thinking.value,
                                    onClick = {
                                        val q = input.value.trim()
                                        if (q.isEmpty()) return@IconButton
                                        input.value = ""
                                        assistantMessages.add(AssistantChatItem(UUID.randomUUID().toString(), q, true))
                                        thinking.value = true
                                        scope.launch {
                                            val reply = try {
                                                onAsk(q)
                                            } catch (e: Exception) {
                                                "Sorry, I couldn't reach the AI right now (${e.message})."
                                            }
                                            assistantMessages.add(
                                                AssistantChatItem(UUID.randomUUID().toString(), reply, false)
                                            )
                                            thinking.value = false
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Pink)
                                }
                            }
                        }

                        "Favorites" -> {
                            Heading("Favorites")
                            if (favorites.isEmpty()) Text("No favorites yet.")
                            favorites.forEach { Text("❤️ $it") }
                        }

                        "Profile" -> {
                            Heading("Profile")

                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (profilePhotoPath != null) {
                                    AsyncImage(
                                        model = File(profilePhotoPath),
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(120.dp).clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(120.dp).clip(CircleShape).background(LightPink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = Pink, modifier = Modifier.size(64.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onTakeProfilePhoto, modifier = Modifier.weight(1f)) { Text("📷 Camera") }
                                OutlinedButton(onClick = onPickProfilePhoto, modifier = Modifier.weight(1f)) { Text("🖼 Gallery") }
                            }
                            if (profilePhotoPath != null) {
                                OutlinedButton(onClick = onRemoveProfilePhoto, modifier = Modifier.fillMaxWidth()) {
                                    Text("🗑 Remove Photo")
                                }
                            }

                            Text("Name: ${userName.ifBlank { "Fashion Lover" }}")
                            Text("Email: $userEmail")

                            Text("Account Privacy", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Dark)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = !isPrivate, onClick = { onPrivacyChange(false) })
                                Text("Public")
                                Spacer(Modifier.width(20.dp))
                                RadioButton(selected = isPrivate, onClick = { onPrivacyChange(true) })
                                Text("Private")
                            }

                            MainButton("Sign Out") { onLogout() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text = text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Dark)
}

@Composable
private fun FeatureCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Dark)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 13.sp, color = Color.Gray)
        }
    }
}

// There is no trousers emoji, so draw a simple pair of trousers
@Composable
private fun TrousersIcon(modifier: Modifier = Modifier, color: Color = Color(0xFF6D5D4B)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.20f, 0f)
            lineTo(w * 0.80f, 0f)
            lineTo(w * 0.88f, h)
            lineTo(w * 0.56f, h)
            lineTo(w * 0.50f, h * 0.35f)
            lineTo(w * 0.44f, h)
            lineTo(w * 0.12f, h)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun WardrobeItemCard(
    name: String,
    photoPath: String?,
    category: String?,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val emoji = when (category) {
        "Shirt" -> "👔"
        "T-Shirt" -> "👕"
        "Jeans" -> "👖"
        "Shoes" -> "👞"
        "Sneakers" -> "👟"
        "Heels" -> "👠"
        else -> "👗"
    }
    val tileColor = when (category) {
        "Shirt" -> Color(0xFFE3F2FD)      // light blue
        "T-Shirt" -> Color(0xFFE8F5E9)    // light green
        "Jeans" -> Color(0xFFD6E4F5)      // denim
        "Trousers" -> Color(0xFFEFEBE9)   // beige
        "Shoes" -> Color(0xFFFFF3E0)      // light orange
        "Sneakers" -> Color(0xFFE0F7FA)   // light cyan
        "Heels" -> Color(0xFFFCE4EC)      // light pink
        else -> LightPink
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (photoPath != null) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tileColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (category == "Trousers") {
                        TrousersIcon(Modifier.size(38.dp))
                    } else {
                        Text(emoji, fontSize = 28.sp)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Dark)
                Text(
                    if (category != null) "$category · Tap to view details" else "Tap to view details",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Pink)
            }
        }
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Pink),
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

private fun saveBitmapToStorage(context: Context, bitmap: Bitmap): String {
    val file = File(context.filesDir, "clothing_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
    return file.absolutePath
}

private fun saveGalleryImage(context: Context, uri: Uri): String? {
    val input = context.contentResolver.openInputStream(uri) ?: return null
    val file = File(context.filesDir, "clothing_${System.currentTimeMillis()}.jpg")
    input.use { stream -> FileOutputStream(file).use { out -> stream.copyTo(out) } }
    return file.absolutePath
}