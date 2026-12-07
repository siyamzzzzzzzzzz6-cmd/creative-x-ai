package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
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

private enum class GraphicElementType { TEXT, RECT, CIRCLE, STICKER, IMAGE }

private data class GraphicLayer(
    val id: String,
    val type: GraphicElementType,
    val label: String,
    val text: String = "",
    val bitmap: Bitmap? = null,
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val color: Color = NeonCrimson,
    val fontName: String = "Space Grotesk"
)

@Composable
fun GraphicStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()

    val designModes = listOf(
        "Logo Design", "Poster Design", "Banner Design", "YouTube Thumbnail",
        "Social Media Post", "Business Card", "Flyer", "Advertisement",
        "Brand Identity", "Typography Design"
    )
    var selectedMode by remember { mutableStateOf("Poster Design") }
    var canvasBgColor by remember { mutableStateOf(Color(0xFF0E1118)) }
    var activeFont by remember { mutableStateOf("Space Grotesk") }
    var textDraft by remember { mutableStateOf("") }
    var activeColor by remember { mutableStateOf(NeonCrimson) }

    var layers by remember {
        mutableStateOf(
            listOf(
                GraphicLayer("g_rect", GraphicElementType.RECT, "Neon Accent Card", xFrac = 0.5f, yFrac = 0.48f, scale = 1.3f, color = Color(0xFF1A1E2B)),
                GraphicLayer("g_title", GraphicElementType.TEXT, "Headline", text = "FUTURE STUDIO", xFrac = 0.5f, yFrac = 0.44f, scale = 1.15f, color = Color.White),
                GraphicLayer("g_sub", GraphicElementType.TEXT, "Tagline", text = "CREATIVE X AI", xFrac = 0.5f, yFrac = 0.56f, scale = 0.7f, color = EmberOrange)
            )
        )
    }
    var undoStack by remember { mutableStateOf<List<List<GraphicLayer>>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<List<GraphicLayer>>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>("g_title") }

    fun commitLayers(next: List<GraphicLayer>) {
        undoStack = (undoStack + listOf(layers)).takeLast(15)
        redoStack = emptyList()
        layers = next
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeScaledBitmapFromUri(context, uri, 512)
                if (bmp != null) {
                    val l = GraphicLayer(
                        id = "img_${System.currentTimeMillis()}",
                        type = GraphicElementType.IMAGE,
                        label = "Imported Image",
                        bitmap = bmp
                    )
                    commitLayers(layers + l)
                    selectedId = l.id
                }
            }
        }
    }

    val colors = listOf(NeonCrimson, EmberOrange, CyanAccent, Color.White, Color(0xFF8B5CF6), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFF1A1E2B))

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Graphic Design Studio",
                subtitle = "$selectedMode • Canvas, Vector SVG & PNG/JPG Export",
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
                StudioChipSelector(designModes, selectedMode, { selectedMode = it })
            }

            // Interactive Canvas
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Design Canvas", style = MaterialTheme.typography.titleMedium, color = Color.White)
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(canvasBgColor)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(selectedId, layers) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val id = selectedId ?: return@detectDragGestures
                                        layers = layers.map { item ->
                                            if (item.id == id) {
                                                item.copy(
                                                    xFrac = (item.xFrac + dragAmount.x / size.width).coerceIn(0.08f, 0.92f),
                                                    yFrac = (item.yFrac + dragAmount.y / size.height).coerceIn(0.08f, 0.92f)
                                                )
                                            } else item
                                        }
                                    }
                                }
                        ) {
                            layers.forEach { layer ->
                                val cx = size.width * layer.xFrac
                                val cy = size.height * layer.yFrac
                                rotate(layer.rotation, pivot = Offset(cx, cy)) {
                                    when (layer.type) {
                                        GraphicElementType.RECT -> {
                                            val rw = 220f * layer.scale
                                            val rh = 130f * layer.scale
                                            drawRoundRect(
                                                color = layer.color,
                                                topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                                                size = Size(rw, rh),
                                                cornerRadius = CornerRadius(24f, 24f)
                                            )
                                        }
                                        GraphicElementType.CIRCLE -> {
                                            drawCircle(color = layer.color, radius = 64f * layer.scale, center = Offset(cx, cy))
                                        }
                                        GraphicElementType.STICKER -> {
                                            drawCircle(color = layer.color.copy(alpha = 0.25f), radius = 56f * layer.scale, center = Offset(cx, cy))
                                            val p = Paint().apply {
                                                color = Color.White.toArgb()
                                                textSize = 36f * layer.scale
                                                textAlign = Paint.Align.CENTER
                                                isFakeBoldText = true
                                                isAntiAlias = true
                                            }
                                            drawContext.canvas.nativeCanvas.drawText(layer.text, cx, cy + 12f, p)
                                        }
                                        GraphicElementType.TEXT -> {
                                            val p = Paint().apply {
                                                color = layer.color.toArgb()
                                                textSize = 46f * layer.scale
                                                textAlign = Paint.Align.CENTER
                                                isFakeBoldText = true
                                                isAntiAlias = true
                                            }
                                            drawContext.canvas.nativeCanvas.drawText(layer.text, cx, cy + 14f, p)
                                        }
                                        GraphicElementType.IMAGE -> {
                                            layer.bitmap?.let { bmp ->
                                                val w = (140 * layer.scale).toInt().coerceIn(24, 400)
                                                val h = (w * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1))).toInt().coerceIn(24, 400)
                                                val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
                                                drawContext.canvas.nativeCanvas.drawBitmap(scaled, cx - w / 2f, cy - h / 2f, null)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tool Controls
            item {
                GlassCard {
                    Text("Color & Font System", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colors.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (c == activeColor) 2.5.dp else 1.dp, if (c == activeColor) Color.White else ObsidianBorder, CircleShape)
                                    .clickable {
                                        activeColor = c
                                        selectedId?.let { id ->
                                            layers = layers.map { if (it.id == id) it.copy(color = c) else it }
                                        }
                                    }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioChipSelector(
                        options = listOf("Space Grotesk", "Plus Jakarta Sans", "JetBrains Mono"),
                        selected = activeFont,
                        onSelect = { activeFont = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = textDraft,
                            onValueChange = { textDraft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Add text or headline...") },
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
                                if (textDraft.isNotBlank()) {
                                    val l = GraphicLayer(
                                        id = "txt_${System.currentTimeMillis()}",
                                        type = GraphicElementType.TEXT,
                                        label = textDraft.take(18),
                                        text = textDraft.trim(),
                                        color = activeColor,
                                        fontName = activeFont
                                    )
                                    commitLayers(layers + l)
                                    selectedId = l.id
                                    textDraft = ""
                                }
                            },
                            modifier = Modifier.size(48.dp).background(NeonCrimson, RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add text", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val l = GraphicLayer("rect_${System.currentTimeMillis()}", GraphicElementType.RECT, "Shape Box", color = activeColor)
                                commitLayers(layers + l)
                                selectedId = l.id
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("+ Box", color = Color.White) }
                        OutlinedButton(
                            onClick = {
                                val l = GraphicLayer("cir_${System.currentTimeMillis()}", GraphicElementType.CIRCLE, "Circle", color = activeColor)
                                commitLayers(layers + l)
                                selectedId = l.id
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("+ Circle", color = Color.White) }
                        OutlinedButton(
                            onClick = {
                                val l = GraphicLayer("stk_${System.currentTimeMillis()}", GraphicElementType.STICKER, "PRO Badge", text = "PRO", color = activeColor)
                                commitLayers(layers + l)
                                selectedId = l.id
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("+ Badge", color = Color.White) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CyanAccent)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Image Layer", color = Color.White)
                    }

                    val active = layers.firstOrNull { it.id == selectedId }
                    if (active != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Transform: ${active.label}", style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                        Slider(
                            value = active.scale,
                            onValueChange = { s -> layers = layers.map { if (it.id == active.id) it.copy(scale = s) else it } },
                            valueRange = 0.4f..2.5f,
                            colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                        )
                        Slider(
                            value = active.rotation,
                            onValueChange = { r -> layers = layers.map { if (it.id == active.id) it.copy(rotation = r) else it } },
                            valueRange = -180f..180f,
                            colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    layers.forEach { layer ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { selectedId = layer.id },
                            shape = RoundedCornerShape(10.dp),
                            color = if (layer.id == selectedId) NeonCrimson.copy(alpha = 0.16f) else ObsidianElevated
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(layer.label, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
                                IconButton(onClick = { commitLayers(layers.filterNot { it.id == layer.id }) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove layer", tint = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Export & AI Companion
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonGradientButton(
                        text = "Save Project",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            viewModel.saveProject(
                                title = "$selectedMode Canvas",
                                studioType = StudioType.GRAPHIC,
                                category = selectedMode,
                                summary = "Layers: ${layers.size} | Font: $activeFont"
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val bmp = renderGraphicBitmap(canvasBgColor, layers)
                            ExportManager.exportBitmap(context, bmp, "graphic_${selectedMode.lowercase()}", Bitmap.CompressFormat.PNG)
                                .onSuccess { viewModel.showBanner("Exported PNG: ${it.name}") }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PNG", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            val svg = buildGraphicSvg(canvasBgColor, layers)
                            ExportManager.exportTextFile(context, svg, "graphic_vector", "svg")
                                .onSuccess { viewModel.showBanner("Exported SVG: ${it.name}") }
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("SVG", color = CyanAccent)
                    }
                }
            }

            item {
                GlassCard {
                    Text("AI Graphic Generator", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    NeonGradientButton(
                        text = "Generate AI $selectedMode Concept",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = aiImageState !is UiState.Loading,
                        onClick = {
                            viewModel.generateAiImage(
                                prompt = "High-impact futuristic $selectedMode graphic design, dark obsidian background #08090D with neon crimson #FF303B and ember #FF6B35 accents, clean bold composition",
                                aspectRatio = if (selectedMode.contains("Thumbnail") || selectedMode.contains("Banner")) CreativeAspectRatio.WIDE else CreativeAspectRatio.SQUARE
                            )
                        }
                    )
                }
            }

            item {
                AiBitmapResultPanel(
                    state = aiImageState,
                    baseFileName = "graphic_ai",
                    onSaveProject = {
                        viewModel.saveProject(
                            title = "AI $selectedMode",
                            studioType = StudioType.GRAPHIC,
                            category = selectedMode,
                            summary = "Generated via Gemini AI"
                        )
                    },
                    onStatusMessage = { viewModel.showBanner(it) }
                )
            }
        }
    }
}

private fun renderGraphicBitmap(bgColor: Color, layers: List<GraphicLayer>): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(bgColor.toArgb())
    layers.forEach { layer ->
        val cx = 1080f * layer.xFrac
        val cy = 1080f * layer.yFrac
        canvas.save()
        canvas.rotate(layer.rotation, cx, cy)
        when (layer.type) {
            GraphicElementType.RECT -> {
                val p = Paint().apply { color = layer.color.toArgb(); isAntiAlias = true }
                val rw = 360f * layer.scale
                val rh = 220f * layer.scale
                canvas.drawRoundRect(cx - rw / 2f, cy - rh / 2f, cx + rw / 2f, cy + rh / 2f, 36f, 36f, p)
            }
            GraphicElementType.CIRCLE, GraphicElementType.STICKER -> {
                val p = Paint().apply { color = layer.color.toArgb(); isAntiAlias = true }
                canvas.drawCircle(cx, cy, 110f * layer.scale, p)
                if (layer.text.isNotBlank()) {
                    val tp = Paint().apply { color = android.graphics.Color.WHITE; textSize = 56f * layer.scale; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true }
                    canvas.drawText(layer.text, cx, cy + 20f, tp)
                }
            }
            GraphicElementType.TEXT -> {
                val tp = Paint().apply { color = layer.color.toArgb(); textSize = 76f * layer.scale; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true }
                canvas.drawText(layer.text, cx, cy + 24f, tp)
            }
            GraphicElementType.IMAGE -> {
                layer.bitmap?.let { b ->
                    val w = (320 * layer.scale).toInt().coerceIn(40, 700)
                    val h = (w * (b.height.toFloat() / b.width.coerceAtLeast(1))).toInt().coerceIn(40, 700)
                    val scaled = Bitmap.createScaledBitmap(b, w, h, true)
                    canvas.drawBitmap(scaled, cx - w / 2f, cy - h / 2f, null)
                }
            }
        }
        canvas.restore()
    }
    return bmp
}

private fun buildGraphicSvg(bgColor: Color, layers: List<GraphicLayer>): String = buildString {
    val bgHex = String.format("#%06X", 0xFFFFFF and bgColor.toArgb())
    appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="1080" height="1080" viewBox="0 0 1080 1080">""")
    appendLine("""  <rect width="1080" height="1080" fill="$bgHex" />""")
    layers.forEach { l ->
        val cx = (1080 * l.xFrac).toInt()
        val cy = (1080 * l.yFrac).toInt()
        val hex = String.format("#%06X", 0xFFFFFF and l.color.toArgb())
        when (l.type) {
            GraphicElementType.RECT -> {
                val rw = (360 * l.scale).toInt()
                val rh = (220 * l.scale).toInt()
                appendLine("""  <rect x="${cx - rw / 2}" y="${cy - rh / 2}" width="$rw" height="$rh" rx="32" fill="$hex" />""")
            }
            GraphicElementType.CIRCLE, GraphicElementType.STICKER -> {
                val r = (110 * l.scale).toInt()
                appendLine("""  <circle cx="$cx" cy="$cy" r="$r" fill="$hex" />""")
            }
            GraphicElementType.TEXT -> {
                val escaped = l.text.replace("&", "&amp;").replace("<", "&lt;")
                appendLine("""  <text x="$cx" y="$cy" fill="$hex" font-size="${(64 * l.scale).toInt()}" font-weight="bold" text-anchor="middle">$escaped</text>""")
            }
            GraphicElementType.IMAGE -> Unit
        }
    }
    appendLine("</svg>")
}
