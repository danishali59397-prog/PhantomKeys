package com.phantom.keys.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clipboard_entries")
data class ClipboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isOtp: Boolean = false,
    val expiresAt: Long? = null
)

@Entity(tableName = "vault_entries")
data class VaultEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val sealedPayload: String, // Encrypted via Android Keystore AES-256-GCM
    val category: String = "Note",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "text_expanders",
    indices = [Index(value = ["trigger"], unique = true)]
)
data class TextExpander(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trigger: String,
    val expansion: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_words",
    indices = [Index(value = ["word"], unique = true)]
)
data class UserWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val language: String = "EN/UR",
    val frequency: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
