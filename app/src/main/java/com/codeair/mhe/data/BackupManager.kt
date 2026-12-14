package com.codeair.mhe.data

import android.content.Context
import android.content.SharedPreferences
import com.codeair.mhe.model.ProviderKind
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Backup file crypto. With a password the whole zip is AES-256-GCM
 * encrypted (PBKDF2-HMAC-SHA256, 120k rounds, random salt + IV).
 * Without a password the file is a plain zip and contains no secrets.
 */
object BackupCrypto {
    private val MAGIC = "CONZYXBK1".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val ITERATIONS = 120_000

    fun isEncrypted(header: ByteArray): Boolean =
        header.size >= MAGIC.size && header.copyOf(MAGIC.size).contentEquals(MAGIC)

    private fun key(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    fun encrypt(input: InputStream, output: OutputStream, password: String) {
        require(password.isNotEmpty()) { "Password is empty" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        output.write(MAGIC); output.write(salt); output.write(iv)
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            cipher.update(buffer, 0, read)?.let(output::write)
        }
        output.write(cipher.doFinal())
        output.flush()
    }

    fun decrypt(input: InputStream, output: OutputStream, password: String) {
        require(password.isNotEmpty()) { "This backup needs its password" }
        val header = ByteArray(MAGIC.size + SALT_BYTES + IV_BYTES)
        var offset = 0
        while (offset < header.size) {
            val read = input.read(header, offset, header.size - offset)
            require(read > 0) { "Backup file is damaged" }
            offset += read
        }
        require(isEncrypted(header)) { "Not an encrypted Conzyx backup" }
        val salt = header.copyOfRange(MAGIC.size, MAGIC.size + SALT_BYTES)
        val iv = header.copyOfRange(MAGIC.size + SALT_BYTES, header.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        val buffer = ByteArray(64 * 1024)
        try {
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                cipher.update(buffer, 0, read)?.let(output::write)
            }
            output.write(cipher.doFinal())
        } catch (error: Exception) {
            throw IllegalArgumentException("Wrong password or damaged backup", error)
        }
        output.flush()
    }
}

data class BackupRestoreResult(
    val projectsRestored: Int,
    val filesRestored: Int,
    val apiKeysRestored: Int,
)

/**
 * One-file backup of projects, chats and settings. API keys are only
 * included when a password encrypts the file. Restore never deletes
 * what is already here: a project whose id already exists comes back
 * as a copy with a new id.
 */
class BackupManager(private val context: Context) {

    fun createBackup(output: OutputStream, password: String?) {
        val zipFile = File.createTempFile("conzyx-backup", ".zip", context.cacheDir)
        try {
            ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
                val includesSecrets = !password.isNullOrEmpty()
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(
                    JSONObject()
                        .put("app", "Conzyx")
                        .put("backupVersion", 1)
                        .put("createdAtMillis", System.currentTimeMillis())
                        .put("encrypted", includesSecrets)
                        .put("includesSecrets", includesSecrets)
                        .toString().toByteArray(Charsets.UTF_8),
                )
                zip.closeEntry()
                writePrefs(zip, "pocket_preferences")
                writePrefs(zip, "custom_providers")
                if (includesSecrets) writeSecrets(zip)
                writeTree(zip, File(context.filesDir, "workspaces"), "files/workspaces")
                writeTree(zip, File(context.filesDir, "chats"), "files/chats")
            }
            zipFile.inputStream().buffered().use { input ->
                if (password.isNullOrEmpty()) input.copyTo(output)
                else BackupCrypto.encrypt(input, output, password)
            }
        } finally {
            zipFile.delete()
        }
    }

