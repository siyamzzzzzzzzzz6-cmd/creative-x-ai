package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.decodeScaledBitmapFromUri
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun PromptStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val promptsState by viewModel.prompts.collectAsStateWithLifecycle()
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()

    val promptTypes = listOf("General Prompt", "Fashion Prompt", "Logo Prompt", "Video Prompt", "3D Prompt", "Image-to-Prompt")
    var selectedType by remember { mutableStateOf("Fashion Prompt") }
    var ideaInput by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Ultra-Detailed Editorial") }
    var editableOutput by remember { mutableStateOf("") }
    var refBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeScaledBitmapFromUri(context, uri, 768)
                refBitmap = bmp
                if (bmp != null) {
                    viewModel.analyzeImageWithAi(
                        bmp,
                        "Reverse-engineer this image into a detailed, production-ready AI generation prompt describing subject, lighting, camera angle, materials, and palette."
                    )
                }
            }
        }
    }

    val savedPrompts = (promptsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "AI Prompt Studio",
                subtitle = "Prompt Builders, Image-to-Prompt & Saved Library",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard {
                    StudioChipSelector(promptTypes, selectedType, { selectedType = it })
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioChipSelector(
                        listOf("Ultra-Detailed Editorial", "Cyberpunk Neon", "Minimal Luxury", "Octane 3D"),
                        style,
                        { style = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ideaInput,
                        onValueChange = { ideaInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Base concept or keywords") },
                        placeholder = { Text("e.g., Minimalist streetwear brand badge with phoenix wing") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCrimson, unfocusedBorderColor = ObsidianBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonGradientButton(
                            text = "Build Prompt",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                viewModel.generateStreamingText(
                                    "Generate a high-craft $selectedType in $style style for: ${ideaInput.ifBlank { "futuristic creative brand showcase" }}. Output a clean, copy-ready prompt with lighting, composition, lens/material, and color tokens."
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Image to prompt", tint = EmberOrange)
                        }
                    }

                    refBitmap?.let { bmp ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Analyzed image",
                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            when (val st = aiTextState) {
                is UiState.Loading -> {
                    item { GlassCard { CircularProgressIndicator(color = NeonCrimson) } }
                }
                is UiState.Success -> {
                    val activeText = editableOutput.ifBlank { st.data }
                    item {
                        GlassCard(highlightBorder = true) {
                            Text("Editable Prompt Result", style = MaterialTheme.typography.titleMedium, color = EmberOrange)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = activeText,
                                onValueChange = { editableOutput = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCrimson, unfocusedBorderColor = ObsidianBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeText))
                                        viewModel.showBanner("Prompt copied")
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.savePrompt(
                                            title = ideaInput.take(36).ifBlank { selectedType },
                                            category = selectedType,
                                            promptText = activeText,
                                            style = style
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, activeText)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Prompt"))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share", color = Color.White)
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item { GlassCard { Text(st.message, color = NeonCrimson) } }
                }
                null -> Unit
            }

            item {
                Text("Saved Prompt Library (${savedPrompts.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }

            if (savedPrompts.isEmpty()) {
                item {
                    GlassCard {
                        Text("No saved prompts yet. Generate or analyze an image above and tap Save.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            } else {
                items(savedPrompts, key = { it.id }) { item ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("${item.category} • ${item.style}", style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                            }
                            IconButton(onClick = { viewModel.togglePromptFavorite(item) }) {
                                Icon(
                                    imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite prompt",
                                    tint = if (item.favorite) NeonCrimson else TextSecondary
                                )
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(item.promptText))
                                viewModel.showBanner("Copied saved prompt")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy prompt", tint = Color.White)
                            }
                            IconButton(onClick = { viewModel.deletePrompt(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete prompt", tint = TextSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.promptText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
