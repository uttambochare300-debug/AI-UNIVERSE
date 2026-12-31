package ai.skydive.agent.universe

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ============================================================================
// REAL TELEMETRY (Battery, RAM, Storage, Network, Clock)
// ============================================================================

data class UniverseTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val ramUsedPercent: Int,
    val freeStorageGb: Float,
    val networkLabel: String,
    val timeLabel: String,
    val dateShortLabel: String
)

object TelemetryReader {
    fun read(context: Context): UniverseTelemetry {
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batPct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val ramPct = if (mi.totalMem > 0L) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem).toInt().coerceIn(0, 100) else 0

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val freeGb = if (stat != null) (stat.availableBlocksLong * stat.blockSizeLong) / (1024f * 1024f * 1024f) else 0f

        val netLabel = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            when {
                caps == null -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Online"
            }
        }.getOrDefault("Online")

        val now = Date()
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now).lowercase(Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault()).format(now)

        return UniverseTelemetry(
            batteryPercent = batPct,
            isCharging = charging,
            ramUsedPercent = ramPct,
            freeStorageGb = freeGb,
            networkLabel = netLabel,
            timeLabel = timeFmt,
            dateShortLabel = dayFmt
        )
    }

    fun isPackageInstalled(context: Context, pkg: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)
}

// ============================================================================
// THEME PRESETS (Cosmic K HUD, Frutiger Aero, Nebula Glass, Obsidian OLED)
// ============================================================================

enum class UniverseThemeId(val id: String, val label: String, val subtitle: String) {
    COSMIC_K("cosmic_k", "Cosmic K HUD", "Reference Neon Purple & Cyan"),
    FRUTIGER_AERO("frutiger_aero", "Frutiger Aero", "From Kocur-Ai Aqua Glass"),
    NEBULA_GLASS("nebula_glass", "Nebula Glass", "Deep Indigo Aurora"),
    OBSIDIAN_OLED("obsidian_oled", "Obsidian OLED", "Pure Black Battery Saver");

    companion object {
        fun fromId(raw: String?): UniverseThemeId =
            entries.firstOrNull { it.id == raw } ?: COSMIC_K
    }
}

// ============================================================================
// BUNDLED CROSS-REPO DATA MODELS
// ============================================================================

data class AgencyAgent(
    val id: String,
    val name: String,
    val division: String,
    val divisionLabel: String,
    val colorHex: String,
    val emoji: String,
    val description: String,
    val systemPrompt: String,
    val source: String = "agency-agents",
    val isAutonomous: Boolean = false
)

data class SttModelEntry(
    val id: String,
    val name: String,
    val engine: String,
    val sizeMb: Int,
    val recommended: Boolean,
    val description: String
)

data class VideoPipelineEntry(
    val id: String,
    val name: String,
    val description: String,
    val stages: List<String>
)

data class VoiceEngineEntry(
    val id: String,
    val name: String,
    val source: String,
    val languages: String,
    val mode: String,
    val status: String
)

data class McpBridgeEntry(
    val id: String,
    val name: String,
    val source: String,
    val type: String,
    val defaultUrl: String,
    val tools: List<String>
)

data class PromptPreset(
    val id: String,
    val name: String,
    val source: String,
    val prompt: String
)

data class UniverseRoutine(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timeLabel: String,
    val command: String,
    val enabled: Boolean = true
)

data class VaultNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val tag: String = "Memory",
    val updatedAt: Long = System.currentTimeMillis()
)

data class VisionProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val prompt: String
)

// ============================================================================
// BUNDLED ASSET LOADER
// ============================================================================

object UniverseAssets {
    @Volatile private var cachedAgents: List<AgencyAgent>? = null
    @Volatile private var cachedStt: List<SttModelEntry>? = null
    @Volatile private var cachedPipelines: List<VideoPipelineEntry>? = null
    @Volatile private var cachedVoices: List<VoiceEngineEntry>? = null
    @Volatile private var cachedBridges: List<McpBridgeEntry>? = null
    @Volatile private var cachedPrompts: List<PromptPreset>? = null

