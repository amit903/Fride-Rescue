package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.RecipeMatch
import com.example.ui.theme.*
import com.example.ui.viewmodel.FridgeViewModel
import com.example.ui.viewmodel.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeResultsScreen(
    viewModel: FridgeViewModel,
    modifier: Modifier = Modifier
) {
    val isRecipeLoading by viewModel.isRecipeLoading.collectAsState()
    val recipes by viewModel.recipeMatches.collectAsState()
    val selectedMode by viewModel.userMode.collectAsState()

    // Interactive load state ticker
    val loadingTips = listOf(
        "Consulting the AI Chef Academy...",
        "Measuring optimal baking temps...",
        "Analyzing expiring ingredients...",
        "Arranging meal suggestions...",
        "Plating with high-fidelity finish!"
    )
    var currentTipIdx by remember { mutableStateOf(0) }

    LaunchedEffect(isRecipeLoading) {
        if (isRecipeLoading) {
            currentTipIdx = 0
            while (true) {
                kotlinx.coroutines.delay(800)
                currentTipIdx = (currentTipIdx + 1) % loadingTips.size
            }
        }
    }

    // Toggle between Tinder swipe cards and traditional grid list
    var viewAsSwipeDeck by remember { mutableStateOf(true) }
    // Pointer index in Swipe Deck view
    var activeStackIdx by remember { mutableStateOf(0) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chef Matcher 🧑‍🍳",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = Slate900
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Landing) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Switch interface view style
                    IconButton(onClick = { viewAsSwipeDeck = !viewAsSwipeDeck }) {
                        Icon(
                            imageVector = if (viewAsSwipeDeck) Icons.Default.GridView else Icons.Default.ViewCarousel,
                            tint = VibrantGreen,
                            contentDescription = "Toggle card style"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = CreamWhite)
            )
        }
    ) { innerPadding ->
        if (isRecipeLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamWhite)
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = VibrantGreen, strokeWidth = 5.dp)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Crafting Recipes...",
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = Slate900
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "🧞 ${loadingTips[currentTipIdx]}",
                    fontSize = 13.sp,
                    color = Slate700,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.animateContentSize()
                )
            }
        } else {
            if (recipes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CreamWhite)
                        .padding(innerPadding)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🏜️", fontSize = 52.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No matches found under $selectedMode!",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = Slate900,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Try expanding your fridge pantry or tapping custom vibes.",
                        fontSize = 12.sp,
                        color = Slate700,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.navigateTo(Screen.Landing) },
                        colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen)
                    ) {
                        Text("Add Pantry Items")
                    }
                }
            } else {
                if (viewAsSwipeDeck) {
                    // High-fidelity Tinder-like deck view
                    val currentRecipe = recipes.getOrNull(activeStackIdx)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CreamWhite)
                            .padding(innerPadding)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Title header
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Dinner Match Deck 🔥",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGreen,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Swipe or tap decisions below • Card ${activeStackIdx + 1} of ${recipes.size}",
                                fontSize = 12.sp,
                                color = Slate700
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Stack container with gorgeous sliding animation
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = currentRecipe,
                                transitionSpec = {
                                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                                            slideOutHorizontally { width -> -width } + fadeOut()
                                },
                                label = "tinderDeckAnimate"
                            ) { recipe ->
                                if (recipe != null) {
                                    TinderRecipeCard(
                                        recipe = recipe,
                                        onSelect = { viewModel.selectRecipe(recipe) }
                                    )
                                } else {
                                    // Stack exhausted
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color.White)
                                            .border(1.dp, Slate100, RoundedCornerShape(24.dp))
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("🏁", fontSize = 48.sp)
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text("Deck fully swept!", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Slate900)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Rewind to view cards again, or tap grid overview at the top right.", fontSize = 12.sp, color = Slate700, textAlign = TextAlign.Center)
                                            Spacer(modifier = Modifier.height(18.dp))
                                            Button(
                                                onClick = { activeStackIdx = 0 },
                                                colors = ButtonDefaults.buttonColors(containerColor = Slate700)
                                            ) {
                                                Text("Reset Stack")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Decision buttons
                        if (currentRecipe != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // PASS Button (Left Swipe)
                                FloatingActionButton(
                                    onClick = {
                                        activeStackIdx = (activeStackIdx + 1) % (recipes.size + 1)
                                    },
                                    containerColor = Color.White,
                                    contentColor = AlertRed,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .border(2.dp, Slate100, CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Pass / Skip", modifier = Modifier.size(24.dp))
                                }

                                Spacer(modifier = Modifier.width(36.dp))

                                // MATCH COOK Button (Right Swipe)
                                FloatingActionButton(
                                    onClick = {
                                        viewModel.selectRecipe(currentRecipe)
                                    },
                                    containerColor = VibrantGreen,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .shadow(8.dp, CircleShape)
                                ) {
                                    Icon(Icons.Default.RestaurantMenu, contentDescription = "Cook This", modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                } else {
                    // Classic view with custom cards
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CreamWhite)
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 8.dp)) {
                                Text(
                                    text = "Cabinet Matches Index",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Slate900
                                )
                                Text(
                                    text = "All potential meal options computed for: $selectedMode",
                                    fontSize = 12.sp,
                                    color = Slate700
                                )
                            }
                        }

                        items(recipes) { recipe ->
                            RecipeMatchCard(
                                recipe = recipe,
                                onClick = { viewModel.selectRecipe(recipe) }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(40.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TinderRecipeCard(
    recipe: RecipeMatch,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onSelect)
            .shadow(4.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Slate100)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(VibrantGreen.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${recipe.matchScore}% Match Rate",
                            color = VibrantGreen,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftGreenBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(recipe.difficulty, color = FreshGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = recipe.name,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = Slate900,
                    lineHeight = 26.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftOrangeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, "time", tint = WarmOrange, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${recipe.timeMin} min", color = WarmOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Slate100)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalFireDepartment, "calories", tint = Slate700, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${recipe.calories} kcal", color = Slate700, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = Slate100, modifier = Modifier.padding(vertical = 14.dp))

                Text("Available Cabinet Items:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate400)
                Spacer(modifier = Modifier.height(4.dp))
                recipe.presentIngredients.forEach { ing ->
                    Row(
                        modifier = Modifier.padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, "has", tint = VibrantGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(ing, fontSize = 13.sp, color = Slate900, fontWeight = FontWeight.Medium)
                    }
                }

                if (recipe.missingIngredients.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pantry items to purchase:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate400)
                    Spacer(modifier = Modifier.height(4.dp))
                    recipe.missingIngredients.take(3).forEach { ing ->
                        Row(
                            modifier = Modifier.padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AddCircleOutline, "add missing", tint = AlertRed, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ing, fontSize = 13.sp, color = Slate700)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(BorderStroke(1.dp, Slate100), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        "Why our Genie model matched this:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate400,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = recipe.whyThisRecipe,
                        fontSize = 12.sp,
                        color = Slate700,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun RecipeMatchCard(
    recipe: RecipeMatch,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .shadow(1.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate100)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = recipe.name,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Slate900,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(VibrantGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${recipe.matchScore}% Match",
                        color = VibrantGreen,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${recipe.timeMin} min", color = WarmOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${recipe.calories} kcal", color = Slate700, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(recipe.difficulty, color = FreshGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = Slate100, modifier = Modifier.padding(vertical = 10.dp))

            Text(
                text = recipe.whyThisRecipe,
                fontSize = 12.sp,
                color = Slate700,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
