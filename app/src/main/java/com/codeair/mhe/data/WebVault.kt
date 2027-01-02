package com.codeair.mhe.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.codeair.mhe.browser.normalizeVaultDomain
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Metadata safe to show in the vault list. Never carries the password. */
data class WebVaultEntry(val domain: String, val username: String, val updatedAt: Long)

/** Decrypted credential. App-side only; never logged, never sent to the guest. */
data class WebVaultCredential(val domain: String, val username: String, val password: String)

/**
 * On-device-only website password vault.
 *
 * Storage mirrors [ApiKeyVault]: AES-GCM with a non-exportable Android
 * Keystore key, ciphertext in a private SharedPreferences file. The whole
 * payload (domain, username, password) is encrypted; preference keys are
 * SHA-256 hashes, so not even the list of sites is readable at rest.
 * Nothing here is written into the guest rootfs, so the agent process has
 * no file to read a password from.
 */
class WebVault(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences("conzyx_web_vault", Context.MODE_PRIVATE)
    private val alias = "conzyx-web-vault-key"

    @Synchronized
    fun save(domain: String, username: String, password: String): Boolean {
        val exactDomain = normalizeVaultDomain(domain) ?: return false
        if (password.isBlank()) return false
        val payload = JSONObject()
            .put("domain", exactDomain)
            .put("username", username.trim())
            .put("password", password)
            .put("updatedAt", System.currentTimeMillis())
            .toString()
        return runCatching {
            putEncrypted(entryKey(exactDomain, username), payload)
            true
        }.getOrDefault(false)
    }

    /** Exact-domain match only; subdomains never inherit a parent login. */
    @Synchronized
    fun credentialsForDomain(domain: String): List<WebVaultCredential> {
        val exactDomain = normalizeVaultDomain(domain) ?: return emptyList()
        return readAll().filter { it.domain == exactDomain }
            .map { WebVaultCredential(it.domain, it.username, it.password) }
    }

    @Synchronized
    fun hasEntryForDomain(domain: String): Boolean = credentialsForDomain(domain).isNotEmpty()

    @Synchronized
    fun listEntries(): List<WebVaultEntry> = readAll()
        .map { WebVaultEntry(it.domain, it.username, it.updatedAt) }
        .sortedWith(compareBy({ it.domain }, { it.username.lowercase() }))

    @Synchronized
    fun delete(domain: String, username: String) {
        val exactDomain = normalizeVaultDomain(domain) ?: return
        val key = entryKey(exactDomain, username)
        preferences.edit().remove("$key.iv").remove("$key.value").commit()
    }

    private data class StoredEntry(
        val domain: String,
        val username: String,
        val password: String,
        val updatedAt: Long,
    )

    private fun readAll(): List<StoredEntry> =
        preferences.all.keys
            .filter { it.endsWith(".value") }
            .mapNotNull { valueKey ->
                val storageId = valueKey.removeSuffix(".value")
                val payload = getEncrypted(storageId) ?: return@mapNotNull null
                runCatching {
                    val json = JSONObject(payload)
                    StoredEntry(
                        domain = json.optString("domain"),
                        username = json.optString("username"),
                        password = json.optString("password"),
                        updatedAt = json.optLong("updatedAt"),
                    )
                }.getOrNull()?.takeIf { it.domain.isNotBlank() && it.password.isNotBlank() }
            }

    private fun entryKey(domain: String, username: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$domain\n${username.trim().lowercase()}".toByteArray(Charsets.UTF_8))
        return "entry." + digest.joinToString("") { "%02x".format(it) }
    }

    private fun putEncrypted(storageId: String, payload: String) {
        var attempt = 0
        while (true) {
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
                val encrypted = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
                preferences.edit()
                    .putString("$storageId.iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                    .putString("$storageId.value", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .commit()
                return
            } catch (error: Exception) {
                if (attempt == 0 && shouldRecreateKeystoreKey(error)) {
                    // Same recovery as ApiKeyVault: an invalidated key can
                    // never decrypt again, so drop it and let this save
                    // proceed under a fresh key instead of crash-looping.
                    runCatching {
                        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
                    }
                    attempt++
                } else {
                    throw error
                }
            }
        }
    }

    private fun getEncrypted(storageId: String): String? = runCatching {
        val iv = Base64.decode(preferences.getString("$storageId.iv", null), Base64.NO_WRAP)
        val encrypted = Base64.decode(preferences.getString("$storageId.value", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        cipher.doFinal(encrypted).toString(Charsets.UTF_8)
    }.getOrNull()

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        try {
            (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        } catch (error: Exception) {
            if (shouldRecreateKeystoreKey(error)) {
                runCatching { keyStore.deleteEntry(alias) }
            } else {
                throw error
            }
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }
    }
}
