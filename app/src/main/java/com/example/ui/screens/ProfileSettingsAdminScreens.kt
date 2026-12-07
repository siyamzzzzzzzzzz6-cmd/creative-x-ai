package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.local.ProviderSlotConfig
import com.example.data.model.Announcement
import com.example.data.model.FeaturedTemplate
import com.example.data.model.PlatformConfig
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.security.SecureKeyVault
import com.example.ui.CreativeStudioViewModel
import com.example.ui.auth.performSignOut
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

@Composable
fun ProfileScreen(
    viewModel: CreativeStudioViewModel,
    userProfileState: UiState<UserProfile?>,
    isAdmin: Boolean,
    onOpenProviderSettings: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenAcademy: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val profile = (userProfileState as? UiState.Success)?.data

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var specialty by remember(profile?.specialty) { mutableStateOf(profile?.specialty ?: "Multi-Disciplinary Creator") }
    var hourlyRate by remember(profile?.hourlyRate) { mutableStateOf((profile?.hourlyRate ?: 45.0).toInt().toString()) }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var skillsCsv by remember(profile?.skills) { mutableStateOf(profile?.skills?.joinToString(", ").orEmpty()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(NeonCrimson.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(30.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.displayName?.ifBlank { "Creator" } ?: "Creator", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isAdmin) EmeraldAccent.copy(alpha = 0.18f) else ObsidianElevated
                        ) {
                            Text(
                                text = if (isAdmin) "VERIFIED ADMIN" else "CREATOR ACCOUNT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdmin) EmeraldAccent else EmberOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Creator & Freelancer Profile", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(10.dp))
                ProfileInput(displayName, { displayName = it }, "Display Name")
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInput(specialty, { specialty = it }, "Creative Specialty")
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInput(hourlyRate, { hourlyRate = it }, "Hourly Rate (USD)", keyboardType = KeyboardType.Number)
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInput(skillsCsv, { skillsCsv = it }, "Skills (comma separated)")
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInput(bio, { bio = it }, "Short Bio & Portfolio Focus", singleLine = false)
                Spacer(modifier = Modifier.height(12.dp))
                NeonGradientButton(
                    text = "Save Creator Profile",
                    icon = Icons.Rounded.Save,
                    testTag = "save_profile_button",
                    onClick = {
                        val parsedSkills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(12)
                        viewModel.updateProfile(
                            displayName = displayName.trim().ifBlank { "Creator" },
                            specialty = specialty.trim(),
                            hourlyRate = hourlyRate.toDoubleOrNull() ?: 45.0,
                            bio = bio.trim(),
                            skills = parsedSkills
                        )
                    }
                )
            }
        }

        item {
            GlassCard(onClick = onOpenProviderSettings) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Provider Settings", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Configure Gemini models, endpoints & encrypted optional keys", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        item {
            GlassCard(onClick = onOpenAcademy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = EmberOrange)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Learning Academy", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("9 beginner-to-pro interactive studio tracks", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        item {
            GlassCard(
                highlightBorder = isAdmin,
                onClick = {
                    if (isAdmin) {
                        onOpenAdminDashboard()
                    } else {
                        viewModel.showBanner("Admin Dashboard requires verified platform administrator authorization.")
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (isAdmin) EmeraldAccent else TextSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Dashboard", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = if (isAdmin) "Authorized: Manage users, templates, announcements & platform config"
                            else "Restricted to verified server-authorized administrators",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAdmin) EmeraldAccent else TextSecondary
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onSignedOut
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                border = BorderStroke(1.dp, NeonCrimson),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NeonCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AiProviderSettingsScreen(
    viewModel: CreativeStudioViewModel,
    providerSlots: List<ProviderSlotConfig>,
    testResults: Map<String, String>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var expandedCapability by remember { mutableStateOf<String?>(providerSlots.firstOrNull()?.capability) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        StudioTopBar(
            title = "AI Provider Settings",
            subtitle = "Built-in Firebase AI Logic & encrypted custom endpoints",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = EmeraldAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Zero-Key Firebase AI Logic Active", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Text AI, Image Generation, Vision Retouch & Prompt Optimization work natively via Firebase AI Logic + App Check. Optional third-party keys entered below are encrypted locally with AndroidKeyStore AES-256-GCM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            items(providerSlots, key = { it.capability }) { slot ->
                val isExpanded = expandedCapability == slot.capability
                var providerName by remember(slot.capability, slot.providerName) { mutableStateOf(slot.providerName) }
                var modelId by remember(slot.capability, slot.modelId) { mutableStateOf(slot.modelId) }
                var customEndpoint by remember(slot.capability, slot.customEndpoint) { mutableStateOf(slot.customEndpoint) }
                var apiKeyInput by remember(slot.capability) { mutableStateOf("") }
                var maskedKey by remember(slot.capability) { mutableStateOf(SecureKeyVault.maskedPreview(context, slot.capability)) }
                val testResult = testResults[slot.capability]

                GlassCard(onClick = { expandedCapability = if (isExpanded) null else slot.capability }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.capability, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${slot.providerName} • ${slot.modelId}", style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianElevated
                        ) {
                            Text(
                                text = if (isExpanded) "CLOSE" else "EDIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ProfileInput(providerName, { providerName = it }, "Provider Name")
                        Spacer(modifier = Modifier.height(8.dp))
                        ProfileInput(modelId, { modelId = it }, "Model ID")
                        Spacer(modifier = Modifier.height(8.dp))
                        ProfileInput(customEndpoint, { customEndpoint = it }, "Optional HTTPS Endpoint (leave blank for built-in Gemini)")
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Optional API Key (Stored: $maskedKey)", color = TextSecondary) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ObsidianElevated,
                                unfocusedContainerColor = ObsidianElevated,
                                focusedBorderColor = NeonCrimson,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonGradientButton(
                                text = "Save",
                                icon = Icons.Rounded.Save,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.saveProviderConfig(
                                        context = context,
                                        capability = slot.capability,
                                        providerName = providerName.trim(),
                                        modelId = modelId.trim(),
                                        customEndpoint = customEndpoint.trim(),
                                        rawApiKey = apiKeyInput.trim()
                                    )
                                    if (apiKeyInput.isNotBlank()) {
                                        maskedKey = SecureKeyVault.maskedPreview(context, slot.capability)
                                        apiKeyInput = ""
                                    }
                                }
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.testProviderConnection(context, slot.capability, customEndpoint.trim())
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, CyanAccent)
                            ) {
                                Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test", color = Color.White)
                            }
                            if (SecureKeyVault.hasEncryptedKey(context, slot.capability)) {
                                IconButton(
                                    onClick = {
                                        SecureKeyVault.saveEncryptedKey(context, slot.capability, "")
                                        maskedKey = "Not configured"
                                        viewModel.showBanner("Cleared encrypted key for ${slot.capability}")
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear API key", tint = NeonCrimson)
                                }
                            }
                        }
                        if (!testResult.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Status: $testResult",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (testResult.startsWith("Connected")) EmeraldAccent else AmberAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    viewModel: CreativeStudioViewModel,
    isAdmin: Boolean,
    adminUsers: List<UserProfile>,
    announcementsState: UiState<List<Announcement>>,
    templatesState: UiState<List<FeaturedTemplate>>,
    platformConfigState: UiState<PlatformConfig?>,
    onBack: () -> Unit
) {
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val templates = (templatesState as? UiState.Success)?.data.orEmpty()
    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()

    var maintenanceMode by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var defaultTextModel by remember(config.defaultTextModel) { mutableStateOf(config.defaultTextModel) }
    var defaultImageModel by remember(config.defaultImageModel) { mutableStateOf(config.defaultImageModel) }
    var bannerText by remember(config.announcementBanner) { mutableStateOf(config.announcementBanner) }

    var annTitle by remember { mutableStateOf("") }
    var annMessage by remember { mutableStateOf("") }
    var annCategory by remember { mutableStateOf("Studio Update") }

    var tplTitle by remember { mutableStateOf("") }
    var tplStudio by remember { mutableStateOf(StudioType.GRAPHIC) }
    var tplCategory by remember { mutableStateOf("Poster") }
    var tplPrompt by remember { mutableStateOf("") }
    var tplBadge by remember { mutableStateOf("Featured") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        StudioTopBar(
            title = "Admin Dashboard",
            subtitle = "Protected platform operations & live Firestore control",
            onBack = onBack
        )

        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonCrimson)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Access Restricted", style = MaterialTheme.typography.titleLarge, color = NeonCrimson)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Only server-verified Creative X AI administrators can access platform configuration, user management, and global publishing controls.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminStatCard("Users", "${adminUsers.size}", CyanAccent, Modifier.weight(1f))
                    AdminStatCard("Notices", "${announcements.size}", EmberOrange, Modifier.weight(1f))
                    AdminStatCard("Templates", "${templates.size}", EmeraldAccent, Modifier.weight(1f))
                }
            }

            item {
                GlassCard(highlightBorder = true) {
                    Text("Global Platform Config", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Maintenance Mode", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Switch(
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonCrimson)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(defaultTextModel, { defaultTextModel = it }, "Default Text Model")
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(defaultImageModel, { defaultImageModel = it }, "Default Image Model")
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(bannerText, { bannerText = it }, "Dashboard Announcement Banner")
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Save Platform Config",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = {
                            viewModel.updatePlatformConfig(maintenanceMode, defaultTextModel, defaultImageModel, bannerText)
                        }
                    )
                }
            }

            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = EmberOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish Announcement", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(annTitle, { annTitle = it }, "Announcement Title")
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(annCategory, { annCategory = it }, "Category")
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(annMessage, { annMessage = it }, "Message", singleLine = false)
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Publish Announcement",
                        onClick = {
                            if (annTitle.isNotBlank() && annMessage.isNotBlank()) {
                                viewModel.publishAnnouncement(annTitle.trim(), annMessage.trim(), annCategory.trim())
                                annTitle = ""
                                annMessage = ""
                            }
                        }
                    )
                }
            }

            item {
                GlassCard {
                    Text("Publish Featured Template", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(tplTitle, { tplTitle = it }, "Template Title")
                    Spacer(modifier = Modifier.height(8.dp))
                    StudioChipSelector(
                        options = StudioType.entries.map { it.shortTitle },
                        selected = tplStudio.shortTitle,
                        onSelect = { s ->
                            tplStudio = StudioType.entries.firstOrNull { it.shortTitle == s } ?: StudioType.GRAPHIC
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileInput(tplCategory, { tplCategory = it }, "Category", modifier = Modifier.weight(1f))
                        ProfileInput(tplBadge, { tplBadge = it }, "Badge", modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileInput(tplPrompt, { tplPrompt = it }, "Prompt Template", singleLine = false)
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Publish Template",
                        onClick = {
                            if (tplTitle.isNotBlank() && tplPrompt.isNotBlank()) {
                                viewModel.publishFeaturedTemplate(
                                    title = tplTitle.trim(),
                                    studioType = tplStudio.id,
                                    category = tplCategory.trim(),
                                    promptTemplate = tplPrompt.trim(),
                                    badge = tplBadge.trim()
                                )
                                tplTitle = ""
                                tplPrompt = ""
                            }
                        }
                    )
                }
            }

            item {
                Text("Registered Users (${adminUsers.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }

            items(adminUsers, key = { it.id }) { user ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName.ifBlank { "Creator" }, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(user.specialty, style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (user.role == "admin") EmeraldAccent.copy(alpha = 0.16f) else ObsidianElevated
                        ) {
                            Text(
                                user.role.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (user.role == "admin") EmeraldAccent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun ProfileInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TextSecondary) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianElevated,
            unfocusedContainerColor = ObsidianElevated,
            focusedBorderColor = NeonCrimson,
            unfocusedBorderColor = ObsidianBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}
