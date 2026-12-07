package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "local_drafts")
data class LocalDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val studioType: String,
    val category: String,
    val content: String,
    val previewFilePath: String = "",
    val syncedToCloud: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface LocalDraftDao {
    @Query("SELECT * FROM local_drafts ORDER BY updatedAtMillis DESC")
    fun observeDrafts(): Flow<List<LocalDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: LocalDraftEntity): Long

    @Query("UPDATE local_drafts SET syncedToCloud = 1 WHERE id = :draftId")
    suspend fun markSynced(draftId: Long)

    @Query("DELETE FROM local_drafts WHERE id = :draftId")
    suspend fun deleteDraft(draftId: Long)
}

@Database(entities = [LocalDraftEntity::class], version = 1, exportSchema = false)
abstract class CreativeXLocalDatabase : RoomDatabase() {
    abstract fun localDraftDao(): LocalDraftDao

    companion object {
        @Volatile
        private var INSTANCE: CreativeXLocalDatabase? = null

        fun getInstance(context: Context): CreativeXLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreativeXLocalDatabase::class.java,
                    "creative_x_local_drafts.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

private val Context.providerPrefsDataStore by preferencesDataStore(name = "ai_provider_settings")

data class ProviderSlotConfig(
    val capability: String,
    val providerName: String,
    val modelId: String,
    val customEndpoint: String
)

class AiProviderPreferences(private val context: Context) {
    private fun providerKey(cap: String) = stringPreferencesKey("provider_$cap")
    private fun modelKey(cap: String) = stringPreferencesKey("model_$cap")
    private fun endpointKey(cap: String) = stringPreferencesKey("endpoint_$cap")

    val configs: Flow<List<ProviderSlotConfig>> = context.providerPrefsDataStore.data.map { prefs ->
        DEFAULT_SLOTS.map { def ->
            ProviderSlotConfig(
                capability = def.capability,
                providerName = prefs[providerKey(def.capability)] ?: def.providerName,
                modelId = prefs[modelKey(def.capability)] ?: def.modelId,
                customEndpoint = prefs[endpointKey(def.capability)] ?: def.customEndpoint
            )
        }
    }

    suspend fun updateSlot(
        capability: String,
        providerName: String,
        modelId: String,
        customEndpoint: String
    ) {
        context.providerPrefsDataStore.edit { prefs ->
            prefs[providerKey(capability)] = providerName
            prefs[modelKey(capability)] = modelId
            prefs[endpointKey(capability)] = customEndpoint
        }
    }

    companion object {
        val DEFAULT_SLOTS = listOf(
            ProviderSlotConfig("Text AI", "Firebase AI Logic (Built-in)", "gemini-4-hydrogen", ""),
            ProviderSlotConfig("Image Generation", "Firebase AI Logic (Built-in)", "gemini-nano-banana-2.1", ""),
            ProviderSlotConfig("Text-to-Speech", "ElevenLabs (Secrets BuildConfig)", "eleven_multilingual_v2", ""),
            ProviderSlotConfig("Background Removal", "Firebase AI Logic Vision Edit", "gemini-nano-banana-2.1", ""),
            ProviderSlotConfig("Video Generation", "External Provider (Optional)", "Not Configured", ""),
            ProviderSlotConfig("3D Generation", "Local Mesh Engine + External", "Procedural + Gemini Spec", "")
        )
    }
}