    val autonomousAgents: List<AgencyAgent> = listOf(
        AgencyAgent(
            id = "auto:deepx_screen",
            name = "DeepX Screen Agent",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#22D3EE",
            emoji = "🤖",
            description = "Android accessibility screen control, visual tap verification, and live voice actions (v4.7.0).",
            systemPrompt = "You are K's DeepX Screen Agent. Break down Android UI automation tasks clearly into safe tap, scroll, type, and verify steps.",
            source = "deepx-jarvis",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:closepaw_pilot",
            name = "Closepaw Virtual Pilot",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#E879F9",
            emoji = "🐾",
            description = "Headless virtual display phone-use autopilot via Shizuku (API 31+), Chrome CDP & Termux bridge.",
            systemPrompt = "You are Closepaw Virtual Pilot. Plan off-screen phone workflows and browser CDP scripts safely while respecting privacy boundaries.",
            source = "closepaw",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:openjarvis_healer",
            name = "Open-Jarvis Self-Healer",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#34D399",
            emoji = "🛡",
            description = "Self-healing executor with provider fallback chain, prompt sanitizer, and risky-action confirmation gate.",
            systemPrompt = "You are Open-Jarvis Self-Healer. Validate action plans, identify failure recovery fallbacks, and flag irreversible actions for approval.",
            source = "open-jarvis",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:orbit_routines",
            name = "Orbit Routine Automator",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#FBBF24",
            emoji = "🪐",
            description = "Time & location trigger planner, Smart Deck actions, reminders, and Android VoiceInteraction role.",
            systemPrompt = "You are Orbit Routine Automator. Design clean daily routines, triggers, reminders, and quick deck shortcuts tailored to Android.",
            source = "Orbit-Assistant",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:kocur_vision",
            name = "Kocur Vision Analyst",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#38BDF8",
            emoji = "👁",
            description = "Multi-screenshot prompt profile analyst powered by Gemini multimodal vision.",
            systemPrompt = "You are Kocur Vision Analyst. Analyze UI screenshots, text, code errors, and diagrams crisply with actionable takeaways.",
            source = "Kocur-Ai",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:openmontage_dir",
            name = "OpenMontage Director",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#FB7185",
            emoji = "🎬",
            description = "Directs 12 automated video pipelines, scripts, storyboards, and SFX cue sheets.",
            systemPrompt = "You are OpenMontage Video Director. Produce structured scene-by-scene storyboards, voiceover narration, visual prompts, and SFX cues.",
            source = "OpenMontage",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:codegraph_mcp",
            name = "Codebase Memory Architect",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#818CF8",
            emoji = "🧠",
            description = "14-tool code knowledge graph specialist across 162 languages (MCP host/Termux connector).",
            systemPrompt = "You are Codebase Memory Architect. Trace call paths, map module architecture, and minimize context tokens using graph-first analysis.",
            source = "codebase-memory-mcp",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:rea_re",
            name = "REA Reverse Engineer",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#C084FC",
            emoji = "🔬",
            description = "Binary, ASAR, protobuf & runtime reverse-engineering strategist (v6.7.0 MCP connector).",
            systemPrompt = "You are REA Reverse Engineer. Help analyze app behavior, protocols, binaries, and Electron/Android packages methodically and ethically.",
            source = "rea",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:itachi_planner",
            name = "ITACHI Mission Planner",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#F59E0B",
            emoji = "⚡",
            description = "EN/HI/Hinglish daily planner, guided visual tours & Windows desktop companion bridge.",
            systemPrompt = "You are ITACHI Mission Planner. Speak naturally in English, Hindi, or Hinglish and organize plans around deadlines with calm precision.",
            source = "ITACHI",
            isAutonomous = true
        ),
        AgencyAgent(
            id = "auto:openskydive_desk",
            name = "Open-Skydive Desktop",
            division = "autonomous",
            divisionLabel = "Autonomous",
            colorHex = "#60A5FA",
            emoji = "💻",
            description = "macOS & Windows voice-and-screen computer-use companion agent via MCP.",
            systemPrompt = "You are Open-Skydive Desktop Agent. Plan safe cross-platform macOS/Windows voice-driven actions and verify screen state.",
            source = "open-skydive",
            isAutonomous = true
        )
    )

