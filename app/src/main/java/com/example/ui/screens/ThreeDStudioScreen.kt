package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager
import kotlin.math.cos
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class Mesh3D(val vertices: List<Vec3>, val edges: List<Pair<Int, Int>>, val faces: List<List<Int>>)

@Composable
fun ThreeDStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()

    var selectedPreset by remember { mutableStateOf("Sneaker Concept") }
    var selectedMaterial by remember { mutableStateOf("Obsidian Carbon") }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var pitch by remember { mutableFloatStateOf(0.4f) }
    var zoom by remember { mutableFloatStateOf(1.1f) }

    val presets = listOf("Sneaker Concept", "Product Cube", "Fashion Torso", "Crystal Prism", "Studio Speaker")
    val materials = listOf("Obsidian Carbon", "Neon Crimson Gloss", "Brushed Titanium", "Ember Anodized", "Cyan Hologram")

    val materialColor = when (selectedMaterial) {
        "Neon Crimson Gloss" -> NeonCrimson
        "Brushed Titanium" -> Color(0xFF94A3B8)
        "Ember Anodized" -> EmberOrange
        "Cyan Hologram" -> CyanAccent
        else -> Color(0xFF2B3040)
    }

    val mesh = remember(selectedPreset) { buildMesh(selectedPreset) }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "3D Design Studio",
                subtitle = "Interactive 3D Mesh Viewport, Materials & OBJ Export",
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
                StudioChipSelector(presets, selectedPreset, { selectedPreset = it })
            }

            // Interactive 3D Viewport
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive 3D Viewport (Drag to Orbit)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${mesh.vertices.size}v / ${mesh.faces.size}f", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A0C12))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        yaw += dragAmount.x * 0.01f
                                        pitch = (pitch + dragAmount.y * 0.01f).coerceIn(-1.4f, 1.4f)
                                    }
                                }
                        ) {
                            // Grid floor
                            val gridStep = size.width / 10f
                            for (i in 0..10) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.05f),
                                    start = Offset(i * gridStep, 0f),
                                    end = Offset(i * gridStep, size.height),
                                    strokeWidth = 1f
                                )
                            }

                            val scale = minOf(size.width, size.height) * 0.28f * zoom
                            val cx = size.width / 2f
                            val cy = size.height / 2f

                            val cosY = cos(yaw)
                            val sinY = sin(yaw)
                            val cosP = cos(pitch)
                            val sinP = sin(pitch)

                            val transformed = mesh.vertices.map { v ->
                                val x1 = v.x * cosY - v.z * sinY
                                val z1 = v.x * sinY + v.z * cosY
                                val y2 = v.y * cosP - z1 * sinP
                                val z2 = v.y * sinP + z1 * cosP
                                val perspective = 3.2f / (3.2f + z2).coerceAtLeast(0.6f)
                                Triple(
                                    cx + x1 * scale * perspective,
                                    cy + y2 * scale * perspective,
                                    z2
                                )
                            }

                            // Painter's algorithm sorted faces
                            val sortedFaces = mesh.faces.sortedByDescending { face ->
                                face.map { transformed[it].third }.average()
                            }

                            sortedFaces.forEachIndexed { idx, face ->
                                val p = Path()
                                face.forEachIndexed { i, vIdx ->
                                    val pt = transformed[vIdx]
                                    if (i == 0) p.moveTo(pt.first, pt.second) else p.lineTo(pt.first, pt.second)
                                }
                                p.close()
                                val shade = 0.55f + (idx % 4) * 0.11f
                                drawPath(
                                    path = p,
                                    color = materialColor.copy(alpha = (0.78f * shade).coerceIn(0.35f, 0.92f))
                                )
                                drawPath(
                                    path = p,
                                    color = NeonCrimson.copy(alpha = 0.55f),
                                    style = Stroke(width = 1.8f)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianVoid.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = "$selectedPreset • $selectedMaterial",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Camera Zoom (${String.format("%.1fx", zoom)})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                    )
                }
            }

            item {
                GlassCard {
                    Text("Material & Texture Library", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    StudioChipSelector(materials, selectedMaterial, { selectedMaterial = it })
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveProject(
                                    title = "3D $selectedPreset",
                                    studioType = StudioType.THREE_D,
                                    category = selectedPreset,
                                    summary = "Material: $selectedMaterial | Vertices: ${mesh.vertices.size}"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                val obj = exportMeshToWavefrontObj(selectedPreset, mesh)
                                ExportManager.exportTextFile(context, obj, "3d_${selectedPreset.lowercase()}", "obj")
                                    .onSuccess { viewModel.showBanner("Exported 3D Wavefront OBJ: ${it.name}") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = EmeraldAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export .OBJ", color = Color.White)
                        }
                    }
                }
            }

            // AI 3D Concept Render
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_3d_concept_preview),
                            contentDescription = "3D Concept Render Preview",
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("AI 3D Concept Visualizer", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Synthesize photorealistic 3D product & shoe renders via Gemini.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Render 3D $selectedPreset Concept",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = aiImageState !is UiState.Loading,
                        onClick = {
                            viewModel.generateAiImage(
                                prompt = "Studio 3D Octane product render of a futuristic $selectedPreset crafted in $selectedMaterial material, resting on a matte dark obsidian pedestal #08090D with subtle crimson rim light.",
                                aspectRatio = CreativeAspectRatio.LANDSCAPE
                            )
                        }
                    )
                }
            }

            item {
                AiBitmapResultPanel(
                    state = aiImageState,
                    baseFileName = "3d_render_${selectedPreset.lowercase()}",
                    onSaveProject = {
                        viewModel.saveProject(
                            title = "AI 3D $selectedPreset",
                            studioType = StudioType.THREE_D,
                            category = selectedPreset,
                            summary = "Material: $selectedMaterial"
                        )
                    },
                    onStatusMessage = { viewModel.showBanner(it) }
                )
            }
        }
    }
}

