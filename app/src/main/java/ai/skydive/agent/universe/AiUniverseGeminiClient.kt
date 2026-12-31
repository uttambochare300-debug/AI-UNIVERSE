package ai.skydive.agent.universe

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import ai.skydive.agent.core.AgentPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class MultiAgentStepResult(
    val agentName: String,
    val source: String,
    val output: String,
    val success: Boolean
)

/**
 * Direct Gemini REST client for AI UNIVERSE (K):
 * - Zero hardcoded API keys: reads exclusively from AgentPrefs (hardware-backed SecurePreferences).
 * - Powers K — Agent Universe single-agent chat & multi-agent sequential collaboration.
 * - Powers Kocur Vision multi-modal image analysis.
 * - Powers OpenMontage 12-pipeline storyboard script generation.
 * - Powers MCP bridge HTTP reachability checks.
 */
object AiUniverseGeminiClient {

    fun getApiKey(context: Context): String {
        val dedicated = AgentPrefs.getDedicatedGeminiApiKey(context).trim()
        if (dedicated.isNotBlank()) return dedicated
        return AgentPrefs.getBrainApiKey(context).trim()
    }

    fun getActiveModel(context: Context): String {
        val saved = AgentPrefs.getBrainModel(context).trim()
        return saved.ifBlank { "gemini-2.5-flash" }
    }

    suspend fun generateText(
        context: Context,
        prompt: String,
        systemInstruction: String? = null,
        imageBitmap: Bitmap? = null,
        modelOverride: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = getApiKey(context)
        if (key.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API key missing. Open Settings (gear icon) and add your Gemini API key.")
            )
        }
        val model = (modelOverride ?: getActiveModel(context)).removePrefix("models/")
        runCatching {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val parts = JSONArray()
            if (imageBitmap != null) {
                val scaled = scaleBitmapDown(imageBitmap, 1024)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().put("mime_type", "image/jpeg").put("data", b64)
                    )
                )
            }
            parts.put(JSONObject().put("text", prompt))

            val body = JSONObject().apply {
                if (!systemInstruction.isNullOrBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                    )
                }
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            }

            conn.outputStream.use { os -> os.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(respText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP $code"
                throw RuntimeException("Gemini API error: $errMsg")
            }

            val json = JSONObject(respText)
            val text = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.let { arr ->
                    buildString {
                        for (i in 0 until arr.length()) {
                            append(arr.optJSONObject(i)?.optString("text").orEmpty())
                        }
                    }
                }
                ?.trim()
                .orEmpty()

            if (text.isBlank()) throw RuntimeException("Gemini returned an empty response.")
            text
        }
    }

    suspend fun runMultiAgentChain(
        context: Context,
        agents: List<AgencyAgent>,
        task: String,
        onStepStart: (AgencyAgent, Int) -> Unit = { _, _ -> },
        onStepDone: (MultiAgentStepResult, Int) -> Unit = { _, _ -> }
    ): List<MultiAgentStepResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<MultiAgentStepResult>()
        val memoryContext = AiUniverseStore.getVaultNotes(context)
            .take(5)
            .joinToString("\n") { "- ${it.title}: ${it.content}" }

        var rollingBrief = task
        agents.forEachIndexed { idx, agent ->
            withContext(Dispatchers.Main) { onStepStart(agent, idx) }
            val stepPrompt = buildString {
                append("User Mission:\n$task\n\n")
                if (memoryContext.isNotBlank()) {
                    append("User Vault Memory:\n$memoryContext\n\n")
                }
                if (idx > 0) {
                    append("Previous Agent Output:\n$rollingBrief\n\n")
                    append("Continue from the previous agent's work in your specialist role (${agent.name}). Keep output structured, concise, and actionable.")
                } else {
                    append("Provide your specialist contribution concisely and clearly.")
                }
            }
            val res = generateText(
                context = context,
                prompt = stepPrompt,
                systemInstruction = agent.systemPrompt.ifBlank { "You are ${agent.name}. ${agent.description}" }
            )
            val step = res.fold(
                onSuccess = {
                    rollingBrief = it
                    MultiAgentStepResult(agent.name, agent.source, it, true)
                },
                onFailure = {
                    MultiAgentStepResult(agent.name, agent.source, it.message ?: "Failed", false)
                }
            )
            results.add(step)
            withContext(Dispatchers.Main) { onStepDone(step, idx) }
            if (!step.success) return@forEachIndexed
        }
        results
    }

    suspend fun pingHttpEndpoint(urlString: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(urlString.trim())
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
            }
            val code = conn.responseCode
            conn.disconnect()
            true to "Reachable (HTTP $code)"
        }.getOrElse { e ->
            false to (e.message ?: "Unreachable")
        }
    }

    private fun scaleBitmapDown(bmp: Bitmap, maxDim: Int): Bitmap {
        val max = maxOf(bmp.width, bmp.height)
        if (max <= maxDim) return bmp
        val ratio = maxDim.toFloat() / max.toFloat()
        return Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
    }
}
