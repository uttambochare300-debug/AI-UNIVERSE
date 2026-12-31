package ai.skydive.agent.universe

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ai.skydive.agent.core.AgentMode
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.permissions.SkydivePermissionsState
import ai.skydive.agent.overlay.JarvisRobotView
import ai.skydive.agent.service.ChatTimelineItem
import ai.skydive.agent.service.VoiceOrbState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sin

/**
 * Primary AI UNIVERSE Cockpit Home Screen matching the Cosmic Neon Purple/Cyan HUD layout:
 * - Glowing K Crown emblem, AI UNIVERSE title & owner subtitle
 * - Assistant | Chat pill toggle + circular Grid (4-square) & Settings gear buttons
 * - Frosted Mint ONLINE AI · ACT status pill with real active Gemini model
 * - Dual neon-bordered telemetry cards (Real Battery/RAM/Network + Real Clock/Free GB)
 * - Hero HUD Reticle stage with < > carousel cycling all 6 real Blender WebP companions
 * - Frosted live status/caption banner
 * - Quick action pills (Agent Universe, Vision, Call Live, Voice Lab, Video Lab, Routines, MCP)
 * - Rounded composer ("Ask K or type a command...") + circular Send button
 * - 8-icon neon-bordered bottom dock (Talk, Type, Today, Sys, Disk, Agents, Media, Mode)
 */
