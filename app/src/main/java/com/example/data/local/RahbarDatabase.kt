package com.example.data.local

import android.content.Context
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

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val pendingActionType: String? = null,
    val pendingActionJson: String? = null,
    val actionStatus: String? = null,
    val statusNote: String? = null,
    val suggestedRepliesJson: String? = null,
    val localApkPath: String? = null,
    val verifiedSha256: String? = null
)

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actionType: String,
    val titleUrdu: String,
    val target: String,
    val sourceOrPlatform: String,
    val outcome: String,
    val detailNote: String,
    val sha256Preview: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query(
        """
        UPDATE chat_messages
        SET actionStatus = :status,
            statusNote = :statusNote,
            pendingActionJson = COALESCE(:updatedActionJson, pendingActionJson),
            localApkPath = COALESCE(:localApkPath, localApkPath),
            verifiedSha256 = COALESCE(:verifiedSha256, verifiedSha256)
        WHERE id = :messageId
        """
    )
    suspend fun updateMessageActionState(
        messageId: Long,
        status: String,
        statusNote: String?,
        updatedActionJson: String? = null,
        localApkPath: String? = null,
        verifiedSha256: String? = null
    )

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()
}

@Dao
interface ActionLogDao {
    @Query("SELECT * FROM action_logs ORDER BY timestamp DESC")
    fun observeLogs(): Flow<List<ActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActionLogEntity): Long

    @Query("DELETE FROM action_logs")
    suspend fun clearLogs()
}

@Database(
    entities = [ChatMessageEntity::class, ActionLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RahbarDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun actionLogDao(): ActionLogDao

    companion object {
        @Volatile
        private var INSTANCE: RahbarDatabase? = null

        fun getInstance(context: Context): RahbarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RahbarDatabase::class.java,
                    "rahbar_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
