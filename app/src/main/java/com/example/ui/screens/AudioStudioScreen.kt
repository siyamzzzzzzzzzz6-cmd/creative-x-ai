package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AudioStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val elevenLabsVoices by viewModel.elevenLabsVoices.collectAsStateWithLifecycle()
    val elevenLabsAudioState by viewModel.elevenLabsAudioState.collectAsStateWithLifecycle()
    val isElevenLabsReady = remember(context) { viewModel.isElevenLabsConfigured(context) }

    var uploadedUri by remember { mutableStateOf<Uri?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.85f) }
    var trimRange by remember { mutableStateOf(0f..100f) }

    var isRecording by remember { mutableStateOf(false) }
    var recordedSamples by remember { mutableStateOf<ShortArray?>(null) }
    var recordJob by remember { mutableStateOf<Job?>(null) }

    var ttsText by remember { mutableStateOf("Welcome to Creative X AI. Imagine. Create. Design. Earn.") }
    var selectedVoiceName by remember(elevenLabsVoices) {
        mutableStateOf(elevenLabsVoices.firstOrNull()?.name ?: "Rachel")
    }
    var selectedElevenModel by remember { mutableStateOf("eleven_multilingual_v2") }
    var selectedSfx by remember { mutableStateOf("Neon Pulse") }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
            }
        }
        ttsEngine = engine
        onDispose {
            mediaPlayer?.release()
            ttsEngine?.shutdown()
            recordJob?.cancel()
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uploadedUri = uri
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                setVolume(volume, volume)
            }
            isPlaying = false
        }
    }

    fun playLocalAudioFile(file: File) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setVolume(volume, volume)
                setOnCompletionListener { isPlaying = false }
                start()
            }
            isPlaying = true
        } catch (e: Exception) {
            viewModel.showBanner("Playback failed: ${e.localizedMessage}")
        }
    }

    fun startRecordingPcm() {
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) {
            viewModel.showBanner("Audio recorder unavailable on this device")
            return
        }
        isRecording = true
        recordJob = scope.launch(Dispatchers.IO) {
            val captured = mutableListOf<Short>()
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
            try {
                recorder.startRecording()
                val buf = ShortArray(minBuf / 2)
                while (isActive && isRecording) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        for (i in 0 until read) captured.add(buf[i])
                    }
                }
            } finally {
                try { recorder.stop() } catch (_: Exception) {}
                recorder.release()
                recordedSamples = captured.toShortArray()
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecordingPcm() else viewModel.showBanner("Microphone permission denied")
    }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Audio Studio",
                subtitle = "ElevenLabs Neural Voice, Recorder, SFX & Mixer",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ElevenLabs AI Voice Synthesis & Offline Device TTS
            item {
                val activeVoice = elevenLabsVoices.firstOrNull { it.name == selectedVoiceName }
                    ?: elevenLabsVoices.first()

                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ElevenLabs Voice-Over & TTS", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                text = if (isElevenLabsReady) "Secret key active via BuildConfig"
                                else "Set ELEVENLABS_API_KEY in AI Studio Secrets",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isElevenLabsReady) EmeraldAccent else AmberAccent
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshElevenLabsVoices(context) },
                            modifier = Modifier.size(48.dp).testTag("refresh_elevenlabs_voices")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh ElevenLabs voices", tint = CyanAccent)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Voice Preset", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(
                        options = elevenLabsVoices.map { it.name },
                        selected = activeVoice.name,
                        onSelect = { selectedVoiceName = it }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Synthesis Model", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(
                        options = listOf("eleven_multilingual_v2", "eleven_flash_v2_5", "eleven_turbo_v2_5"),
                        selected = selectedElevenModel,
                        onSelect = { selectedElevenModel = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ttsText,
                        onValueChange = { ttsText = it },
                        modifier = Modifier.fillMaxWidth().testTag("tts_script_input"),
                        label = { Text("Voice-over script (EN, BN, or multilingual)") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCrimson,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonGradientButton(
                            text = "Generate ElevenLabs Voice",
                            icon = Icons.Rounded.AutoAwesome,
                            testTag = "generate_elevenlabs_button",
                            onClick = {
                                viewModel.generateElevenLabsVoice(
                                    context = context,
                                    text = ttsText,
                                    voiceId = activeVoice.voiceId,
                                    modelId = selectedElevenModel
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                ttsEngine?.speak(ttsText, TextToSpeech.QUEUE_FLUSH, null, "cx_vo")
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Device TTS preview", tint = EmberOrange)
                        }
                    }

                    when (val state = elevenLabsAudioState) {
                        is UiState.Loading -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCrimson, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Synthesizing neural voice with ElevenLabs...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Error -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NeonCrimson.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        is UiState.Success -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Ready: ${state.data.name}", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { playLocalAudioFile(state.data) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            border = BorderStroke(1.dp, NeonCrimson)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = NeonCrimson)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play MP3", color = Color.White)
                                        }
                                        OutlinedButton(
                                            onClick = { ExportManager.shareExportedFile(context, state.data, "audio/mpeg") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            border = BorderStroke(1.dp, CyanAccent)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = CyanAccent)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share MP3", color = Color.White)
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.saveProject(
                                                    title = "Voice-Over (${activeVoice.name})",
                                                    studioType = StudioType.AUDIO,
                                                    category = "ElevenLabs TTS",
                                                    summary = "Voice: ${activeVoice.name} ($selectedElevenModel) | Script: ${ttsText.take(100)}",
                                                    localPreviewPath = state.data.absolutePath
                                                )
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Save, contentDescription = "Save audio project", tint = EmberOrange)
                                        }
                                    }
                                }
                            }
                        }
                        null -> {}
                    }
                }
            }

            // Audio Upload & Player
            item {
                GlassCard {
                    Text("Audio Player & Trimming", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uploadedUri == null) "Upload Audio" else "Change File", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                val mp = mediaPlayer
                                if (mp != null) {
                                    if (isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        val startMs = ((trimRange.start / 100f) * mp.duration).toInt()
                                        mp.seekTo(startMs)
                                        mp.start()
                                        isPlaying = true
                                    }
                                } else {
                                    viewModel.showBanner("Upload or generate an audio track first")
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, tint = NeonCrimson)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlaying) "Pause" else "Play Clip", color = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Volume (${(volume * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = volume,
                        onValueChange = {
                            volume = it
                            mediaPlayer?.setVolume(it, it)
                        },
                        colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                    )
                    Text("Trim Region (${trimRange.start.toInt()}% - ${trimRange.endInclusive.toInt()}%)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    RangeSlider(
                        value = trimRange,
                        onValueChange = { trimRange = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                    )
                }
            }

            // Real Voice Recording & WAV Export
            item {
                GlassCard {
                    Text("Voice Recorder & WAV Export", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonGradientButton(
                            text = if (isRecording) "Stop Recording" else "Record Voice",
                            icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            onClick = {
                                if (isRecording) {
                                    isRecording = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startRecordingPcm() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val samples = recordedSamples
                                if (samples != null && samples.isNotEmpty()) {
                                    ExportManager.exportWavBytes(context, samples, 16000, "voice_recording")
                                        .onSuccess { viewModel.showBanner("Exported WAV: ${it.name}") }
                                } else {
                                    viewModel.showBanner("Record a voice clip first")
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = EmeraldAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WAV", color = Color.White)
                        }
                    }
                    recordedSamples?.let { samples ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Captured ${samples.size / 16000f}s PCM audio ready for export.", style = MaterialTheme.typography.bodySmall, color = EmeraldAccent)
                    }
                }
            }

            // Sound Effect Synth Library
            item {
                GlassCard {
                    Text("Sound Effect Synthesizer Library", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    StudioChipSelector(listOf("Neon Pulse", "Sub Drop", "Studio Chime", "Cyber Sweep"), selectedSfx, { selectedSfx = it })
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val pcm = synthesizeSfx(selectedSfx)
                                    playPcmSamples(pcm)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EmberOrange)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview SFX", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                val pcm = synthesizeSfx(selectedSfx)
                                ExportManager.exportWavBytes(context, pcm, 16000, "sfx_${selectedSfx.lowercase()}")
                                    .onSuccess { viewModel.showBanner("Exported SFX WAV: ${it.name}") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Export SFX", color = CyanAccent)
                        }
                    }
                }
            }
        }
    }
}

private fun synthesizeSfx(name: String): ShortArray {
    val sampleRate = 16000
    val count = (sampleRate * 0.7).toInt()
    val out = ShortArray(count)
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val env = 1.0 - (i.toDouble() / count)
        val freq = when (name) {
            "Sub Drop" -> 140.0 - 95.0 * (i.toDouble() / count)
            "Studio Chime" -> 660.0
            "Cyber Sweep" -> 220.0 + 700.0 * (i.toDouble() / count)
            else -> 440.0
        }
        out[i] = (sin(2.0 * PI * freq * t) * env * 14000.0).toInt().toShort()
    }
    return out
}

private fun playPcmSamples(samples: ShortArray) {
    val minBuf = AudioTrack.getMinBufferSize(16000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(16000)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
    track.write(samples, 0, samples.size)
    track.play()
}
