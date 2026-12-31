package ai.skydive.agent.universe

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ai.skydive.agent.core.AgentMode
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.permissions.SkydivePermissionsState
import ai.skydive.agent.overlay.JarvisRobotView
import ai.skydive.agent.service.VoiceOrbState
import kotlinx.coroutines.launch
import java.util.Locale

enum class UniverseRoute(val title: String) {
    GRID("All Modules"),
    AGENTS("K — Agent Universe"),
    STUDIOS("Universe Studios"),
    TODAY("Today & Routines"),
    VISION("Vision & Screenshots"),
    VAULT("Smart Vault & Memory"),
    SYSTEM("System & Diagnostics"),
    DISK("Disk & Model Manager"),
    MCP("MCP & Companion Hub"),
    PROMPTS("Prompt Library"),
    MODE("Theme & Mode Studio")
}

private val CardBg = Color(0xCC12142B)
private val NeonCyan = Color(0xFF38BDF8)
private val NeonPurple = Color(0xFFA855F7)
private val NeonPink = Color(0xFFE879F9)
private val NeonGreen = Color(0xFF34D399)
private val NeonAmber = Color(0xFFFBBF24)
private val NeonRed = Color(0xFFFB7185)
private val TextMain = Color(0xFFF8FAFC)
private val TextSub = Color(0xFFB6C2E2)

@Composable
fun UniverseModalShell(
    route: UniverseRoute,
    onBack: () -> Unit,
    onNavigate: (UniverseRoute) -> Unit,
    onOpenClassicSettings: () -> Unit,
    onOpenAutomationStudio: () -> Unit,
    onSendToK: (String) -> Unit,
    onSelectCharacter: (String) -> Unit,
    currentCharacterId: String,
    currentMode: AgentMode,
    onSelectMode: (AgentMode) -> Unit,
    currentTheme: UniverseThemeId,
    onSelectTheme: (UniverseThemeId) -> Unit,
    telemetry: UniverseTelemetry,
    permissions: SkydivePermissionsState,
    onSpeakText: (String) -> Unit
) {
    val bgBrush = when (currentTheme) {
        UniverseThemeId.COSMIC_K -> Brush.verticalGradient(listOf(Color(0xFF0E1028), Color(0xFF17133B), Color(0xFF0A0D20)))
        UniverseThemeId.FRUTIGER_AERO -> Brush.verticalGradient(listOf(Color(0xFF072235), Color(0xFF0B3A53), Color(0xFF051924)))
        UniverseThemeId.NEBULA_GLASS -> Brush.verticalGradient(listOf(Color(0xFF060B1E), Color(0xFF1A1440), Color(0xFF080E20)))
        UniverseThemeId.OBSIDIAN_OLED -> Brush.verticalGradient(listOf(Color(0xFF020308), Color(0xFF060812), Color(0xFF000000)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Unified Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(route.title, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("AI UNIVERSE · K", color = NeonCyan, fontSize = 11.sp)
            }
            if (route != UniverseRoute.GRID) {
                IconButton(
                    onClick = { onNavigate(UniverseRoute.GRID) },
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0x28A855F7))
                ) {
                    Icon(Icons.Default.GridView, contentDescription = "All Modules", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (route) {
                UniverseRoute.GRID -> UniverseGridScreen(onNavigate, onOpenClassicSettings, onOpenAutomationStudio)
                UniverseRoute.AGENTS -> AgentUniverseScreen(onSendToK)
                UniverseRoute.STUDIOS -> UniverseStudiosScreen(currentCharacterId, onSelectCharacter, onSpeakText)
                UniverseRoute.TODAY -> TodayRoutinesScreen(onSendToK)
                UniverseRoute.VISION -> VisionProfilesScreen()
                UniverseRoute.VAULT -> SmartVaultScreen(onSendToK)
                UniverseRoute.SYSTEM -> SystemDiagnosticsScreen(telemetry, permissions, onOpenClassicSettings)
                UniverseRoute.DISK -> DiskModelManagerScreen(telemetry)
                UniverseRoute.MCP -> McpCompanionHubScreen()
                UniverseRoute.PROMPTS -> PromptLibraryScreen(onSendToK)
                UniverseRoute.MODE -> ThemeModeStudioScreen(currentTheme, onSelectTheme, currentMode, onSelectMode, onOpenClassicSettings)
            }
        }
    }
}

// ============================================================================
// 1. ALL MODULES GRID HUB
// ============================================================================

@Composable
private fun UniverseGridScreen(
    onNavigate: (UniverseRoute) -> Unit,
    onOpenClassicSettings: () -> Unit,
    onOpenAutomationStudio: () -> Unit
) {
    val tiles = listOf(
        Triple(UniverseRoute.AGENTS, Icons.Default.Groups, "308 Agents (298 Agency + 10 Auto)"),
        Triple(UniverseRoute.STUDIOS, Icons.Default.AutoAwesome, "3D · Voice · STT · Video · SFX"),
        Triple(UniverseRoute.TODAY, Icons.Default.CalendarToday, "Orbit Routines & ITACHI Planner"),
        Triple(UniverseRoute.VISION, Icons.Default.Visibility, "Kocur Multi-Image Gemini Vision"),
        Triple(UniverseRoute.VAULT, Icons.Default.Inventory2, "Smart Vault & Markdown Memory"),
        Triple(UniverseRoute.MCP, Icons.Default.Hub, "CodeGraph · REA · Desktop MCP"),
        Triple(UniverseRoute.SYSTEM, Icons.Default.Memory, "Live Telemetry & Permissions"),
        Triple(UniverseRoute.DISK, Icons.Default.Storage, "Models · 69 STT · Assets"),
        Triple(UniverseRoute.PROMPTS, Icons.Default.LibraryBooks, "Open-Jarvis & Cross-Repo Prompts"),
        Triple(UniverseRoute.MODE, Icons.Default.Palette, "Cosmic · Frutiger Aero · Mode")
    )

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "All 15 repositories integrated natively into one standalone app — zero external repo installs required.",
                color = TextSub,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(tiles.chunked(2)) { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (target, icon, sub) ->
                    Surface(
                        color = CardBg,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonPurple.copy(0.6f), NeonCyan.copy(0.45f)))),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(target) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x3338BDF8)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(target.title.removePrefix("K — "), color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(sub, color = TextSub, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenAutomationStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Bolt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Screen Control", fontSize = 12.sp)
                }
                Button(
                    onClick = onOpenClassicSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A5F)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Settings, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("API Key & Perms", fontSize = 12.sp)
                }
            }
        }
    }
}

