package com.phantom.keys.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhantomDao {

    // Smart Clipboard
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, createdAt DESC LIMIT 50")
    fun observeClipboard(): Flow<List<ClipboardEntry>>

    @Query("SELECT * FROM clipboard_entries WHERE content = :content LIMIT 1")
    suspend fun findClipboardByContent(content: String): ClipboardEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboard(entry: ClipboardEntry): Long

    @Update
    suspend fun updateClipboard(entry: ClipboardEntry)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteClipboardById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0")
    suspend fun clearUnpinnedClipboard()

    @Query("DELETE FROM clipboard_entries")
    suspend fun wipeAllClipboard()

    @Query("DELETE FROM clipboard_entries WHERE expiresAt IS NOT NULL AND expiresAt <= :nowMillis")
    suspend fun purgeExpiredOtps(nowMillis: Long)

    @Query(
        """
        DELETE FROM clipboard_entries WHERE isPinned = 0 AND id NOT IN (
            SELECT id FROM clipboard_entries WHERE isPinned = 0 ORDER BY createdAt DESC LIMIT :keepLimit
        )
        """
    )
    suspend fun trimUnpinnedClipboard(keepLimit: Int = 45)

    // Locked Secret Vault
    @Query("SELECT * FROM vault_entries ORDER BY createdAt DESC")
    fun observeVaultEntries(): Flow<List<VaultEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultEntry(entry: VaultEntry): Long

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteVaultEntryById(id: Long)

    // Text Expanders
    @Query("SELECT * FROM text_expanders ORDER BY trigger ASC")
    fun observeExpanders(): Flow<List<TextExpander>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpander(expander: TextExpander): Long

    @Query("DELETE FROM text_expanders WHERE id = :id")
    suspend fun deleteExpanderById(id: Long)

    // Personal Dictionary (English + Roman Urdu)
    @Query("SELECT * FROM user_words ORDER BY frequency DESC, updatedAt DESC LIMIT 400")
    fun observeUserWords(): Flow<List<UserWord>>

    @Query("SELECT * FROM user_words WHERE LOWER(word) = LOWER(:word) LIMIT 1")
    suspend fun findUserWord(word: String): UserWord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserWord(word: UserWord): Long

    @Query("DELETE FROM user_words WHERE id = :id")
    suspend fun deleteUserWordById(id: Long)
}
