package com.codeair.mhe.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.codeair.mhe.R
import com.codeair.mhe.data.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Backup & Restore dialog: one password field. With a password the
 * backup is encrypted and includes API keys; without one it is a
 * plain file with projects, chats and settings only.
 */
@Composable
fun BackupRestoreDialog(onDismiss: () -> Unit, onRestored: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        BackupManager(context).createBackup(output, password.ifEmpty { null })
                    } ?: error("Could not open the file")
                }
            }
            busy = false
            status = result.fold(
                onSuccess = { context.getString(R.string.backup_done) },
                onFailure = { it.message ?: "Backup failed" },
            )
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        BackupManager(context).restoreBackup(input, password.ifEmpty { null })
                    } ?: error("Could not open the file")
                }
            }
            busy = false
            status = result.fold(
                onSuccess = {
                    onRestored()
                    context.getString(
                        R.string.restore_done,
                        it.projectsRestored, it.filesRestored, it.apiKeysRestored,
                    )
                },
                onFailure = { it.message ?: "Restore failed" },
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.backup_restore)) },
        text = {
            Column {
                Text(stringResource(R.string.backup_restore_note))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.backup_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                status?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = { createLauncher.launch("conzyx-backup.conzyx") },
            ) { Text(stringResource(R.string.create_backup)) }
        },
        dismissButton = {
            TextButton(
                enabled = !busy,
                onClick = { restoreLauncher.launch(arrayOf("*/*")) },
            ) { Text(stringResource(R.string.restore_backup)) }
        },
    )
}
