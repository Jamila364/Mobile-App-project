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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.runtime.collectAsState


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
    val database = remember {
        FashionFitDatabase.getDatabase(context)
    }

    val offlineRepository = remember {
        OfflineWardrobeRepository(database.wardrobeDao())
    }

    val wardrobeItems = offlineRepository.getWardrobe()
        .collectAsState(initial = emptyList()).value

    val backStack = remember { mutableStateOf(listOf("Splash")) }
    val clothes = wardrobeItems.map { it.name }

    val categoryByItem = wardrobeItems.associate {
        it.name to it.category
    }

    val favorites = wardrobeItems
        .filter { it.isFavorite }
        .map { it.name }

    val photoPaths = wardrobeItems.associate {
        it.name to it.localImagePath
    }
    val clothingName = remember { mutableStateOf("") }
    val clothingCategory = remember { mutableStateOf("Shirt") }
    val selectedOccasion = remember { mutableStateOf("Casual") }
    val selectedPhotoPath = remember { mutableStateOf<String?>(null) }

    val personPhotoPath = remember { mutableStateOf<String?>(null) }

    // Profile photo and privacy preference are stored locally on this device.
    val prefs = remember { context.getSharedPreferences("profile_prefs", Context.MODE_PRIVATE) }
    val privacyKey = "private_${vm.userEmail}"
    val isPrivateAccount = remember(vm.userEmail) { mutableStateOf(prefs.getBoolean(privacyKey, false)) }
    LaunchedEffect(vm.userEmail) {
        if (vm.isLoggedIn) vm.loadAccountSettings(context)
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
        uri?.let { vm.uploadProfilePhoto(it, context) }
    }

    val pendingProfilePhotoUri = rememberSaveable { mutableStateOf<String?>(null) }
    val profileCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uriText = pendingProfilePhotoUri.value
        if (success && uriText != null) {
            vm.uploadProfilePhoto(Uri.parse(uriText), context)
        } else if (uriText != null) {
            runCatching { context.contentResolver.delete(Uri.parse(uriText), null, null) }
        }
        pendingProfilePhotoUri.value = null
    }

    fun launchProfileCamera() {
        val file = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
        file.createNewFile()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingProfilePhotoUri.value = uri.toString()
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
        val path = photoPaths[item]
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
        val currentOccasion = selectedOccasion.value
        val tops = wardrobeItems.filter { it.category in listOf("Shirt", "T-Shirt", "Dress") }
        val bottoms = wardrobeItems.filter { it.category in listOf("Jeans", "Trousers", "Skirt") }
        val shoes = wardrobeItems.filter { it.category in listOf("Shoes", "Sneakers", "Heels") }

        if (tops.isEmpty() || shoes.isEmpty() || (bottoms.isEmpty() && tops.none { it.category == "Dress" })) {
            aiError.value = "Add a top or dress and at least one footwear item. For two-piece outfits, also add jeans, trousers or a skirt."
            recommendationItems.value = emptyList()
            return
        }

        // Dresses are one-piece outfits; other tops are paired with a bottom.
        val combinations = buildList {
            for (top in tops) {
                val matchingBottoms = if (top.category == "Dress") listOf<WardrobeItem?>(null)
                else bottoms.map { it as WardrobeItem? }
                for (bottom in matchingBottoms) for (shoe in shoes) add(Triple(top, bottom, shoe))
            }
        }

        fun score(combo: Triple<WardrobeItem, WardrobeItem?, WardrobeItem>): Int {
            val (top, bottom, shoe) = combo
            val cats = listOfNotNull(top.category, bottom?.category, shoe.category)
            val colors = listOfNotNull(top.color, bottom?.color, shoe.color).map { it.lowercase(Locale.ROOT) }
            val neutralCount = colors.count { it in listOf("black", "white", "beige", "grey", "brown", "blue") }
            return when (currentOccasion.lowercase(Locale.ROOT)) {
                "casual" -> (if (shoe.category == "Sneakers") 8 else 0) +
                        (if (top.category == "T-Shirt") 5 else 0) + (if (bottom?.category == "Jeans") 5 else 0)
                "party" -> (if (shoe.category == "Heels") 9 else 0) +
                        (if (top.category == "Dress") 8 else 0) + (if (top.category == "Shirt") 2 else 0)
                "wedding" -> (if (top.category == "Dress") 10 else 0) +
                        (if (shoe.category == "Heels") 8 else 0) + (if (bottom?.category == "Skirt") 4 else 0)
                "office" -> (if (top.category == "Shirt") 8 else 0) +
                        (if (bottom?.category == "Trousers") 8 else 0) +
                        (if (shoe.category == "Shoes") 7 else 0)
                "formal" -> (if (top.category == "Shirt") 7 else 0) +
                        (if (bottom?.category == "Trousers") 7 else 0) +
                        (if (shoe.category == "Shoes" || shoe.category == "Heels") 7 else 0)
                else -> 0
            } + neutralCount + cats.size
        }

        val existingKeys = if (append) recommendationItems.value.map {
            "${it.top}|${it.bottom}|${it.shoes}|${it.occasion}"
        }.toSet() else emptySet()
        val remaining = combinations
            .filter { "${it.first.name}|${it.second?.name ?: "ONE-PIECE"}|${it.third.name}|$currentOccasion" !in existingKeys }
            .groupBy(::score)
            .toSortedMap(compareByDescending { it })
            .values
            .flatMap { sameScoreGroup -> sameScoreGroup.shuffled() }

        if (remaining.isEmpty()) {
            aiError.value = "You have seen all available combinations. Add more clothes to create new outfits."
            return
        }

        scope.launch {
            aiLoading.value = true
            aiError.value = null
            if (!append) recommendationItems.value = emptyList()
            try {
                val newOutfits = withContext(Dispatchers.IO) {
                    remaining.take(6).map { (top, bottom, shoe) ->
                        val collage = createOutfitCollage(
                            context, top.localImagePath, bottom?.localImagePath.orEmpty(), shoe.localImagePath,
                            isDress = top.category == "Dress"
                        )
                        OutfitRecommendation(
                            top = top.name,
                            bottom = bottom?.name.orEmpty(),
                            shoes = shoe.name,
                            occasion = currentOccasion,
                            imagePath = collage
                        )
                    }
                }
                recommendationItems.value = recommendationItems.value + newOutfits
            } catch (e: Exception) {
                aiError.value = e.localizedMessage ?: "Could not create outfit combinations."
            } finally {
                aiLoading.value = false
            }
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
                clothes = clothes,
                categories = categoryByItem,
                favorites = favorites,
                photoPath = selectedPhotoPath.value,
                photoPaths = photoPaths,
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
                        if (name !in clothes) {
                            scope.launch {
                                offlineRepository.addClothing(
                                    WardrobeItem(
                                        name = name,
                                        category = clothingCategory.value,
                                        color = "Other",
                                        season = "All Season",
                                        localImagePath = selectedPhotoPath.value ?: ""
                                    )
                                )
                                clothingName.value = ""
                                selectedPhotoPath.value = null
                                navigateTo("Wardrobe")
                            }
                        } else {
                            aiError.value = "This clothing item already exists."
                        }
                    }
                },
                onEditClothingName = { itemName, newName ->
                    val storedItem = wardrobeItems.firstOrNull { it.name == itemName }
                    if (storedItem != null && newName.isNotBlank()) {
                        scope.launch {
                            offlineRepository.updateName(storedItem.id.toInt(), newName.trim())
                        }
                    }
                },
                onDelete = { item ->
                    scope.launch {
                        val storedItem = wardrobeItems.firstOrNull { it.name == item }
                        storedItem?.let {
                            offlineRepository.deleteClothing(it.id.toInt())
                            if (it.localImagePath.isNotBlank()) File(it.localImagePath).delete()
                        }
                    }
                    if (selectedClothing.value == item) selectedClothing.value = null
                },
                onFavorite = { item ->
                    val storedItem = wardrobeItems.firstOrNull { it.name == item }
                    storedItem?.let {
                        scope.launch {
                            offlineRepository.updateFavorite(
                                it.id.toInt(),
                                !it.isFavorite
                            )
                        }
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
                profilePhotoPath = vm.profilePhotoUrl,
                onPickProfilePhoto = { profileGalleryLauncher.launch("image/*") },
                onTakeProfilePhoto = { launchProfileCamera() },
                onRemoveProfilePhoto = { vm.removeProfilePhoto(context) },
                isPrivate = isPrivateAccount.value,
                onPrivacyChange = { value ->
                    isPrivateAccount.value = value
                    prefs.edit().putBoolean(privacyKey, value).apply()
                },
                onAsk = { q -> OfflineFashionAssistant.reply(q, wardrobeItems) },
                userName = vm.userName,
                userEmail = vm.userEmail,
                onUpdateName = { vm.updateProfileName(it) },
                accountMessage = vm.info ?: vm.error,
                accountLoading = vm.loading,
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
    onEditClothingName: (String, String) -> Unit,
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
    onUpdateName: (String) -> Unit,
    accountMessage: String?,
    accountLoading: Boolean,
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
                            FeatureCard("🧺 My Wardrobe", "Manage your collection", Color(0xFFF7E4EA)) { onNavigate("Wardrobe") }
                            FeatureCard("✨ AI Outfit Recommendations", "Create outfit combinations", Color(0xFFE8EAF8)) { onNavigate("AI Generator") }
                            FeatureCard("❤️ Favorites", "Your saved items", Color(0xFFFFF0E4)) { onNavigate("Favorites") }
                            FeatureCard("💬 AI Assistant", "Get styling advice", Color(0xFFE5F2EC)) { onNavigate("Assistant") }
                        }

                        "Wardrobe" -> {
                            Heading("My Wardrobe")
                            MainButton("＋ Add") { onNavigate("Add Clothes") }
                            if (clothes.isEmpty()) {
                                Text("Your wardrobe is empty. Tap Add Clothes to add your first item.", color = Color.Gray)
                            }
                            clothes.forEach { item ->
                                WardrobeItemCard(
                                    name = item,
                                    photoPath = photoPaths[item],
                                    category = categories[item],
                                    onClick = { onDetailsClick(item) },
                                    onDelete = { onDelete(item) },
                                    onEdit = { newName -> onEditClothingName(item, newName) }
                                )
                            }
                        }

                        "Add Clothes" -> {
                            Heading("Add Wardrobe Items")
                            OutlinedTextField(
                                value = clothingName,
                                onValueChange = onClothingName,
                                placeholder = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            DropdownSelector(
                                label = "Category",
                                selected = category,
                                options = listOf("Shirt", "Jeans", "Shoes", "Dress", "Others"),
                                onSelected = onCategory
                            )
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
                            MainButton("Add") { onAddClothes() }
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
                            DropdownSelector(
                                label = "Occasion",
                                selected = occasion,
                                options = listOf("Casual", "Party", "Wedding", "Office", "Formal", "Others"),
                                onSelected = onOccasion
                            )
                            Text("Mix and match your wardrobe for every occasion.")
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
                                        val isDressOutfit = outfit.bottom.isBlank()
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(if (isDressOutfit) "👗" else "👚", fontSize = 22.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Text("${if (isDressOutfit) "Dress" else "Top"}: ${outfit.top}", color = Dark)
                                        }
                                        if (!isDressOutfit) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(if (outfit.bottom.contains("jean", true)) "👖" else "👖", fontSize = 22.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Text("Bottom: ${outfit.bottom}", color = Dark)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("👟", fontSize = 22.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Text("Shoes: ${outfit.shoes}", color = Dark)
                                        }
                                    }
                                }
                            }

                            if (aiLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Pink)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Creating your outfit combinations...")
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
                                        Text(if (msg.isUser) msg.text else msg.text.replace(Regex("\\s*\\([^)]*\\)"), "").trim(), color = if (msg.isUser) Color.White else Dark)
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
                                                "Sorry, something went wrong. Please try again."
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
                            OutlinedButton(
                                onClick = onRemoveProfilePhoto,
                                enabled = profilePhotoPath != null && !accountLoading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🗑 Remove Profile Photo")
                            }

                            val editableName = remember(userName) { mutableStateOf(userName) }
                            val showNameEditor = remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Name", color = Color.Gray, fontSize = 12.sp)
                                    Text(userName.ifBlank { "Fashion Lover" }, color = Dark, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                                }
                                IconButton(onClick = {
                                    editableName.value = userName
                                    showNameEditor.value = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit profile name", tint = Pink)
                                }
                            }
                            if (showNameEditor.value) {
                                AlertDialog(
                                    onDismissRequest = { showNameEditor.value = false },
                                    title = { Text("Edit Profile Name") },
                                    text = {
                                        OutlinedTextField(
                                            value = editableName.value,
                                            onValueChange = { editableName.value = it },
                                            placeholder = { Text("Your name") },
                                            singleLine = true
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(
                                            enabled = editableName.value.isNotBlank() && !accountLoading,
                                            onClick = {
                                                onUpdateName(editableName.value.trim())
                                                showNameEditor.value = false
                                            }
                                        ) { Text(if (accountLoading) "Saving..." else "Save") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showNameEditor.value = false }) { Text("Cancel") }
                                    }
                                )
                            }
                            Text("Email: $userEmail")
                            accountMessage?.let { Text(it, color = if (it.contains("failed", true) || it.contains("could not", true)) Color.Red else Pink) }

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
private fun DropdownSelector(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    val expanded = remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = true,
            label = { Text(label) },
            trailingIcon = {
                TextButton(onClick = { expanded.value = true }) {
                    Text(if (expanded.value) "▲" else "▼", color = Pink)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        // A transparent click layer makes the complete field open the menu reliably.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 52.dp)
                .clickable { expanded.value = true }
        )
        DropdownMenu(
            expanded = expanded.value,
            onDismissRequest = { expanded.value = false },
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded.value = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, cardColor: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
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
    onDelete: () -> Unit,
    onEdit: (String) -> Unit
) {
    val editDialog = remember { mutableStateOf(false) }
    val editedName = remember(name) { mutableStateOf(name) }
    val emoji = when (category) {
        "Shirt" -> "👔"
        "T-Shirt" -> "👕"
        "Jeans" -> "👖"
        "Shoes" -> "👞"
        "Sneakers" -> "👟"
        "Heels" -> "👠"
        "Dress" -> "👗"
        else -> "🧥"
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
            IconButton(onClick = {
                editedName.value = name
                editDialog.value = true
            }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit name", tint = Color(0xFF7186B8))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Pink)
            }
        }
    }
    if (editDialog.value) {
        AlertDialog(
            onDismissRequest = { editDialog.value = false },
            title = { Text("Edit Clothing Name") },
            text = {
                OutlinedTextField(
                    value = editedName.value,
                    onValueChange = { editedName.value = it },
                    placeholder = { Text("Clothing name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editedName.value.isNotBlank(),
                    onClick = {
                        onEdit(editedName.value.trim())
                        editDialog.value = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editDialog.value = false }) { Text("Cancel") }
            }
        )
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


private object OfflineFashionAssistant {
    fun reply(question: String, wardrobe: List<WardrobeItem>): String {
        val q = question.lowercase(Locale.ROOT)
        if (wardrobe.isEmpty()) return "Your wardrobe is empty. Add clothes first so I can make suggestions from your own items."

        val tops = wardrobe.filter { it.category in listOf("Shirt", "T-Shirt") }
        val dresses = wardrobe.filter { it.category == "Dress" }
        val bottoms = wardrobe.filter { it.category in listOf("Jeans", "Trousers", "Skirt") }
        val shoes = wardrobe.filter { it.category in listOf("Shoes", "Sneakers", "Heels") }
        val outerwear = wardrobe.filter { it.category in listOf("Jacket", "Coat", "Sweater") }
        val accessories = wardrobe.filter { it.category == "Accessories" }
        fun names(items: List<WardrobeItem>) = items.take(3).joinToString { it.name }.ifBlank { "none saved yet" }
        fun colors(items: List<WardrobeItem>) = items.map { it.color }.filter { it.isNotBlank() && it != "Other" }.distinct().joinToString().ifBlank { "not added yet" }

        return when {
            listOf("wedding", "shaadi", "bridal guest").any(q::contains) ->
                "For a wedding look, start with a dress if you have one (${names(dresses)}); otherwise choose a neat shirt (${names(tops)}) with a skirt or trousers (${names(bottoms)}). Heels can make it feel more dressed-up (${names(shoes)}). Add an accessory if available (${names(accessories)})."
            listOf("party", "birthday", "celebration").any(q::contains) ->
                "For a party, try a dress (${names(dresses)}) with heels (${names(shoes)}), or a statement shirt (${names(tops)}) with your best skirt/jeans (${names(bottoms)}). Choose one standout colour and keep the other pieces calmer."
            listOf("formal", "event", "presentation").any(q::contains) ->
                "For a formal event, choose a structured shirt (${names(tops)}) with trousers or a skirt (${names(bottoms)}). Pair it with your simplest formal shoes (${names(shoes)}); a jacket or coat can finish the look (${names(outerwear)})."
            listOf("office", "work", "university", "class").any(q::contains) ->
                "For office or class, keep it comfortable and neat: shirt (${names(tops)}) with trousers or dark jeans (${names(bottoms)}), plus simple shoes (${names(shoes)}). A sweater or jacket is useful in cooler weather (${names(outerwear)})."
            listOf("casual", "daily", "everyday", "brunch").any(q::contains) ->
                "For a casual day, a T-shirt (${names(tops)}) with jeans (${names(bottoms)}) and sneakers (${names(shoes)}) is an easy option. If you prefer a one-piece look, use a dress (${names(dresses)})."
            listOf("winter", "cold", "thand").any(q::contains) ->
                "For cooler weather, layer a shirt or T-shirt (${names(tops)}) with a sweater, jacket or coat (${names(outerwear)}), then add jeans/trousers (${names(bottoms)}) and closed shoes (${names(shoes)})."
            listOf("colour", "color").any(q::contains) ->
                "Your saved top colours are ${colors(tops + dresses)} and your bottom colours are ${colors(bottoms)}. A simple approach is one main colour with a neutral shade; add your clothing colours in item details for more precise matching."
            q.contains("wardrobe") || q.contains("clothes") ->
                "You have ${wardrobe.size} item(s) saved. Categories: ${wardrobe.groupingBy { it.category }.eachCount().entries.joinToString { "${it.key}: ${it.value}" }}."
            else ->
                "I can help with wedding, party, formal, office, casual and winter outfits. Tell me the occasion and I’ll use your saved items: tops (${tops.size}), dresses (${dresses.size}), bottoms (${bottoms.size}), shoes (${shoes.size})."
        }
    }
}

private fun createOutfitCollage(
    context: Context,
    topPath: String,
    bottomPath: String,
    shoesPath: String,
    isDress: Boolean = false
): String? {
    val entries = if (isDress) {
        listOf("DRESS" to topPath, "SHOES" to shoesPath)
    } else {
        listOf("TOP" to topPath, "BOTTOM" to bottomPath, "SHOES" to shoesPath)
    }.filter { it.second.isNotBlank() }

    val bitmaps = entries.map { (label, path) ->
        label to BitmapFactory.decodeFile(path)
    }
    if (bitmaps.none { it.second != null }) return null

    val width = 900
    val height = 1100
    val cellHeight = height / bitmaps.size
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(output)
    canvas.drawColor(android.graphics.Color.WHITE)

    bitmaps.forEachIndexed { index, (label, bitmap) ->
        val top = index * cellHeight
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        if (bitmap != null) {
            val maxImageHeight = cellHeight - 65
            val ratio = minOf(520f / bitmap.width, maxImageHeight.toFloat() / bitmap.height)
            val scaledWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val scaledHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
            val left = (width - scaled.width) / 2
            canvas.drawBitmap(scaled, left.toFloat(), (top + 8).toFloat(), paint)
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
        }
        paint.color = android.graphics.Color.DKGRAY
        paint.textSize = 28f
        canvas.drawText(label, 24f, (top + cellHeight - 12).toFloat(), paint)
    }

    val file = File(context.filesDir, "offline_outfit_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { output.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    output.recycle()
    return file.absolutePath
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