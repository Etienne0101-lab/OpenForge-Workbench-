package com.openforge.workbench.ui

import android.webkit.WebView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

private enum class Screen { Chat, Files, Preview, Tools, Connect, Platform }

/**
 * v1.2.0 — Claude-like navigation. The 6-tab bottom bar (cramped on a
 * phone, and the reason the Mission screen was buried under chrome) is
 * gone. The chat is the home screen; everything else — Files, Preview,
 * Tools, Platform, Connect — lives in the drawer, alongside the
 * persisted conversation list with search and New Chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkbenchApp(viewModel: WorkbenchViewModel = viewModel()) {
    var screen by remember { mutableStateOf(Screen.Chat) }
    var search by remember { mutableStateOf("") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val closeDrawer = { scope.launch { drawerState.close() } }

    val title = when (screen) {
        Screen.Chat -> viewModel.conversations.firstOrNull { it.id == viewModel.currentConversationId }?.title?.takeIf { it != "New chat" } ?: "OpenForge"
        Screen.Files -> "Files"
        Screen.Preview -> "Preview"
        Screen.Tools -> "Tools"
        Screen.Connect -> "Connect"
        Screen.Platform -> "Platform"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OpenForge", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = { viewModel.newChat(); screen = Screen.Chat; closeDrawer() }, modifier = Modifier.fillMaxWidth()) { Text("New chat") }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search chats") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Chats", style = MaterialTheme.typography.titleMedium)
                    val filtered = viewModel.conversations.filter {
                        search.isBlank() || it.title.contains(search, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) Text("No chats yet.", style = MaterialTheme.typography.bodySmall)
                    filtered.forEach { convo ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(
                                onClick = { viewModel.selectConversation(convo.id); screen = Screen.Chat; closeDrawer() },
                                modifier = Modifier.weight(1f),
                            ) { Text(convo.title, style = MaterialTheme.typography.bodyMedium) }
                            TextButton(onClick = { viewModel.deleteConversation(convo.id) }) { Text("Delete") }
                        }
                    }
                    Text("Workbench", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        Screen.Files to "Files", Screen.Preview to "Preview", Screen.Tools to "Tools",
                        Screen.Platform to "Platform", Screen.Connect to "Connect",
                    ).forEach { (target, label) ->
                        TextButton(onClick = { screen = target; closeDrawer() }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                    }
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = { TextButton(onClick = { scope.launch { drawerState.open() } }) { Text("Menu") } },
                    actions = {
                        if (screen == Screen.Chat) {
                            TextButton(onClick = { viewModel.newChat() }) { Text("New") }
                        }
                    },
                )
            },
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                when (screen) {
                    Screen.Chat -> ChatScreen(viewModel, onOpenFiles = { screen = Screen.Files })
                    Screen.Files -> FilesScreen(viewModel)
                    Screen.Preview -> PreviewScreen(viewModel)
                    Screen.Tools -> ToolsScreen(viewModel)
                    Screen.Connect -> ConnectScreen(viewModel)
                    Screen.Platform -> PlatformScreen(viewModel, onGoToMission = { screen = Screen.Chat })
                }
            }
        }
    }
}

@Composable
private fun FilesScreen(viewModel: WorkbenchViewModel) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var editorText by remember { mutableStateOf("") }
    val context = LocalContext.current

    Text("Project: ${viewModel.settings.projectName}", style = MaterialTheme.typography.titleLarge)
    Text(
        "Files live in the app's private project folder. Use Connect to pick a device or Drive folder to export to.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text("Repo map", style = MaterialTheme.typography.titleMedium)
    Text(viewModel.repoMap(), style = MaterialTheme.typography.bodySmall)

    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(viewModel.files, key = { it.path }) { file ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (file.isDir) "${file.path}/" else "${file.path} (${file.size} bytes)")
                    if (!file.isDir) {
                        Row {
                            TextButton(onClick = { selectedPath = file.path; editorText = viewModel.readFile(file.path) }) { Text("Edit") }
                            TextButton(onClick = { viewModel.deleteFile(file.path) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    selectedPath?.let { path ->
        Text("Editing: $path", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = editorText,
            onValueChange = { editorText = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 8,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.saveFile(path, editorText) }) { Text("Save") }
            TextButton(onClick = { viewModel.exportToConnectedFolder(context, path.substringAfterLast('/'), editorText) }) { Text("Export to folder") }
            TextButton(onClick = { selectedPath = null }) { Text("Close") }
        }
        Text("GitHub push for this file is on the Tools tab.", style = MaterialTheme.typography.bodySmall)
    }
    }
}

@Composable
private fun PreviewScreen(viewModel: WorkbenchViewModel) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val html = viewModel.readFile("index.html")
    Text("Live preview", style = MaterialTheme.typography.titleLarge)
    Text(
        "Sandboxed preview of index.html from this project. JavaScript runs in the preview only; " +
            "the preview cannot reach the app's stored keys or files.",
        style = MaterialTheme.typography.bodyMedium,
    )
    if (html.isBlank()) {
        Text("No index.html in this project yet. Create the Web starter scaffold from the chat, or ask the model to build one.")
    } else {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                }
            },
            update = { webView ->
                webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "utf-8", null)
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
    }
}
