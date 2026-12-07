package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StudioType(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val route: String
) {
    AI_CREATIVE(
        id = "ai_creative",
        title = "AI Creative Assistant",
        shortTitle = "AI Engine",
        subtitle = "Text-to-Image, Edit, Enhance & Chat",
        route = "studio_ai_creative"
    ),
    FASHION(
        id = "fashion",
        title = "Fashion Design Studio",
        shortTitle = "Fashion",
        subtitle = "Apparel Mockups, Fabrics & AI Lookbook",
        route = "studio_fashion"
    ),
    GRAPHIC(
        id = "graphic",
        title = "Graphic Design Studio",
        shortTitle = "Graphic",
        subtitle = "Logos, Posters, Thumbnails & Vectors",
        route = "studio_graphic"
    ),
    PHOTO(
        id = "photo",
        title = "Photo Editing Studio",
        shortTitle = "Photo",
        subtitle = "Filters, Crop, Color Grade & AI Retouch",
        route = "studio_photo"
    ),
    VIDEO(
        id = "video",
        title = "Video Studio",
        shortTitle = "Video",
        subtitle = "Trim, Overlays, Subtitles & AI Scripts",
        route = "studio_video"
    ),
    THREE_D(
        id = "three_d",
        title = "3D Design Studio",
        shortTitle = "3D Studio",
        subtitle = "Interactive 3D Mesh, Materials & OBJ Export",
        route = "studio_3d"
    ),
    DIGITAL_ART(
        id = "digital_art",
        title = "Digital Art Studio",
        shortTitle = "Digital Art",
        subtitle = "Brushes, Layers, Anime & Concept Canvas",
        route = "studio_digital_art"
    ),
    WEB_DESIGN(
        id = "web_design",
        title = "Web Design Studio",
        shortTitle = "Web UI",
        subtitle = "Wireframes, Components & HTML/CSS Export",
        route = "studio_web"
    ),
    CONTENT(
        id = "content",
        title = "Content Studio",
        shortTitle = "Content",
        subtitle = "English & Bengali Copy, Captions & Calendar",
        route = "studio_content"
    ),
    AUDIO(
        id = "audio",
        title = "Audio Studio",
        shortTitle = "Audio",
        subtitle = "Voice Recorder, Trimming, SFX & TTS",
        route = "studio_audio"
    ),
    FREELANCING(
        id = "freelancing",
        title = "Freelancing Studio",
        shortTitle = "Freelance",
        subtitle = "Gigs, Proposals, Invoices & Pricing",
        route = "studio_freelancing"
    ),
    AI_PROMPT(
        id = "ai_prompt",
        title = "AI Prompt Studio",
        shortTitle = "Prompts",
        subtitle = "Prompt Builder, Image-to-Prompt & Library",
        route = "studio_prompts"
    );

    companion object {
        fun fromId(raw: String): StudioType =
            entries.firstOrNull { it.id == raw || it.title.equals(raw, ignoreCase = true) } ?: AI_CREATIVE
    }
}

enum class GigStatus(val label: String) {
    LEAD("Lead"),
    IN_PROGRESS("In Progress"),
    REVIEW("In Review"),
    COMPLETED("Completed");

    companion object {
        fun fromName(raw: String): GigStatus =
            entries.firstOrNull { it.name == raw } ?: LEAD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "creator",
    val specialty: String = "Multi-Disciplinary Creator",
    val hourlyRate: Double = 45.0,
    val bio: String = "",
    val skills: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreativeProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val studioType: String = StudioType.AI_CREATIVE.id,
    val category: String = "",
    val summary: String = "",
    val promptUsed: String = "",
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    val localPreviewPath: String = "",
    val metadataJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPrompt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "General",
    val promptText: String = "",
    val style: String = "Editorial",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FreelanceGig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val clientName: String = "",
    val serviceType: String = "",
    val status: String = GigStatus.LEAD.name,
    val deadlineLabel: String = "",
    val budgetUsd: Double = 0.0,
    val notes: String = "",
    val proposalDraft: String = "",
    val invoiceNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moduleTitle: String = "",
    val category: String = "",
    val completedLessons: Long = 0L,
    val totalLessons: Long = 5L,
    val practiceSubmitted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Studio",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeaturedTemplate(
    @DocumentId val id: String = "",
    val title: String = "",
    val studioType: String = StudioType.GRAPHIC.id,
    val category: String = "",
    val promptTemplate: String = "",
    val badge: String = "Pro",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "global",
    val maintenanceMode: Boolean = false,
    val defaultTextModel: String = "gemini-4-hydrogen",
    val defaultImageModel: String = "gemini-nano-banana-2.1",
    val announcementBanner: String = "Imagine. Create. Design. Earn.",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
