package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ai.ChatMessage
import com.example.data.ai.CreativeAiRepository
import com.example.data.ai.CreativeAspectRatio
import com.example.data.ai.ElevenLabsTtsClient
import com.example.data.ai.ElevenLabsVoice
import com.example.data.local.AiProviderPreferences
import com.example.data.local.CreativeXLocalDatabase
import com.example.data.local.LocalDraftEntity
import com.example.data.local.ProviderSlotConfig
import com.example.data.model.Announcement
import com.example.data.model.CreativeProject
import com.example.data.model.FeaturedTemplate
import com.example.data.model.FreelanceGig
import com.example.data.model.GigStatus
import com.example.data.model.LearningProgress
import com.example.data.model.PlatformConfig
import com.example.data.model.SavedPrompt
import com.example.data.model.StudioType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.CreativeRepository
import com.example.security.SecureKeyVault
import com.example.util.ExportManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "CreativeStudioVM"

class CreativeStudioViewModel(
    private val repository: CreativeRepository,
    private val aiRepository: CreativeAiRepository,
    private val localDb: CreativeXLocalDatabase,
    private val providerPrefs: AiProviderPreferences,
    val currentUserId: String,
    private val elevenLabsClient: ElevenLabsTtsClient = ElevenLabsTtsClient()
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(
        initial: UiState<T> = UiState.Loading,
        errorLabel: String
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorLabel, rootError)
                emit(UiState.Error(rootError.message ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow(errorLabel = "Failed to load profile")

    val projects: StateFlow<UiState<List<CreativeProject>>> =
        repository.observeProjects(currentUserId)
            .toUiStateFlow(errorLabel = "Failed to load projects")

    val prompts: StateFlow<UiState<List<SavedPrompt>>> =
        repository.observePrompts(currentUserId)
            .toUiStateFlow(errorLabel = "Failed to load prompts")

    val freelanceGigs: StateFlow<UiState<List<FreelanceGig>>> =
        repository.observeFreelanceGigs(currentUserId)
            .toUiStateFlow(errorLabel = "Failed to load freelance gigs")

    val learningProgress: StateFlow<UiState<List<LearningProgress>>> =
        repository.observeLearningProgress(currentUserId)
            .toUiStateFlow(errorLabel = "Failed to load learning progress")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements()
            .toUiStateFlow(errorLabel = "Failed to load announcements")

    val featuredTemplates: StateFlow<UiState<List<FeaturedTemplate>>> =
        repository.observeFeaturedTemplates()
            .toUiStateFlow(errorLabel = "Failed to load templates")

    val platformConfig: StateFlow<UiState<PlatformConfig?>> =
        repository.observePlatformConfig()
            .toUiStateFlow(errorLabel = "Failed to load platform config")

    val localDrafts: StateFlow<List<LocalDraftEntity>> =
        localDb.localDraftDao().observeDrafts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val providerSlots: StateFlow<List<ProviderSlotConfig>> =
        providerPrefs.configs
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000L),
                AiProviderPreferences.DEFAULT_SLOTS
            )

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    // --- Unified AI State ---
    private val _aiImageState = MutableStateFlow<UiState<Bitmap>?>(null)
    val aiImageState: StateFlow<UiState<Bitmap>?> = _aiImageState.asStateFlow()

    private val _aiTextState = MutableStateFlow<UiState<String>?>(null)
    val aiTextState: StateFlow<UiState<String>?> = _aiTextState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Welcome to Creative X AI. Ask me for art direction, fashion tech-packs, typography systems, prompt refinement, or client pitch strategy."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _providerTestResults = MutableStateFlow<Map<String, String>>(emptyMap())
    val providerTestResults: StateFlow<Map<String, String>> = _providerTestResults.asStateFlow()

    private val _elevenLabsVoices = MutableStateFlow(ElevenLabsTtsClient.DEFAULT_VOICES)
    val elevenLabsVoices: StateFlow<List<ElevenLabsVoice>> = _elevenLabsVoices.asStateFlow()

    private val _elevenLabsAudioState = MutableStateFlow<UiState<File>?>(null)
    val elevenLabsAudioState: StateFlow<UiState<File>?> = _elevenLabsAudioState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
            val admin = repository.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                repository.observeAllUsersForAdmin()
                    .catch { e -> Log.w(TAG, "Admin user list unavailable", e) }
                    .collect { users -> _adminUsers.value = users }
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun resetAiImageState() {
        _aiImageState.value = null
    }

    fun resetAiTextState() {
        _aiTextState.value = null
    }

    // --- AI Creative Engine Actions ---

    fun generateAiImage(
        prompt: String,
        aspectRatio: CreativeAspectRatio = CreativeAspectRatio.SQUARE,
        modelName: String = "gemini-nano-banana-2.1",
        referenceBitmap: Bitmap? = null
    ) {
        if (prompt.isBlank()) {
            _aiImageState.value = UiState.Error("Please enter a creative prompt first.")
            return
        }
        viewModelScope.launch {
            _aiImageState.value = UiState.Loading
            val result = aiRepository.generateImage(
                prompt = prompt,
                aspectRatio = aspectRatio,
                modelName = modelName,
                referenceBitmap = referenceBitmap
            )
            result.onSuccess { bmp ->
                _aiImageState.value = UiState.Success(bmp)
            }.onFailure { err ->
                _aiImageState.value = UiState.Error(err.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun generateStreamingText(prompt: String) {
        if (prompt.isBlank()) {
            _aiTextState.value = UiState.Error("Please enter a prompt or topic first.")
            return
        }
        viewModelScope.launch {
            _aiTextState.value = UiState.Loading
            try {
                var latest = ""
                aiRepository.streamText(prompt).collect { partial ->
                    latest = partial
                    if (partial.isNotBlank()) {
                        _aiTextState.value = UiState.Success(partial)
                    }
                }
                if (latest.isBlank()) {
                    _aiTextState.value = UiState.Error("No text was generated.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiTextState.value = UiState.Error(e.localizedMessage ?: "AI text generation failed.")
            }
        }
    }

    fun analyzeImageWithAi(bitmap: Bitmap, instruction: String) {
        viewModelScope.launch {
            _aiTextState.value = UiState.Loading
            val result = aiRepository.analyzeImageToText(bitmap, instruction)
            result.onSuccess { text ->
                _aiTextState.value = UiState.Success(text)
            }.onFailure { err ->
                _aiTextState.value = UiState.Error(err.localizedMessage ?: "Image analysis failed.")
            }
        }
    }

    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _isChatLoading.value) return
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isFromUser = true, text = clean)
        val priorHistory = _chatMessages.value
        _chatMessages.value = priorHistory + userMsg
        _isChatLoading.value = true

        viewModelScope.launch {
            val result = aiRepository.sendChatMessage(priorHistory, clean)
            _isChatLoading.value = false
            result.onSuccess { reply ->
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = reply
                )
            }.onFailure { err ->
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "Error: ${err.localizedMessage ?: "Unable to reach Gemini assistant."}"
                )
            }
        }
    }

    fun isElevenLabsConfigured(context: Context): Boolean = elevenLabsClient.isConfigured(context)

    fun refreshElevenLabsVoices(context: Context) {
        viewModelScope.launch {
            elevenLabsClient.fetchVoices(context)
                .onSuccess { voices ->
                    _elevenLabsVoices.value = voices
                    _statusBanner.value = "Loaded ${voices.size} ElevenLabs voices"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to load ElevenLabs voices"
                }
        }
    }

    fun generateElevenLabsVoice(
        context: Context,
        text: String,
        voiceId: String,
        modelId: String = "eleven_multilingual_v2"
    ) {
        if (text.isBlank()) {
            _elevenLabsAudioState.value = UiState.Error("Enter voice-over text first.")
            return
        }
        viewModelScope.launch {
            _elevenLabsAudioState.value = UiState.Loading
            val result = elevenLabsClient.synthesizeSpeech(
                context = context,
                text = text,
                voiceId = voiceId,
                modelId = modelId
            )
            result.onSuccess { bytes ->
                val saved = withContext(Dispatchers.IO) {
                    ExportManager.exportAudioBytes(context, bytes, "elevenlabs_voice", "mp3")
                }
                saved.onSuccess { file ->
                    _elevenLabsAudioState.value = UiState.Success(file)
                    _statusBanner.value = "Generated voice-over (${file.name})"
                }.onFailure { err ->
                    _elevenLabsAudioState.value = UiState.Error(err.localizedMessage ?: "Failed to save MP3")
                }
            }.onFailure { err ->
                _elevenLabsAudioState.value = UiState.Error(err.localizedMessage ?: "ElevenLabs synthesis failed")
            }
        }
    }

    // --- Cloud & Local Persistence ---

    fun saveProject(
        title: String,
        studioType: StudioType,
        category: String,
        summary: String,
        promptUsed: String = "",
        tags: List<String> = emptyList(),
        localPreviewPath: String = "",
        metadataJson: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.saveProject(
                title = title,
                studioType = studioType.id,
                category = category,
                summary = summary,
                promptUsed = promptUsed,
                tags = tags,
                localPreviewPath = localPreviewPath,
                metadataJson = metadataJson
            )
            res.onSuccess {
                _statusBanner.value = "Saved '$title' to My Projects"
            }.onFailure { err ->
                _statusBanner.value = "Save failed: ${err.localizedMessage ?: "Check connection"}"
            }
        }
    }

    fun toggleProjectFavorite(project: CreativeProject) {
        viewModelScope.launch {
            repository.toggleProjectFavorite(project.id, !project.favorite)
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameProject(projectId, newTitle)
                .onSuccess { _statusBanner.value = "Project renamed" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun duplicateProject(project: CreativeProject) {
        viewModelScope.launch {
            repository.saveProject(
                title = "${project.title} (Copy)".take(120),
                studioType = project.studioType,
                category = project.category,
                summary = project.summary,
                promptUsed = project.promptUsed,
                tags = project.tags,
                localPreviewPath = project.localPreviewPath,
                metadataJson = project.metadataJson
            ).onSuccess { _statusBanner.value = "Duplicated project" }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onSuccess { _statusBanner.value = "Deleted project" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun saveLocalDraft(
        title: String,
        studioType: StudioType,
        category: String,
        content: String,
        previewFilePath: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            localDb.localDraftDao().upsertDraft(
                LocalDraftEntity(
                    title = title.ifBlank { "Offline Draft" },
                    studioType = studioType.id,
                    category = category,
                    content = content,
                    previewFilePath = previewFilePath
                )
            )
            _statusBanner.value = "Saved offline draft locally"
        }
    }

    fun syncLocalDraftToCloud(draft: LocalDraftEntity) {
        viewModelScope.launch {
            val res = repository.saveProject(
                title = draft.title,
                studioType = draft.studioType,
                category = draft.category,
                summary = draft.content,
                localPreviewPath = draft.previewFilePath
            )
            res.onSuccess {
                withContext(Dispatchers.IO) { localDb.localDraftDao().markSynced(draft.id) }
                _statusBanner.value = "Synced '${draft.title}' to Cloud Workspace"
            }.onFailure {
                _statusBanner.value = "Cloud sync failed: ${it.localizedMessage}"
            }
        }
    }

    fun deleteLocalDraft(draftId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            localDb.localDraftDao().deleteDraft(draftId)
        }
    }

    fun savePrompt(title: String, category: String, promptText: String, style: String) {
        viewModelScope.launch {
            repository.savePrompt(title, category, promptText, style)
                .onSuccess { _statusBanner.value = "Prompt saved to library" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun togglePromptFavorite(prompt: SavedPrompt) {
        viewModelScope.launch {
            repository.togglePromptFavorite(prompt.id, !prompt.favorite)
        }
    }

    fun deletePrompt(promptId: String) {
        viewModelScope.launch {
            repository.deletePrompt(promptId)
        }
    }

    fun createFreelanceGig(
        title: String,
        clientName: String,
        serviceType: String,
        deadlineLabel: String,
        budgetUsd: Double,
        notes: String,
        proposalDraft: String = "",
        invoiceNumber: String = ""
    ) {
        viewModelScope.launch {
            repository.createFreelanceGig(
                title, clientName, serviceType, deadlineLabel, budgetUsd, notes, proposalDraft, invoiceNumber
            ).onSuccess {
                _statusBanner.value = "Added freelance project '$title'"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun updateGigStatus(gigId: String, status: GigStatus) {
        viewModelScope.launch {
            repository.updateGigStatus(gigId, status)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteGig(gigId: String) {
        viewModelScope.launch {
            repository.deleteFreelanceGig(gigId)
        }
    }

    fun saveLearningProgress(
        moduleId: String,
        moduleTitle: String,
        category: String,
        completedLessons: Long,
        totalLessons: Long,
        practiceSubmitted: Boolean
    ) {
        viewModelScope.launch {
            repository.saveLearningProgress(
                moduleId, moduleTitle, category, completedLessons, totalLessons, practiceSubmitted
            ).onSuccess {
                _statusBanner.value = "Academy progress updated"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun updateProfile(
        displayName: String,
        specialty: String,
        hourlyRate: Double,
        bio: String,
        skills: List<String>
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(currentUserId, displayName, specialty, hourlyRate, bio, skills)
                .onSuccess { _statusBanner.value = "Creator profile updated" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    // --- Provider Settings ---

    fun saveProviderConfig(
        context: Context,
        capability: String,
        providerName: String,
        modelId: String,
        customEndpoint: String,
        rawApiKey: String
    ) {
        viewModelScope.launch {
            providerPrefs.updateSlot(capability, providerName, modelId, customEndpoint)
            if (rawApiKey.isNotBlank()) {
                SecureKeyVault.saveEncryptedKey(context, capability, rawApiKey)
            }
            _statusBanner.value = "Updated $capability configuration"
        }
    }

    fun testProviderConnection(context: Context, capability: String, customEndpoint: String) {
        viewModelScope.launch {
            _providerTestResults.value = _providerTestResults.value + (capability to "Testing...")
            val result = if (customEndpoint.isBlank()) {
                if (capability == "Text-to-Speech") {
                    elevenLabsClient.fetchVoices(context).map { "${it.size} ElevenLabs voices" }
                } else {
                    // Test built-in Firebase AI Logic connectivity
                    aiRepository.generateText("Reply with exactly: OK")
                }
            } else {
                val key = SecureKeyVault.readEncryptedKey(context, capability)
                aiRepository.testExternalProviderEndpoint(customEndpoint, key)
            }
            val msg = result.fold(
                onSuccess = { "Connected ($it)" },
                onFailure = { "Failed: ${it.localizedMessage ?: "Error"}" }
            )
            _providerTestResults.value = _providerTestResults.value + (capability to msg)
        }
    }

    // --- Admin Actions ---

    fun publishAnnouncement(title: String, message: String, category: String) {
        viewModelScope.launch {
            repository.publishAnnouncement(title, message, category)
                .onSuccess { _statusBanner.value = "Announcement published" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun publishFeaturedTemplate(
        title: String,
        studioType: String,
        category: String,
        promptTemplate: String,
        badge: String
    ) {
        viewModelScope.launch {
            repository.publishFeaturedTemplate(title, studioType, category, promptTemplate, badge)
                .onSuccess { _statusBanner.value = "Template published" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updatePlatformConfig(
        maintenanceMode: Boolean,
        defaultTextModel: String,
        defaultImageModel: String,
        announcementBanner: String
    ) {
        viewModelScope.launch {
            repository.updatePlatformConfig(
                maintenanceMode, defaultTextModel, defaultImageModel, announcementBanner
            ).onSuccess {
                _statusBanner.value = "Platform settings saved"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    companion object {
        fun provideFactory(
            context: Context,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                CreativeStudioViewModel(
                    repository = CreativeRepository(db),
                    aiRepository = CreativeAiRepository(),
                    localDb = CreativeXLocalDatabase.getInstance(appContext),
                    providerPrefs = AiProviderPreferences(appContext),
                    currentUserId = currentUserId
                )
            }
        }
    }
}

suspend fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }
