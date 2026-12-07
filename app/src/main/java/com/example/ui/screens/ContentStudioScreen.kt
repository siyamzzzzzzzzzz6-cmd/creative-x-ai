package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

@Composable
fun ContentStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()

    val formats = listOf(
        "Caption Generator", "Social Media Post", "Advertisement Copy",
        "Product Description", "Blog Ideas", "Video Script",
        "Hashtag Suggestions", "Brand Description", "Content Calendar"
    )
    var selectedFormat by remember { mutableStateOf("Caption Generator") }
    var language by remember { mutableStateOf("English") }
    var tone by remember { mutableStateOf("Bold & Futuristic") }
    var topic by remember { mutableStateOf("") }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Content Studio",
                subtitle = "English & বাংলা Copy, Scripts, Hashtags & Calendars",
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
                    Text("Content Format", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(formats, selectedFormat, { selectedFormat = it })

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Output Language", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(listOf("English", "Bengali (বাংলা)", "Bilingual (EN + বাংলা)"), language, { language = it })

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Tone", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioChipSelector(listOf("Bold & Futuristic", "Luxury Editorial", "Friendly & Warm", "High-Converting Ad"), tone, { tone = it })

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Product, Brand, or Campaign Topic") },
                        placeholder = { Text("e.g., Launching our limited-edition winter streetwear hoodie line") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCrimson,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    NeonGradientButton(
                        text = "Generate $selectedFormat",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            val prompt = buildString {
                                append("You are a senior creative copywriter. Create a $selectedFormat in $language language. ")
                                append("Tone: $tone. ")
                                append("Topic/Product: ${topic.ifBlank { "Creative X AI digital design studio" }}. ")
                                if (language.contains("Bengali")) {
                                    append("Write natural, modern, idiomatic Bengali script (বাংলা) suitable for creative brands. ")
                                }
                                append("Format cleanly for immediate publishing.")
                            }
                            viewModel.generateStreamingText(prompt)
                        }
                    )
                }
            }

            when (val st = aiTextState) {
                is UiState.Loading -> {
                    item {
                        GlassCard {
                            CircularProgressIndicator(color = NeonCrimson)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GlassCard {
                            Text(st.message, color = NeonCrimson, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is UiState.Success -> {
                    item {
                        GlassCard(highlightBorder = true) {
                            Text("Generated $selectedFormat ($language)", style = MaterialTheme.typography.titleMedium, color = EmberOrange)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(st.data, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(st.data))
                                        viewModel.showBanner("Copied content to clipboard")
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveProject(
                                            title = "$selectedFormat ($language)",
                                            studioType = StudioType.CONTENT,
                                            category = selectedFormat,
                                            summary = st.data.take(1800),
                                            promptUsed = topic
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save", color = Color.White)
                                }
                            }
                        }
                    }
                }
                null -> Unit
            }
        }
    }
}
