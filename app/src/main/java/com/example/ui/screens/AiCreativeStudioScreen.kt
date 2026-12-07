package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.CreativeAspectRatio
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.AiBitmapResultPanel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.decodeScaledBitmapFromUri
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AiCreativeStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var prompt by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Text-to-Image") }
    var selectedCategory by remember { mutableStateOf("Concept Art") }
    var selectedStyle by remember { mutableStateOf("Futuristic Neon") }
    var selectedRatio by remember { mutableStateOf(CreativeAspectRatio.SQUARE) }
    var selectedModel by remember { mutableStateOf("gemini-nano-banana-2.1") }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var chatInput by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                referenceBitmap = decodeScaledBitmapFromUri(context, uri)
            }
        }
    }

    val modes = listOf(
        "Text-to-Image", "Image-to-Image", "Image Variation",
        "Background Replace", "Object Removal", "Style Transform", "Enhance"
    )
    val categories = listOf("Concept Art", "Product", "Fashion", "Brand Logo", "Poster", "3D Render")
    val styles = listOf("Futuristic Neon", "Editorial", "Minimalist", "Photorealistic", "Anime", "Cyberpunk")
    val models = listOf("gemini-nano-banana-2.1", "gemini-3-pro-image", "gemini-3.1-flash-lite-image")

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "AI Creative Engine",
                subtitle = "Gemini Image Generation, Editing & Design Assistant",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCard,
                contentColor = Color.White,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = NeonCrimson
                    )
                }
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Image Engine") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("AI Assistant") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCard {
                            Text("Generation Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioChipSelector(modes, selectedMode, { selectedMode = it })

                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input"),
                                label = { Text("Describe your vision or edit instruction") },
                                placeholder = { Text("e.g., Sleek carbon fiber sneaker with glowing crimson neon soles on wet asphalt") },
                                minLines = 3,
                                maxLines = 5,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCrimson,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val refinePrompt = "Enhance and expand this image generation prompt into a vivid, professional creative brief (output ONLY the improved prompt text, max 60 words): $prompt"
                                        viewModel.generateStreamingText(refinePrompt)
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, EmberOrange)
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Improve Prompt", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (referenceBitmap == null) "Reference" else "Change Ref", color = Color.White)
                                }
                            }

                            if (aiTextState is UiState.Success) {
                                val improved = (aiTextState as UiState.Success<String>).data
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianElevated,
                                    border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Refined Prompt Suggestion", style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(improved, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = {
                                                prompt = improved
                                                viewModel.resetAiTextState()
                                            },
                                            modifier = Modifier.heightIn(min = 40.dp)
                                        ) {
                                            Text("Use This Prompt", color = Color.White)
                                        }
                                    }
                                }
                            }

                            if (referenceBitmap != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        bitmap = referenceBitmap!!.asImageBitmap(),
                                        contentDescription = "Reference image",
                                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Reference Attached", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("Will be passed to Gemini for $selectedMode", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    IconButton(onClick = { referenceBitmap = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove reference", tint = TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard {
                            Text("Category", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(categories, selectedCategory, { selectedCategory = it })
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Style", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(styles, selectedStyle, { selectedStyle = it })
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(
                                options = CreativeAspectRatio.entries.map { it.label },
                                selected = selectedRatio.label,
                                onSelect = { lbl ->
                                    selectedRatio = CreativeAspectRatio.entries.first { it.label == lbl }
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Gemini Image Model", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(models, selectedModel, { selectedModel = it })
                        }
                    }

                    item {
                        val composedPrompt = buildString {
                            append("Mode: $selectedMode. Category: $selectedCategory. Style: $selectedStyle. ")
                            append(prompt.trim())
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGradientButton(
                                text = "Generate Design",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = {
                                    viewModel.generateAiImage(
                                        prompt = composedPrompt,
                                        aspectRatio = selectedRatio,
                                        modelName = selectedModel,
                                        referenceBitmap = referenceBitmap
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                enabled = aiImageState !is UiState.Loading,
                                testTag = "ai_generate_button"
                            )
                            if (aiImageState is UiState.Success) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.generateAiImage(
                                            prompt = "$composedPrompt (Create a fresh variation)",
                                            aspectRatio = selectedRatio,
                                            modelName = selectedModel,
                                            referenceBitmap = referenceBitmap
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                    border = BorderStroke(1.dp, NeonCrimson)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = Color.White)
                                }
                            }
                        }
                    }

                    item {
                        AiBitmapResultPanel(
                            state = aiImageState,
                            baseFileName = "creativex_${selectedCategory.lowercase()}",
                            onSaveProject = {
                                viewModel.saveProject(
                                    title = prompt.take(40).ifBlank { "$selectedCategory Design" },
                                    studioType = StudioType.AI_CREATIVE,
                                    category = selectedCategory,
                                    summary = "$selectedMode • $selectedStyle • ${selectedRatio.label}",
                                    promptUsed = prompt,
                                    tags = listOf(selectedStyle, selectedCategory)
                                )
                            },
                            onStatusMessage = { viewModel.showBanner(it) }
                        )
                    }
                }
            } else {
                // Multi-turn AI Design Assistant
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(chatMessages) { msg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(0.86f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (msg.isFromUser) NeonCrimson.copy(alpha = 0.22f) else ObsidianCard,
                                    border = BorderStroke(1.dp, if (msg.isFromUser) NeonCrimson else ObsidianBorder)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                        if (isChatLoading) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = EmberOrange, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Creative X AI is thinking...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }

                    Surface(color = ObsidianCard, border = BorderStroke(0.5.dp, ObsidianBorder)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Ask for art direction, critique, or concepts...") },
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCrimson,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    viewModel.sendChatMessage(chatInput)
                                    chatInput = ""
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(NeonCrimson, RoundedCornerShape(14.dp))
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