    val companions: List<Triple<String, String, String>> = listOf(
        Triple("winged_visor", "K · Winged Visor 3D", "Cyber-falcon visor with articulated airfoil wings"),
        Triple("pulse", "Pulse 3D", "Carbon-titanium hover mecha with reactor core"),
        Triple("aura", "Aura 3D", "Pearl ceramic-glass bot with floating ion halo"),
        Triple("lumi", "Lumi 3D", "Cosmic crystal nebula orb inside twin astrolabe rings"),
        Triple("nova", "Nova 3D", "Cream porcelain cat-ear companion with spirit tail"),
        Triple("aero", "Aero 3D", "Matte-slate & amber explorer drone with telemetry ears")
    )

    val sfxList: List<Pair<String, String>> = listOf(
        "Chime" to "chime.mp3",
        "Sparkle" to "sparkle.mp3",
        "Pop" to "pop.mp3",
        "Ping" to "ping.mp3",
        "Notification" to "notification.mp3",
        "Whoosh" to "whoosh_short.mp3",
        "Click Soft" to "click_soft.mp3",
        "Error" to "error.mp3",
        "Marimba Start" to "marimba_start.wav",
        "Marimba Stop" to "marimba_stop.wav",
        "Pop Start" to "pop_start.wav",
        "Pop Stop" to "pop_stop.wav"
    )

    fun loadAllAgents(context: Context): List<AgencyAgent> {
        cachedAgents?.let { return it }
        val loaded = mutableListOf<AgencyAgent>()
        loaded.addAll(autonomousAgents)
        runCatching {
            val raw = context.assets.open("ai_universe/agency_agents.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("agents") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                loaded.add(
                    AgencyAgent(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        division = o.optString("division"),
                        divisionLabel = o.optString("divisionLabel"),
                        colorHex = o.optString("color", "#818CF8"),
                        emoji = o.optString("emoji"),
                        description = o.optString("description"),
                        systemPrompt = o.optString("systemPrompt")
                    )
                )
            }
        }
        cachedAgents = loaded
        return loaded
    }

    fun loadSttCatalog(context: Context): List<SttModelEntry> {
        cachedStt?.let { return it }
        val list = mutableListOf<SttModelEntry>()
        runCatching {
            val raw = context.assets.open("ai_universe/stt_catalog.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("models") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    SttModelEntry(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        engine = o.optString("engine", "gguf"),
                        sizeMb = o.optInt("sizeMb", 0),
                        recommended = o.optBoolean("recommended", false),
                        description = o.optString("description")
                    )
                )
            }
        }
        cachedStt = list
        return list
    }

    fun loadVideoPipelines(context: Context): List<VideoPipelineEntry> {
        cachedPipelines?.let { return it }
        val list = mutableListOf<VideoPipelineEntry>()
        runCatching {
            val raw = context.assets.open("ai_universe/video_pipelines.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("pipelines") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val stArr = o.optJSONArray("stages") ?: JSONArray()
                val stages = (0 until stArr.length()).map { stArr.optString(it) }
                list.add(
                    VideoPipelineEntry(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        description = o.optString("description"),
                        stages = stages
                    )
                )
            }
        }
        cachedPipelines = list
        return list
    }

    fun loadVoiceEngines(context: Context): List<VoiceEngineEntry> {
        cachedVoices?.let { return it }
        val list = mutableListOf<VoiceEngineEntry>()
        runCatching {
            val raw = context.assets.open("ai_universe/voice_engines.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("engines") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    VoiceEngineEntry(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        source = o.optString("source"),
                        languages = o.optString("languages"),
                        mode = o.optString("mode"),
                        status = o.optString("status")
                    )
                )
            }
        }
        cachedVoices = list
        return list
    }

    fun loadMcpBridges(context: Context): List<McpBridgeEntry> {
        cachedBridges?.let { return it }
        val list = mutableListOf<McpBridgeEntry>()
        runCatching {
            val raw = context.assets.open("ai_universe/mcp_catalog.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("bridges") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tArr = o.optJSONArray("tools") ?: JSONArray()
                val tools = (0 until tArr.length()).map { tArr.optString(it) }
                list.add(
                    McpBridgeEntry(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        source = o.optString("source"),
                        type = o.optString("type"),
                        defaultUrl = o.optString("defaultUrl"),
                        tools = tools
                    )
                )
            }
        }
        cachedBridges = list
        return list
    }

    fun loadPrompts(context: Context): List<PromptPreset> {
        cachedPrompts?.let { return it }
        val list = mutableListOf<PromptPreset>()
        runCatching {
            val raw = context.assets.open("ai_universe/prompt_library.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).optJSONArray("prompts") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    PromptPreset(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        source = o.optString("source"),
                        prompt = o.optString("prompt")
                    )
                )
            }
        }
        cachedPrompts = list
        return list
    }

    fun playSfx(context: Context, fileName: String) {
        runCatching {
            val afd = context.assets.openFd("ai_universe/sfx/$fileName")
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnCompletionListener { it.release() }
            mp.setOnErrorListener { player, _, _ -> player.release(); true }
            mp.prepare()
            mp.start()
        }
    }
}

