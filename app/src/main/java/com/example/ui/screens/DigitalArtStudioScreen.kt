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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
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

private data class ArtStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val layerIndex: Int
)

@Composable
fun DigitalArtStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()

    var artMode by remember { mutableStateOf("Concept Art") }
    var strokes by remember { mutableStateOf<List<ArtStroke>>(emptyList()) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(NeonCrimson) }
    var brushSize by remember { mutableFloatStateOf(12f) }
    var isEraser by remember { mutableStateOf(false) }
    var activeLayer by remember { mutableIntStateOf(0) }
    var importedBg by remember { mutableStateOf<Bitmap?>(null) }

    val canvasBg = Color(0xFF0E1017)

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { importedBg = decodeScaledBitmapFromUri(context, uri, 900) }
        }
    }

    val palette = listOf(NeonCrimson, EmberOrange, CyanAccent, Color.White, Color(0xFF8B5CF6), Color(0xFF10B981), Color(0xFFF59E0B), Color.Black)

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Digital Art Studio",
                subtitle = "Brushes, Eraser, Layers, Image Import & PNG Export",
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
                StudioChipSelector(
                    listOf("Concept Art", "Character Design", "Anime Artwork", "Digital Illustration"),
                    artMode,
                    { artMode = it }
                )
            }

            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 1).forEach { layerIdx ->
                                Surface(
                                    modifier = Modifier.clickable { activeLayer = layerIdx },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (activeLayer == layerIdx) NeonCrimson else ObsidianElevated
                                ) {
                                    Text(
                                        text = "Layer ${layerIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) },
                                enabled = strokes.isNotEmpty()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = Color.White)
                            }
                            IconButton(
                                onClick = { strokes = emptyList(); importedBg = null }
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear canvas", tint = TextSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(canvasBg)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(brushColor, brushSize, isEraser, activeLayer) {
                                    detectDragGestures(
                                        onDragStart = { start -> activePoints = listOf(start) },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activePoints = activePoints + change.position
                                        },
                                        onDragEnd = {
                                            if (activePoints.size >= 2) {
                                                val colorToUse = if (isEraser) canvasBg else brushColor
                                                strokes = strokes + ArtStroke(activePoints, colorToUse, brushSize, activeLayer)
                                            }
                                            activePoints = emptyList()
                                        }
                                    )
                                }
                        ) {
                            importedBg?.let { bmp ->
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                                )
                            }

                            strokes.sortedBy { it.layerIndex }.forEach { st ->
                                val path = Path()
                                st.points.forEachIndexed { idx, pt ->
                                    if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                                }
                                drawPath(
                                    path = path,
                                    color = st.color,
                                    style = Stroke(width = st.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }

                            if (activePoints.size >= 2) {
                                val path = Path()
                                activePoints.forEachIndexed { idx, pt ->
                                    if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                                }
                                drawPath(
                                    path = path,
                                    color = if (isEraser) canvasBg else brushColor,
                                    style = Stroke(width = brushSize, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Brush & Palette", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Surface(
                            modifier = Modifier.clickable { isEraser = !isEraser },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isEraser) NeonCrimson else ObsidianElevated,
                            border = BorderStroke(1.dp, if (isEraser) NeonCrimson else ObsidianBorder)
                        ) {
                            Text(
                                text = if (isEraser) "Eraser ON" else "Brush Mode",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        palette.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (!isEraser && c == brushColor) 2.5.dp else 1.dp, if (!isEraser && c == brushColor) Color.White else ObsidianBorder, CircleShape)
                                    .clickable {
                                        isEraser = false
                                        brushColor = c
                                    }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Stroke Width (${brushSize.toInt()}px)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it },
                        valueRange = 3f..44f,
                        colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Ref", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                val bmp = renderArtCanvasBitmap(canvasBg, importedBg, strokes)
                                ExportManager.exportBitmap(context, bmp, "digital_art_${artMode.lowercase()}")
                                    .onSuccess { viewModel.showBanner("Exported artwork PNG: ${it.name}") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PNG", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.saveProject(
                                    title = "$artMode Sketch",
                                    studioType = StudioType.DIGITAL_ART,
                                    category = artMode,
                                    summary = "Strokes: ${strokes.size}"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", color = Color.White)
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("AI $artMode Inspiration", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    NeonGradientButton(
                        text = "Generate $artMode Artwork",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = aiImageState !is UiState.Loading,
                        onClick = {
                            viewModel.generateAiImage(
                                prompt = "Detailed $artMode digital painting, futuristic dark cyberpunk character with glowing neon crimson #FF303B armor accents, dramatic cel-shaded illustration",
                                aspectRatio = CreativeAspectRatio.PORTRAIT
                            )
                        }
                    )
                }
            }

            item {
                AiBitmapResultPanel(
                    state = aiImageState,
                    baseFileName = "digital_art_ai",
                    onSaveProject = {
                        viewModel.saveProject(
                            title = "AI $artMode",
                            studioType = StudioType.DIGITAL_ART,
                            category = artMode,
                            summary = "Generated via Gemini"
                        )
                    },
                    onStatusMessage = { viewModel.showBanner(it) }
                )
            }
        }
    }
}

private fun renderArtCanvasBitmap(bg: Color, importedBg: Bitmap?, strokes: List<ArtStroke>): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(bg.toArgb())
    importedBg?.let {
        val scaled = Bitmap.createScaledBitmap(it, 1080, 1080, true)
        canvas.drawBitmap(scaled, 0f, 0f, null)
    }
    strokes.sortedBy { it.layerIndex }.forEach { st ->
        if (st.points.size >= 2) {
            val paint = Paint().apply {
                color = st.color.toArgb()
                strokeWidth = st.width * 1.4f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            val path = AndroidPath()
            st.points.forEachIndexed { idx, pt ->
                val px = pt.x * (1080f / 900f)
                val py = pt.y * (1080f / 900f)
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, paint)
        }
    }
    return bmp
}
