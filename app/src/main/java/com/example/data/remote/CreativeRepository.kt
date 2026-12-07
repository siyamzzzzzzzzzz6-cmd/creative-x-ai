package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CreativeProject
import com.example.data.model.FeaturedTemplate
import com.example.data.model.FreelanceGig
import com.example.data.model.GigStatus
import com.example.data.model.LearningProgress
import com.example.data.model.PlatformConfig
import com.example.data.model.SavedPrompt
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CreativeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.guardFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = null
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- User Profile & Admin Check ---

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80)
                ?: user.email?.substringBefore("@")?.take(80)
                ?: "Creator"
            val email = user.email?.takeIf { it.length >= 3 }?.take(120) ?: "creator@creativex.ai"
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "email" to email,
                "photoUrl" to (user.photoUrl?.toString()?.take(500) ?: ""),
                "role" to "creator",
                "specialty" to "Multi-Disciplinary Creator",
                "hourlyRate" to 45.0,
                "bio" to "Designing with Creative X AI Studio.",
                "skills" to listOf("AI Design", "Fashion", "Graphics"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = email)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        specialty: String,
        hourlyRate: Double,
        bio: String,
        skills: List<String>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot update another user's profile" }
            val safeName = displayName.trim().ifBlank { "Creator" }.take(80)
            val safeSkills = skills.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(12)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "specialty" to specialty.trim().take(80),
                    "hourlyRate" to hourlyRate.coerceIn(0.0, 10000.0),
                    "bio" to bio.trim().take(500),
                    "skills" to safeSkills,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email.equals("tanvirshorov00@gmail.com", ignoreCase = true)) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- Creative Projects ---

    fun observeProjects(userId: String): Flow<List<CreativeProject>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreativeProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveProject(
        title: String,
        studioType: String,
        category: String,
        summary: String,
        promptUsed: String = "",
        tags: List<String> = emptyList(),
        localPreviewPath: String = "",
        metadataJson: String = "",
        existingProjectId: String? = null
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().ifBlank { "Untitled Project" }.take(120)
        val cleanStudio = studioType.trim().ifBlank { "ai_creative" }.take(40)
        val cleanCat = category.trim().ifBlank { "General" }.take(60)
        val cleanSummary = summary.trim().take(2000)
        val cleanPrompt = promptUsed.trim().take(2000)
        val cleanTags = tags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10)
        val cleanPath = localPreviewPath.trim().take(500)
        val cleanMeta = metadataJson.trim().take(16000)

        return if (existingProjectId.isNullOrBlank()) {
            val docRef = db.collection("users").document(uid).collection("projects").document()
            val path = docRef.path
            try {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "studioType" to cleanStudio,
                    "category" to cleanCat,
                    "summary" to cleanSummary,
                    "promptUsed" to cleanPrompt,
                    "tags" to cleanTags,
                    "favorite" to false,
                    "localPreviewPath" to cleanPath,
                    "metadataJson" to cleanMeta,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { value ->
                    when (value) {
                        is String -> value.isNotEmpty() || value == cleanSummary
                        else -> true
                    }
                }
                // Ensure required fields always present
                val finalPayload = payload.toMutableMap().apply {
                    put("userId", uid)
                    put("title", cleanTitle)
                    put("studioType", cleanStudio)
                    put("category", cleanCat)
                    put("summary", cleanSummary)
                    put("favorite", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(finalPayload).await()
                Result.success(docRef.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } else {
            val docRef = db.collection("users").document(uid).collection("projects").document(existingProjectId)
            val path = docRef.path
            try {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "studioType" to cleanStudio,
                        "category" to cleanCat,
                        "summary" to cleanSummary,
                        "promptUsed" to cleanPrompt,
                        "tags" to cleanTags,
                        "localPreviewPath" to cleanPath,
                        "metadataJson" to cleanMeta,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingProjectId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, path)
                Result.failure(e)
            }
        }
    }

    suspend fun toggleProjectFavorite(projectId: String, favorite: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/projects/$projectId"
        return try {
            db.collection("users").document(uid).collection("projects").document(projectId)
                .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameProject(projectId: String, newTitle: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/projects/$projectId"
        val cleanTitle = newTitle.trim().ifBlank { return Result.failure(IllegalArgumentException("Title cannot be blank")) }.take(120)
        return try {
            db.collection("users").document(uid).collection("projects").document(projectId)
                .update(mapOf("title" to cleanTitle, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/projects/$projectId"
        return try {
            db.collection("users").document(uid).collection("projects").document(projectId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Saved Prompts ---

    fun observePrompts(userId: String): Flow<List<SavedPrompt>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/prompts"
        emitAll(
            db.collection("users").document(userId).collection("prompts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedPrompt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun savePrompt(
        title: String,
        category: String,
        promptText: String,
        style: String
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("prompts").document()
        val path = docRef.path
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "AI Prompt" }.take(120),
                    "category" to category.trim().ifBlank { "General" }.take(60),
                    "promptText" to promptText.trim().ifBlank { return Result.failure(IllegalArgumentException("Prompt text is empty")) }.take(2500),
                    "style" to style.trim().ifBlank { "Editorial" }.take(60),
                    "favorite" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePromptFavorite(promptId: String, favorite: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/prompts/$promptId"
        return try {
            db.collection("users").document(uid).collection("prompts").document(promptId)
                .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrompt(promptId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/prompts/$promptId"
        return try {
            db.collection("users").document(uid).collection("prompts").document(promptId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Freelancing Gigs ---

    fun observeFreelanceGigs(userId: String): Flow<List<FreelanceGig>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/freelanceGigs"
        emitAll(
            db.collection("users").document(userId).collection("freelanceGigs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FreelanceGig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createFreelanceGig(
        title: String,
        clientName: String,
        serviceType: String,
        deadlineLabel: String,
        budgetUsd: Double,
        notes: String,
        proposalDraft: String = "",
        invoiceNumber: String = ""
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("freelanceGigs").document()
        val path = docRef.path
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Creative Deliverable" }.take(120),
                "clientName" to clientName.trim().ifBlank { "Client" }.take(100),
                "serviceType" to serviceType.trim().ifBlank { "Design" }.take(60),
                "status" to GigStatus.LEAD.name,
                "deadlineLabel" to deadlineLabel.trim().ifBlank { "TBD" }.take(60),
                "budgetUsd" to budgetUsd.coerceIn(0.0, 1_000_000.0),
                "notes" to notes.trim().take(2500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (proposalDraft.isNotBlank()) payload["proposalDraft"] = proposalDraft.trim().take(5000)
            if (invoiceNumber.isNotBlank()) payload["invoiceNumber"] = invoiceNumber.trim().take(40)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGigStatus(gigId: String, newStatus: GigStatus): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/freelanceGigs/$gigId"
        return try {
            db.collection("users").document(uid).collection("freelanceGigs").document(gigId)
                .update(mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFreelanceGig(gigId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/freelanceGigs/$gigId"
        return try {
            db.collection("users").document(uid).collection("freelanceGigs").document(gigId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Learning Progress ---

    fun observeLearningProgress(userId: String): Flow<List<LearningProgress>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/learningProgress"
        emitAll(
            db.collection("users").document(userId).collection("learningProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LearningProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveLearningProgress(
        moduleId: String,
        moduleTitle: String,
        category: String,
        completedLessons: Long,
        totalLessons: Long,
        practiceSubmitted: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeModuleId = moduleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("users").document(uid).collection("learningProgress").document(safeModuleId)
        val path = docRef.path
        val boundedTotal = totalLessons.coerceIn(1L, 100L)
        val boundedDone = completedLessons.coerceIn(0L, boundedTotal)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "moduleTitle" to moduleTitle.take(120),
                        "category" to category.take(60),
                        "completedLessons" to boundedDone,
                        "totalLessons" to boundedTotal,
                        "practiceSubmitted" to practiceSubmitted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "moduleTitle" to moduleTitle.take(120),
                        "category" to category.take(60),
                        "completedLessons" to boundedDone,
                        "totalLessons" to boundedTotal,
                        "practiceSubmitted" to practiceSubmitted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Shared / Admin-Managed Collections ---

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        requireUserId()
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Announcement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(OperationType.LIST, "announcements")
        )
    }

    fun observeFeaturedTemplates(): Flow<List<FeaturedTemplate>> = flow {
        requireUserId()
        emitAll(
            db.collection("featuredTemplates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FeaturedTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, "featuredTemplates")
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig?> = flow {
        requireUserId()
        emitAll(
            db.collection("platformConfig").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        PlatformConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.GET, "platformConfig/global")
        )
    }

    // --- Admin Actions ---

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardFirestoreErrors(OperationType.LIST, "users")
        )
    }

    suspend fun publishAnnouncement(title: String, message: String, category: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("announcements").document()
        val path = docRef.path
        return try {
            docRef.set(
                mapOf(
                    "title" to title.trim().ifBlank { "Announcement" }.take(120),
                    "message" to message.trim().ifBlank { "Studio update" }.take(1000),
                    "category" to category.trim().ifBlank { "Release" }.take(40),
                    "active" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishFeaturedTemplate(
        title: String,
        studioType: String,
        category: String,
        promptTemplate: String,
        badge: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("featuredTemplates").document()
        val path = docRef.path
        return try {
            docRef.set(
                mapOf(
                    "title" to title.trim().ifBlank { "Template" }.take(120),
                    "studioType" to studioType.trim().ifBlank { "graphic" }.take(40),
                    "category" to category.trim().ifBlank { "Poster" }.take(60),
                    "promptTemplate" to promptTemplate.trim().ifBlank { "Modern poster" }.take(2000),
                    "badge" to badge.trim().ifBlank { "Featured" }.take(30),
                    "active" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlatformConfig(
        maintenanceMode: Boolean,
        defaultTextModel: String,
        defaultImageModel: String,
        announcementBanner: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("platformConfig").document("global")
        val path = docRef.path
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "maintenanceMode" to maintenanceMode,
                        "defaultTextModel" to defaultTextModel.take(80),
                        "defaultImageModel" to defaultImageModel.take(80),
                        "announcementBanner" to announcementBanner.take(300),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "maintenanceMode" to maintenanceMode,
                        "defaultTextModel" to defaultTextModel.take(80),
                        "defaultImageModel" to defaultImageModel.take(80),
                        "announcementBanner" to announcementBanner.take(300),
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
