package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
import com.example.util.ExportManager
import kotlinx.coroutines.launch

private data class FashionLayer(
    val id: String,
    val label: String,
    val isImage: Boolean = false,
    val bitmap: Bitmap? = null,
    val text: String = "",
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.45f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val color: Color = Color.White
)

@Composable
fun FashionStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val garmentCategories = listOf(
        "T-Shirt", "Oversized T-Shirt", "Formal Shirt", "Casual Shirt",
        "Jeans", "Cargo Pants", "Formal Pants", "Joggers",
        "Hoodies", "Jackets", "Sweaters", "Shoes", "Caps", "Dresses", "Accessories"
    )
    var selectedGarment by remember { mutableStateOf("Hoodies") }
    var garmentView by remember { mutableStateOf("Front") }
    var garmentColor by remember { mutableStateOf(Color(0xFF1A1D26)) }
    var fabricType by remember { mutableStateOf("Heavy Fleece") }

    var layers by remember {
        mutableStateOf(
            listOf(
                FashionLayer(
                    id = "default_print",
                    label = "Brand Chest Print",
                    text = "CREATIVE X",
                    xFraction = 0.5f,
                    yFraction = 0.42f,
                    scale = 1.0f,
                    color = NeonCrimson
                )
            )
        )
    }
    var undoStack by remember { mutableStateOf<List<List<FashionLayer>>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<List<FashionLayer>>>(emptyList()) }
    var selectedLayerId by remember { mutableStateOf<String?>("default_print") }
    var newTextInput by remember { mutableStateOf("") }

    // AI Fashion state
    var aiMode by remember { mutableStateOf("Text-to-Fashion") }
    var aiPrompt by remember { mutableStateOf("Oversized heavyweight obsidian techwear hoodie with crimson utility straps") }
    var aiRefBitmap by remember { mutableStateOf<Bitmap?>(null) }

    fun pushHistory(nextLayers: List<FashionLayer>) {
        undoStack = (undoStack + listOf(layers)).takeLast(15)
        redoStack = emptyList()
        layers = nextLayers
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeScaledBitmapFromUri(context, uri, 512)
                if (bmp != null) {
                    val newLayer = FashionLayer(
                        id = "img_${System.currentTimeMillis()}",
                        label = "Uploaded Graphic",
                        isImage = true,
                        bitmap = bmp
                    )
                    pushHistory(layers + newLayer)
                    selectedLayerId = newLayer.id
                }
            }
        }
    }

    val aiRefPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { aiRefBitmap = decodeScaledBitmapFromUri(context, uri, 768) }
        }
    }

    val palette = listOf(
        Color(0xFF1A1D26), Color(0xFF0A0B0E), Color(0xFF8E1621),
        Color(0xFFD95326), Color(0xFFE5E7EB), Color(0xFF1E3A5F),
        Color(0xFF234D3C), Color(0xFF6B5B4D)
    )
    val fabrics = listOf("Heavy Fleece", "Combed Cotton", "Selvedge Denim", "Ripstop Nylon", "Ribbed Knit", "Silk Satin")

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Fashion Design Studio",
                subtitle = "15 Garment Categories • Mockup Editor & AI Lookbook",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCard,
                contentColor = Color.White,
                indicator = { pos ->
                    TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selectedTab]), color = NeonCrimson)
                }
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Mockup Editor") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("AI Fashion") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        StudioChipSelector(garmentCategories, selectedGarment, { selectedGarment = it })
                    }

                    // Interactive Garment Mockup Canvas
                    item {
                        GlassCard(highlightBorder = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Front", "Back", "Side").forEach { view ->
                                        Surface(
                                            modifier = Modifier.clickable { garmentView = view },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (garmentView == view) NeonCrimson else ObsidianElevated
                                        ) {
                                            Text(
                                                text = view,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (undoStack.isNotEmpty()) {
                                                redoStack = redoStack + listOf(layers)
                                                layers = undoStack.last()
                                                undoStack = undoStack.dropLast(1)
                                            }
                                        },
                                        enabled = undoStack.isNotEmpty()
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (redoStack.isNotEmpty()) {
                                                undoStack = undoStack + listOf(layers)
                                                layers = redoStack.last()
                                                redoStack = redoStack.dropLast(1)
                                            }
                                        },
                                        enabled = redoStack.isNotEmpty()
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = Color.White)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0E1017))
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(selectedLayerId, layers) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val targetId = selectedLayerId ?: return@detectDragGestures
                                                layers = layers.map { layer ->
                                                    if (layer.id == targetId) {
                                                        layer.copy(
                                                            xFraction = (layer.xFraction + dragAmount.x / size.width).coerceIn(0.15f, 0.85f),
                                                            yFraction = (layer.yFraction + dragAmount.y / size.height).coerceIn(0.15f, 0.85f)
                                                        )
                                                    } else layer
                                                }
                                            }
                                        }
                                ) {
                                    drawGarmentSilhouette(
                                        garment = selectedGarment,
                                        view = garmentView,
                                        fillColor = garmentColor,
                                        fabric = fabricType
                                    )

                                    layers.forEach { layer ->
                                        val cx = size.width * layer.xFraction
                                        val cy = size.height * layer.yFraction
                                        rotate(degrees = layer.rotationDeg, pivot = Offset(cx, cy)) {
                                            if (layer.isImage && layer.bitmap != null) {
                                                val targetW = (110f * layer.scale).toInt().coerceIn(24, 340)
                                                val aspect = layer.bitmap.height.toFloat() / layer.bitmap.width.coerceAtLeast(1)
                                                val targetH = (targetW * aspect).toInt().coerceIn(24, 340)
                                                val scaled = Bitmap.createScaledBitmap(layer.bitmap, targetW, targetH, true)
                                                drawContext.canvas.nativeCanvas.drawBitmap(
                                                    scaled,
                                                    cx - targetW / 2f,
                                                    cy - targetH / 2f,
                                                    null
                                                )
                                            } else if (layer.text.isNotBlank()) {
                                                val paint = Paint().apply {
                                                    color = layer.color.toArgb()
                                                    textSize = 40f * layer.scale
                                                    textAlign = Paint.Align.CENTER
                                                    isFakeBoldText = true
                                                    isAntiAlias = true
                                                }
                                                drawContext.canvas.nativeCanvas.drawText(layer.text, cx, cy, paint)
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianVoid.copy(alpha = 0.82f)
                                ) {
                                    Text(
                                        text = "$selectedGarment • $garmentView • $fabricType",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Garment Color & Fabric Controls
                    item {
                        GlassCard {
                            Text("Garment Colorway", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                palette.forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (swatch == garmentColor) 2.5.dp else 1.dp,
                                                color = if (swatch == garmentColor) NeonCrimson else ObsidianBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { garmentColor = swatch }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Fabric & Texture Library", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(fabrics, fabricType, { fabricType = it })
                        }
                    }

                    // Add Elements & Layer Controls
                    item {
                        GlassCard {
                            Text("Add Prints, Logos & Typography", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newTextInput,
                                    onValueChange = { newTextInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Print text e.g. TOKYO 2026") },
                                    singleLine = true,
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
                                        if (newTextInput.isNotBlank()) {
                                            val layer = FashionLayer(
                                                id = "txt_${System.currentTimeMillis()}",
                                                label = newTextInput.take(18),
                                                text = newTextInput.trim(),
                                                color = Color.White
                                            )
                                            pushHistory(layers + layer)
                                            selectedLayerId = layer.id
                                            newTextInput = ""
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).background(NeonCrimson, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add text layer", tint = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, EmberOrange)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = EmberOrange)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload Logo / Graphic", color = Color.White)
                            }

                            val activeLayer = layers.firstOrNull { it.id == selectedLayerId }
                            if (activeLayer != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Selected Layer: ${activeLayer.label} (drag on garment to move)", style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                                Text("Scale", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Slider(
                                    value = activeLayer.scale,
                                    onValueChange = { s ->
                                        layers = layers.map { if (it.id == activeLayer.id) it.copy(scale = s) else it }
                                    },
                                    valueRange = 0.4f..2.2f,
                                    colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                                )
                                Text("Rotation", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Slider(
                                    value = activeLayer.rotationDeg,
                                    onValueChange = { r ->
                                        layers = layers.map { if (it.id == activeLayer.id) it.copy(rotationDeg = r) else it }
                                    },
                                    valueRange = -180f..180f,
                                    colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Layers (${layers.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Spacer(modifier = Modifier.height(6.dp))
                            layers.forEach { layer ->
                                val isSel = layer.id == selectedLayerId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable { selectedLayerId = layer.id },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) NeonCrimson.copy(alpha = 0.16f) else ObsidianElevated,
                                    border = BorderStroke(1.dp, if (isSel) NeonCrimson else ObsidianBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(layer.label, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = {
                                                pushHistory(layers.filterNot { it.id == layer.id })
                                                if (selectedLayerId == layer.id) selectedLayerId = null
                                            }
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", tint = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Save & Export Mockup
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGradientButton(
                                text = "Save Design",
                                icon = Icons.Rounded.Save,
                                onClick = {
                                    viewModel.saveProject(
                                        title = "$selectedGarment ($fabricType)",
                                        studioType = StudioType.FASHION,
                                        category = selectedGarment,
                                        summary = "View: $garmentView | Fabric: $fabricType | Layers: ${layers.size}"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val rendered = renderFashionMockupBitmap(selectedGarment, garmentView, garmentColor, layers)
                                    ExportManager.exportBitmap(context, rendered, "fashion_${selectedGarment.lowercase()}")
                                        .onSuccess { viewModel.showBanner("Exported mockup PNG: ${it.name}") }
                                        .onFailure { viewModel.showBanner("Export failed: ${it.localizedMessage}") }
                                },
                                modifier = Modifier.height(48.dp),
                                border = BorderStroke(1.dp, EmberOrange)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = EmberOrange)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export PNG", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                // AI Fashion Lookbook Generator
                val aiFashionModes = listOf(
                    "Text-to-Fashion", "Image-to-Fashion", "Clothing Redesign",
                    "Fabric Transform", "Color Variation", "Pattern Gen", "Collection Concept"
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_fashion_showcase),
                                    contentDescription = "Fashion studio preview",
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("AI Fashion Lookbook Engine", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Generate garment concepts, fabric transformations & prints with Gemini.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            StudioChipSelector(aiFashionModes, aiMode, { aiMode = it })
                            Spacer(modifier = Modifier.height(10.dp))
                            StudioChipSelector(garmentCategories, selectedGarment, { selectedGarment = it })
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = aiPrompt,
                                onValueChange = { aiPrompt = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Fashion concept & fabric details") },
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCrimson,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    aiRefPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (aiRefBitmap == null) "Upload Garment Reference (Optional)" else "Reference Attached ✓", color = Color.White)
                            }
                        }
                    }

                    item {
                        NeonGradientButton(
                            text = "Generate $selectedGarment Concept",
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = aiImageState !is UiState.Loading,
                            onClick = {
                                viewModel.generateAiImage(
                                    prompt = "Fashion design studio lookbook photograph, $aiMode for $selectedGarment in $fabricType fabric: $aiPrompt. Clean editorial studio lighting.",
                                    aspectRatio = CreativeAspectRatio.PORTRAIT,
                                    referenceBitmap = aiRefBitmap
                                )
                            }
                        )
                    }

                    item {
                        AiBitmapResultPanel(
                            state = aiImageState,
                            baseFileName = "fashion_ai_${selectedGarment.lowercase()}",
                            onSaveProject = {
                                viewModel.saveProject(
                                    title = "AI $selectedGarment Lookbook",
                                    studioType = StudioType.FASHION,
                                    category = selectedGarment,
                                    summary = "$aiMode • $fabricType",
                                    promptUsed = aiPrompt
                                )
                            },
                            onStatusMessage = { viewModel.showBanner(it) }
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawGarmentSilhouette(
    garment: String,
    view: String,
    fillColor: Color,
    fabric: String
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val isPants = garment in listOf("Jeans", "Cargo Pants", "Formal Pants", "Joggers")
    val isShoe = garment == "Shoes"
    val isCap = garment == "Caps"

    val path = Path()
    when {
        isPants -> {
            path.moveTo(cx - w * 0.18f, h * 0.14f)
            path.lineTo(cx + w * 0.18f, h * 0.14f)
            path.lineTo(cx + w * 0.24f, h * 0.86f)
            path.lineTo(cx + w * 0.06f, h * 0.86f)
            path.lineTo(cx, h * 0.44f)
            path.lineTo(cx - w * 0.06f, h * 0.86f)
            path.lineTo(cx - w * 0.24f, h * 0.86f)
            path.close()
        }
        isShoe -> {
            path.moveTo(cx - w * 0.26f, h * 0.62f)
            path.lineTo(cx - w * 0.22f, h * 0.38f)
            path.lineTo(cx - w * 0.02f, h * 0.36f)
            path.lineTo(cx + w * 0.12f, h * 0.50f)
            path.lineTo(cx + w * 0.28f, h * 0.56f)
            path.lineTo(cx + w * 0.28f, h * 0.68f)
            path.lineTo(cx - w * 0.26f, h * 0.68f)
            path.close()
        }
        isCap -> {
            path.moveTo(cx - w * 0.22f, h * 0.60f)
            path.cubicTo(cx - w * 0.20f, h * 0.26f, cx + w * 0.18f, h * 0.26f, cx + w * 0.20f, h * 0.58f)
            path.lineTo(cx + w * 0.34f, h * 0.64f)
            path.lineTo(cx - w * 0.22f, h * 0.64f)
            path.close()
        }
        view == "Side" -> {
            path.moveTo(cx - w * 0.10f, h * 0.14f)
            path.lineTo(cx + w * 0.10f, h * 0.14f)
            path.lineTo(cx + w * 0.14f, h * 0.84f)
            path.lineTo(cx - w * 0.14f, h * 0.84f)
            path.close()
        }
        else -> {
            val sleeveDrop = if (garment.contains("Oversized") || garment == "Hoodies" || garment == "Jackets") 0.32f else 0.27f
            path.moveTo(cx - w * 0.11f, h * 0.15f)
            path.lineTo(cx + w * 0.11f, h * 0.15f)
            path.lineTo(cx + w * sleeveDrop, h * 0.26f)
            path.lineTo(cx + w * 0.36f, h * 0.54f)
            path.lineTo(cx + w * 0.22f, h * 0.58f)
            path.lineTo(cx + w * 0.20f, h * 0.86f)
            path.lineTo(cx - w * 0.20f, h * 0.86f)
            path.lineTo(cx - w * 0.22f, h * 0.58f)
            path.lineTo(cx - w * 0.36f, h * 0.54f)
            path.lineTo(cx - w * sleeveDrop, h * 0.26f)
            path.close()
        }
    }

    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.22f),
        style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Subtle fabric texture grain lines
    val grainAlpha = if (fabric.contains("Denim") || fabric.contains("Knit")) 0.09f else 0.04f
    for (yStep in 20..82 step 6) {
        drawLine(
            color = Color.White.copy(alpha = grainAlpha),
            start = Offset(cx - w * 0.16f, h * (yStep / 100f)),
            end = Offset(cx + w * 0.16f, h * (yStep / 100f)),
            strokeWidth = 1f
        )
    }
}

private fun renderFashionMockupBitmap(
    garment: String,
    view: String,
    fillColor: Color,
    layers: List<FashionLayer>
): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#0E1017"))
    val garmentPaint = Paint().apply {
        color = fillColor.toArgb()
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    val path = AndroidPath().apply {
        moveTo(390f, 160f)
        lineTo(690f, 160f)
        lineTo(880f, 290f)
        lineTo(930f, 560f)
        lineTo(770f, 600f)
        lineTo(750f, 920f)
        lineTo(330f, 920f)
        lineTo(310f, 600f)
        lineTo(150f, 560f)
        lineTo(200f, 290f)
        close()
    }
    canvas.drawPath(path, garmentPaint)
    val strokePaint = Paint().apply {
        color = android.graphics.Color.argb(80, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }
    canvas.drawPath(path, strokePaint)

    layers.forEach { layer ->
        val cx = 1080f * layer.xFraction
        val cy = 1080f * layer.yFraction
        canvas.save()
        canvas.rotate(layer.rotationDeg, cx, cy)
        if (layer.isImage && layer.bitmap != null) {
            val w = (260 * layer.scale).toInt().coerceIn(48, 600)
            val h = (w * (layer.bitmap.height.toFloat() / layer.bitmap.width.coerceAtLeast(1))).toInt().coerceIn(48, 600)
            val scaled = Bitmap.createScaledBitmap(layer.bitmap, w, h, true)
            canvas.drawBitmap(scaled, cx - w / 2f, cy - h / 2f, null)
        } else if (layer.text.isNotBlank()) {
            val txtPaint = Paint().apply {
                color = layer.color.toArgb()
                textSize = 72f * layer.scale
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(layer.text, cx, cy, txtPaint)
        }
        canvas.restore()
    }
    return bmp
}
