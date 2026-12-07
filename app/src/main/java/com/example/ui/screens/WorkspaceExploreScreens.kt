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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalDraftEntity
import com.example.data.model.Announcement
import com.example.data.model.CreativeProject
import com.example.data.model.FeaturedTemplate
import com.example.data.model.SavedPrompt
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.util.ExportManager

@Composable
fun ExploreScreen(
    templatesState: UiState<List<FeaturedTemplate>>,
    announcementsState: UiState<List<Announcement>>,
    onOpenStudio: (StudioType) -> Unit,
    onOpenAcademy: () -> Unit
) {
    val remoteTemplates = (templatesState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }

    val starterTemplates = remember(remoteTemplates) {
        remoteTemplates.ifEmpty {
            listOf(
                FeaturedTemplate("t1", "Cyber Techwear Hoodie", StudioType.FASHION.id, "Hoodie", "Oversized heavyweight matte black hoodie with red reflective piping", "Fashion"),
                FeaturedTemplate("t2", "Neon Brand Emblem", StudioType.GRAPHIC.id, "Logo", "Minimalist geometric crimson X monogram on dark slate", "Identity"),
                FeaturedTemplate("t3", "YouTube Creator Thumbnail", StudioType.GRAPHIC.id, "Thumbnail", "High contrast studio portrait, bold kinetic headline and rim glow", "YouTube"),
                FeaturedTemplate("t4", "Futuristic Sneaker Shell", StudioType.THREE_D.id, "3D Concept", "Sculpted carbon sole with translucent crimson heel pod", "3D Mesh"),
                FeaturedTemplate("t5", "SaaS AI Hero Wireframe", StudioType.WEB_DESIGN.id, "Landing UI", "Dark glassmorphic 3-column bento showcase with responsive CTA", "HTML/CSS"),
                FeaturedTemplate("t6", "Bilingual Product Launch", StudioType.CONTENT.id, "Copywriting", "Bilingual English & Bengali social launch thread + caption", "EN + BN")
            )
        }
    }

    val filteredTemplates = remember(starterTemplates, query, activeFilter) {
        starterTemplates.filter { tpl ->
            val matchesQ = query.isBlank() || tpl.title.contains(query, true) || tpl.promptTemplate.contains(query, true)
            val matchesF = activeFilter == "All" || tpl.badge.contains(activeFilter, true) || tpl.category.contains(activeFilter, true)
            matchesQ && matchesF
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Explore & Templates", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Curated templates, creative categories & workflow recipes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search templates & prompt recipes...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCrimson) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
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

        item {
            StudioChipSelector(
                options = listOf("All", "Fashion", "Identity", "YouTube", "3D", "HTML", "EN"),
                selected = activeFilter,
                onSelect = { activeFilter = it }
            )
        }

        if (announcements.isNotEmpty()) {
            item {
                Text("Platform Announcements", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            items(announcements.take(3)) { ann ->
                GlassCard(highlightBorder = true) {
                    Text(ann.title, style = MaterialTheme.typography.titleMedium, color = EmberOrange)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(ann.message, style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Featured Studio Templates", style = MaterialTheme.typography.titleLarge, color = Color.White)
                TextButton(onClick = onOpenAcademy) {
                    Text("Academy", color = EmberOrange)
                }
            }
        }

        items(filteredTemplates) { tpl ->
            val studio = StudioType.fromId(tpl.studioType)
            GlassCard(onClick = { onOpenStudio(studio) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NeonCrimson.copy(alpha = 0.16f)
                    ) {
                        Text(
                            tpl.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCrimson,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("${studio.title} • ${tpl.category}", style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                Spacer(modifier = Modifier.height(6.dp))
                Text(tpl.promptTemplate, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun CreateHubScreen(
    viewModel: CreativeStudioViewModel,
    onOpenStudio: (StudioType) -> Unit
) {
    var showDraftDialog by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftStudio by remember { mutableStateOf(StudioType.AI_CREATIVE) }
    var draftNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Create New Project", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Pick any of the 12 studios or save a quick offline draft", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item {
            NeonGradientButton(
                text = "Create Quick Offline Draft",
                icon = Icons.Rounded.Add,
                testTag = "create_offline_draft_button",
                onClick = { showDraftDialog = true }
            )
        }

        items(StudioType.entries) { studio ->
            val accent = studioAccent(studio)
            GlassCard(
                modifier = Modifier.testTag("create_hub_${studio.id}"),
                onClick = { onOpenStudio(studio) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(studioIcon(studio), contentDescription = studio.title, tint = accent)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(studio.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(studio.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianElevated
                    ) {
                        Text("START", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }

    if (showDraftDialog) {
        AlertDialog(
            onDismissRequest = { showDraftDialog = false },
            containerColor = ObsidianCard,
            title = { Text("New Offline Local Draft", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Draft Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StudioChipSelector(
                        options = StudioType.entries.map { it.shortTitle },
                        selected = draftStudio.shortTitle,
                        onSelect = { label ->
                            draftStudio = StudioType.entries.firstOrNull { it.shortTitle == label } ?: StudioType.AI_CREATIVE
                        }
                    )
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        label = { Text("Creative Brief / Notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveLocalDraft(
                        title = draftTitle.ifBlank { "${draftStudio.shortTitle} Offline Draft" },
                        studioType = draftStudio,
                        category = "Offline Draft",
                        content = draftNotes.ifBlank { "Created offline in Create Hub" }
                    )
                    draftTitle = ""
                    draftNotes = ""
                    showDraftDialog = false
                }) {
                    Text("Save Draft", color = NeonCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDraftDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun MyProjectsScreen(
    viewModel: CreativeStudioViewModel,
    projectsState: UiState<List<CreativeProject>>,
    promptsState: UiState<List<SavedPrompt>>,
    localDrafts: List<LocalDraftEntity>,
    onOpenStudio: (StudioType) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val prompts = (promptsState as? UiState.Success)?.data.orEmpty()

    val tabs = listOf("All Projects", "Favorites", "Prompts", "Offline Drafts", "Fashion", "Graphic", "Photo", "3D", "Audio")
    var selectedTab by remember { mutableStateOf("All Projects") }
    var searchQuery by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<CreativeProject?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filteredProjects = remember(projects, selectedTab, searchQuery) {
        projects.filter { p ->
            val matchesQuery = searchQuery.isBlank() ||
                p.title.contains(searchQuery, true) ||
                p.category.contains(searchQuery, true) ||
                p.summary.contains(searchQuery, true)
            val matchesTab = when (selectedTab) {
                "All Projects" -> true
                "Favorites" -> p.favorite
                "Fashion" -> p.studioType == StudioType.FASHION.id
                "Graphic" -> p.studioType == StudioType.GRAPHIC.id
                "Photo" -> p.studioType == StudioType.PHOTO.id
                "3D" -> p.studioType == StudioType.THREE_D.id
                "Audio" -> p.studioType == StudioType.AUDIO.id
                else -> false
            }
            matchesQuery && matchesTab
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("My Workspace", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "${projects.size} cloud projects • ${prompts.size} saved prompts • ${localDrafts.size} offline drafts",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter workspace items...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCrimson) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("workspace_search_input"),
                shape = RoundedCornerShape(14.dp),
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

        item {
            StudioChipSelector(
                options = tabs,
                selected = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        when (selectedTab) {
            "Prompts" -> {
                if (prompts.isEmpty()) {
                    item {
                        GlassCard {
                            Text("No saved prompts yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Refine prompts in AI Prompt Studio and save them to your cloud library.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                } else {
                    items(prompts.filter { searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.promptText.contains(searchQuery, true) }, key = { it.id }) { prompt ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prompt.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${prompt.category} • ${prompt.style}", style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                                }
                                IconButton(onClick = { viewModel.togglePromptFavorite(prompt) }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (prompt.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite prompt",
                                        tint = if (prompt.favorite) NeonCrimson else TextSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(prompt.promptText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(prompt.promptText))
                                        viewModel.showBanner("Prompt copied")
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = { onOpenStudio(StudioType.AI_CREATIVE) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, NeonCrimson)
                                ) {
                                    Text("Use in AI", color = Color.White)
                                }
                                IconButton(onClick = { viewModel.deletePrompt(prompt.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete prompt", tint = NeonCrimson)
                                }
                            }
                        }
                    }
                }
            }

            "Offline Drafts" -> {
                if (localDrafts.isEmpty()) {
                    item {
                        GlassCard {
                            Text("No local offline drafts", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Offline drafts saved in Room appear here and can be synced to Firestore anytime.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                } else {
                    items(localDrafts, key = { it.id }) { draft ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(draft.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${StudioType.fromId(draft.studioType).shortTitle} • ${if (draft.syncedToCloud) "Synced" else "Local Only"}", style = MaterialTheme.typography.bodySmall, color = if (draft.syncedToCloud) EmeraldAccent else EmberOrange)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(draft.content, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.syncLocalDraftToCloud(draft) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, CyanAccent)
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync to Cloud", color = Color.White)
                                }
                                IconButton(onClick = { viewModel.deleteLocalDraft(draft.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = NeonCrimson)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (filteredProjects.isEmpty()) {
                    item {
                        GlassCard {
                            Text("No projects match this view", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Open any studio from Home or Create to build and save a project.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                } else {
                    items(filteredProjects, key = { it.id }) { project ->
                        val studio = StudioType.fromId(project.studioType)
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(studioAccent(studio).copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(studioIcon(studio), contentDescription = studio.title, tint = studioAccent(studio))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(project.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${studio.shortTitle} • ${project.category}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                IconButton(onClick = { viewModel.toggleProjectFavorite(project) }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (project.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite project",
                                        tint = if (project.favorite) NeonCrimson else TextSecondary
                                    )
                                }
                            }
                            if (project.summary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(project.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenStudio(studio) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text("Open", color = Color.White)
                                }
                                IconButton(
                                    onClick = {
                                        renameTarget = project
                                        renameText = project.title
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { viewModel.duplicateProject(project) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = EmberOrange)
                                }
                                IconButton(
                                    onClick = {
                                        val exportContent = buildString {
                                            appendLine("Title: ${project.title}")
                                            appendLine("Studio: ${studio.title}")
                                            appendLine("Category: ${project.category}")
                                            appendLine("Prompt: ${project.promptUsed}")
                                            appendLine("Summary: ${project.summary}")
                                        }
                                        ExportManager.exportTextFile(context, exportContent, project.title, "txt")
                                            .onSuccess { file -> ExportManager.shareExportedFile(context, file, "text/plain") }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Export & Share", tint = CyanAccent)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteProject(project.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = NeonCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = renameTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = ObsidianCard,
            title = { Text("Rename Project", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Project Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        viewModel.renameProject(target.id, renameText.trim())
                    }
                    renameTarget = null
                }) {
                    Text("Save", color = NeonCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
