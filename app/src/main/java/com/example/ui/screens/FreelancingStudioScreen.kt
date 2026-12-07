package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FreelanceGig
import com.example.data.model.GigStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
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
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FreelancingStudioScreen(
    viewModel: CreativeStudioViewModel,
    userProfileState: UiState<UserProfile?>,
    gigsState: UiState<List<FreelanceGig>>,
    aiTextState: UiState<String>?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profile = (userProfileState as? UiState.Success)?.data
    val gigs = (gigsState as? UiState.Success)?.data.orEmpty()

    val tabs = listOf("Projects & Gigs", "AI Proposals", "Invoice Draft", "Pricing & Guide")
    var selectedTab by remember { mutableStateOf(tabs.first()) }

    // Create Gig state
    var gigTitle by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf("Brand Identity") }
    var deadlineLabel by remember { mutableStateOf("7 Days") }
    var budgetInput by remember { mutableStateOf("250") }
    var notes by remember { mutableStateOf("") }

    // Proposal AI state
    var proposalService by remember { mutableStateOf("Logo & Visual Brand Kit") }
    var proposalBrief by remember { mutableStateOf("") }
    var proposalTone by remember { mutableStateOf("Executive") }

    // Invoice Draft state
    var invoiceNumber by remember { mutableStateOf("INV-1042") }
    var invoiceClient by remember { mutableStateOf("") }
    var invoiceScope by remember { mutableStateOf("Custom Creative Design Package") }
    var invoiceSubtotal by remember { mutableStateOf("350") }
    var invoiceTaxPct by remember { mutableStateOf("0") }
    var invoiceDue by remember { mutableStateOf("Net 14 Days") }

    // Pricing Calculator state
    var baseRate by remember(profile?.hourlyRate) {
        mutableFloatStateOf((profile?.hourlyRate?.toFloat() ?: 45f).coerceIn(15f, 250f))
    }
    var estimatedHours by remember { mutableFloatStateOf(12f) }
    var complexityLabel by remember { mutableStateOf("Commercial (1.35x)") }
    var revisionRounds by remember { mutableIntStateOf(2) }

    val complexityMultiplier = when {
        complexityLabel.contains("1.35") -> 1.35
        complexityLabel.contains("1.75") -> 1.75
        else -> 1.0
    }
    val revisionFee = (revisionRounds * 25.0)
    val calculatedQuote = ((baseRate * estimatedHours) * complexityMultiplier + revisionFee).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        StudioTopBar(
            title = "Freelancing Studio",
            subtitle = "Projects, AI proposals, invoices & pricing",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StudioChipSelector(
                    options = tabs,
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            // Freelancer Profile Summary Banner
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { "Creator" } ?: "Creator",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = profile?.specialty?.ifBlank { "Multi-Disciplinary Creator" }
                                    ?: "Multi-Disciplinary Creator",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmberOrange
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$${(profile?.hourlyRate ?: 45.0).roundToInt()}/hr",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (!profile?.skills.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Skills: ${profile.skills.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            when (selectedTab) {
                "Projects & Gigs" -> {
                    item {
                        val totalPipeline = gigs.sumOf { it.budgetUsd }
                        val completedCount = gigs.count { it.status == GigStatus.COMPLETED.name }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiBox(
                                label = "Projects",
                                value = "${gigs.size}",
                                accent = NeonCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            KpiBox(
                                label = "Completed",
                                value = "$completedCount",
                                accent = EmeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiBox(
                                label = "Pipeline",
                                value = "$${totalPipeline.roundToInt()}",
                                accent = EmberOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        GlassCard {
                            Text("New Client Project / Gig", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(10.dp))
                            StudioInput(
                                value = gigTitle,
                                onValueChange = { gigTitle = it },
                                label = "Project Title (e.g. Streetwear Drop Branding)",
                                testTag = "gig_title_input"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = clientName,
                                onValueChange = { clientName = it },
                                label = "Client / Studio Name"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioChipSelector(
                                options = listOf("Brand Identity", "Fashion Tech-Pack", "Social Media Kit", "Web UI", "Video Edit", "3D Concept"),
                                selected = serviceType,
                                onSelect = { serviceType = it }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioInput(
                                    value = budgetInput,
                                    onValueChange = { budgetInput = it },
                                    label = "Budget (USD)",
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioInput(
                                    value = deadlineLabel,
                                    onValueChange = { deadlineLabel = it },
                                    label = "Deadline",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = notes,
                                onValueChange = { notes = it },
                                label = "Deliverables & Scope Notes",
                                singleLine = false
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NeonGradientButton(
                                text = "Add Project to Pipeline",
                                icon = Icons.Rounded.Add,
                                testTag = "add_gig_button",
                                onClick = {
                                    if (gigTitle.isBlank()) {
                                        viewModel.showBanner("Enter a project title first.")
                                    } else {
                                        viewModel.createFreelanceGig(
                                            title = gigTitle.trim(),
                                            clientName = clientName.trim().ifBlank { "Direct Client" },
                                            serviceType = serviceType,
                                            deadlineLabel = deadlineLabel.trim().ifBlank { "Flexible" },
                                            budgetUsd = budgetInput.toDoubleOrNull() ?: 0.0,
                                            notes = notes.trim()
                                        )
                                        gigTitle = ""
                                        clientName = ""
                                        notes = ""
                                    }
                                }
                            )
                        }
                    }

                    if (gigs.isEmpty()) {
                        item {
                            GlassCard {
                                Text("No client projects tracked yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Add your active freelance leads, deadlines, and budgets above. All records sync privately to your Firestore workspace.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(gigs, key = { it.id }) { gig ->
                            FreelanceGigCard(
                                gig = gig,
                                onAdvanceStatus = { next -> viewModel.updateGigStatus(gig.id, next) },
                                onDelete = { viewModel.deleteGig(gig.id) },
                                onCreateInvoice = {
                                    invoiceClient = gig.clientName
                                    invoiceScope = "${gig.title} (${gig.serviceType})"
                                    invoiceSubtotal = gig.budgetUsd.roundToInt().toString()
                                    selectedTab = "Invoice Draft"
                                }
                            )
                        }
                    }
                }

                "AI Proposals" -> {
                    item {
                        GlassCard {
                            Text("AI Client Proposal Generator", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = proposalService,
                                onValueChange = { proposalService = it },
                                label = "Service Offered"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = proposalBrief,
                                onValueChange = { proposalBrief = it },
                                label = "Client Requirements / Brief",
                                singleLine = false,
                                testTag = "proposal_brief_input"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioChipSelector(
                                options = listOf("Executive", "Warm & Friendly", "Technical", "Concise Pitch"),
                                selected = proposalTone,
                                onSelect = { proposalTone = it }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NeonGradientButton(
                                text = "Draft Proposal with Gemini",
                                icon = Icons.Rounded.AutoAwesome,
                                testTag = "generate_proposal_button",
                                onClick = {
                                    val briefText = proposalBrief.ifBlank { "Custom $proposalService package with 2 milestone reviews" }
                                    val prompt = """
                                        Write a clear, realistic freelance project proposal in a $proposalTone tone.
                                        Service: $proposalService
                                        Creator Specialty: ${profile?.specialty ?: "Creative Director"}
                                        Client Brief: $briefText
                                        Include: 1) Project Understanding, 2) Deliverables List, 3) Timeline & Milestones, 4) Next Steps.
                                    """.trimIndent()
                                    viewModel.generateStreamingText(prompt)
                                }
                            )
                        }
                    }

                    if (aiTextState != null) {
                        item {
                            GlassCard(highlightBorder = aiTextState is UiState.Success) {
                                when (aiTextState) {
                                    is UiState.Loading -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCrimson, strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("Drafting tailored client proposal...", color = Color.White)
                                        }
                                    }
                                    is UiState.Error -> {
                                        Text(aiTextState.message, color = NeonCrimson)
                                    }
                                    is UiState.Success -> {
                                        Text("Generated Proposal Draft", style = MaterialTheme.typography.titleMedium, color = EmberOrange)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(aiTextState.data, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(aiTextState.data))
                                                    viewModel.showBanner("Proposal copied to clipboard")
                                                },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                border = BorderStroke(1.dp, ObsidianBorder)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copy", color = Color.White)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.createFreelanceGig(
                                                        title = proposalService.ifBlank { "AI Proposal Lead" },
                                                        clientName = "Prospective Client",
                                                        serviceType = proposalService,
                                                        deadlineLabel = "TBD",
                                                        budgetUsd = calculatedQuote.toDouble(),
                                                        notes = proposalBrief,
                                                        proposalDraft = aiTextState.data
                                                    )
                                                },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                border = BorderStroke(1.dp, NeonCrimson)
                                            ) {
                                                Text("Save Gig", color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Invoice Draft" -> {
                    item {
                        val sub = invoiceSubtotal.toDoubleOrNull() ?: 0.0
                        val tax = invoiceTaxPct.toDoubleOrNull() ?: 0.0
                        val total = sub + (sub * tax / 100.0)

                        GlassCard(highlightBorder = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = EmberOrange)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Invoice Draft Builder", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioInput(
                                    value = invoiceNumber,
                                    onValueChange = { invoiceNumber = it },
                                    label = "Invoice #",
                                    modifier = Modifier.weight(1f)
                                )
                                StudioInput(
                                    value = invoiceDue,
                                    onValueChange = { invoiceDue = it },
                                    label = "Terms",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = invoiceClient,
                                onValueChange = { invoiceClient = it },
                                label = "Bill To (Client / Company)"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StudioInput(
                                value = invoiceScope,
                                onValueChange = { invoiceScope = it },
                                label = "Deliverables Description",
                                singleLine = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioInput(
                                    value = invoiceSubtotal,
                                    onValueChange = { invoiceSubtotal = it },
                                    label = "Subtotal (USD)",
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioInput(
                                    value = invoiceTaxPct,
                                    onValueChange = { invoiceTaxPct = it },
                                    label = "Tax %",
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("PREVIEW • $invoiceNumber", style = MaterialTheme.typography.labelLarge, color = EmberOrange)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("From: ${profile?.displayName?.ifBlank { "Creative X AI Creator" } ?: "Creative X AI Creator"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Bill To: ${invoiceClient.ifBlank { "Client Name" }}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                    Text("Scope: $invoiceScope", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Total Due: $${String.format(Locale.US, "%.2f", total)} ($invoiceDue)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val bmp = renderInvoiceBitmap(
                                            invoiceNumber = invoiceNumber,
                                            fromName = profile?.displayName ?: "Creator",
                                            clientName = invoiceClient.ifBlank { "Client" },
                                            scope = invoiceScope,
                                            subtotal = sub,
                                            taxPct = tax,
                                            total = total,
                                            terms = invoiceDue
                                        )
                                        ExportManager.exportBitmapAsPdf(context, bmp, "Invoice $invoiceNumber", "invoice_$invoiceNumber")
                                            .onSuccess { file ->
                                                viewModel.showBanner("Exported PDF: ${file.name}")
                                                ExportManager.shareExportedFile(context, file, "application/pdf")
                                            }
                                            .onFailure { viewModel.showBanner("PDF export failed: ${it.localizedMessage}") }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, NeonCrimson)
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export PDF", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val txt = buildString {
                                            appendLine("INVOICE $invoiceNumber")
                                            appendLine("From: ${profile?.displayName ?: "Creator"} (${profile?.email ?: ""})")
                                            appendLine("Bill To: ${invoiceClient.ifBlank { "Client" }}")
                                            appendLine("Deliverables: $invoiceScope")
                                            appendLine("Subtotal: $${String.format(Locale.US, "%.2f", sub)}")
                                            appendLine("Tax: $tax%")
                                            appendLine("Total Due: $${String.format(Locale.US, "%.2f", total)}")
                                            appendLine("Terms: $invoiceDue")
                                        }
                                        ExportManager.exportTextFile(context, txt, "invoice_$invoiceNumber", "txt")
                                            .onSuccess { file ->
                                                viewModel.showBanner("Saved ${file.name}")
                                                ExportManager.shareExportedFile(context, file, "text/plain")
                                            }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share TXT", color = Color.White)
                                }
                            }
                        }
                    }
                }

                "Pricing & Guide" -> {
                    item {
                        GlassCard(highlightBorder = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = CyanAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Project Pricing Calculator", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Hourly Rate: $${baseRate.roundToInt()}/hr", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Slider(
                                value = baseRate,
                                onValueChange = { baseRate = it },
                                valueRange = 15f..250f,
                                colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                            )
                            Text("Estimated Effort: ${estimatedHours.roundToInt()} hours", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Slider(
                                value = estimatedHours,
                                onValueChange = { estimatedHours = it },
                                valueRange = 2f..80f,
                                colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                            )
                            Text("Licensing & Complexity", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            StudioChipSelector(
                                options = listOf("Standard (1.0x)", "Commercial (1.35x)", "Full Buyout (1.75x)"),
                                selected = complexityLabel,
                                onSelect = { complexityLabel = it }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Revision Rounds ($revisionRounds × $25)", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { if (revisionRounds > 0) revisionRounds-- }) { Text("-", color = Color.White) }
                                    OutlinedButton(onClick = { if (revisionRounds < 10) revisionRounds++ }) { Text("+", color = Color.White) }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NeonCrimson.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Suggested Client Quote", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("$$calculatedQuote", style = MaterialTheme.typography.headlineMedium, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = AmberAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("How Freelancing Marketplaces Work", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val steps = listOf(
                                "1. Portfolio Proof: Package 3–5 focused case studies (before/after, problem, deliverable).",
                                "2. Discovery & Scope: Confirm exact formats (PNG, PDF, HTML, OBJ, WAV), revision limits, and commercial rights.",
                                "3. Milestone Structure: Split larger orders (e.g., 40% kickoff, 30% draft review, 30% final source handoff).",
                                "4. Transparent Invoicing: Issue itemized invoices with clear due dates and usage terms outside the studio."
                            )
                            steps.forEach { step ->
                                Text(step, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiBox(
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
private fun FreelanceGigCard(
    gig: FreelanceGig,
    onAdvanceStatus: (GigStatus) -> Unit,
    onDelete: () -> Unit,
    onCreateInvoice: () -> Unit
) {
    val status = GigStatus.fromName(gig.status)
    val isLockedCompleted = status == GigStatus.COMPLETED
    val nextStatus = when (status) {
        GigStatus.LEAD -> GigStatus.IN_PROGRESS
        GigStatus.IN_PROGRESS -> GigStatus.REVIEW
        GigStatus.REVIEW -> GigStatus.COMPLETED
        GigStatus.COMPLETED -> null
    }
    val statusColor = when (status) {
        GigStatus.LEAD -> CyanAccent
        GigStatus.IN_PROGRESS -> EmberOrange
        GigStatus.REVIEW -> AmberAccent
        GigStatus.COMPLETED -> EmeraldAccent
    }

    GlassCard(highlightBorder = isLockedCompleted) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(gig.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${gig.clientName} • ${gig.serviceType}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLockedCompleted) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Completed and locked", tint = statusColor, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(status.label, style = MaterialTheme.typography.labelSmall, color = statusColor)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Budget: $${gig.budgetUsd.roundToInt()}", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
            Text("Due: ${gig.deadlineLabel}", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        }
        if (gig.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(gig.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (nextStatus != null) {
                Button(
                    onClick = { onAdvanceStatus(nextStatus) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Move to ${nextStatus.label}", color = Color.White)
                }
            } else {
                Surface(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldAccent.copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Finalized & Locked", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
                    }
                }
            }
            OutlinedButton(
                onClick = onCreateInvoice,
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text("Invoice", color = Color.White)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete gig", tint = NeonCrimson)
            }
        }
    }
}

@Composable
private fun StudioInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TextSecondary) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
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

private fun renderInvoiceBitmap(
    invoiceNumber: String,
    fromName: String,
    clientName: String,
    scope: String,
    subtotal: Double,
    taxPct: Double,
    total: Double,
    terms: String
): Bitmap {
    val bmp = Bitmap.createBitmap(960, 960, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#14161D"))
    val accentPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#FF303B")
        strokeWidth = 8f
    }
    canvas.drawLine(60f, 130f, 900f, 130f, accentPaint)
    val titlePaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 46f
        isFakeBoldText = true
        isAntiAlias = true
    }
    val bodyPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#E4E4E7")
        textSize = 30f
        isAntiAlias = true
    }
    val mutedPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#A1A1AA")
        textSize = 26f
        isAntiAlias = true
    }
    canvas.drawText("CREATIVE X AI • INVOICE $invoiceNumber", 60f, 95f, titlePaint)
    canvas.drawText("From: $fromName", 60f, 210f, bodyPaint)
    canvas.drawText("Bill To: $clientName", 60f, 265f, bodyPaint)
    canvas.drawText("Payment Terms: $terms", 60f, 320f, mutedPaint)
    canvas.drawText("Deliverables:", 60f, 410f, titlePaint.apply { textSize = 32f })
    canvas.drawText(scope.take(54), 60f, 465f, bodyPaint)
    canvas.drawText("Subtotal: $${String.format(Locale.US, "%.2f", subtotal)}", 60f, 610f, bodyPaint)
    canvas.drawText("Tax Rate: $taxPct%", 60f, 660f, mutedPaint)
    canvas.drawText("TOTAL DUE: $${String.format(Locale.US, "%.2f", total)}", 60f, 750f, titlePaint.apply {
        color = android.graphics.Color.parseColor("#10B981")
        textSize = 44f
    })
    return bmp
}
