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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LearningProgress
import com.example.data.model.UiState
import com.example.ui.CreativeStudioViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

private data class AcademyModule(
    val id: String,
    val title: String,
    val category: String,
    val duration: String,
    val lessons: List<String>,
    val practiceTask: String
)

private val ACADEMY_MODULES = listOf(
    AcademyModule(
        id = "fashion_basics",
        title = "Fashion Design Basics",
        category = "Design",
        duration = "25 min",
        lessons = listOf(
            "Silhouettes, seam lines & garment proportions (oversized vs tailored)",
            "Fabric GSM weights: French Terry, Ripstop, Cotton Jersey & Denim",
            "Placement guidelines for chest prints, sleeve tags & back graphics",
            "Tech-pack handoff checklist for manufacturers"
        ),
        practiceTask = "Build a 3-view hoodie mockup in Fashion Studio with custom fabric weight and chest logo."
    ),
    AcademyModule(
        id = "graphic_design",
        title = "Graphic Design & Identity",
        category = "Design",
        duration = "20 min",
        lessons = listOf(
            "Visual hierarchy: headline scale, contrast & negative space",
            "Vector vs raster exports for print posters vs social thumbnails",
            "Color pairing in dark futuristic interfaces (#08090D + high-energy accents)",
            "Typography pairing: display sans with readable body fonts"
        ),
        practiceTask = "Design a 16:9 YouTube thumbnail or square brand emblem and export as PNG."
    ),
    AcademyModule(
        id = "photo_editing",
        title = "Photo Editing & Retouching",
        category = "Media",
        duration = "18 min",
        lessons = listOf(
            "Exposure, contrast & saturation balance without clipping highlights",
            "Color temperature warmth vs cool editorial grading",
            "Non-destructive cropping ratios (1:1, 4:5, 16:9)",
            "Identity-preserving AI retouching & background swaps"
        ),
        practiceTask = "Apply a custom color grade filter in Photo Studio and compare before/after."
    ),
    AcademyModule(
        id = "video_editing",
        title = "Video Editing & Storyboards",
        category = "Media",
        duration = "22 min",
        lessons = listOf(
            "Hook-first pacing for the first 3 seconds of short-form video",
            "Audio loudness balance & background music ducking",
            "Timing readable SRT subtitles with safe screen margins",
            "AI script outlining and shot-by-shot storyboarding"
        ),
        practiceTask = "Create a trimmed clip plan and export a timed .srt subtitle track in Video Studio."
    ),
    AcademyModule(
        id = "three_d_design",
        title = "3D Design & Materials",
        category = "3D & Web",
        duration = "24 min",
        lessons = listOf(
            "Low-poly vs smooth-shaded wireframe topology basics",
            "PBR surface feel: matte rubber, brushed alloy, metallic sheen",
            "3-point studio lighting & silhouette inspection via orbit rotation",
            "Exporting clean .OBJ geometry with vertex & face definitions"
        ),
        practiceTask = "Inspect the Sneaker/Bottle 3D mesh, switch materials, and export an .OBJ file."
    ),
    AcademyModule(
        id = "web_design",
        title = "Web & Mobile UI Design",
        category = "3D & Web",
        duration = "22 min",
        lessons = listOf(
            "8dp spacing grids, responsive breakpoints & card elevation",
            "Component libraries: nav bars, hero sections & pricing matrices",
            "Accessible contrast ratios and 48dp minimum interactive targets",
            "Clean semantic HTML5 + CSS3 export structure"
        ),
        practiceTask = "Assemble a landing page wireframe in Web Design Studio and export HTML/CSS."
    ),
    AcademyModule(
        id = "ai_prompt_eng",
        title = "AI Prompt Engineering",
        category = "AI & Growth",
        duration = "15 min",
        lessons = listOf(
            "5-part formula: Subject + Style + Lighting + Composition + Material",
            "Using reference images for consistent brand style transfers",
            "Negative constraints & aspect ratio selection for target platforms",
            "Bilingual English/Bengali campaign prompting"
        ),
        practiceTask = "Refine a raw idea using AI Prompt Studio and save it to your Prompt Library."
    ),
    AcademyModule(
        id = "freelancing_basics",
        title = "Freelancing Basics & Pricing",
        category = "AI & Growth",
        duration = "20 min",
        lessons = listOf(
            "Hourly vs value-based project quoting with licensing multipliers",
            "Writing clear client proposals that prevent scope creep",
            "Milestone scheduling and revision round boundaries",
            "Sending clean itemized PDF invoices"
        ),
        practiceTask = "Use the Pricing Calculator and generate a sample proposal in Freelancing Studio."
    ),
    AcademyModule(
        id = "portfolio_building",
        title = "Portfolio Building",
        category = "AI & Growth",
        duration = "18 min",
        lessons = listOf(
            "Curating 4–6 cohesive projects over 30 random uploads",
            "Writing short case-study captions: Goal, Process, Outcome",
            "Organizing cloud workspace tags & client-ready export packs",
            "Presenting mockups in realistic context"
        ),
        practiceTask = "Favorite your top 3 projects in My Workspace and export a portfolio summary."
    )
)

