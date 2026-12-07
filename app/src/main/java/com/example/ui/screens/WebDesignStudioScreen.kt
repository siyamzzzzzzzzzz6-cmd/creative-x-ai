package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager

@Composable
fun WebDesignStudioScreen(
    viewModel: CreativeStudioViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()

    var uiType by remember { mutableStateOf("Landing Page") }
    var viewport by remember { mutableStateOf("Mobile 390px") }
    var brandHeadline by remember { mutableStateOf("Design Beyond Limits") }
    var ctaLabel by remember { mutableStateOf("Start Free Trial") }
    var showNavbar by remember { mutableStateOf(true) }
    var showFeatureGrid by remember { mutableStateOf(true) }
    var showPricing by remember { mutableStateOf(true) }
    var accentChoice by remember { mutableStateOf("Neon Crimson") }

    val accentColor = when (accentChoice) {
        "Cyan Cyber" -> CyanAccent
        "Ember Gold" -> EmberOrange
        else -> NeonCrimson
    }

    val htmlExport = remember(uiType, brandHeadline, ctaLabel, showNavbar, showFeatureGrid, showPricing, accentChoice) {
        buildHtmlExport(uiType, brandHeadline, ctaLabel, showNavbar, showFeatureGrid, showPricing, accentChoice)
    }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            StudioTopBar(
                title = "Web Design Studio",
                subtitle = "Wireframe Builder, Responsive Preview & HTML/CSS Export",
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
                    listOf("Landing Page", "Website UI", "Mobile App UI", "Dashboard Design", "Wireframe"),
                    uiType,
                    { uiType = it }
                )
            }

            // Live Responsive Wireframe Preview
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live UI Preview", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        StudioChipSelector(
                            listOf("Mobile 390px", "Desktop 1280px"),
                            viewport,
                            { viewport = it },
                            modifier = Modifier.width(210.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(if (viewport.startsWith("Mobile")) 0.72f else 1f),
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianVoid,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (showNavbar) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("CREATIVE X", style = MaterialTheme.typography.labelMedium, color = accentColor)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Work", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            Text("Pricing", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianCard,
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(brandHeadline, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("$uiType component layout", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(Brush.horizontalGradient(listOf(accentColor, EmberOrange)), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(ctaLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        }
                                    }
                                }
                                if (showFeatureGrid) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("AI Engine", "Cloud Sync").forEach { card ->
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                color = ObsidianElevated
                                            ) {
                                                Text(card, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(10.dp))
                                            }
                                        }
                                    }
                                }
                                if (showPricing) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = ObsidianElevated
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Creator Pro Tier", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            Text("$29/mo", style = MaterialTheme.typography.labelSmall, color = accentColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Component & Token Controls
            item {
                GlassCard {
                    Text("Component Library & Tokens", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = brandHeadline,
                        onValueChange = { brandHeadline = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Hero Headline") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCrimson, unfocusedBorderColor = ObsidianBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ctaLabel,
                        onValueChange = { ctaLabel = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("CTA Button Label") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCrimson, unfocusedBorderColor = ObsidianBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioChipSelector(listOf("Neon Crimson", "Cyan Cyber", "Ember Gold"), accentChoice, { accentChoice = it })
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow("Navigation Header", showNavbar) { showNavbar = it }
                    ToggleRow("Feature Cards Grid", showFeatureGrid) { showFeatureGrid = it }
                    ToggleRow("Pricing Section", showPricing) { showPricing = it }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveProject(
                                    title = "$uiType — $brandHeadline",
                                    studioType = StudioType.WEB_DESIGN,
                                    category = uiType,
                                    summary = "Viewport: $viewport | Accent: $accentChoice"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NeonCrimson)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save UI", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = {
                                ExportManager.exportTextFile(context, htmlExport, "web_${uiType.lowercase()}", "html")
                                    .onSuccess { viewModel.showBanner("Exported HTML/CSS: ${it.name}") }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export HTML", color = Color.White)
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = EmberOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI UI Architecture & Tailwind/HTML Spec", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Generate AI UI Spec & Copy",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            viewModel.generateStreamingText(
                                "Design a responsive $uiType UI specification for '$brandHeadline' with CTA '$ctaLabel' using dark obsidian #08090D and $accentChoice accents. Provide layout hierarchy, typography scale, and semantic HTML/CSS structure."
                            )
                        }
                    )
                    when (val st = aiTextState) {
                        is UiState.Loading -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            CircularProgressIndicator(color = NeonCrimson)
                        }
                        is UiState.Success -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(st.data, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        is UiState.Error -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(st.message, style = MaterialTheme.typography.bodySmall, color = NeonCrimson)
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = NeonCrimson))
    }
}

private fun buildHtmlExport(
    uiType: String,
    headline: String,
    cta: String,
    nav: Boolean,
    features: Boolean,
    pricing: Boolean,
    accentChoice: String
): String {
    val accentHex = when (accentChoice) {
        "Cyan Cyber" -> "#22D3EE"
        "Ember Gold" -> "#FF6B35"
        else -> "#FF303B"
    }
    return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$headline - $uiType</title>
  <style>
    body { margin:0; font-family: system-ui, sans-serif; background:#08090D; color:#FFFFFF; }
    .wrap { max-width:960px; margin:0 auto; padding:24px; }
    .card { background:#14161D; border:1px solid #282C3A; border-radius:16px; padding:24px; margin-bottom:16px; }
    .btn { display:inline-block; background:$accentHex; color:#fff; padding:12px 20px; border-radius:10px; text-decoration:none; font-weight:600; }
  </style>
</head>
<body>
  <div class="wrap">
    ${if (nav) "<header style='display:flex;justify-content:space-between;margin-bottom:20px'><strong style='color:$accentHex'>CREATIVE X AI</strong><span>Work • Pricing</span></header>" else ""}
    <section class="card">
      <h1>$headline</h1>
      <p>$uiType exported from Creative X AI Web Design Studio.</p>
      <a class="btn" href="#">$cta</a>
    </section>
    ${if (features) "<section class='card'><h2>Core Capabilities</h2><p>AI Creative Engine • Real-time Sync</p></section>" else ""}
    ${if (pricing) "<section class='card'><h2>Creator Pro</h2><p>$29 / month</p></section>" else ""}
  </div>
</body>
</html>
""".trimIndent()
}
