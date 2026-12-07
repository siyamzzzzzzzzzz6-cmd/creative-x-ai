package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CreativeProject
import com.example.data.model.FeaturedTemplate
import com.example.data.model.PlatformConfig
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent

fun studioIcon(studio: StudioType): ImageVector = when (studio) {
    StudioType.AI_CREATIVE -> Icons.Rounded.AutoAwesome
    StudioType.FASHION -> Icons.Rounded.Checkroom
    StudioType.GRAPHIC -> Icons.Rounded.Palette
    StudioType.PHOTO -> Icons.Rounded.PhotoFilter
    StudioType.VIDEO -> Icons.Rounded.Videocam
    StudioType.THREE_D -> Icons.Rounded.ViewInAr
    StudioType.DIGITAL_ART -> Icons.Rounded.Brush
    StudioType.WEB_DESIGN -> Icons.Rounded.Language
    StudioType.CONTENT -> Icons.Rounded.EditNote
    StudioType.AUDIO -> Icons.Rounded.GraphicEq
    StudioType.FREELANCING -> Icons.Rounded.WorkOutline
    StudioType.AI_PROMPT -> Icons.Rounded.Psychology
}

fun studioAccent(studio: StudioType): Color = when (studio) {
    StudioType.AI_CREATIVE -> NeonCrimson
    StudioType.FASHION -> EmberOrange
    StudioType.GRAPHIC -> CyanAccent
    StudioType.PHOTO -> VioletAccent
    StudioType.VIDEO -> NeonCrimson
    StudioType.THREE_D -> EmeraldAccent
    StudioType.DIGITAL_ART -> EmberOrange
    StudioType.WEB_DESIGN -> CyanAccent
    StudioType.CONTENT -> AmberAccent
    StudioType.AUDIO -> EmeraldAccent
    StudioType.FREELANCING -> AmberAccent
    StudioType.AI_PROMPT -> VioletAccent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    userProfileState: UiState<UserProfile?>,
    projectsState: UiState<List<CreativeProject>>,
    announcementsState: UiState<List<Announcement>>,
    templatesState: UiState<List<FeaturedTemplate>>,
    platformConfigState: UiState<PlatformConfig?>,
    onOpenDrawer: () -> Unit,
    onOpenStudio: (StudioType) -> Unit,
    onOpenAcademy: () -> Unit,
    onOpenMyProjects: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenProviderSettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val profile = (userProfileState as? UiState.Success)?.data
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val remoteTemplates = (templatesState as? UiState.Success)?.data.orEmpty()
    val config = (platformConfigState as? UiState.Success)?.data

    val categories = listOf("All", "AI Tools", "Visual Design", "Media & 3D", "Business")
    val filteredStudios = remember(searchQuery, selectedCategory) {
        StudioType.entries.filter { studio ->
            val matchesQuery = searchQuery.isBlank() ||
                studio.title.contains(searchQuery, ignoreCase = true) ||
                studio.subtitle.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "AI Tools" -> studio in listOf(StudioType.AI_CREATIVE, StudioType.AI_PROMPT, StudioType.CONTENT)
                "Visual Design" -> studio in listOf(StudioType.FASHION, StudioType.GRAPHIC, StudioType.PHOTO, StudioType.DIGITAL_ART, StudioType.WEB_DESIGN)
                "Media & 3D" -> studio in listOf(StudioType.VIDEO, StudioType.THREE_D, StudioType.AUDIO)
                "Business" -> studio == StudioType.FREELANCING
                else -> true
            }
            matchesQuery && matchesCat
        }
    }

    val starterTemplates = remember(remoteTemplates) {
        if (remoteTemplates.isNotEmpty()) {
            remoteTemplates
        } else {
            listOf(
                FeaturedTemplate(
                    id = "local_1",
                    title = "Techwear Capsule Drop",
                    studioType = StudioType.FASHION.id,
                    category = "Oversized Hoodie",
                    promptTemplate = "Matte obsidian oversized hoodie with neon crimson seams",
                    badge = "Fashion"
                ),
                FeaturedTemplate(
                    id = "local_2",
                    title = "Cyber Brand Identity",
                    studioType = StudioType.GRAPHIC.id,
                    category = "Logo Design",
                    promptTemplate = "Geometric crimson emblem on dark carbon backdrop",
                    badge = "Brand"
                ),
                FeaturedTemplate(
                    id = "local_3",
                    title = "SaaS Hero Landing UI",
                    studioType = StudioType.WEB_DESIGN.id,
                    category = "Landing Page",
                    promptTemplate = "Dark glassmorphism AI studio landing wireframe",
                    badge = "Web UI"
                ),
                FeaturedTemplate(
                    id = "local_4",
                    title = "Bilingual Launch Copy",
                    studioType = StudioType.CONTENT.id,
                    category = "Social Post",
                    promptTemplate = "Product launch post in English and Bengali",
                    badge = "BN / EN"
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Welcome & Actions Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(48.dp).testTag("open_studios_drawer")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open studios menu", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Image(
                    painter = painterResource(id = R.drawable.app_icon_foreground),
                    contentDescription = "Creative X AI Logo",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CREATIVE X AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Welcome, ${profile?.displayName?.ifBlank { "Creator" } ?: "Creator"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showNotificationsSheet = true },
                    modifier = Modifier.size(48.dp).testTag("notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (announcements.isNotEmpty()) {
                                Badge(containerColor = NeonCrimson) {
                                    Text("${announcements.size}", color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = Color.White)
                    }
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.size(48.dp).testTag("header_profile_button")
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = "User profile", tint = EmberOrange)
                }
            }
        }

        // Optional admin banner
        if (config != null && config.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = NeonCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = config.announcementBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("dashboard_search_input"),
                placeholder = { Text("Search 12 creative studios, AI tools, templates...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCrimson) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedBorderColor = NeonCrimson,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }

        // Hero Studio Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Brush.linearGradient(listOf(NeonCrimson.copy(alpha = 0.7f), EmberOrange.copy(alpha = 0.4f)))),
                color = ObsidianCard
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(196.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_studio),
                        contentDescription = "Creative X AI Studio Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianVoid.copy(alpha = 0.94f),
                                        ObsidianVoid.copy(alpha = 0.65f),
                                        ObsidianVoid.copy(alpha = 0.28f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonCrimson.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "IMAGINE • CREATE • DESIGN • EARN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "All-in-One AI Creative Suite",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Generate artwork, design fashion & 3D, edit media & manage clients.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGradientButton(
                                text = "Launch AI Engine",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { onOpenStudio(StudioType.AI_CREATIVE) },
                                modifier = Modifier.weight(1f),
                                testTag = "hero_launch_ai_button"
                            )
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable(onClick = onOpenAcademy),
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianElevated.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = "Academy", tint = EmberOrange, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Academy", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Create Strip
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Quick Create", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickCreatePill("AI Image", Icons.Rounded.AutoAwesome, NeonCrimson) { onOpenStudio(StudioType.AI_CREATIVE) }
                    QuickCreatePill("Fashion Mockup", Icons.Rounded.Checkroom, EmberOrange) { onOpenStudio(StudioType.FASHION) }
                    QuickCreatePill("Logo / Poster", Icons.Rounded.Palette, CyanAccent) { onOpenStudio(StudioType.GRAPHIC) }
                    QuickCreatePill("Photo Retouch", Icons.Rounded.PhotoFilter, VioletAccent) { onOpenStudio(StudioType.PHOTO) }
                    QuickCreatePill("3D Concept", Icons.Rounded.ViewInAr, EmeraldAccent) { onOpenStudio(StudioType.THREE_D) }
                    QuickCreatePill("API Settings", Icons.Rounded.Tune, AmberAccent) { onOpenProviderSettings() }
                }
            }
        }

        // Creative Categories Filter
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("12 Creative Studios", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("${filteredStudios.size} active", style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            modifier = Modifier.clickable { selectedCategory = cat },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) NeonCrimson.copy(alpha = 0.22f) else ObsidianElevated,
                            border = BorderStroke(1.dp, if (active) NeonCrimson else ObsidianBorder)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2-column Studio Cards Grid inside LazyColumn
        items(filteredStudios.chunked(2)) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { studio ->
                    StudioGridCard(
                        studio = studio,
                        onClick = { onOpenStudio(studio) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Learning Academy Highlight Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                highlightBorder = true,
                onClick = onOpenAcademy
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(EmberOrange.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = EmberOrange)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Learning Academy", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "9 guided tracks: Fashion, Graphic, Photo, Video, 3D, Web UI, Prompts & Freelancing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Saved Templates Carousel
        item {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved & Featured Templates", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Tap to launch", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(starterTemplates) { tpl ->
                        GlassCard(
                            modifier = Modifier.width(220.dp),
                            onClick = { onOpenStudio(StudioType.fromId(tpl.studioType)) }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NeonCrimson.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = tpl.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCrimson,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tpl.category, style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(tpl.promptTemplate, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Recent Projects & My Designs
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Projects (${projects.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCrimson,
                        modifier = Modifier
                            .clickable(onClick = onOpenMyProjects)
                            .padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (projects.isEmpty()) {
                    GlassCard {
                        Text("No cloud projects saved yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Create an AI design, fashion mockup, graphic poster, or audio project in any studio and tap Save to sync it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        projects.take(4).forEach { proj ->
                            val st = StudioType.fromId(proj.studioType)
                            GlassCard(onClick = { onOpenStudio(st) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(studioAccent(st).copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(studioIcon(st), contentDescription = null, tint = studioAccent(st))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${st.shortTitle} • ${proj.category}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = ObsidianCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Studio Notifications", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                if (announcements.isEmpty()) {
                    Text(
                        "All 12 Creative X AI studios are online. Firebase AI Logic & Cloud Firestore sync are active.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    announcements.forEach { ann ->
                        GlassCard {
                            Text(ann.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ann.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickCreatePill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
private fun StudioGridCard(
    studio: StudioType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = studioAccent(studio)
    GlassCard(
        modifier = modifier.testTag("studio_card_${studio.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = studioIcon(studio),
                    contentDescription = studio.title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = ObsidianElevated
            ) {
                Text(
                    text = "OPEN",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = studio.title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = studio.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