// ============================================================================
// 2. K — AGENT UNIVERSE (298 Agency Agents + 10 Autonomous Agents + Chaining)
// ============================================================================

@Composable
private fun AgentUniverseScreen(onSendToK: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allAgents = remember { UniverseAssets.loadAllAgents(context) }
    var search by remember { mutableStateOf("") }
    var selectedDiv by remember { mutableStateOf("All") }
    var selectedIds by remember { mutableStateOf(setOf("auto:deepx_screen", "auto:openjarvis_healer")) }
    var taskInput by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<MultiAgentStepResult>>(emptyList()) }
    var activeChatAgent by remember { mutableStateOf<AgencyAgent?>(null) }

    val divisions = remember(allAgents) {
        listOf("All", "Autonomous") + allAgents
            .filter { !it.isAutonomous }
            .map { it.divisionLabel }
            .distinct()
            .sorted()
    }

    val filtered = remember(allAgents, search, selectedDiv) {
        allAgents.filter { a ->
            val matchDiv = when (selectedDiv) {
                "All" -> true
                "Autonomous" -> a.isAutonomous
                else -> a.divisionLabel == selectedDiv
            }
            val q = search.trim().lowercase()
            val matchQ = q.isEmpty() ||
                a.name.lowercase().contains(q) ||
                a.description.lowercase().contains(q) ||
                a.divisionLabel.lowercase().contains(q) ||
                a.source.lowercase().contains(q)
            matchDiv && matchQ
        }
    }

    if (activeChatAgent != null) {
        SingleAgentChatSheet(
            agent = activeChatAgent!!,
            onClose = { activeChatAgent = null }
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = CardBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonPurple.copy(0.55f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Multi-Agent Workflow (${selectedIds.size} selected)", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${allAgents.size} Total", color = NeonPink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        placeholder = { Text("Enter mission for selected agents to collaborate on...", fontSize = 12.sp, color = TextSub) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = Color(0x55818CF8),
                            focusedTextColor = TextMain,
                            unfocusedTextColor = TextMain
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !running && selectedIds.isNotEmpty() && taskInput.isNotBlank(),
                            onClick = {
                                val chosen = allAgents.filter { it.id in selectedIds }.take(4)
                                running = true
                                results = emptyList()
                                UniverseAssets.playSfx(context, "pop_start.wav")
                                scope.launch {
                                    AiUniverseGeminiClient.runMultiAgentChain(
                                        context = context,
                                        agents = chosen,
                                        task = taskInput.trim(),
                                        onStepStart = { ag, idx -> statusText = "Running ${idx + 1}/${chosen.size}: ${ag.name}..." },
                                        onStepDone = { res, _ -> results = results + res }
                                    )
                                    statusText = "Workflow finished (${results.count { it.success }}/${chosen.size} OK)"
                                    running = false
                                    UniverseAssets.playSfx(context, "sparkle.mp3")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (running) "Running..." else "Run Chain (Gemini)", fontSize = 12.sp)
                        }
                        if (selectedIds.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { selectedIds = emptySet(); results = emptyList(); statusText = null },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0x66FFFFFF))
                            ) {
                                Text("Clear", color = TextMain, fontSize = 12.sp)
                            }
                        }
                    }
                    if (!statusText.isNullOrBlank()) {
                        Text(statusText!!, color = if (running) NeonAmber else NeonGreen, fontSize = 11.sp)
                    }
                }
            }
        }

        if (results.isNotEmpty()) {
            items(results) { step ->
                Surface(
                    color = Color(0xDD0F172A),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (step.success) NeonGreen.copy(0.6f) else NeonRed.copy(0.7f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${step.agentName} · ${step.source}", color = if (step.success) NeonGreen else NeonRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(step.output, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = NeonCyan) },
                placeholder = { Text("Search ${allAgents.size} agents (Android, Security, Video...)", fontSize = 12.sp, color = TextSub) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0x44FFFFFF),
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(divisions) { div ->
                    val active = div == selectedDiv
                    Surface(
                        color = if (active) Color(0xFF5B21B6) else CardBg,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (active) NeonCyan else Color(0x44FFFFFF)),
                        modifier = Modifier.clickable { selectedDiv = div }
                    ) {
                        Text(div, color = if (active) Color.White else TextSub, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { agent ->
            val checked = agent.id in selectedIds
            Surface(
                color = if (checked) Color(0xDD1E1B4B) else CardBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (checked) NeonCyan else Color(0x33A855F7))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(agent.emoji.ifBlank { "✦" }, fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(agent.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${agent.divisionLabel} · ${agent.source}", color = if (agent.isAutonomous) NeonCyan else NeonPink, fontSize = 10.sp)
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { on ->
                                selectedIds = if (on) selectedIds + agent.id else selectedIds - agent.id
                            },
                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan)
                        )
                    }
                    if (agent.description.isNotBlank()) {
                        Text(agent.description, color = TextSub, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { activeChatAgent = agent }) {
                            Text("Chat Direct", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { onSendToK("Act as ${agent.name} (${agent.source}): ") }) {
                            Text("Send to K", color = NeonPurple, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleAgentChatSheet(agent: AgencyAgent, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var messages by remember {
        mutableStateOf(listOf("agent" to "Ready. I am ${agent.name} (${agent.divisionLabel}). ${agent.description}"))
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("← Agents", color = NeonCyan, fontSize = 12.sp) }
            Spacer(Modifier.weight(1f))
            Text(agent.name, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { (role, text) ->
                val isUser = role == "user"
                Surface(
                    color = if (isUser) Color(0xFF312E81) else CardBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (isUser) NeonCyan.copy(0.4f) else NeonPurple.copy(0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(start = if (isUser) 36.dp else 0.dp, end = if (isUser) 0.dp else 20.dp)
                ) {
                    Text(text, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask ${agent.name}...", color = TextSub, fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0x55FFFFFF),
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            IconButton(
                enabled = !busy && input.isNotBlank(),
                onClick = {
                    val prompt = input.trim()
                    input = ""
                    busy = true
                    messages = messages + ("user" to prompt)
                    scope.launch {
                        val res = AiUniverseGeminiClient.generateText(context, prompt, agent.systemPrompt)
                        messages = messages + ("agent" to res.getOrElse { "Error: ${it.message}" })
                        busy = false
                        UniverseAssets.playSfx(context, "chime.mp3")
                    }
                },
                modifier = Modifier.size(46.dp).clip(CircleShape).background(if (busy) Color.Gray else NeonCyan)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color(0xFF0A0D20))
            }
        }
    }
}

// ============================================================================
// 3. UNIVERSE STUDIOS (3D Companions, Voice/TTS, STT 69 Models, Video 12, SFX)
// ============================================================================

@Composable
private fun UniverseStudiosScreen(
    currentCharacterId: String,
    onSelectCharacter: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("3D Studio", "Voice/TTS", "STT Lab", "Video", "SFX")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = tab == idx
                Surface(
                    color = if (active) NeonPurple else CardBg,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (active) NeonCyan else Color(0x44FFFFFF)),
                    modifier = Modifier.clickable { tab = idx }
                ) {
                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }

        when (tab) {
            0 -> Companion3DStudioTab(currentCharacterId, onSelectCharacter)
            1 -> VoiceStudioTab(onSpeakText)
            2 -> SttLabTab()
            3 -> VideoBacklotTab()
            4 -> SfxSoundboardTab(context)
        }
    }
}

@Composable
private fun Companion3DStudioTab(currentCharacterId: String, onSelectCharacter: (String) -> Unit) {
    val context = LocalContext.current
    var previewState by remember { mutableStateOf(VoiceOrbState.IDLE) }
    var customGlb by remember { mutableStateOf(AiUniverseStore.getCustomGlbName(context)) }
    val glbPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_model.glb"
            AiUniverseStore.setCustomGlbName(context, label)
            customGlb = label
        }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(
                color = CardBg,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonPurple, NeonCyan))),
                modifier = Modifier.fillMaxWidth().height(230.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AndroidView(
                        factory = { ctx -> JarvisRobotView(ctx).apply { setCharacter(currentCharacterId); setShowStatusJewel(false) } },
                        update = { view ->
                            view.setCharacter(currentCharacterId)
                            view.updateState(AgentMode.ACT, previewState, if (previewState == VoiceOrbState.LISTENING) 0.7f else 0f, if (previewState == VoiceOrbState.SPEAKING) 0.8f else 0f)
                        },
                        modifier = Modifier.size(190.dp)
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(VoiceOrbState.IDLE to "Idle", VoiceOrbState.LISTENING to "Listen", VoiceOrbState.THINKING to "Think", VoiceOrbState.SPEAKING to "Speak").forEach { (st, lbl) ->
                    val active = previewState == st
                    Surface(
                        color = if (active) Color(0xFF0284C7) else CardBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).clickable { previewState = st }
                    ) {
                        Text(lbl, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp), maxLines = 1)
                    }
                }
            }
        }
        items(UniverseAssets.companions) { (id, label, desc) ->
            val active = id == currentCharacterId
            Surface(
                color = if (active) Color(0xDD2E1065) else CardBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (active) NeonCyan else Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth().clickable {
                    onSelectCharacter(id)
                    UniverseAssets.playSfx(context, "pop.mp3")
                }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ViewInAr, null, tint = if (active) NeonCyan else NeonPurple)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("$desc · 10 Blender WebP states", color = TextSub, fontSize = 11.sp)
                    }
                    if (active) Text("ACTIVE", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0x44A855F7))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Custom .GLB / .VRM Slot", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (customGlb != null) "Imported slot: $customGlb (ready for Filament/WebGL rig loader)"
                        else "All 6 built-in Blender animated packs (60 WebPs) are active. Attach a real .glb/.vrm rig here anytime.",
                        color = TextSub, fontSize = 11.sp
                    )
                    OutlinedButton(onClick = { glbPicker.launch("*/*") }, shape = RoundedCornerShape(12.dp)) {
                        Text("Import .GLB / .VRM", color = TextMain, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceStudioTab(onSpeakText: (String) -> Unit) {
    val context = LocalContext.current
    val voices = remember { UniverseAssets.loadVoiceEngines(context) }
    var sample by remember { mutableStateOf("Hello! I am K inside AI Universe. All voice systems are connected.") }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, NeonCyan.copy(0.5f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Voice Preview", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = sample,
                        onValueChange = { sample = it },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain, focusedBorderColor = NeonCyan, unfocusedBorderColor = Color(0x44FFFFFF))
                    )
                    Button(onClick = { onSpeakText(sample) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Speak with K", fontSize = 12.sp)
                    }
                }
            }
        }
        items(voices) { v ->
            Surface(color = CardBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0x33A855F7))) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${v.source} · ${v.languages}", color = TextSub, fontSize = 11.sp)
                    }
                    Text(
                        v.status,
                        color = if (v.status == "Ready") NeonGreen else NeonAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SttLabTab() {
    val context = LocalContext.current
    val models = remember { UniverseAssets.loadSttCatalog(context) }
    var q by remember { mutableStateOf("") }
    val filtered = remember(models, q) {
        models.filter { q.isBlank() || it.name.contains(q, true) || it.id.contains(q, true) || it.engine.contains(q, true) }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, NeonGreen.copy(0.45f))) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Handy Offline STT Catalog + Silero VAD v6.2", color = NeonGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${models.size} GGUF ASR models cataloged (Whisper, Parakeet V2/V3, Canary, Cohere, Nemotron, Qwen3-ASR).", color = TextSub, fontSize = 11.sp)
                }
            }
        }
        item {
            OutlinedTextField(
                value = q, onValueChange = { q = it },
                placeholder = { Text("Filter STT models...", color = TextSub, fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain, focusedBorderColor = NeonCyan, unfocusedBorderColor = Color(0x44FFFFFF))
            )
        }
        items(filtered) { m ->
            Surface(color = CardBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0x28FFFFFF))) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.name.ifBlank { m.id }, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${m.engine}${if (m.sizeMb > 0) " · ${m.sizeMb} MB" else ""}", color = TextSub, fontSize = 10.sp)
                    }
                    if (m.recommended) Text("TOP", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VideoBacklotTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pipelines = remember { UniverseAssets.loadVideoPipelines(context) }
    var selected by remember { mutableStateOf(pipelines.firstOrNull()) }
    var topic by remember { mutableStateOf("") }
    var generating by remember { mutableStateOf(false) }
    var storyboard by remember { mutableStateOf<String?>(null) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, NeonPink.copy(0.5f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OpenMontage Video Backlot (${pipelines.size} Pipelines)", color = NeonPink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Generate complete scene-by-scene storyboards, voiceover scripts & SFX cues using Gemini. Final video renders via your OpenMontage/Cloud host.", color = TextSub, fontSize = 11.sp)
                    OutlinedTextField(
                        value = topic, onValueChange = { topic = it },
                        placeholder = { Text("Video topic (e.g., 60s explainer about AI Universe)", color = TextSub, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain, focusedBorderColor = NeonPink, unfocusedBorderColor = Color(0x44FFFFFF))
                    )
                    Button(
                        enabled = !generating && topic.isNotBlank() && selected != null,
                        onClick = {
                            generating = true
                            val p = selected!!
                            scope.launch {
                                val res = AiUniverseGeminiClient.generateText(
                                    context,
                                    "Create a concise scene-by-scene video storyboard using the OpenMontage '${p.name}' pipeline for: ${topic.trim()}. Include Scene #, Visual Shot, Narration, Duration, and SFX cue.",
                                    "You are OpenMontage Director. Output clean production-ready shot lists."
                                )
                                storyboard = res.getOrElse { "Error: ${it.message}" }
                                generating = false
                                UniverseAssets.playSfx(context, "sparkle.mp3")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE185D)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (generating) "Directing..." else "Generate Storyboard (${selected?.name ?: ""})", fontSize = 12.sp)
                    }
                }
            }
        }
        if (!storyboard.isNullOrBlank()) {
            item {
                Surface(color = Color(0xDD0F172A), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, NeonGreen.copy(0.5f))) {
                    Text(storyboard!!, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
        items(pipelines) { p ->
            val active = p.id == selected?.id
            Surface(
                color = if (active) Color(0xDD3B0764) else CardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (active) NeonPink else Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth().clickable { selected = p }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(p.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(p.description, color = TextSub, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SfxSoundboardTab(context: Context) {
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Real bundled audio cues from OpenMontage & Handy — tap any cue to play.", color = TextSub, fontSize = 12.sp)
        }
        items(UniverseAssets.sfxList.chunked(2)) { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, file) ->
                    Surface(
                        color = CardBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(0.45f)),
                        modifier = Modifier.weight(1f).clickable { UniverseAssets.playSfx(context, file) }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, null, tint = NeonCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(label, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ============================================================================
// 4. TODAY & ROUTINES (Orbit + ITACHI)
// ============================================================================

@Composable
private fun TodayRoutinesScreen(onSendToK: (String) -> Unit) {
    val context = LocalContext.current
    var routines by remember { mutableStateOf(AiUniverseStore.getRoutines(context)) }
    var newTitle by remember { mutableStateOf("") }
    var newTime by remember { mutableStateOf("08:30 AM") }
    var newCmd by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, NeonAmber.copy(0.5f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Routine (Orbit + ITACHI)", color = NeonAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Title", fontSize = 11.sp) }, modifier = Modifier.weight(1f), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                        OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text("Time", fontSize = 11.sp) }, modifier = Modifier.width(110.dp), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                    }
                    OutlinedTextField(value = newCmd, onValueChange = { newCmd = it }, label = { Text("Command for K", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                    Button(
                        enabled = newTitle.isNotBlank() && newCmd.isNotBlank(),
                        onClick = {
                            val updated = routines + UniverseRoutine(title = newTitle.trim(), timeLabel = newTime.trim(), command = newCmd.trim())
                            routines = updated
                            AiUniverseStore.saveRoutines(context, updated)
                            newTitle = ""; newCmd = ""
                            UniverseAssets.playSfx(context, "pop.mp3")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save Routine", fontSize = 12.sp) }
                }
            }
        }
        items(routines, key = { it.id }) { r ->
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0x33FFFFFF))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(r.timeLabel, color = NeonAmber, fontSize = 11.sp)
                        }
                        Switch(checked = r.enabled, onCheckedChange = { on ->
                            routines = routines.map { if (it.id == r.id) it.copy(enabled = on) else it }
                            AiUniverseStore.saveRoutines(context, routines)
                        })
                    }
                    Text(r.command, color = TextSub, fontSize = 11.sp)
                    Row {
                        TextButton(onClick = { onSendToK(r.command) }) { Text("Run Now with K", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        TextButton(onClick = {
                            routines = routines.filterNot { it.id == r.id }
                            AiUniverseStore.saveRoutines(context, routines)
                        }) { Text("Delete", color = NeonRed, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. VISION & MULTI-SCREENSHOT LAB (Kocur-Ai)
// ============================================================================

@Composable
private fun VisionProfilesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf(AiUniverseStore.getVisionProfiles(context)) }
    var activeProfile by remember { mutableStateOf(profiles.firstOrNull()) }
    var pickedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var analyzing by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { pickedBitmap = it }
        }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, NeonRed.copy(0.55f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kocur Vision Analyzer (Gemini Multimodal)", color = NeonRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (pickedBitmap != null) {
                        Image(
                            bitmap = pickedBitmap!!.asImageBitmap(),
                            contentDescription = "Selected screenshot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.Image, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Screenshot", color = TextMain, fontSize = 12.sp)
                        }
                        Button(
                            enabled = !analyzing && pickedBitmap != null && activeProfile != null,
                            onClick = {
                                analyzing = true
                                scope.launch {
                                    val res = AiUniverseGeminiClient.generateText(
                                        context,
                                        activeProfile!!.prompt,
                                        "You are K's Kocur Vision Analyst.",
                                        imageBitmap = pickedBitmap
                                    )
                                    resultText = res.getOrElse { "Error: ${it.message}" }
                                    analyzing = false
                                    UniverseAssets.playSfx(context, "chime.mp3")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE123C)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (analyzing) "Analyzing..." else "Analyze", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (!resultText.isNullOrBlank()) {
            item {
                Surface(color = Color(0xDD0F172A), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, NeonCyan.copy(0.5f))) {
                    Text(resultText!!, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
        items(profiles) { vp ->
            val active = vp.id == activeProfile?.id
            Surface(
                color = if (active) Color(0xDD4C0519) else CardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (active) NeonRed else Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth().clickable { activeProfile = vp }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(vp.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(vp.prompt, color = TextSub, fontSize = 11.sp)
                }
            }
        }
    }
}

// ============================================================================
// 6. SMART VAULT & MARKDOWN MEMORY (Orbit + Closepaw)
// ============================================================================

@Composable
private fun SmartVaultScreen(onSendToK: (String) -> Unit) {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(AiUniverseStore.getVaultNotes(context)) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, NeonCyan.copy(0.5f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save Memory Note (Injected into Agent Workflows)", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note title", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Markdown content", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth(), minLines = 2, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                    Button(
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        onClick = {
                            val next = listOf(VaultNote(title = title.trim(), content = body.trim())) + notes
                            notes = next
                            AiUniverseStore.saveVaultNotes(context, next)
                            title = ""; body = ""
                            UniverseAssets.playSfx(context, "notification.mp3")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save to Vault", fontSize = 12.sp) }
                }
            }
        }
        items(notes, key = { it.id }) { n ->
            Surface(color = CardBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0x33FFFFFF))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(n.title, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(n.content, color = TextSub, fontSize = 12.sp, lineHeight = 16.sp)
                    Row {
                        TextButton(onClick = { onSendToK("Recall my note '${n.title}': ${n.content}") }) { Text("Ask K", color = NeonCyan, fontSize = 11.sp) }
                        TextButton(onClick = {
                            notes = notes.filterNot { it.id == n.id }
                            AiUniverseStore.saveVaultNotes(context, notes)
                        }) { Text("Delete", color = NeonRed, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. SYSTEM & DIAGNOSTICS + DISK & MODEL MANAGER + MCP + PROMPTS + THEME
// ============================================================================

@Composable
private fun SystemDiagnosticsScreen(
    telemetry: UniverseTelemetry,
    permissions: SkydivePermissionsState,
    onOpenClassicSettings: () -> Unit
) {
    val context = LocalContext.current
    val shizukuInstalled = remember { TelemetryReader.isPackageInstalled(context, "moe.shizuku.privileged.api") }
    val termuxInstalled = remember { TelemetryReader.isPackageInstalled(context, "com.termux") }
    val rows = listOf(
        "Battery" to "${telemetry.batteryPercent}%${if (telemetry.isCharging) " (Charging)" else ""}",
        "RAM Used" to "${telemetry.ramUsedPercent}%",
        "Free Storage" to String.format(Locale.US, "%.1f GB", telemetry.freeStorageGb),
        "Network" to telemetry.networkLabel,
        "Android Version" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "Gemini API Key" to if (AiUniverseGeminiClient.getApiKey(context).isNotBlank()) "Configured (Keystore)" else "Missing — tap below",
        "Active Model" to AiUniverseGeminiClient.getActiveModel(context),
        "Microphone" to if (permissions.microphone) "Granted" else "Not Granted",
        "Overlay HUD" to if (permissions.floatingHelper) "Granted" else "Not Granted",
        "Screen Control (A11y)" to if (permissions.screenControl) "Enabled" else "Off",
        "Shizuku (Closepaw Pilot)" to if (shizukuInstalled) "Installed" else "Optional (Not installed)",
        "Termux Bridge" to if (termuxInstalled) "Installed" else "Optional (Not installed)"
    )

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows) { (k, v) ->
            Surface(color = CardBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0x28FFFFFF))) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, color = TextSub, fontSize = 12.sp)
                    Text(v, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Button(onClick = onOpenClassicSettings, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Open Permissions & API Key Vault")
            }
        }
    }
}

@Composable
private fun DiskModelManagerScreen(telemetry: UniverseTelemetry) {
    val context = LocalContext.current
    val sttCount = remember { UniverseAssets.loadSttCatalog(context).size }
    val agentCount = remember { UniverseAssets.loadAllAgents(context).size }
    val cards = listOf(
        Triple("Device Free Space", String.format(Locale.US, "%.1f GB available", telemetry.freeStorageGb), NeonGreen),
        Triple("Bundled Companion Assets", "60 Blender WebP states (6 companions) + 12 SFX + Intro MP4", NeonCyan),
        Triple("Bundled Knowledge Packs", "$agentCount Agents · $sttCount STT models · 12 Video Pipelines · 17 Voice Engines", NeonPink),
        Triple("On-Device LiteRT-LM Models", "Gemma 4 E2B, Qwen3-0.6B, Qwen2.5-1.5B (download on demand in Settings)", NeonAmber)
    )
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(cards) { (t, d, c) ->
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, c.copy(0.5f))) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(t, color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(d, color = TextSub, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun McpCompanionHubScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bridges = remember { UniverseAssets.loadMcpBridges(context) }
    var pingResults by remember { mutableStateOf<Map<String, Pair<Boolean, String>>>(emptyMap()) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Connect optional remote/Termux hosts for heavy GPU & desktop engines (CodeGraph, REA, ITACHI, Open-Skydive, VoiceStudio, OmniVoice, OpenMontage).", color = TextSub, fontSize = 11.sp)
        }
        items(bridges, key = { it.id }) { b ->
            var url by remember { mutableStateOf(AiUniverseStore.getBridgeUrl(context, b.id, b.defaultUrl)) }
            val ping = pingResults[b.id]
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0x44A855F7))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(b.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(b.type, color = NeonCyan, fontSize = 10.sp)
                    }
                    Text("Tools: ${b.tools.joinToString(", ")}", color = TextSub, fontSize = 10.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it; AiUniverseStore.setBridgeUrl(context, b.id, it) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, color = TextMain)
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = AiUniverseGeminiClient.pingHttpEndpoint(url)
                                    pingResults = pingResults + (b.id to res)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("Ping", fontSize = 11.sp) }
                    }
                    if (ping != null) {
                        Text(ping.second, color = if (ping.first) NeonGreen else NeonRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptLibraryScreen(onSendToK: (String) -> Unit) {
    val context = LocalContext.current
    val prompts = remember { UniverseAssets.loadPrompts(context) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(prompts) { p ->
            Surface(color = CardBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, NeonCyan.copy(0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(p.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(p.source, color = NeonPink, fontSize = 10.sp)
                    }
                    Text(p.prompt, color = TextSub, fontSize = 11.sp)
                    TextButton(onClick = { onSendToK(p.prompt) }) {
                        Text("Use with K →", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModeStudioScreen(
    currentTheme: UniverseThemeId,
    onSelectTheme: (UniverseThemeId) -> Unit,
    currentMode: AgentMode,
    onSelectMode: (AgentMode) -> Unit,
    onOpenClassicSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Operating Mode", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(AgentMode.ACT to "ACT", AgentMode.GUIDE to "GUIDE", AgentMode.PAUSE to "PAUSE").forEach { (m, label) ->
                val active = m == currentMode
                Surface(
                    color = if (active) Color(0xFF7C3AED) else CardBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (active) NeonCyan else Color(0x33FFFFFF)),
                    modifier = Modifier.weight(1f).clickable { onSelectMode(m) }
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Visual Theme", color = NeonPink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        UniverseThemeId.entries.forEach { t ->
            val active = t == currentTheme
            Surface(
                color = if (active) Color(0xDD2E1065) else CardBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (active) NeonCyan else Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth().clickable { onSelectTheme(t) }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.label, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(t.subtitle, color = TextSub, fontSize = 11.sp)
                    }
                    if (active) Icon(Icons.Default.CheckCircle, null, tint = NeonGreen)
                }
            }
        }
        Button(onClick = onOpenClassicSettings, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("Open DeepX Full Settings & Voice Setup")
        }
    }
}
