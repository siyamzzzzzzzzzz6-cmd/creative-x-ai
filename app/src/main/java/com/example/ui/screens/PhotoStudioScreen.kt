package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager
import kotlinx.coroutines.launch

@Composable
fun PhotoStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var selectedFilter by remember { mutableStateOf("Original") }
    var cropMode by remember { mutableStateOf("Original") }
    var overlayText by remember { mutableStateOf("") }
    var preserveIdentity by remember { mutableStateOf(true) }
    var aiEditMode by remember { mutableStateOf("Background Removal") }
    var aiCustomPrompt by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                sourceBitmap = decodeScaledBitmapFromUri(context, uri, 1024)
            }
        }
    }

    val filters = listOf("Original", "Noir Mono", "Crimson Pop", "Warm Amber", "Cyber Cool")
    val crops = listOf("Original", "1:1 Square", "4:3 Landscape", "3:4 Portrait")
    val aiModes = listOf("Background Removal", "Background Replace", "AI Enhance", "Object Removal", "Portrait Retouch")

    val editedBitmap = remember(sourceBitmap, brightness, contrast, saturation, selectedFilter, cropMode, overlayText) {
        sourceBitmap?.let { bmp ->
            applyPhotoEdits(bmp, brightness, contrast, saturation, selectedFilter, cropMode, overlayText)
        }
    }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Photo Editing Studio",
                subtitle = "Real Color Grade, Filters, Crop & AI Retouch",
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
                GlassCard(highlightBorder = true) {
                    if (editedBitmap != null) {
                        Image(
                            bitmap = editedBitmap.asImageBitmap(),
                            contentDescription = "Edited photo preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp, max = 330.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Upload a photo from your device to begin editing", color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    NeonGradientButton(
                        text = if (sourceBitmap == null) "Upload Photo" else "Change Photo",
                        icon = Icons.Rounded.PhotoLibrary,
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                }
            }

            if (editedBitmap != null) {
                item {
                    GlassCard {
                        Text("Color Correction & Filters", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioChipSelector(filters, selectedFilter, { selectedFilter = it })
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Crop Aspect", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        StudioChipSelector(crops, cropMode, { cropMode = it })

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Brightness (${brightness.toInt()})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f, colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson))

                        Text("Contrast (${String.format("%.2f", contrast)})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f, colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange))

                        Text("Saturation (${String.format("%.2f", saturation)})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f, colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent))

                        OutlinedTextField(
                            value = overlayText,
                            onValueChange = { overlayText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Watermark / Caption Overlay") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCrimson,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.saveProject(
                                        title = "Edited Photo ($selectedFilter)",
                                        studioType = StudioType.PHOTO,
                                        category = selectedFilter,
                                        summary = "Crop: $cropMode | Brightness: ${brightness.toInt()}"
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    ExportManager.exportBitmap(context, editedBitmap, "photo_edit", Bitmap.CompressFormat.JPEG)
                                        .onSuccess { viewModel.showBanner("Exported JPG: ${it.name}") }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("JPG", color = Color.White)
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("AI Photo Transformations", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioChipSelector(aiModes, aiEditMode, { aiEditMode = it })
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preserve Original Subject Identity", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Switch(
                                checked = preserveIdentity,
                                onCheckedChange = { preserveIdentity = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = NeonCrimson)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = aiCustomPrompt,
                            onValueChange = { aiCustomPrompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Optional instruction (e.g., neon studio backdrop)") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCrimson,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonGradientButton(
                            text = "Run $aiEditMode with Gemini",
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = aiImageState !is UiState.Loading,
                            onClick = {
                                val identityClause = if (preserveIdentity) {
                                    "Strictly preserve the original subject's facial features, pose, and identity."
                                } else ""
                                val promptText = "Perform $aiEditMode on this photo. $identityClause ${aiCustomPrompt.trim()}"
                                viewModel.generateAiImage(
                                    prompt = promptText,
                                    aspectRatio = CreativeAspectRatio.SQUARE,
                                    referenceBitmap = editedBitmap
                                )
                            }
                        )
                    }
                }

                item {
                    AiBitmapResultPanel(
                        state = aiImageState,
                        baseFileName = "photo_ai_edit",
                        onSaveProject = {
                            viewModel.saveProject(
                                title = "AI $aiEditMode",
                                studioType = StudioType.PHOTO,
                                category = aiEditMode,
                                summary = aiCustomPrompt.ifBlank { aiEditMode }
                            )
                        },
                        onStatusMessage = { viewModel.showBanner(it) }
                    )
                }
            }
        }
    }
}

private fun applyPhotoEdits(
    src: Bitmap,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    filter: String,
    cropMode: String,
    overlayText: String
): Bitmap {
    // 1. Crop
    val targetRatio = when (cropMode) {
        "1:1 Square" -> 1f
        "4:3 Landscape" -> 4f / 3f
        "3:4 Portrait" -> 3f / 4f
        else -> src.width.toFloat() / src.height.coerceAtLeast(1)
    }
    val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1)
    val cropW = if (srcRatio > targetRatio) (src.height * targetRatio).toInt() else src.width
    val cropH = if (srcRatio > targetRatio) src.height else (src.width / targetRatio).toInt()
    val startX = ((src.width - cropW) / 2).coerceAtLeast(0)
    val startY = ((src.height - cropH) / 2).coerceAtLeast(0)
    val cropped = Bitmap.createBitmap(src, startX, startY, cropW.coerceAtLeast(1), cropH.coerceAtLeast(1))

    // 2. ColorMatrix
    val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val cm = ColorMatrix()

    val satValue = if (filter == "Noir Mono") 0f else saturation
    cm.setSaturation(satValue)

    val c = contrast
    val t = (-0.5f * c + 0.5f) * 255f + brightness
    val rBoost = when (filter) {
        "Crimson Pop" -> 1.15f
        "Warm Amber" -> 1.12f
        else -> 1f
    }
    val bBoost = when (filter) {
        "Cyber Cool" -> 1.18f
        "Warm Amber" -> 0.88f
        else -> 1f
    }
    val contrastMatrix = ColorMatrix(
        floatArrayOf(
            c * rBoost, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c * bBoost, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(contrastMatrix)

    val paint = Paint().apply {
        colorFilter = ColorMatrixColorFilter(cm)
        isAntiAlias = true
    }
    canvas.drawBitmap(cropped, 0f, 0f, paint)

    if (overlayText.isNotBlank()) {
        val txtPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = (out.width * 0.055f).coerceIn(24f, 64f)
            isFakeBoldText = true
            isAntiAlias = true
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
        }
        canvas.drawText(overlayText.trim(), 36f, out.height - 42f, txtPaint)
    }
    return out
}