private fun buildMesh(preset: String): Mesh3D {
    return when (preset) {
        "Crystal Prism" -> {
            val v = listOf(
                Vec3(0f, -1.2f, 0f),
                Vec3(1f, 0.2f, 0f),
                Vec3(0f, 0.2f, 1f),
                Vec3(-1f, 0.2f, 0f),
                Vec3(0f, 0.2f, -1f),
                Vec3(0f, 1.2f, 0f)
            )
            val faces = listOf(
                listOf(0, 1, 2), listOf(0, 2, 3), listOf(0, 3, 4), listOf(0, 4, 1),
                listOf(5, 2, 1), listOf(5, 3, 2), listOf(5, 4, 3), listOf(5, 1, 4)
            )
            Mesh3D(v, emptyList(), faces)
        }
        "Sneaker Concept" -> {
            val v = listOf(
                Vec3(-1.3f, 0.6f, -0.5f), Vec3(1.3f, 0.6f, -0.5f),
                Vec3(1.3f, 0.6f, 0.5f), Vec3(-1.3f, 0.6f, 0.5f),
                Vec3(-1.1f, -0.6f, -0.4f), Vec3(0.2f, -0.5f, -0.4f),
                Vec3(0.2f, -0.5f, 0.4f), Vec3(-1.1f, -0.6f, 0.4f),
                Vec3(1.2f, 0.1f, -0.45f), Vec3(1.2f, 0.1f, 0.45f)
            )
            val faces = listOf(
                listOf(0, 1, 2, 3), listOf(4, 5, 6, 7),
                listOf(0, 3, 7, 4), listOf(1, 2, 9, 8),
                listOf(5, 8, 9, 6), listOf(0, 1, 8, 5, 4), listOf(3, 2, 9, 6, 7)
            )
            Mesh3D(v, emptyList(), faces)
        }
        else -> {
            val w = if (preset == "Fashion Torso") 0.85f else 1.0f
            val h = if (preset == "Fashion Torso") 1.25f else 1.0f
            val d = if (preset == "Studio Speaker") 0.7f else 0.9f
            val v = listOf(
                Vec3(-w, -h, -d), Vec3(w, -h, -d), Vec3(w, h, -d), Vec3(-w, h, -d),
                Vec3(-w, -h, d), Vec3(w, -h, d), Vec3(w, h, d), Vec3(-w, h, d)
            )
            val faces = listOf(
                listOf(0, 1, 2, 3), listOf(4, 5, 6, 7),
                listOf(0, 1, 5, 4), listOf(2, 3, 7, 6),
                listOf(0, 3, 7, 4), listOf(1, 2, 6, 5)
            )
            Mesh3D(v, emptyList(), faces)
        }
    }
}

private fun exportMeshToWavefrontObj(name: String, mesh: Mesh3D): String = buildString {
    appendLine("# Exported from CREATIVE X AI 3D Studio")
    appendLine("o ${name.replace(" ", "_")}")
    mesh.vertices.forEach { v ->
        appendLine("v ${v.x} ${v.y} ${v.z}")
    }
    mesh.faces.forEach { face ->
        appendLine("f " + face.joinToString(" ") { (it + 1).toString() })
    }
}