@Composable
fun LearningAcademyScreen(
    viewModel: CreativeStudioViewModel,
    learningProgressState: UiState<List<LearningProgress>>,
    onBack: () -> Unit
) {
    val progressList = (learningProgressState as? UiState.Success)?.data.orEmpty()
    val progressMap = remember(progressList) { progressList.associateBy { it.id } }

    var selectedCategory by remember { mutableStateOf("All") }
    var expandedModuleId by remember { mutableStateOf<String?>(ACADEMY_MODULES.first().id) }
    val localChecks = remember { mutableStateMapOf<String, Boolean>() }

    val filteredModules = remember(selectedCategory) {
        if (selectedCategory == "All") ACADEMY_MODULES
        else ACADEMY_MODULES.filter { it.category == selectedCategory }
    }

    val completedModulesCount = ACADEMY_MODULES.count { mod ->
        val p = progressMap[mod.id]
        p != null && (p.practiceSubmitted || p.completedLessons >= mod.lessons.size)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        StudioTopBar(
            title = "Learning Academy",
            subtitle = "9 guided interactive creator tracks (Offline ready)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(NeonCrimson.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = NeonCrimson)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Creator Mastery Progress", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "$completedModulesCount of ${ACADEMY_MODULES.size} tracks completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmberOrange
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { completedModulesCount.toFloat() / ACADEMY_MODULES.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = NeonCrimson,
                        trackColor = ObsidianElevated
                    )
                }
            }

            item {
                StudioChipSelector(
                    options = listOf("All", "Design", "Media", "3D & Web", "AI & Growth"),
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
            }

            items(filteredModules, key = { it.id }) { mod ->
                val saved = progressMap[mod.id]
                val isExpanded = expandedModuleId == mod.id
                val checkedCount = mod.lessons.indices.count { idx ->
                    localChecks["${mod.id}_$idx"] ?: ((saved?.completedLessons ?: 0L) > idx)
                }
                val isCompleted = saved?.practiceSubmitted == true || checkedCount == mod.lessons.size

                GlassCard(
                    highlightBorder = isCompleted,
                    onClick = { expandedModuleId = if (isExpanded) null else mod.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isCompleted) EmeraldAccent.copy(alpha = 0.18f) else ObsidianElevated
                                ) {
                                    Text(
                                        text = if (isCompleted) "COMPLETED" else mod.category.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCompleted) EmeraldAccent else EmberOrange,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(mod.duration, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(mod.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                "$checkedCount/${mod.lessons.size} lessons checked",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle module details",
                            tint = Color.White
                        )
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        mod.lessons.forEachIndexed { idx, lesson ->
                            val key = "${mod.id}_$idx"
                            val checked = localChecks[key] ?: ((saved?.completedLessons ?: 0L) > idx)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { newVal ->
                                        localChecks[key] = newVal
                                        val updatedCount = mod.lessons.indices.count { i ->
                                            if (i == idx) newVal else (localChecks["${mod.id}_$i"] ?: ((saved?.completedLessons ?: 0L) > i))
                                        }.toLong()
                                        viewModel.saveLearningProgress(
                                            moduleId = mod.id,
                                            moduleTitle = mod.title,
                                            category = mod.category,
                                            completedLessons = updatedCount,
                                            totalLessons = mod.lessons.size.toLong(),
                                            practiceSubmitted = saved?.practiceSubmitted == true
                                        )
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = NeonCrimson,
                                        uncheckedColor = TextSecondary
                                    )
                                )
                                Text(
                                    text = lesson,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (checked) Color.White else TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Practice Task: ${mod.practiceTask}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonGradientButton(
                            text = if (saved?.practiceSubmitted == true) "Practice Completed" else "Complete Track & Sync",
                            icon = Icons.Rounded.CheckCircle,
                            enabled = saved?.practiceSubmitted != true,
                            modifier = Modifier.heightIn(min = 48.dp),
                            testTag = "complete_module_${mod.id}",
                            onClick = {
                                mod.lessons.indices.forEach { i -> localChecks["${mod.id}_$i"] = true }
                                viewModel.saveLearningProgress(
                                    moduleId = mod.id,
                                    moduleTitle = mod.title,
                                    category = mod.category,
                                    completedLessons = mod.lessons.size.toLong(),
                                    totalLessons = mod.lessons.size.toLong(),
                                    practiceSubmitted = true
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