// ============================================================================
// PERSISTENT USER DATA (Routines, Vault, Vision Profiles, Endpoints, Theme)
// ============================================================================

object AiUniverseStore {
    private const val PREFS = "ai_universe_store"

    private fun sp(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getTheme(context: Context): UniverseThemeId =
        UniverseThemeId.fromId(sp(context).getString("theme_id", UniverseThemeId.COSMIC_K.id))

    fun setTheme(context: Context, theme: UniverseThemeId) {
        sp(context).edit().putString("theme_id", theme.id).apply()
    }

    fun getCustomGlbName(context: Context): String? =
        sp(context).getString("custom_glb_name", null)?.takeIf { it.isNotBlank() }

    fun setCustomGlbName(context: Context, name: String?) {
        sp(context).edit().putString("custom_glb_name", name).apply()
    }

    fun getBridgeUrl(context: Context, bridgeId: String, fallback: String): String =
        sp(context).getString("bridge_url_$bridgeId", fallback)?.takeIf { it.isNotBlank() } ?: fallback

    fun setBridgeUrl(context: Context, bridgeId: String, url: String) {
        sp(context).edit().putString("bridge_url_$bridgeId", url.trim()).apply()
    }

    fun getRoutines(context: Context): List<UniverseRoutine> {
        val raw = sp(context).getString("routines_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                UniverseRoutine(id = "r1", title = "Morning Briefing", timeLabel = "08:00 AM", command = "Give me a concise morning briefing with top priorities and weather tips."),
                UniverseRoutine(id = "r2", title = "Focus Mode Launch", timeLabel = "10:00 AM", command = "Plan a 90-minute deep work sprint for my main project."),
                UniverseRoutine(id = "r3", title = "Evening Recap", timeLabel = "09:00 PM", command = "Summarize what I should prepare for tomorrow morning.")
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                UniverseRoutine(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    timeLabel = o.optString("timeLabel"),
                    command = o.optString("command"),
                    enabled = o.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveRoutines(context: Context, list: List<UniverseRoutine>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("timeLabel", it.timeLabel)
                put("command", it.command)
                put("enabled", it.enabled)
            })
        }
        sp(context).edit().putString("routines_json", arr.toString()).apply()
    }

    fun getVaultNotes(context: Context): List<VaultNote> {
        val raw = sp(context).getString("vault_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                VaultNote(id = "v1", title = "Primary AI Identity", content = "Main assistant is K inside AI UNIVERSE, powered by the user's Gemini API key.", tag = "Core"),
                VaultNote(id = "v2", title = "Preferred Style", content = "Concise, helpful, EN/HI friendly responses with actionable next steps.", tag = "Memory")
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                VaultNote(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    tag = o.optString("tag", "Memory"),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveVaultNotes(context: Context, list: List<VaultNote>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("content", it.content)
                put("tag", it.tag)
                put("updatedAt", it.updatedAt)
            })
        }
        sp(context).edit().putString("vault_json", arr.toString()).apply()
    }

    fun getVisionProfiles(context: Context): List<VisionProfile> {
        val raw = sp(context).getString("vision_profiles_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                VisionProfile(id = "vp1", name = "Explain Screen", prompt = "Explain everything important on this screenshot clearly with bullet takeaways."),
                VisionProfile(id = "vp2", name = "Solve / Debug", prompt = "Find any question, math problem, or code bug in this image and solve it step by step."),
                VisionProfile(id = "vp3", name = "OCR + Translate", prompt = "Extract all text from this image and translate cleanly to English and Hindi.")
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                VisionProfile(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name"),
                    prompt = o.optString("prompt")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveVisionProfiles(context: Context, list: List<VisionProfile>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("prompt", it.prompt)
            })
        }
        sp(context).edit().putString("vision_profiles_json", arr.toString()).apply()
    }
}
