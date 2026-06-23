package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.IngredientEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.FridgeViewModel
import com.example.ui.viewmodel.Screen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandingScreen(
    viewModel: FridgeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ingredients by viewModel.ingredients.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val userMode by viewModel.userMode.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var manuallyTypedText by remember { mutableStateOf("") }
    var shareCardRecipeName by remember { mutableStateOf<String?>(null) }

    // Floating animation loop for background ingredients
    val infiniteTransition = rememberInfiniteTransition(label = "floating")
    val floatOffset1 by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float1"
    )
    val floatOffset2 by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float2"
    )
    val floatRotation by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutLinearInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    // Intent Launchers for Photo Input
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                } else {
                    val source = ImageDecoder.createSource(context.contentResolver, it)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                }
                viewModel.scanFridgePhoto(bitmap)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            viewModel.scanFridgePhoto(it)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(VibrantGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Kitchen,
                                contentDescription = "App Icon",
                                tint = VibrantGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "What's Dying?",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Slate900,
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CreamWhite
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = VibrantGreen,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .testTag("add_ingredient_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Ingredient Manually", modifier = Modifier.size(26.dp))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamWhite)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. HERO BANNER: Y Combinator/Apple Style
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFE8F5E9), Color(0xFFFFF7ED))
                            )
                        )
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(28.dp))
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Floating ingredients container at the top of hero
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingIngredientChip(emoji = "🍅", name = "Tomato", offset = floatOffset1, rotation = floatRotation)
                            FloatingIngredientChip(emoji = "🥛", name = "Milk", offset = floatOffset2, rotation = -floatRotation)
                            FloatingIngredientChip(emoji = "🥚", name = "Eggs", offset = floatOffset2, rotation = floatRotation)
                            FloatingIngredientChip(emoji = "🧀", name = "Cheese", offset = floatOffset1, rotation = -floatRotation)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Large beautiful illustrated character / title
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color.White)
                                .shadow(2.dp, RoundedCornerShape(32.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.fridge_hero_illustration),
                                contentDescription = "Friendly nervous fridge character",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp))
                                    .rotate(floatRotation),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Your Fridge Already Has Dinner Inside",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Slate900,
                            textAlign = TextAlign.Center,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.5).sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Snap a photos of ingredients. Get a perfectly computed delicious recipe in 10 seconds flat.",
                            fontSize = 13.sp,
                            color = Slate700,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Core Call-to-Actions (Large touch targets with Vercel/Linear polish)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { takePictureLauncher.launch() },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(54.dp)
                                    .testTag("take_photo_button")
                                    .shadow(4.dp, RoundedCornerShape(16.dp)),
                                colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = "Camera", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scan My Fridge", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = { pickImageLauncher.launch("image/*") },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(54.dp)
                                    .testTag("upload_photo_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Slate700),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = "Upload", modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Upload", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. FRIDGE GENIE ASSISTANT (Premium fun dialog / dynamic tips)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SoftOrangeBg)
                        .border(1.dp, WarmOrange.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(WarmOrange.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🧞", fontSize = 22.sp)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fridge Genie",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarmOrange
                        )
                        val genieMessage = when {
                            ingredients.isEmpty() -> "Your fridge is currently empty. Put some snacks in or use a promo scan preset to test things!"
                            ingredients.any { 
                                val lifespanMs = it.estimatedExpirationDays * 24 * 3600 * 1000L
                                val expiryTimestamp = it.purchaseDate + lifespanMs
                                val daysLeft = ((expiryTimestamp - System.currentTimeMillis()) / (24 * 3600 * 1000L)).toInt()
                                daysLeft <= 2
                            } -> {
                                val dyingName = ingredients.firstOrNull {
                                    val lifespanMs = it.estimatedExpirationDays * 24 * 3600 * 1000L
                                    val expiryTimestamp = it.purchaseDate + lifespanMs
                                    val daysLeft = ((expiryTimestamp - System.currentTimeMillis()) / (24 * 3600 * 1000L)).toInt()
                                    daysLeft <= 2
                                }?.name ?: "food"
                                "That $dyingName won't survive much longer! Let's rescue it 😅"
                            }
                            else -> "Nice save! You have the ingredients for a great meal. Tap Cook Something Tonight!"
                        }
                        Text(
                            text = genieMessage,
                            fontSize = 13.sp,
                            color = Slate900,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 3. STATS & RETENTION TRACKING CARD
            item {
                StatsSectionPremium(stats = stats, achievements = achievements)
            }

            // 4. PRESETS ROW (Single tap loaders)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Try AI Scan Demo Presets",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DemoPresetCard(title = "Holiday Mess 🦃", onClick = { viewModel.loadSimulatedPhotoScan(1) })
                        DemoPresetCard(title = "Student Box 🧀", onClick = { viewModel.loadSimulatedPhotoScan(2) })
                        DemoPresetCard(title = "Gym Protein 🥦", onClick = { viewModel.loadSimulatedPhotoScan(3) })
                    }
                }
            }

            // 5. NATURAL LANGUAGE EXTRACTION
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Slate100),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Create, "text writing", tint = VibrantGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Enter Ingredients (Natural Text)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Slate900
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manuallyTypedText,
                                onValueChange = { manuallyTypedText = it },
                                placeholder = { Text("I have 4 eggs, fresh spinach, cheddar", fontSize = 13.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_text_input"),
                                shape = RoundedCornerShape(12.dp),
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xF8FAFC),
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = VibrantGreen,
                                    unfocusedBorderColor = Slate400.copy(alpha = 0.4f)
                                ),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    if (manuallyTypedText.isNotBlank()) {
                                        val items = manuallyTypedText
                                            .replace("I only have", "", ignoreCase = true)
                                            .replace("I have", "", ignoreCase = true)
                                            .replace("and", ",", ignoreCase = true)
                                            .split(",")
                                            .map { it.trim().replaceFirstChar { char -> char.titlecase() } }
                                            .filter { it.isNotBlank() }

                                        items.forEach { rawName ->
                                            val name = rawName.replace(Regex("^\\d+\\s+"), "") // remove numbers like "4 eggs" -> "Eggs"
                                            viewModel.addIngredientDirect(
                                                name = name,
                                                category = when {
                                                    name.contains("egg", true) || name.contains("milk", true) || name.contains("cheese", true) || name.contains("cheddar", true) -> "dairy"
                                                    name.contains("spinach", true) || name.contains("tomato", true) || name.contains("onion", true) || name.contains("broccoli", true) -> "veg"
                                                    name.contains("chicken", true) || name.contains("meat", true) || name.contains("beef", true) || name.contains("turkey", true) -> "meat"
                                                    else -> "veg"
                                                },
                                                expiryDays = 7
                                            )
                                        }
                                        manuallyTypedText = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Add", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 6. COOKING VIEWS / CLASSIFICATION TILES
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose Your Cooking Vibe",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val vibes = listOf(
                            VibeItem("Classic", "🍲 Classic"),
                            VibeItem("Leftover Rescue", "♻️ Rescue"),
                            VibeItem("Lazy", "😴 Lazy"),
                            VibeItem("Student", "🧀 Student"),
                            VibeItem("Gym", "💪 Gym Prep")
                        )
                        vibes.forEach { vibe ->
                            val isSel = userMode == vibe.key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSel) VibrantGreen else Color.White)
                                    .border(
                                        1.dp,
                                        if (isSel) VibrantGreen else Slate400.copy(alpha = 0.2f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.userMode.value = vibe.key }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = vibe.label,
                                    color = if (isSel) Color.White else Slate900,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // 7. CURRENT CABINET INVENTORY OVERVIEW
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "My Pantry Cabinet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Slate900
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Slate100)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${ingredients.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700
                            )
                        }
                    }

                    if (ingredients.isNotEmpty() && shareCardRecipeName == null) {
                        IconButton(onClick = { shareCardRecipeName = "Zero-Waste Feast" }) {
                            Icon(Icons.Default.Share, "Share fridge stats", tint = Slate700)
                        }
                    }
                }
            }

            // INVENTORY LISTING
            if (ingredients.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Kitchen,
                            contentDescription = "Empty fridge",
                            tint = Slate400,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Pantry is fully swept! 🌿",
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            fontSize = 15.sp
                        )
                        Text(
                            "Scan a fridge shot or enter items manually. We will build custom meals instantly.",
                            fontSize = 12.sp,
                            color = Slate700,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                items(ingredients) { ing ->
                    PremiumIngredientRow(
                        ingredient = ing,
                        onDelete = { viewModel.deleteIngredientDirect(ing) },
                        onToggleTonight = { viewModel.toggleSelectionTonight(ing) },
                        onExpiryChange = { change -> viewModel.modifyIngredientExpiry(ing, change) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { viewModel.findRecipes() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("cook_something_button")
                            .shadow(6.dp, RoundedCornerShape(20.dp)),
                        colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                        shape = RoundedCornerShape(20.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Cook Something Tonight! 🍳",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = "Go match", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    // Modal dialog for manual ingredient additions
    if (showAddDialog) {
        var addName by remember { mutableStateOf("") }
        var addCategory by remember { mutableStateOf("veg") }
        var addExpiryDays by remember { mutableStateOf(7) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    text = "Add Raw Ingredient",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Slate900
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = addName,
                        onValueChange = { addName = it },
                        label = { Text("What is it? (e.g. Eggs)") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_dialog_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VibrantGreen
                        )
                    )

                    Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate700)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val cats = listOf("veg", "fruit", "dairy", "meat", "condiment", "drink", "leftover")
                        cats.forEach { cat ->
                            val isSel = addCategory == cat
                            FilterChip(
                                selected = isSel,
                                onClick = { addCategory = cat },
                                label = { Text(cat.capitalizeCategory()) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Expected Expiry Days", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate700)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { addExpiryDays = (addExpiryDays - 1).coerceAtLeast(1) }) {
                                Icon(Icons.Default.RemoveCircleOutline, "decrease", tint = Slate700)
                            }
                            Text("$addExpiryDays days", fontWeight = FontWeight.Black, color = Slate900, fontSize = 14.sp)
                            IconButton(onClick = { addExpiryDays += 1 }) {
                                Icon(Icons.Default.AddCircleOutline, "increase", tint = Slate700)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (addName.isNotBlank()) {
                            viewModel.addIngredientDirect(
                                name = addName.trim().replaceFirstChar { it.titlecase() },
                                category = addCategory,
                                expiryDays = addExpiryDays
                            )
                        }
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Add Item", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = Slate700, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // SOCIAL SHARE CARD OVERLAY (Y-Combinator high-growth viral feature)
    if (shareCardRecipeName != null) {
        AlertDialog(
            onDismissRequest = { shareCardRecipeName = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("✨ Share Progress", fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { shareCardRecipeName = null }) {
                        Icon(Icons.Default.Close, "close")
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Slate900, Color(0xFF1E293B))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "WHAT'S DYING? APP 🧞",
                            color = VibrantGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "\"I turned random expiring items into a luxury gourmet feast!\"",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        val countSaved = stats["items_saved"]?.toInt() ?: 7
                        val totalCash = stats["money_saved_usd"]?.toInt() ?: 22
                        val totalCO2 = countSaved * 1.8 // CO2 estimate

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("SAVED", color = Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("$countSaved items", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("CASH SAVED", color = Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("$$totalCash", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("CO₂ AVERTED", color = Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(String.format("%.1f kg", totalCO2), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            "Instagram Ready • Scan fridge & Eat smart",
                            color = Slate400,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        shareCardRecipeName = null
                        // Simple toast simulation
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Copy Share Link 🔗", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

data class VibeItem(val key: String, val label: String)

@Composable
fun FloatingIngredientChip(emoji: String, name: String, offset: Float, rotation: Float) {
    Box(
        modifier = Modifier
            .graphicsLayer {
                translationY = offset
                rotationZ = rotation
            }
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(BorderStroke(1.dp, Slate400.copy(alpha = 0.15f)), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(name, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Slate900)
        }
    }
}

@Composable
fun DemoPresetCard(title: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Slate400.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate900)
    }
}

@Composable
fun StatsSectionPremium(
    stats: Map<String, Double>,
    achievements: List<com.example.data.local.UnlockedAchievementEntity>
) {
    val itemsSaved = stats["items_saved"]?.toInt() ?: 7
    val wasteAverted = stats["waste_prevented_kg"] ?: 4.5
    val moneySaved = stats["money_saved_usd"]?.toInt() ?: 22
    val streakDays = stats["streak_days"]?.toInt() ?: 3
    val co2Saved = itemsSaved * 1.8 // Y-Combinator ESG tracking counter!

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔥", fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("SAVING STREAK", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text("$streakDays Days Active", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(VibrantGreen)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("ACTIVE PLAN", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }

            HorizontalDivider(color = Slate700, modifier = Modifier.padding(vertical = 14.dp))

            // Premium Grid Layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("📦 Food Rescued", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("$itemsSaved Items", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                Column(horizontalAlignment = Alignment.Start) {
                    Text("💰 Cash Kept", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("$$moneySaved", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                Column(horizontalAlignment = Alignment.Start) {
                    Text("🌱 CO₂ Avoided", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(String.format("%.1f kg", co2Saved), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }

            // Achieved system badge
            if (achievements.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Slate700.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Stars,
                        contentDescription = "Achievements",
                        tint = AmberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Achievement: ${achievements.first().title} 🏆",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumIngredientRow(
    ingredient: IngredientEntity,
    onDelete: () -> Unit,
    onToggleTonight: () -> Unit,
    onExpiryChange: (Int) -> Unit
) {
    val lifespanMs = ingredient.estimatedExpirationDays * 24 * 3600 * 1000L
    val expiryTimestamp = ingredient.purchaseDate + lifespanMs
    val msLeft = expiryTimestamp - System.currentTimeMillis()
    val daysLeft = (msLeft / (24 * 3600 * 1000L)).toInt().coerceAtLeast(0)

    val colorBadge = when {
        daysLeft <= 1 -> AlertRed
        daysLeft <= 3 -> WarmOrange
        else -> VibrantGreen
    }

    val stringDaysLeft = when {
        daysLeft == 0 -> "Expires today!"
        daysLeft == 1 -> "1 day left! ⚠️"
        else -> "$daysLeft days left"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Slate100)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Interactive selected for dinner check ring
                IconButton(
                    onClick = onToggleTonight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (ingredient.selectedForTonight) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Include in matching tonight",
                        tint = if (ingredient.selectedForTonight) VibrantGreen else Slate400,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ingredient.name,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Slate900
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colorBadge.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringDaysLeft,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorBadge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ingredient.category.capitalizeCategory(),
                            fontSize = 11.sp,
                            color = Slate400
                        )
                        HorizontalDivider(modifier = Modifier.size(width = 1.dp, height = 8.dp), color = Slate400)
                        Text(
                            text = "Freshness:",
                            fontSize = 11.sp,
                            color = Slate400
                        )
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "less days",
                            tint = Slate400,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onExpiryChange(-1) }
                        )
                        Text(
                            text = "${ingredient.estimatedExpirationDays}d",
                            fontSize = 11.sp,
                            color = Slate700,
                            fontWeight = FontWeight.Black
                        )
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "more days",
                            tint = Slate400,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onExpiryChange(1) }
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete item",
                    tint = Slate400
                )
            }
        }
    }
}

private fun String.capitalizeCategory(): String {
    return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