    fun restoreBackup(input: InputStream, password: String?): BackupRestoreResult {
        val rawFile = File.createTempFile("conzyx-restore-raw", ".bin", context.cacheDir)
        val zipFile = File.createTempFile("conzyx-restore", ".zip", context.cacheDir)
        try {
            rawFile.outputStream().buffered().use { input.copyTo(it) }
            val header = ByteArray(16)
            rawFile.inputStream().use { it.read(header) }
            if (BackupCrypto.isEncrypted(header)) {
                rawFile.inputStream().buffered().use { encrypted ->
                    zipFile.outputStream().buffered().use { plain ->
                        BackupCrypto.decrypt(encrypted, plain, password.orEmpty())
                    }
                }
            } else {
                rawFile.copyTo(zipFile, overwrite = true)
            }
            return restoreZip(zipFile)
        } finally {
            rawFile.delete(); zipFile.delete()
        }
    }

    private fun restoreZip(zipFile: File): BackupRestoreResult {
        // First pass: read prefs + secrets, decide project id remapping.
        var prefsJson: JSONObject? = null
        var customProvidersJson: JSONObject? = null
        var secretsJson: JSONObject? = null
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "prefs/pocket_preferences.json" -> prefsJson = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    "prefs/custom_providers.json" -> customProvidersJson = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    "secrets/api_keys.json" -> secretsJson = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    "manifest.json" -> {
                        val manifest = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                        require(manifest.optString("app") == "Conzyx") { "Not a Conzyx backup" }
                    }
                }
                entry = zip.nextEntry
            }
        }
        val appPrefs = AppPreferences(context)
        val existingIds = appPrefs.loadProjects().map { it.id }.toMutableSet()
        val idRemap = mutableMapOf<String, String>()
        var projectsRestored = 0
        prefsJson?.let { prefs ->
            val projectsRaw = prefs.optJSONObject("projects_json")?.optString("value").orEmpty()
            if (projectsRaw.isNotBlank()) {
                val restored = JSONArray(projectsRaw)
                val merged = JSONArray()
                appPrefs.loadProjects().forEach { existing ->
                    merged.put(
                        JSONObject()
                            .put("id", existing.id).put("name", existing.name)
                            .put("description", existing.description).put("language", existing.language)
                            .put("slug", existing.slug).put("rootPath", existing.rootPath)
                            .put("updatedAtMillis", existing.updatedAtMillis).put("kind", existing.kind.name)
                            .put("defaultBranch", existing.defaultBranch)
                            .put("autoCheckpoints", existing.autoCheckpoints)
                            .put("skillTemplate", existing.skillTemplate),
                    )
                }
                for (i in 0 until restored.length()) {
                    val project = restored.optJSONObject(i) ?: continue
                    val oldId = project.optString("id")
                    if (oldId.isBlank()) continue
                    val newId = if (oldId in existingIds) UUID.randomUUID().toString() else oldId
                    idRemap[oldId] = newId
                    existingIds += newId
                    project.put("id", newId)
                    if (newId != oldId) {
                        project.put("name", project.optString("name").ifBlank { "Project" } + " (restored)")
                        project.put("slug", project.optString("slug") + "-restored-" + newId.take(6))
                    }
                    merged.put(project)
                    projectsRestored++
                }
                prefs.put("projects_json", JSONObject().put("type", "string").put("value", merged.toString()))
            }
            applyPrefs("pocket_preferences", prefs)
        }
        customProvidersJson?.let { applyPrefs("custom_providers", it) }

        // Second pass: files, with project folders remapped to copies.
        var filesRestored = 0
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && (name.startsWith("files/workspaces/") || name.startsWith("files/chats/"))) {
                    val relative = name.removePrefix("files/")
                    val parts = relative.split("/", limit = 3)
                    if (parts.size == 3 && parts[2].isNotBlank() && !relative.contains("..")) {
                        val projectId = idRemap[parts[1]] ?: parts[1]
                        val target = File(context.filesDir, "${parts[0]}/$projectId/${parts[2]}")
                        val canonicalBase = File(context.filesDir, parts[0]).canonicalPath
                        if (target.canonicalPath.startsWith(canonicalBase)) {
                            target.parentFile?.mkdirs()
                            target.outputStream().buffered().use { out -> zip.copyTo(out) }
                            filesRestored++
                        }
                    }
                }
                entry = zip.nextEntry
            }
        }

        var apiKeysRestored = 0
        secretsJson?.let { secrets ->
            val vault = ApiKeyVault(context)
            val providers = secrets.optJSONArray("providers") ?: JSONArray()
            for (i in 0 until providers.length()) {
                val provider = providers.optJSONObject(i) ?: continue
                val providerId = provider.optString("providerId")
                if (providerId.isBlank()) continue
                val keys = provider.optJSONArray("keys") ?: continue
                for (j in 0 until keys.length()) {
                    val key = keys.optJSONObject(j) ?: continue
                    val secret = key.optString("secret")
                    if (secret.isBlank()) continue
                    runCatching {
                        vault.add(providerId, key.optString("name").ifBlank { "Restored key" }, secret)
                        apiKeysRestored++
                    }
                }
            }
        }
        return BackupRestoreResult(projectsRestored, filesRestored, apiKeysRestored)
    }

    private fun writePrefs(zip: ZipOutputStream, name: String) {
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val json = JSONObject()
        prefs.all.forEach { (key, value) ->
            val entry = when (value) {
                is String -> JSONObject().put("type", "string").put("value", value)
                is Boolean -> JSONObject().put("type", "boolean").put("value", value)
                is Int -> JSONObject().put("type", "int").put("value", value)
                is Long -> JSONObject().put("type", "long").put("value", value)
                is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
                is Set<*> -> JSONObject().put("type", "stringSet")
                    .put("value", JSONArray(value.map { it.toString() }))
                else -> null
            }
            if (entry != null) json.put(key, entry)
        }
        zip.putNextEntry(ZipEntry("prefs/$name.json"))
        zip.write(json.toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun applyPrefs(name: String, json: JSONObject) {
        val editor: SharedPreferences.Editor =
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
        json.keys().forEach { key ->
            val entry = json.optJSONObject(key) ?: return@forEach
            when (entry.optString("type")) {
                "string" -> editor.putString(key, entry.optString("value"))
                "boolean" -> editor.putBoolean(key, entry.optBoolean("value"))
                "int" -> editor.putInt(key, entry.optInt("value"))
                "long" -> editor.putLong(key, entry.optLong("value"))
                "float" -> editor.putFloat(key, entry.optDouble("value").toFloat())
                "stringSet" -> {
                    val array = entry.optJSONArray("value") ?: JSONArray()
                    editor.putStringSet(key, (0 until array.length()).map { array.optString(it) }.toSet())
                }
            }
        }
        editor.commit()
    }

    private fun writeSecrets(zip: ZipOutputStream) {
        val vault = ApiKeyVault(context)
        val providers = JSONArray()
        ProviderKind.entries.forEach { kind ->
            val credentials = runCatching { vault.credentials(kind.name) }.getOrDefault(emptyList())
            if (credentials.isEmpty()) return@forEach
            val keys = JSONArray()
            credentials.forEach { credential ->
                keys.put(JSONObject().put("name", credential.name).put("secret", credential.secret))
            }
            providers.put(JSONObject().put("providerId", kind.name).put("keys", keys))
        }
        zip.putNextEntry(ZipEntry("secrets/api_keys.json"))
        zip.write(JSONObject().put("providers", providers).toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun writeTree(zip: ZipOutputStream, root: File, prefix: String) {
        if (!root.isDirectory) return
        root.walkTopDown().forEach { file ->
            if (!file.isFile) return@forEach
            // Never follow symlinks out of the app sandbox.
            if (file.canonicalPath != file.absolutePath &&
                !file.canonicalPath.startsWith(root.canonicalPath)
            ) return@forEach
            val relative = file.relativeTo(root).path.replace(File.separatorChar, '/')
            zip.putNextEntry(ZipEntry("$prefix/$relative"))
            file.inputStream().buffered().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}