@Composable
fun AiUniverseHomeScreen(
    orbState: VoiceOrbState,
    caption: String,
    mode: AgentMode,
    characterId: String,
    onSelectCharacter: (String) -> Unit,
    permissions: SkydivePermissionsState,
    chatMessages: List<ChatTimelineItem>,
    onStartLiveCall: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSelectMode: (AgentMode) -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenClassicSettings: () -> Unit,
    onOpenAutomationStudio: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Assistant, 1 = Chat
    var modalRoute by remember { mutableStateOf<UniverseRoute?>(null) }
    var composerText by remember { mutableStateOf("") }
    var theme by remember { mutableStateOf(AiUniverseStore.getTheme(context)) }
    var telemetry by remember { mutableStateOf(TelemetryReader.read(context)) }

    // Live telemetry refresh every 15 seconds
    LaunchedEffect(Unit) {
        while (true) {
            telemetry = TelemetryReader.read(context)
            delay(15_000L)
        }
    }

    val ownerName = remember { AgentPrefs.getUserName(context).ifBlank { "Creator" } }
    val hasGeminiKey = AiUniverseGeminiClient.getApiKey(context).isNotBlank()
    val activeModel = AiUniverseGeminiClient.getActiveModel(context)

    if (modalRoute != null) {
        UniverseModalShell(
            route = modalRoute!!,
            onBack = { modalRoute = null },
            onNavigate = { modalRoute = it },
            onOpenClassicSettings = {
                modalRoute = null
                onOpenClassicSettings()
            },
            onOpenAutomationStudio = {
                modalRoute = null
                onOpenAutomationStudio()
            },
            onSendToK = { cmd ->
                modalRoute = null
                activeTab = 1
                onSendChatMessage(cmd)
            },
            onSelectCharacter = onSelectCharacter,
            currentCharacterId = characterId,
            currentMode = mode,
            onSelectMode = onSelectMode,
            currentTheme = theme,
            onSelectTheme = { next ->
                theme = next
                AiUniverseStore.setTheme(context, next)
            },
            telemetry = telemetry,
            permissions = permissions,
            onSpeakText = onSpeakText
        )
        return
    }

    val bgBrush = when (theme) {
        UniverseThemeId.COSMIC_K -> Brush.verticalGradient(
            listOf(Color(0xFF141533), Color(0xFF1C1647), Color(0xFF0E1B3A), Color(0xFF0B0E24))
        )
        UniverseThemeId.FRUTIGER_AERO -> Brush.verticalGradient(
            listOf(Color(0xFF06253A), Color(0xFF0B4664), Color(0xFF072B3C), Color(0xFF04141F))
        )
        UniverseThemeId.NEBULA_GLASS -> Brush.verticalGradient(
            listOf(Color(0xFF070B1E), Color(0xFF191240), Color(0xFF0D1B3E), Color(0xFF050814))
        )
        UniverseThemeId.OBSIDIAN_OLED -> Brush.verticalGradient(
            listOf(Color(0xFF02030A), Color(0xFF080A18), Color(0xFF03040A), Color(0xFF000000))
        )
    }

    val companions = UniverseAssets.companions
    val currentCompIdx = remember(characterId) {
        companions.indexOfFirst { it.first == characterId }.coerceAtLeast(0)
    }
    val currentComp = companions[currentCompIdx]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle animated cosmic horizon waves behind stage
        CosmicWaveBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. HEADER: K Emblem + AI UNIVERSE + Owner
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFFA855F7)))
                        )
                        .border(1.5.dp, Color(0x9938BDF8), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("K", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI UNIVERSE", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Text("Main AI: K · $ownerName", color = Color(0xFF7DD3FC), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            // 2. TOP PILL BAR: [ Assistant | Chat ]   (Grid)  (Gear*)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color(0xFFDDE3EA),
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(modifier = Modifier.padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(26.dp))
                                .background(if (activeTab == 0) Color.White else Color.Transparent)
                                .clickable { activeTab = 0 }
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Assistant",
                                color = if (activeTab == 0) Color(0xFF0F172A) else Color(0xFF475569),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(26.dp))
                                .background(if (activeTab == 1) Color.White else Color.Transparent)
                                .clickable { activeTab = 1 }
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Chat",
                                color = if (activeTab == 1) Color(0xFF0F172A) else Color(0xFF475569),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .clickable {
                                UniverseAssets.playSfx(context, "click_soft.mp3")
                                modalRoute = UniverseRoute.GRID
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = "Universe Hub", tint = Color(0xFF0F172A), modifier = Modifier.size(22.dp))
                    }
                    Box(modifier = Modifier.size(44.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0))
                                .clickable { onOpenClassicSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFF0F172A), modifier = Modifier.size(22.dp))
                        }
                        if (!hasGeminiKey || !permissions.microphone) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }

            // 3. ONLINE AI STATUS PILL
            Surface(
                color = if (hasGeminiKey) Color(0xFFEDF7F1) else Color(0xFFFEF3C7),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, if (hasGeminiKey) Color(0xFF22C55E).copy(0.5f) else Color(0xFFF59E0B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenClassicSettings() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (hasGeminiKey) Color(0xFF22C55E) else Color(0xFFF59E0B))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (hasGeminiKey) "ONLINE AI · ${mode.name}" else "ADD GEMINI KEY · ${mode.name}",
                            color = if (hasGeminiKey) Color(0xFF16A34A) else Color(0xFFB45309),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            if (hasGeminiKey) "Gemini Cloud · $activeModel" else "Tap to add your Gemini API key securely",
                            color = Color(0xFF334155),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 4. DUAL TELEMETRY CARDS
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color(0xAA161133),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0x77A855F7)),
                    modifier = Modifier.weight(1f).clickable { modalRoute = UniverseRoute.SYSTEM }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("SYSTEM · ${telemetry.networkLabel}", color = Color(0xFFD8B4FE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("BAT ${telemetry.batteryPercent}% · RAM ${telemetry.ramUsedPercent}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = Color(0xAA161133),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0x77A855F7)),
                    modifier = Modifier.weight(1f).clickable { modalRoute = UniverseRoute.DISK }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("${telemetry.timeLabel} · ${telemetry.dateShortLabel}", color = Color(0xFFD8B4FE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(String.format(Locale.US, "FREE %.1f GB", telemetry.freeStorageGb), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. MAIN CENTER: ASSISTANT 3D HUD STAGE OR CHAT TIMELINE
            if (activeTab == 0) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HudReticleStage(
                        characterId = currentComp.first,
                        orbState = orbState,
                        mode = mode,
                        onPrev = {
                            val nextIdx = (currentCompIdx - 1 + companions.size) % companions.size
                            onSelectCharacter(companions[nextIdx].first)
                            UniverseAssets.playSfx(context, "click_soft.mp3")
                        },
                        onNext = {
                            val nextIdx = (currentCompIdx + 1) % companions.size
                            onSelectCharacter(companions[nextIdx].first)
                            UniverseAssets.playSfx(context, "click_soft.mp3")
                        },
                        onTapCompanion = onStartLiveCall
                    )

                    // Carousel Dots + Companion Name Label at bottom of stage
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        companions.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (idx == currentCompIdx) 18.dp else 6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (idx == currentCompIdx) Color(0xFF38BDF8) else Color(0x55FFFFFF))
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            currentComp.second.uppercase(Locale.getDefault()),
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // 6. STATUS BANNER (Frosted)
                Surface(
                    color = Color(0xB894A3B8),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (orbState) {
                                            VoiceOrbState.LISTENING -> Color(0xFF10B981)
                                            VoiceOrbState.THINKING -> Color(0xFFF59E0B)
                                            VoiceOrbState.SPEAKING -> Color(0xFFA855F7)
                                            VoiceOrbState.IDLE -> Color(0xFF475569)
                                        }
                                    )
                            )
                            Text(
                                when (orbState) {
                                    VoiceOrbState.LISTENING -> "Listening live..."
                                    VoiceOrbState.THINKING -> "K is thinking..."
                                    VoiceOrbState.SPEAKING -> "K is speaking..."
                                    VoiceOrbState.IDLE -> "Your personal assistant"
                                },
                                color = Color(0xFF1E293B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            caption.ifBlank { "Ready whenever you are" },
                            color = Color(0xFF0F172A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                // LIVE COSMIC CHAT VIEW
                val listState = rememberLazyListState()
                LaunchedEffect(chatMessages.size) {
                    if (chatMessages.isNotEmpty()) listState.animateScrollToItem(chatMessages.lastIndex)
                }
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("K Live Chat · ${chatMessages.size} messages", color = Color(0xFF7DD3FC), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        if (chatMessages.isNotEmpty()) {
                            Text(
                                "Clear",
                                color = Color(0xFFFB7185),
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { onClearChat() }
                            )
                        }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (chatMessages.isEmpty()) {
                            item {
                                Surface(
                                    color = Color(0x9912142B),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, Color(0x44A855F7)),
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                ) {
                                    Text(
                                        "Hi! I am K inside AI UNIVERSE. Type a message, launch a Gemini Live Call, or open Agent Universe (308 agents).",
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        items(chatMessages, key = { it.id }) { item ->
                            val isUser = item.sender.equals("user", true) || item.sender.equals("you", true)
                            Surface(
                                color = if (isUser) Color(0xCC312E81) else Color(0xCC111827),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (isUser) Color(0x6638BDF8) else Color(0x55A855F7)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (isUser) 42.dp else 0.dp, end = if (isUser) 0.dp else 24.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(if (isUser) "You" else "K", color = if (isUser) Color(0xFF7DD3FC) else Color(0xFFE879F9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(item.text, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 7. QUICK ACTION PILLS ROW (Matching Screenshot!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill("Agents", Icons.Default.AutoAwesome, Color(0xFFA855F7)) { modalRoute = UniverseRoute.AGENTS }
                QuickActionPill("Vision", Icons.Default.Visibility, Color(0xFFEF4444)) { modalRoute = UniverseRoute.VISION }
                QuickActionPill("Live Call", Icons.Default.Groups, Color(0xFF06B6D4)) { onStartLiveCall() }
                QuickActionPill("Studios", Icons.Default.Mic, Color(0xFFEC4899)) { modalRoute = UniverseRoute.STUDIOS }
                QuickActionPill("Vault", Icons.Default.Inventory2, Color(0xFF10B981)) { modalRoute = UniverseRoute.VAULT }
                QuickActionPill("MCP Hub", Icons.Default.Hub, Color(0xFF6366F1)) { modalRoute = UniverseRoute.MCP }
                QuickActionPill("Prompts", Icons.Default.LibraryBooks, Color(0xFFF59E0B)) { modalRoute = UniverseRoute.PROMPTS }
            }

            // 8. COMPOSER: "Ask K or type a command..." + Circular Send Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(0x660F172A),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.2.dp, Color(0x8894A3B8)),
                    modifier = Modifier.weight(1f)
                ) {
                    TextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        placeholder = { Text("Ask K or type a command...", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE2E8F0))
                        .clickable {
                            val txt = composerText.trim()
                            if (txt.isNotEmpty()) {
                                composerText = ""
                                activeTab = 1
                                UniverseAssets.playSfx(context, "pop.mp3")
                                onSendChatMessage(txt)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF0F172A), modifier = Modifier.size(22.dp))
                }
            }

            // 9. BOTTOM 8-ICON NEON-BORDERED DOCK BAR (Matching Screenshot!)
            Surface(
                color = Color(0xB80E0E24),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0x88A855F7), Color(0xAAEC4899), Color(0x88A855F7)))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockItem(Icons.Default.Mic, "Talk") { onStartLiveCall() }
                    DockItem(Icons.Default.Keyboard, "Type") { activeTab = 1 }
                    DockItem(Icons.Default.CalendarToday, "Today") { modalRoute = UniverseRoute.TODAY }
                    DockItem(Icons.Default.Memory, "Sys") { modalRoute = UniverseRoute.SYSTEM }
                    DockItem(Icons.Default.Storage, "Disk") { modalRoute = UniverseRoute.DISK }
                    DockItem(Icons.Default.AccountCircle, "Agents") { modalRoute = UniverseRoute.AGENTS }
                    DockItem(Icons.Default.Share, "Media") { modalRoute = UniverseRoute.STUDIOS }
                    DockItem(Icons.Default.Tune, "Mode") { modalRoute = UniverseRoute.MODE }
                }
            }
        }
    }
}

@Composable
private fun HudReticleStage(
    characterId: String,
    orbState: VoiceOrbState,
    mode: AgentMode,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTapCompanion: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "hud_reticle")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )
    val revSpinDeg by inf.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "revSpin"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Concentric Neon HUD Targeting Reticle + Corner Viewfinder Brackets
        Canvas(modifier = Modifier.size(285.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val rOuter = w * 0.44f

            // Subtle radial core glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x386366F1), Color(0x18A855F7), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rOuter * 1.15f
                ),
                radius = rOuter * 1.15f,
                center = Offset(cx, cy)
            )

            // Outer ring
            drawCircle(
                brush = Brush.sweepGradient(listOf(Color(0xAA38BDF8), Color(0xAAA855F7), Color(0xAA38BDF8))),
                radius = rOuter,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            // Rotating dashed HUD arcs
            rotate(spinDeg, pivot = Offset(cx, cy)) {
                for (i in 0 until 8) {
                    drawArc(
                        color = if (i % 2 == 0) Color(0x887DD3FC) else Color(0x88C084FC),
                        startAngle = i * 45f,
                        sweepAngle = 22f,
                        useCenter = false,
                        topLeft = Offset(cx - rOuter * 0.88f, cy - rOuter * 0.88f),
                        size = Size(rOuter * 1.76f, rOuter * 1.76f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            rotate(revSpinDeg, pivot = Offset(cx, cy)) {
                for (i in 0 until 4) {
                    drawArc(
                        color = Color(0x66818CF8),
                        startAngle = i * 90f + 15f,
                        sweepAngle = 35f,
                        useCenter = false,
                        topLeft = Offset(cx - rOuter * 0.72f, cy - rOuter * 0.72f),
                        size = Size(rOuter * 1.44f, rOuter * 1.44f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Corner viewfinder brackets ┌ ┐ └ ┘
            val bLen = 22.dp.toPx()
            val pad = 4.dp.toPx()
            val bCol = Color(0x88CBD5E1)
            val sw = 1.6.dp.toPx()
            // Top-left
            drawLine(bCol, Offset(pad, pad), Offset(pad + bLen, pad), sw)
            drawLine(bCol, Offset(pad, pad), Offset(pad, pad + bLen), sw)
            // Top-right
            drawLine(bCol, Offset(w - pad, pad), Offset(w - pad - bLen, pad), sw)
            drawLine(bCol, Offset(w - pad, pad), Offset(w - pad, pad + bLen), sw)
            // Bottom-left
            drawLine(bCol, Offset(pad, h - pad), Offset(pad + bLen, h - pad), sw)
            drawLine(bCol, Offset(pad, h - pad), Offset(pad, h - pad - bLen), sw)
            // Bottom-right
            drawLine(bCol, Offset(w - pad, h - pad), Offset(w - pad - bLen, h - pad), sw)
            drawLine(bCol, Offset(w - pad, h - pad), Offset(w - pad, h - pad - bLen), sw)
        }

        // REAL Animated Blender 3D WebP Companion (with pixel-measured lip-sync & mood animations!)
        AndroidView(
            factory = { ctx ->
                JarvisRobotView(ctx).apply {
                    setCharacter(characterId)
                    setShowStatusJewel(false)
                    setOnClickListener {
                        triggerTapBounce()
                        onTapCompanion()
                    }
                }
            },
            update = { view ->
                view.setCharacter(characterId)
                view.updateState(
                    newMode = mode,
                    newOrbState = orbState,
                    newMicRms = if (orbState == VoiceOrbState.LISTENING) 0.65f else 0f,
                    newSpeakAmplitude = if (orbState == VoiceOrbState.SPEAKING) 0.78f else 0f
                )
            },
            modifier = Modifier.size(195.dp)
        )

        // Left / Right < > Carousel Buttons (matching reference screenshot!)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFD5DCE6))
                .clickable { onPrev() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous companion", tint = Color(0xFF0F172A), modifier = Modifier.size(26.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFD5DCE6))
                .clickable { onNext() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next companion", tint = Color(0xFF0F172A), modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun CosmicWaveBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p1 = Path().apply {
            moveTo(0f, h * 0.43f)
            var x = 0f
            while (x <= w) {
                val y = h * 0.43f + sin(x * 0.012f) * 28f
                lineTo(x, y)
                x += 18f
            }
        }
        val p2 = Path().apply {
            moveTo(0f, h * 0.56f)
            var x = 0f
            while (x <= w) {
                val y = h * 0.56f + sin(x * 0.010f + 1.8f) * 32f
                lineTo(x, y)
                x += 18f
            }
        }
        drawPath(p1, color = Color(0x2838BDF8), style = Stroke(1.5.dp.toPx()))
        drawPath(p2, color = Color(0x28A855F7), style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun QuickActionPill(label: String, icon: ImageVector, accent: Color, onClick: () -> Unit) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFFE9D5FF), modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color(0xFFE2E8F0), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Clip)
    }
}
