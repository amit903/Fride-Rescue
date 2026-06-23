package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.IngredientEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.FridgeViewModel
import com.example.ui.viewmodel.Screen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectionScreen(
    viewModel: FridgeViewModel,
    modifier: Modifier = Modifier
) {
    val isVisionLoading by viewModel.isVisionLoading.collectAsState()
    val detectedList by viewModel.detectedIngredients.collectAsState()

    var showQuickAddDialog by remember { mutableStateOf(false) }

    // Multi-stage loading step animation tracking
    var loadingStep by remember { mutableStateOf(0) }
    val loadingStages = listOf(
        "Analyzing ingredients...",
        "Checking freshness...",
        "Matching meals...",
        "Applying pre-ranked indexes..."
    )

    LaunchedEffect(isVisionLoading) {
        if (isVisionLoading) {
            loadingStep = 0
            while (true) {
                delay(800)
                loadingStep = (loadingStep + 1) % loadingStages.size
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "AI Scan Results ✨",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = Slate900
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = CreamWhite),
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Landing) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isVisionLoading) {
            // Highly polished active AI scan companion simulation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamWhite)
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(VibrantGreen, Color(0xFF34D399), VibrantGreen)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🧞", fontSize = 42.sp)
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))

                Text(
                    text = "Fridge Genie is thinking...",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = Slate900,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Fancy animated active state tracker
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(VibrantGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    AnimatedContent(
                        targetState = loadingStages[loadingStep],
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                        },
                        label = "loadingProgress"
                    ) { stage ->
                        Text(
                            text = "⚡ $stage",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VibrantGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    color = VibrantGreen,
                    trackColor = Slate100,
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamWhite)
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Warning alerting section for low certainty scan reads
                val lowConfidenceItems = detectedList.filter { it.confidence < 80 }
                if (lowConfidenceItems.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            colors = CardDefaults.cardColors(containerColor = AlertRedBg),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("💡", fontSize = 24.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Uncertain Matches Detected",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AlertRed
                                    )
                                    Text(
                                        text = "Our AI scan was slightly unsure of: ${lowConfidenceItems.joinToString { it.name }}. Tap controls below to adjust confidence or delete.",
                                        fontSize = 12.sp,
                                        color = Slate700,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Title info
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Perfect! Here's what we found:",
                                fontSize = 14.sp,
                                color = Slate700
                            )
                            Text(
                                text = "${detectedList.size} Detected Ingredients",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Slate900
                            )
                        }

                        IconButton(
                            onClick = { showQuickAddDialog = true },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Slate100)
                        ) {
                            Icon(Icons.Default.Add, "Add missing item", tint = Slate900)
                        }
                    }
                }

                // Plain lists replaced with highly polished animated chip representations
                if (detectedList.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.NoFood, "empty items", tint = Slate400, modifier = Modifier.size(42.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No ingredients detected in this scan.", fontWeight = FontWeight.Bold, color = Slate700)
                            Text("Tap direct add key in pantry, or manual override.", fontSize = 12.sp, color = Slate400, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    itemsIndexed(detectedList) { index, item ->
                        ScanDetectedItemCardPremium(
                            ingredient = item,
                            onUpdate = { updated -> viewModel.updateDetectedIngredient(index, updated) },
                            onRemove = { viewModel.removeDetectedIngredient(index) }
                        )
                    }
                }

                // CTA choices
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.confirmAndSaveDetectedIngredients() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("save_scanned_items_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("Confirm & Save to Cabinet 💾", fontWeight = FontWeight.Black, fontSize = 15.sp)
                        }

                        TextButton(
                            onClick = { viewModel.navigateTo(Screen.Landing) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Discard Scanned Frame", color = AlertRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    // Modal dialog for quick additions to scanning results list
    if (showQuickAddDialog) {
        var quickName by remember { mutableStateOf("") }
        var quickCategory by remember { mutableStateOf("veg") }
        var quickExpiryDays by remember { mutableStateOf(5) }

        AlertDialog(
            onDismissRequest = { showQuickAddDialog = false },
            title = { Text("Add Scan Override", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = quickName,
                        onValueChange = { quickName = it },
                        label = { Text("Ingredient identifier (e.g. Avocado)") },
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_scanned_dialog_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VibrantGreen)
                    )

                    Text("Category Tag", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val cats = listOf("veg", "fruit", "dairy", "meat", "condiment", "drink", "leftover")
                        cats.forEach { cat ->
                            val isSel = quickCategory == cat
                            FilterChip(
                                selected = isSel,
                                onClick = { quickCategory = cat },
                                label = { Text(cat.capitalizeCategory()) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Est. Expiration", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { quickExpiryDays = (quickExpiryDays - 1).coerceAtLeast(1) }) {
                                Icon(Icons.Default.RemoveCircleOutline, "decrease")
                            }
                            Text("$quickExpiryDays days", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { quickExpiryDays += 1 }) {
                                Icon(Icons.Default.AddCircleOutline, "increase")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quickName.isNotBlank()) {
                            viewModel.addIngredientToDetection(
                                name = quickName.trim().replaceFirstChar { it.titlecase() },
                                category = quickCategory,
                                expiryDays = quickExpiryDays
                            )
                        }
                        showQuickAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen)
                ) {
                    Text("Add Override")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddDialog = false }) {
                    Text("Cancel", color = Slate700)
                }
            }
        )
    }
}

@Composable
fun ScanDetectedItemCardPremium(
    ingredient: IngredientEntity,
    onUpdate: (IngredientEntity) -> Unit,
    onRemove: () -> Unit
) {
    val lowConfidence = ingredient.confidence < 80
    val cardStrokeColor = if (lowConfidence) AlertRed.copy(alpha = 0.4f) else Slate100

    val foodEmoji = getFoodEmoji(ingredient.name, ingredient.category)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, cardStrokeColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Beautiful emoji chip identifier
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (lowConfidence) AlertRedBg else SoftOrangeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(foodEmoji, fontSize = 22.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = ingredient.name,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Slate900
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Scan accuracy: ${ingredient.confidence}%",
                                fontSize = 11.sp,
                                color = if (lowConfidence) AlertRed else Slate700,
                                fontWeight = if (lowConfidence) FontWeight.Bold else FontWeight.Normal
                            )
                            if (lowConfidence) {
                                Icon(
                                    Icons.AutoMirrored.Filled.HelpOutline,
                                    "needs review",
                                    tint = AlertRed,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.DeleteOutline, "Remove", tint = Slate400)
                }
            }

            HorizontalDivider(color = Slate100, modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Slate100)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Vibe: ${ingredient.category.capitalizeCategory()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onUpdate(ingredient.copy(estimatedExpirationDays = (ingredient.estimatedExpirationDays - 1).coerceAtLeast(1))) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Remove, "less", tint = Slate700)
                    }
                    Text(
                        text = "${ingredient.estimatedExpirationDays} days",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Slate900,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { onUpdate(ingredient.copy(estimatedExpirationDays = ingredient.estimatedExpirationDays + 1)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, "more", tint = Slate700)
                    }
                }
            }
        }
    }
}

private fun String.capitalizeCategory(): String {
    return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

fun getFoodEmoji(name: String, cat: String): String {
    val clean = name.lowercase()
    return when {
        clean.contains("egg") -> "🥚"
        clean.contains("tomato") -> "🍅"
        clean.contains("cheese") -> "🧀"
        clean.contains("milk") -> "🥛"
        clean.contains("turkey") || clean.contains("chicken") -> "🍗"
        clean.contains("spinach") || clean.contains("veggie") || clean.contains("broccoli") || clean.contains("salad") -> "🥦"
        clean.contains("bread") || clean.contains("toast") -> "🍞"
        clean.contains("rice") -> "🍚"
        clean.contains("avocado") -> "🥑"
        clean.contains("yogurt") -> "🍧"
        clean.contains("cranberry") || clean.contains("sauce") || clean.contains("berry") -> "🍇"
        cat == "veg" -> "🥬"
        cat == "fruit" -> "🍎"
        cat == "dairy" -> "🥛"
        cat == "meat" -> "🥩"
        else -> "🍔"
    }
}
