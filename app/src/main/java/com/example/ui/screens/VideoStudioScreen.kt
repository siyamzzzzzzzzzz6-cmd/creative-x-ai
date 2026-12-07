package com.example.ui.screens

import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager

@Composable
fun VideoStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit,
    onOpenProviderSettings: () -> Unit
) {
    val context = LocalContext.current
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()
    val providerSlots by viewModel.providerSlots.collectAsStateWithLifecycle()

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var audioTrackUri by remember { mutableStateOf<Uri?>(null) }
    var durationSec by remember { mutableStateOf(30f) }
    var trimRange by remember { mutableStateOf(0f..30f) }
    var textOverlay by remember { mutableStateOf("CREATIVE X STUDIO") }
    var subtitleLine by remember { mutableStateOf("00:02 -> 00:06 | Imagine. Create. Design.") }
    var selectedTransition by remember { mutableStateOf("Cross Dissolve") }
    var selectedTemplate by remember { mutableStateOf("Reels / Shorts 9:16") }
    var exportPreset by remember { mutableStateOf("1080p MP4 Spec") }
    var aiTopic by remember { mutableStateOf("Launch teaser for a futuristic streetwear hoodie collection") }
    var aiTask by remember { mutableStateOf("AI Script Generator") }

    val videoConfig = providerSlots.firstOrNull { it.capability == "Video Generation" }
    val hasExternalVideoProvider = videoConfig != null && videoConfig.customEndpoint.isNotBlank()

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            videoUri = uri
            try {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, uri)
                val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 30_000L
                mmr.release()
                val sec = (durMs / 1000f).coerceAtLeast(2f)
                durationSec = sec
                trimRange = 0f..sec
            } catch (_: Exception) {
                durationSec = 30f
                trimRange = 0f..30f
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) audioTrackUri = uri
    }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Video Studio",
                subtitle = "Timeline Trim, Overlays, Subtitles & AI Script/Storyboard",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Video Upload & Real VideoView Preview
            item {
                GlassCard(highlightBorder = true) {
                    if (videoUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(videoUri)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                        }
                                    }
                                },
                                update = { view ->
                                    view.setVideoURI(videoUri)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (textOverlay.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianVoid.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = textOverlay,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Import an MP4/MOV video clip to preview & trim", color = TextSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonGradientButton(
                            text = if (videoUri == null) "Upload Video" else "Replace Video",
                            icon = Icons.Rounded.VideoLibrary,
                            onClick = { videoPicker.launch(arrayOf("video/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = EmberOrange)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (audioTrackUri == null) "Audio" else "Track ✓", color = Color.White)
                        }
                    }
                }
            }

            // Trim, Transitions, Subtitles & Export Settings
            item {
                GlassCard {
                    Text("Trim & Timeline Controls", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = "In: ${trimRange.start.toInt()}s  •  Out: ${trimRange.endInclusive.toInt()}s  (Total ${durationSec.toInt()}s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberOrange
                    )
                    RangeSlider(
                        value = trimRange,
                        onValueChange = { trimRange = it },
                        valueRange = 0f..durationSec.coerceAtLeast(2f),
                        colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Template & Aspect", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(
                        listOf("Reels / Shorts 9:16", "YouTube 16:9", "Square Feed 1:1", "Promo Ad 4:5"),
                        selectedTemplate,
                        { selectedTemplate = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Transition", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(
                        listOf("Cross Dissolve", "Whip Pan", "Glitch Cut", "Slide Up"),
                        selectedTransition,
                        { selectedTransition = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = textOverlay,
                        onValueChange = { textOverlay = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Title Overlay Text") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCrimson,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subtitleLine,
                        onValueChange = { subtitleLine = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Subtitle / SRT Cue") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCrimson,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioChipSelector(
                        listOf("1080p MP4 Spec", "4K 60fps Spec", "SRT Subtitles"),
                        exportPreset,
                        { exportPreset = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveProject(
                                    title = "Video Cut ($selectedTemplate)",
                                    studioType = StudioType.VIDEO,
                                    category = selectedTemplate,
                                    summary = "Trim ${trimRange.start.toInt()}s-${trimRange.endInclusive.toInt()}s | Transition: $selectedTransition | Overlay: $textOverlay"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Project", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                val srt = "1\n00:00:02,000 --> 00:00:06,000\n$subtitleLine\n"
                                ExportManager.exportTextFile(context, srt, "subtitles", "srt")
                                    .onSuccess { viewModel.showBanner("Exported SRT cue file: ${it.name}") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Export SRT", color = CyanAccent)
                        }
                    }
                }
            }

            // AI Video Ideation, Script & Storyboard + Transparent External Provider Notice
            item {
                GlassCard {
                    Text("AI Video Ideation & Storyboard", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(
                        listOf("AI Script Generator", "Storyboard Generator", "AI Video Ideas"),
                        aiTask,
                        { aiTask = it }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = aiTopic,
                        onValueChange = { aiTopic = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Video concept / brief") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCrimson,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Generate $aiTask",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            viewModel.generateStreamingText(
                                "Act as a commercial video director. Task: $aiTask for '$selectedTemplate'. Topic: $aiTopic. Include scene timestamps, shot framing, camera movement, and voiceover lines."
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (hasExternalVideoProvider && videoConfig != null) {
                                    "Text-to-Video Endpoint Configured: ${videoConfig.customEndpoint}"
                                } else {
                                    "Text-to-Video / Image-to-Video Rendering"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberAccent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Direct AI video synthesis requires connecting an external video generation provider (e.g., Runway/Veo endpoint) in AI Provider Settings. Gemini script & storyboard generation above works out of the box.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenProviderSettings, modifier = Modifier.heightIn(min = 44.dp)) {
                                Text("Configure Video Provider", color = Color.White)
                            }
                        }
                    }

                    when (val st = aiTextState) {
                        is UiState.Loading -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            CircularProgressIndicator(color = NeonCrimson)
                        }
                        is UiState.Success -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(st.data, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        is UiState.Error -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(st.message, style = MaterialTheme.typography.bodySmall, color = NeonCrimson)
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
}
