package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.FridgeViewModel
import com.example.ui.viewmodel.Screen
import kotlinx.coroutines.delay
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    viewModel: FridgeViewModel,
    modifier: Modifier = Modifier
) {
    val recipe by viewModel.selectedRecipe.collectAsState()
    val context = LocalContext.current

    val currentRecipe = recipe ?: return

    // Screen display configurations: Interactive Step Step Wizard (True) vs Scroll view list (False)
    var stepWizardMode by remember { mutableStateOf(true) }
    var activeWizardStepIdx by remember { mutableStateOf(0) }

    // Completed step checkboxes tracker
    var checkedSteps by remember(currentRecipe) {
        mutableStateOf(List(currentRecipe.steps.size) { false })
    }

    // Timer seconds tracker initialized dynamically
    var timerSecondsRemaining by remember { mutableStateOf(currentRecipe.timeMin * 60) }
    var isTimerRunning by remember { mutableStateOf(false) }

    // TTS voice support
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isTtsInitialized by remember { mutableStateOf(false) }
    var isSpeakingActive by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val speech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsInitialized = true
            }
        }
        speech.language = Locale.getDefault()
        tts = speech

        onDispose {
            speech.stop()
            speech.shutdown()
        }
    }

    // Timer Tick loop trigger
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning) {
            while (timerSecondsRemaining > 0 && isTimerRunning) {
                delay(1000)
                timerSecondsRemaining--
            }
            if (timerSecondsRemaining == 0) {
                isTimerRunning = false
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Cooking Companion 🧞",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = Slate900
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(Screen.RecipeResults) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { stepWizardMode = !stepWizardMode }) {
                        Icon(
                            imageVector = if (stepWizardMode) Icons.Default.ListAlt else Icons.Default.FormatListNumbered,
                            tint = VibrantGreen,
                            contentDescription = "Switch view format"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = CreamWhite)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamWhite)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Recipe Summary Quick info Badge block
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Slate100)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = currentRecipe.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Slate900
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Matched items: " + currentRecipe.presentIngredients.joinToString(),
                        fontSize = 11.sp,
                        color = Slate700
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoftOrangeBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("${currentRecipe.timeMin} min", color = WarmOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Slate100)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("${currentRecipe.calories} kcal", color = Slate900, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoftGreenBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(currentRecipe.difficulty, color = FreshGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // COMPANION HEAVY INSTRUCTIONS DISPLAY FOR DIRTY HANDS
            if (stepWizardMode) {
                // One active step shown extremely large!
                val totalSteps = currentRecipe.steps.size
                val activeStepText = currentRecipe.steps.getOrElse(activeWizardStepIdx) { "" }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header progress bar
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Step ${activeWizardStepIdx + 1} of $totalSteps",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = VibrantGreen
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // Progress bar block ticks representing total step size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (i in 0 until totalSteps) {
                                val isDone = i <= activeWizardStepIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) VibrantGreen else Slate100)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // GIGANTIC instructional text optimal for reading on countertops with dirty hands
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                            .border(1.dp, Slate100, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = activeStepText,
                                fontSize = 23.sp, // ULTRA GIGANTIC fonts for kitchen readability!
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                textAlign = TextAlign.Center,
                                lineHeight = 30.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Kitchen Counter Timer Companion widget integrated here
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Slate900)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val min = timerSecondsRemaining / 60
                        val sec = timerSecondsRemaining % 60
                        Text(
                            text = String.format("⏰ Timer %02d:%02d", min, sec),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable {
                                isTimerRunning = false
                                timerSecondsRemaining = currentRecipe.timeMin * 60
                            }
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { isTimerRunning = !isTimerRunning },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text(
                                    text = if (isTimerRunning) "PAUSE" else "START",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom Wizard Actions with giant touch guidelines
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { activeWizardStepIdx = (activeWizardStepIdx - 1).coerceAtLeast(0) },
                            enabled = activeWizardStepIdx > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Slate700, disabledContainerColor = Slate100),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("◀ Prev Step", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Speak Guidance TTS
                        if (isTtsInitialized) {
                            IconButton(
                                onClick = {
                                    if (isSpeakingActive) {
                                        tts?.stop()
                                        isSpeakingActive = false
                                    } else {
                                        tts?.speak(activeStepText, TextToSpeech.QUEUE_FLUSH, null, null)
                                        isSpeakingActive = true
                                    }
                                },
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SoftOrangeBg)
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingActive) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Speak instruction aloud",
                                    tint = WarmOrange
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        if (activeWizardStepIdx < totalSteps - 1) {
                            Button(
                                onClick = { activeWizardStepIdx = (activeWizardStepIdx + 1).coerceAtLeast(0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Next Step ▶", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.completeCook(currentRecipe) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("recipe_cooked_finish_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Finish Log! 🏆", fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                // Full scrolling checklist view
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Full Cooking Outline checklist",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate700,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    itemsIndexed(currentRecipe.steps) { index, step ->
                        val isChecked = checkedSteps[index]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val newList = checkedSteps.toMutableList()
                                    newList[index] = !newList[index]
                                    checkedSteps = newList
                                },
                            colors = CardDefaults.cardColors(containerColor = if (isChecked) SoftGreenBg else Color.White),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "checkstep",
                                    tint = if (isChecked) VibrantGreen else Slate400
                                )
                                Column {
                                    Text("Step ${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate700)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(step, fontSize = 15.sp, color = Slate900, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { viewModel.completeCook(currentRecipe) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("recipe_cooked_finish_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = VibrantGreen),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("I am Done cooking! Log Stats 🏆", fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
