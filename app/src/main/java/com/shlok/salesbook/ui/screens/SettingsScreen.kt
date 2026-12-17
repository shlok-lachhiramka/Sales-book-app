package com.shlok.salesbook.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shlok.salesbook.BuildConfigInfo
import com.shlok.salesbook.data.Backup
import com.shlok.salesbook.data.DayBook
import com.shlok.salesbook.data.SaleEntry
import com.shlok.salesbook.data.VoiceLanguage
import com.shlok.salesbook.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date

@Composable
fun SettingsScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voice by vm.prefs.voice.collectAsState()
    val confirmVoice by vm.prefs.confirmVoice.collectAsState()
    val lastBackup by vm.prefs.lastBackup.collectAsState()

    var message by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<List<DayBook>, List<SaleEntry>>?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = runCatching {
                val (days, sales) = vm.snapshot()
                write(context, uri, Backup.toJson(days, sales))
                vm.prefs.markBackedUp()
                "Backup saved: ${sales.size} sales from ${days.size} days."
            }.getOrElse { "Could not save the backup: ${it.message}" }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            message = runCatching {
                val (_, sales) = vm.snapshot()
                write(context, uri, Backup.toCsv(sales))
                "Excel file saved with ${sales.size} sales."
            }.getOrElse { "Could not save the file: ${it.message}" }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { Backup.fromJson(read(context, uri)) }
                .onSuccess { pendingRestore = it }
                .onFailure { message = it.message ?: "Could not read that file." }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(4.dp, 4.dp, 4.dp, 12.dp))

        Section("Voice", Icons.Outlined.Mic) {
            Text("Language she speaks in", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VoiceLanguage.entries.forEach { lang ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.setVoice(lang) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = voice == lang, onClick = { vm.setVoice(lang) })
                    Text(lang.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Check before saving", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Show the form after speaking. Turn off to save straight away when item, amount and cash/online were all heard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = confirmVoice, onCheckedChange = { vm.prefs.setConfirmVoice(it) })
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                "Tip: for voice without internet, open Google app → Settings → Voice → Offline speech recognition, and download Hindi and English (India).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section("Backup & export", Icons.Outlined.Backup) {
            Text(
                if (lastBackup == 0L) "No backup saved yet."
                else "Last backup: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastBackup)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Save the backup file to Google Drive or WhatsApp it to yourself, so records are safe if the phone is lost.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            ActionRow(Icons.Outlined.Backup, "Save backup") { backupLauncher.launch("salesbook-backup-${LocalDate.now()}.json") }
            ActionRow(Icons.Outlined.Restore, "Restore from backup") { restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }
            ActionRow(Icons.Outlined.TableChart, "Export to Excel (CSV)") { csvLauncher.launch("salesbook-${LocalDate.now()}.csv") }
        }

        Section("About", Icons.Outlined.Info) {
            Text("Sales Book ${BuildConfigInfo.versionName(context)}", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Everything is stored only on this phone. No internet or account needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { message = null },
            icon = { Icon(Icons.Outlined.TaskAlt, null) },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } },
        )
    }

    pendingRestore?.let { (days, sales) ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore this backup?") },
            text = { Text("It has ${sales.size} sales from ${days.size} days. This will replace all records now on the phone.") },
            confirmButton = {
                Button(onClick = {
                    pendingRestore = null
                    scope.launch {
                        message = runCatching { vm.restoreAll(days, sales); "Backup restored." }
                            .getOrElse { "Restore failed: ${it.message}" }
                    }
                }) { Text("Replace and restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

private suspend fun write(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        ?: error("Could not open the file")
}

private suspend fun read(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        ?: error("Could not open the file")
}
