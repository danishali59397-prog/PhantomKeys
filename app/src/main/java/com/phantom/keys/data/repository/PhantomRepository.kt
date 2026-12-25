package com.phantom.keys.data.repository

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.phantom.keys.data.local.ClipboardEntry
import com.phantom.keys.data.local.PhantomDao
import com.phantom.keys.data.local.TextExpander
import com.phantom.keys.data.local.UserWord
import com.phantom.keys.data.local.VaultEntry
import com.phantom.keys.data.prefs.PhantomPrefs
import com.phantom.keys.data.security.CryptoEngine
import com.phantom.keys.data.security.OtpDetector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

data class DecryptedVaultItem(
    val id: Long,
    val label: String,
    val content: String,
    val category: String,
    val createdAt: Long
)

class PhantomRepository(
    private val context: Context,
    private val dao: PhantomDao,
    val prefs: PhantomPrefs
) {
    private val clipboardManager = context.getSystemService(ClipboardManager::class.java)

    val clipboardEntries: Flow<List<ClipboardEntry>> = dao.observeClipboard()
    val rawVaultEntries: Flow<List<VaultEntry>> = dao.observeVaultEntries()
    val expanders: Flow<List<TextExpander>> = dao.observeExpanders()
    val userWords: Flow<List<UserWord>> = dao.observeUserWords()

    // In-memory lock state: auto-locks immediately whenever the keyboard hides
    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    val decryptedVaultEntries: Flow<List<DecryptedVaultItem>> = rawVaultEntries.map { entries ->
        if (!_isVaultUnlocked.value) emptyList()
        else entries.mapNotNull { entry ->
            CryptoEngine.unsealLocal(entry.sealedPayload).getOrNull()?.let { plain ->
                DecryptedVaultItem(
                    id = entry.id,
                    label = entry.label,
                    content = plain,
                    category = entry.category,
                    createdAt = entry.createdAt
                )
            }
        }
    }

    fun unlockVault() {
        _isVaultUnlocked.value = true
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun decryptVaultItem(entry: VaultEntry): String? {
        if (!_isVaultUnlocked.value) return null
        return CryptoEngine.unsealLocal(entry.sealedPayload).getOrNull()
    }

    suspend fun recordClipboardText(text: String, blockedByShield: Boolean) {
        if (blockedByShield) return
        val cleaned = text.trim()
        if (cleaned.isEmpty() || cleaned.length > 4_000) return

        val existing = dao.findClipboardByContent(cleaned)
        val autoExpire = prefs.settings.value.autoExpireOtps
        val isOtp = OtpDetector.isOtp(cleaned)
        val expiresAt = if (isOtp && autoExpire) OtpDetector.expiryFor(cleaned) else null

        if (existing != null) {
            dao.updateClipboard(
                existing.copy(
                    createdAt = System.currentTimeMillis(),
                    isOtp = isOtp,
                    expiresAt = if (existing.isPinned) null else expiresAt
                )
            )
        } else {
            dao.insertClipboard(
                ClipboardEntry(
                    content = cleaned,
                    createdAt = System.currentTimeMillis(),
                    isPinned = false,
                    isOtp = isOtp,
                    expiresAt = expiresAt
                )
            )
            dao.trimUnpinnedClipboard(45)
        }
    }

    suspend fun purgeExpiredOtps() {
        dao.purgeExpiredOtps(System.currentTimeMillis())
    }

    suspend fun togglePinClipboard(entry: ClipboardEntry) {
        val nextPinned = !entry.isPinned
        dao.updateClipboard(
            entry.copy(
                isPinned = nextPinned,
                expiresAt = if (nextPinned) null else if (entry.isOtp && prefs.settings.value.autoExpireOtps) {
                    OtpDetector.expiryFor(entry.content)
                } else null
            )
        )
    }

    suspend fun deleteClipboard(id: Long) = dao.deleteClipboardById(id)

    suspend fun clearUnpinnedClipboard() = dao.clearUnpinnedClipboard()

    fun copyToSystemClipboard(text: String, label: String = "PhantomKeys") {
        val clip = ClipData.newPlainText(label, text)
        clipboardManager?.setPrimaryClip(clip)
    }

    fun readSystemClipboardText(): String? {
        val clip = clipboardManager?.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    }

    /**
     * 1-Tap Panic Nuke:
     * - Immediately wipes Android system clipboard
     * - Locks Secret Vault
     * - Optionally wipes clipboard history or removes all OTP entries
     */
    suspend fun executePanicNuke() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager?.clearPrimaryClip()
            } else {
                clipboardManager?.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: Exception) {
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("", ""))
        }
        lockVault()
        if (prefs.settings.value.panicWipesClipboardHistory) {
            dao.wipeAllClipboard()
        } else {
            dao.purgeExpiredOtps(Long.MAX_VALUE)
        }
    }

    suspend fun saveVaultEntry(label: String, plainContent: String, category: String): Result<Unit> = runCatching {
        require(plainContent.isNotBlank()) { "Vault content cannot be empty" }
        val sealed = CryptoEngine.sealLocal(plainContent.trim())
        dao.insertVaultEntry(
            VaultEntry(
                label = label.trim().ifEmpty { category },
                sealedPayload = sealed,
                category = category
            )
        )
    }

    suspend fun deleteVaultEntry(id: Long) = dao.deleteVaultEntryById(id)

    suspend fun upsertExpander(trigger: String, expansion: String, description: String = ""): Result<Unit> = runCatching {
        val normalized = if (trigger.trim().startsWith("/")) trigger.trim().lowercase() else "/${trigger.trim().lowercase()}"
        require(normalized.length >= 2) { "Trigger must be at least 1 character" }
        require(expansion.isNotBlank()) { "Expansion text cannot be empty" }
        dao.upsertExpander(
            TextExpander(
                trigger = normalized,
                expansion = expansion,
                description = description.trim()
            )
        )
    }

    suspend fun deleteExpander(id: Long) = dao.deleteExpanderById(id)

    suspend fun learnWord(word: String, language: String = "EN/UR") {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 32) return
        if (!clean.all { it.isLetter() || it == '\'' || it == '-' }) return
        val existing = dao.findUserWord(clean)
        if (existing != null) {
            dao.upsertUserWord(
                existing.copy(
                    frequency = existing.frequency + 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.upsertUserWord(
                UserWord(
                    word = clean,
                    language = language,
                    frequency = 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteUserWord(id: Long) = dao.deleteUserWordById(id)
}
