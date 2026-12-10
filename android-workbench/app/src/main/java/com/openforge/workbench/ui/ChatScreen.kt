package com.openforge.workbench.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.openforge.workbench.data.ExpertModes
import com.openforge.workbench.data.ModelPool
import com.openforge.workbench.data.Scaffolds

/**
 * v1.2.0 — the Claude-like chat. One screen, one conversation: the
 * assistant's replies read as plain text (not boxed cards), the user's
 * messages sit in a bubble on the right, and file proposals appear as
 * artifact cards with Accept / Reject — nothing is written until you
 * accept. Mode and model pickers sit in a single quiet row above the
 * composer, like Claude's model selector. The 6-tab bottom bar is gone;
 * Files, Preview, Tools, Platform and Connect live in the drawer.
 */
@Composable
fun ChatScreen(viewModel: WorkbenchViewModel, onOpenFiles: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var modeExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    val mode = ExpertModes.byId(viewModel.currentMode)

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            // Read at most ~9 KB: the snippet is capped at 8,000 chars,
            // and reading a whole file into memory first could OOM on a
            // large file (v1.2.2 hardening).
            val buf = CharArray(9000)
            val read = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.read(buf) } ?: -1
            val text = if (read > 0) String(buf, 0, read) else ""
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            val snippet = text.take(8000)
            viewModel.missionGoal = (viewModel.missionGoal + "\n\nAttached file $name:\n$snippet").trim()
        } catch (e: Exception) {
            viewModel.missionGoal = viewModel.missionGoal
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (viewModel.messages.isEmpty() && viewModel.proposals.isEmpty()) {
            // Claude-style empty state: greeting + suggestion chips.
            Text("How can I help?", style = MaterialTheme.typography.headlineMedium)
            Text(
                "OpenForge, on your phone. Describe what to build — the model proposes files, and nothing is written until you accept a proposal. Provider: ${viewModel.currentProvider} (NVIDIA wins only when an NVIDIA key is saved; otherwise OpenRouter MiniMax M3.1 Flash). Gemma models are excluded.",
                style = MaterialTheme.typography.bodyMedium,
            )
            listOf(
                "Build a small web app with an index.html page" to "Build a small web app with an index.html page, styled, with a working button",
                "Review this project and suggest fixes" to "Review the files in this project and propose fixes for any bugs you find",
                "Add a dark-mode toggle" to "Add a dark-mode toggle to the web app in this project",
                "Explain the code in this project" to "Explain the code in this project, file by file, in plain language",
            ).forEach { (label, goal) ->
                TextButton(onClick = { viewModel.missionGoal = goal; viewModel.runMission(goal) }) {
                    Text("› $label", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("Starter scaffolds", style = MaterialTheme.typography.titleMedium)
            Scaffolds.ALL.forEach { scaffold ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(scaffold.name, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { viewModel.applyScaffold(scaffold.id) }) { Text("Create") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // v1.2.2 — keys must be unique per item, not per content:
                // two identical messages (same text sent twice) or two
                // proposals for the same file crashed the app with a
                // duplicate-key exception. The index makes every key unique.
                itemsIndexed(viewModel.messages, key = { index, it -> "$index-${it.role}-${it.content.hashCode()}" }) { _, message ->
                    if (message.role == "user") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Card {
                                Text(message.content.take(2000), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "OpenForge · ${viewModel.currentModel.substringAfter("/").substringBefore(":")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(message.content.take(4000), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                itemsIndexed(viewModel.proposals, key = { index, it -> "$index-${it.path}" }) { _, proposal ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Artifact — ${proposal.path} [${proposal.status}]", style = MaterialTheme.typography.titleMedium)
                            Text(proposal.content.take(600), style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (proposal.status == "pending") {
                                    Button(onClick = { viewModel.acceptProposal(proposal) }) { Text("Accept") }
                                    TextButton(onClick = { viewModel.rejectProposal(proposal) }) { Text("Reject") }
                                }
                                TextButton(onClick = onOpenFiles) { Text("Open in Files") }
                            }
                        }
                    }
                }
            }
        }

        // Mode / model picker row (Claude-style model selector, compact).
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { modeExpanded = true }) { Text(mode.name) }
            DropdownMenu(expanded = modeExpanded, onDismissRequest = { modeExpanded = false }) {
                ExpertModes.ALL.forEach { m ->
                    DropdownMenuItem(text = { Text(m.name) }, onClick = { viewModel.selectMode(m.id); modeExpanded = false })
                }
            }
            TextButton(onClick = { modelExpanded = true }) {
                Text(viewModel.currentModel.substringAfter("/").substringBefore(":"))
            }
            DropdownMenu(expanded = modelExpanded, onDismissRequest = { modelExpanded = false }) {
                ModelPool.allowed().forEach { m ->
                    DropdownMenuItem(text = { Text(m) }, onClick = { viewModel.selectModel(m); modelExpanded = false })
                }
            }
        }

        if (viewModel.status.isNotBlank()) {
            Text(viewModel.status, style = MaterialTheme.typography.bodySmall)
            Text(viewModel.quotaText(), style = MaterialTheme.typography.bodySmall)
        }
        if (viewModel.busy) CircularProgressIndicator()

        // Composer: attach, text, send.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { attachLauncher.launch(arrayOf("text/*")) }) { Text("+") }
            OutlinedTextField(
                value = viewModel.missionGoal,
                onValueChange = { viewModel.missionGoal = it },
                label = { Text("Message OpenForge…") },
                modifier = Modifier.weight(1f),
                minLines = 1,
                maxLines = 5,
            )
            Button(
                onClick = { val goal = viewModel.missionGoal; viewModel.missionGoal = ""; viewModel.runMission(goal) },
                enabled = !viewModel.busy && viewModel.missionGoal.isNotBlank(),
            ) { Text("Send") }
        }
    }
}
