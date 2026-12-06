package com.deromi.redoide.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.Alignment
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
    var showConsole by remember { mutableStateOf(true) }
    var showPaywall by remember { mutableStateOf(false) }
    var showTimeTravel by remember { mutableStateOf(false) }
    var showXRay by remember { mutableStateOf(false) }
    var healSuggestion by remember { mutableStateOf<HealSuggestion?>(null) }

    val timeTravelManager = remember { TimeTravelManager() }
    val isPremium by billingManager.isPremium.collectAsState()
    val priceText by billingManager.priceText.collectAsState()
    val billingStatus by billingManager.statusMessage.collectAsState()

    fun updateActiveCode(newValue: TextFieldValue) {
        editorValue = newValue
        activeFile?.let { file ->
            val updated = file.copy(content = newValue.text, isDirty = true)
            activeFile = updated
            repository.saveFile(updated)
            timeTravelManager.recordSnapshot(updated.path, newValue.text)
        }
    }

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
                        containerColor = Color(0xFF161B22),
                        titleContentColor = Color(0xFFE6EDF3)
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Files", tint = Color(0xFFE6EDF3))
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
                                color = Color(0xFF8B949E)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (isPremium) showTimeTravel = !showTimeTravel else showPaywall = true
                        }) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = "Time Travel",
                                tint = if (showTimeTravel) Color(0xFFD2A8FF) else Color(0xFF8B949E)
                            )
                        }
                        IconButton(onClick = {
                            if (isPremium) showXRay = !showXRay else showPaywall = true
                        }) {
                            Icon(
                                Icons.Default.Visibility,
                                contentDescription = "X-Ray",
                                tint = if (showXRay) Color(0xFFD2A8FF) else Color(0xFF8B949E)
                            )
                        }
                        IconButton(onClick = { showPaywall = true }) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Premium",
                                tint = if (isPremium) Color(0xFFD2A8FF) else Color(0xFFF0883E)
                            )
                        }
                        IconButton(onClick = { showConsole = !showConsole }) {
                            Icon(
                                Icons.Default.Terminal,
                                contentDescription = "Console",
                                tint = if (showConsole) Color(0xFF58A6FF) else Color(0xFF8B949E)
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
                    .background(Color(0xFF0D1117))
            ) {
                // Time-Travel Bar (Premium)
                if (showTimeTravel && isPremium && activeFile != null) {
                    val snapshots = timeTravelManager.getSnapshots(activeFile!!.path)
                    if (snapshots.isNotEmpty()) {
                        var sliderPos by remember(snapshots.size) {
                            mutableFloatStateOf((snapshots.size - 1).toFloat())
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1F162B))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            val idx = sliderPos.toInt().coerceIn(0, snapshots.lastIndex)
                            Text(
                                text = "Машина времени: снимок #${snapshots[idx].id} (${snapshots[idx].formattedTime()})",
                                color = Color(0xFFD2A8FF),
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
                                    thumbColor = Color(0xFFD2A8FF),
                                    activeTrackColor = Color(0xFFD2A8FF)
                                )
                            )
                        }
                    }
                }

                // X-Ray Visualizer Bar (Premium)
                if (showXRay && isPremium && activeFile != null) {
                    val nodes = remember(editorValue.text, activeFile?.language) {
                        XRayVisualizer.analyze(editorValue.text, activeFile!!.language)
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF161B22))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(nodes) { node ->
                            Column(
                                modifier = Modifier
                                    .background(Color(0xFF21262D), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${node.kind} • L${node.line}",
                                    color = Color(0xFFD2A8FF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${node.name} ${node.detail}",
                                    color = Color(0xFFE6EDF3),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Code Editor
                Box(modifier = Modifier.weight(1f)) {
                    CodeEditorView(
                        value = editorValue,
                        language = activeFile?.language ?: com.deromi.redoide.data.LanguageSpec.PYTHON,
                        onValueChange = { updateActiveCode(it) }
                    )
                }

                // Quick Symbol Bar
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

                // Console Panel
                if (showConsole) {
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
            onDismiss = {
                billingManager.clearStatusMessage()
                showPaywall = false
            }
        )
    }
}
