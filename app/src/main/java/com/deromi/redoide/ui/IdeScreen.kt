package com.deromi.redoide.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deromi.redoide.billing.BillingManager
import com.deromi.redoide.console.ConsoleEngine
import com.deromi.redoide.console.ConsoleLine
import com.deromi.redoide.data.IdeRepository
import com.deromi.redoide.data.IdeSettings
import com.deromi.redoide.data.LanguageSpec
import com.deromi.redoide.data.ProjectFile
import com.deromi.redoide.editor.CodeEditorView
import com.deromi.redoide.premium.ErrorHealer
import com.deromi.redoide.premium.HealSuggestion
import com.deromi.redoide.premium.TimeTravelManager
import com.deromi.redoide.premium.XRayVisualizer
import com.deromi.redoide.ui.components.ConsolePanel
import com.deromi.redoide.ui.components.FileExplorerDrawer
import com.deromi.redoide.ui.components.PremiumPaywallSheet
import com.deromi.redoide.ui.components.SymbolBar
import com.deromi.redoide.ui.screens.PluginsAndThemesSheet
import com.deromi.redoide.ui.screens.SettingsSheet
import com.deromi.redoide.ui.screens.WelcomeAndProjectSetupScreen
import com.deromi.redoide.ui.theme.IdeThemes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeScreen(
    repository: IdeRepository,
    consoleEngine: ConsoleEngine,
    billingManager: BillingManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var settings by remember { mutableStateOf(IdeSettings()) }
    val theme = remember(settings.themeId) {
        IdeThemes.all.firstOrNull { it.id == settings.themeId } ?: IdeThemes.GitHubDark
    }

    var inIde by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf(repository.listFiles()) }
    var activeFile by remember { mutableStateOf(files.firstOrNull()) }
    var editorValue by remember(activeFile?.path) {
        mutableStateOf(TextFieldValue(activeFile?.content ?: ""))
    }

    val consoleLines = remember {
        mutableStateListOf(
            ConsoleLine("RedoIDE Console готова. Введите 'help' или 'pip install <pkg>'.", isSystem = true)
        )
    }
    var showConsole by remember { mutableStateOf(false) }
    var showPaywall by remember { mutableStateOf(false) }
    var showPluginsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTimeTravel by remember { mutableStateOf(false) }
    var showXRay by remember { mutableStateOf(false) }
    var healSuggestion by remember { mutableStateOf<HealSuggestion?>(null) }

    val timeTravelManager = remember { TimeTravelManager() }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "opened.py"
            val imported = repository.createFile(name).copy(content = content)
            repository.saveFile(imported)
            files = repository.listFiles()
            activeFile = imported
            editorValue = TextFieldValue(content)
            inIde = true
        }
    }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            consoleLines.add(ConsoleLine("Открыта папка: ${uri.path}", isSystem = true))
            files = repository.listFiles()
            activeFile = files.firstOrNull()
            editorValue = TextFieldValue(activeFile?.content ?: "")
            inIde = true
        }
    }
    val isPremium by billingManager.isPremium.collectAsState()
    val priceText by billingManager.priceText.collectAsState()
    val billingStatus by billingManager.statusMessage.collectAsState()

    fun updateActiveCode(newValue: TextFieldValue) {
        editorValue = newValue
        activeFile?.let { file ->
            val updated = file.copy(content = newValue.text, isDirty = true)
            activeFile = updated
            if (settings.autoSave) {
                repository.saveFile(updated)
            }
            timeTravelManager.recordSnapshot(updated.path, newValue.text)
        }
    }

    AnimatedContent(
        targetState = inIde,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "root_screen"
    ) { isIdeOpen ->
        if (!isIdeOpen) {
            WelcomeAndProjectSetupScreen(
                theme = theme,
                hasExistingProject = repository.hasFiles(),
                onOpenExisting = {
                    files = repository.listFiles()
                    activeFile = files.firstOrNull()
                    editorValue = TextFieldValue(activeFile?.content ?: "")
                    inIde = true
                },
                onOpenSingleFile = { openFileLauncher.launch(arrayOf("*/*")) },
                onOpenFolder = { openFolderLauncher.launch(null) },
                onCreateProject = { _, lang ->
                    val entry = repository.createProject("Project", lang)
                    files = repository.listFiles()
                    activeFile = entry
                    editorValue = TextFieldValue(entry.content)
                    inIde = true
                }
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    FileExplorerDrawer(
                        files = files,
                        activeFile = activeFile,
                        onSelectFile = { selected ->
                            activeFile = selected
                            editorValue = TextFieldValue(selected.content)
                            scope.launch { drawerState.close() }
                        },
                        onCreateFile = { name ->
                            val created = repository.createFile(name)
                            files = repository.listFiles()
                            activeFile = created
                            editorValue = TextFieldValue(created.content)
                            scope.launch { drawerState.close() }
                        },
                        onDeleteFile = { target ->
                            repository.deleteFile(target)
                            files = repository.listFiles()
                            if (activeFile?.path == target.path) {
                                activeFile = files.firstOrNull()
                                editorValue = TextFieldValue(activeFile?.content ?: "")
                            }
                        }
                    )
                }
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = theme.surface,
                                titleContentColor = theme.text
                            ),
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Files", tint = theme.text)
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = activeFile?.name ?: "RedoIDE",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = activeFile?.language?.displayName ?: "",
                                        fontSize = 11.sp,
                                        color = theme.mutedText
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { showPluginsSheet = true }) {
                                    Icon(Icons.Default.Extension, contentDescription = "Plugins & Themes", tint = theme.primary)
                                }
                                IconButton(onClick = { showSettingsSheet = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = theme.mutedText)
                                }
                                IconButton(onClick = {
                                    if (isPremium) showTimeTravel = !showTimeTravel else showPaywall = true
                                }) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = "Time Travel",
                                        tint = if (showTimeTravel) theme.accent else theme.mutedText
                                    )
                                }
                                IconButton(onClick = {
                                    if (isPremium) showXRay = !showXRay else showPaywall = true
                                }) {
                                    Icon(
                                        Icons.Default.Visibility,
                                        contentDescription = "X-Ray",
                                        tint = if (showXRay) theme.accent else theme.mutedText
                                    )
                                }
                                IconButton(onClick = { showPaywall = true }) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "Premium",
                                        tint = if (isPremium) theme.accent else Color(0xFFF0883E)
                                    )
                                }
                                IconButton(onClick = { showConsole = !showConsole }) {
                                    Icon(
                                        Icons.Default.Terminal,
                                        contentDescription = "Console",
                                        tint = if (showConsole) theme.primary else theme.mutedText
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val file = activeFile ?: return@IconButton
                                        showConsole = true
                                        healSuggestion = null
                                        scope.launch {
                                            consoleEngine.runCode(file.language, editorValue.text, file.name) { line ->
                                                consoleLines.add(line)
                                                if (line.isError) {
                                                    healSuggestion = ErrorHealer.suggestFix(line.text, editorValue.text)
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Run", tint = Color(0xFF3FB950))
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(theme.background)
                    ) {
                        AnimatedVisibility(
                            visible = showTimeTravel && isPremium && activeFile != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val snapshots = timeTravelManager.getSnapshots(activeFile!!.path)
                            if (snapshots.isNotEmpty()) {
                                var sliderPos by remember(snapshots.size) {
                                    mutableFloatStateOf((snapshots.size - 1).toFloat())
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(theme.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    val idx = sliderPos.toInt().coerceIn(0, snapshots.lastIndex)
                                    Text(
                                        text = "Машина времени: снимок #${snapshots[idx].id} (${snapshots[idx].formattedTime()})",
                                        color = theme.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Slider(
                                        value = sliderPos,
                                        onValueChange = { pos ->
                                            sliderPos = pos
                                            val snap = snapshots[pos.toInt().coerceIn(0, snapshots.lastIndex)]
                                            editorValue = TextFieldValue(snap.code)
                                        },
                                        valueRange = 0f..snapshots.lastIndex.toFloat().coerceAtLeast(0f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = theme.accent,
                                            activeTrackColor = theme.accent
                                        )
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showXRay && isPremium && activeFile != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val nodes = remember(editorValue.text, activeFile?.language) {
                                XRayVisualizer.analyze(editorValue.text, activeFile!!.language)
                            }
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(theme.surface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(nodes) { node ->
                                    Column(
                                        modifier = Modifier
                                            .background(theme.surfaceVariant, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${node.kind} • L${node.line}",
                                            color = theme.accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "${node.name} ${node.detail}",
                                            color = theme.text,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            CodeEditorView(
                                value = editorValue,
                                language = activeFile?.language ?: LanguageSpec.PYTHON,
                                theme = theme,
                                settings = settings,
                                onValueChange = { updateActiveCode(it) }
                            )
                        }

                        SymbolBar(
                            onInsertSymbol = { sym ->
                                val text = editorValue.text
                                val sel = editorValue.selection
                                val start = sel.start.coerceIn(0, text.length)
                                val end = sel.end.coerceIn(0, text.length)
                                val newText = text.replaceRange(minOf(start, end), maxOf(start, end), sym)
                                val newCursor = minOf(start, end) + sym.length
                                updateActiveCode(TextFieldValue(newText, TextRange(newCursor)))
                            }
                        )

                        AnimatedVisibility(
                            visible = showConsole,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            ConsolePanel(
                                lines = consoleLines,
                                healSuggestion = healSuggestion,
                                isPremium = isPremium,
                                onExecuteCommand = { cmd ->
                                    if (cmd.trim().equals("clear", ignoreCase = true)) {
                                        consoleLines.clear()
                                    } else {
                                        scope.launch {
                                            consoleEngine.executeCommand(cmd, activeFile) { line ->
                                                consoleLines.add(line)
                                                if (line.isError) {
                                                    healSuggestion = ErrorHealer.suggestFix(line.text, editorValue.text)
                                                }
                                            }
                                        }
                                    }
                                },
                                onApplyHeal = { suggestion ->
                                    updateActiveCode(TextFieldValue(suggestion.patchedCode))
                                    healSuggestion = null
                                    consoleLines.add(ConsoleLine("✓ Авто-лечение применено: ${suggestion.title}", isSystem = true))
                                },
                                onClear = { consoleLines.clear() },
                                onClose = { showConsole = false },
                                modifier = Modifier.height(240.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPluginsSheet) {
        PluginsAndThemesSheet(
            settings = settings,
            theme = theme,
            onSelectTheme = { themeId -> settings = settings.copy(themeId = themeId) },
            onToggleLanguagePlugin = { lang, enabled ->
                val updated = if (enabled) settings.enabledLanguages + lang else settings.enabledLanguages - lang
                settings = settings.copy(enabledLanguages = updated)
            },
            onDismiss = { showPluginsSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            theme = theme,
            onUpdateSettings = { settings = it },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showPaywall) {
        PremiumPaywallSheet(
            priceText = priceText,
            isPremium = isPremium,
            statusMessage = billingStatus,
            onSubscribeClick = {
                val activity = context as? Activity
                if (activity != null) {
                    billingManager.launchWeeklySubscription(activity)
                }
            },
            onSubscribeRuStoreClick = {
                val activity = context as? Activity
                if (activity != null) {
                    billingManager.launchRuStoreSubscription(activity)
                }
            },
            onDismiss = {
                billingManager.clearStatusMessage()
                showPaywall = false
            }
        )
    }
}
