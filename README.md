# AI UNIVERSE — Main AI: K

A unified, standalone Android AI companion combining real features, assets, animations, and catalogs from **15 analyzed GitHub repositories** inside one cosmic neon purple/cyan HUD app — **no external repo installs required**.

## Highlights
- **Cosmic K HUD Cockpit** — Segmented `Assistant | Chat` toggle, live `ONLINE AI · ACT` Gemini status pill, real live `BAT / RAM / Network / Clock / Free GB` telemetry cards, concentric targeting-reticle animated companion stage with `<` `>` carousel, quick action pills, rounded prompt composer, and 8-icon neon-bordered bottom dock (`Talk`, `Type`, `Today`, `Sys`, `Disk`, `Agents`, `Media`, `Mode`).
- **6 Real Animated Blender WebP Companions (60 states)** — `winged_visor`, `pulse`, `aura`, `lumi`, `nova`, `aero` with pixel-measured lip-sync mouth EQ + pluggable `.glb`/`.vrm` import slot.
- **K — Agent Universe (308 Agents)** — **298 real `agency-agents` personas** across 19 divisions + **10 autonomous repo agents** (`deepx-jarvis`, `closepaw`, `open-jarvis`, `Orbit-Assistant`, `Kocur-Ai`, `OpenMontage`, `codebase-memory-mcp`, `rea`, `ITACHI`, `open-skydive`) with search, direct Gemini chat, and sequential multi-agent workflow chaining.
- **Universe Studios** — 3D Companion Studio, Voice & TTS Studio (17 engines incl. Android TTS, Gemini Live Audio, Cartesia, Kokoro/Piper/Chatterbox, OmniVoice & all 12 VoiceStudio engines), STT Lab (Silero VAD v6.2 + **69 Handy GGUF models**), OpenMontage Video Backlot (**12 pipelines** + Gemini storyboard builder), and **12 playable bundled SFX cues**.
- **Cross-Repo Tools & Memory** — Today & Routines (`Orbit` + `ITACHI`), Kocur Vision Analyzer (Gemini multimodal image picker + prompt profiles), Smart Vault & Markdown Memory (`Orbit` + `closepaw`), System & Diagnostics (`Shizuku`/`Termux` detection, live permissions), Disk & Model Manager, MCP & Companion Host Hub (7 bridges + real HTTP ping), Prompt Library, and Theme/Mode Studio (*Cosmic K HUD*, *Frutiger Aero*, *Nebula Glass*, *Obsidian OLED*).
- **Full DeepX Jarvis v4.7.0 Settings & Capabilities** — Hardware-backed `SecurePreferences` Gemini API Key Vault, `GeminiModelDiscovery`, Live Duplex Audio Call, ML Kit Subject Segmentation & Devanagari OCR, Accessibility Screen Control (Android 12–16 fix), and Floating Overlay HUD.

## GitHub Actions Automated APK Build
See `.github/workflows/android-build.yml` for automated testing, lint, debug APK, release APK (supports optional `AI_UNIVERSE_KEYSTORE_B64`, `AI_UNIVERSE_KEYSTORE_PASSWORD`, `AI_UNIVERSE_KEY_ALIAS`, `AI_UNIVERSE_KEY_PASSWORD` secrets), integrity checksums, artifact uploads, and GitHub Releases.

## Local Build
```bash
./gradlew assembleSideloadDebug
./gradlew assembleSideloadRelease
```
No API keys are hardcoded. Enter your own Gemini API key inside the app's **Settings** gear.

## Note on 4 Private Repositories
`new-ai`, `Voice`, `Ayra-3-`, and `jarvises2-` returned HTTP 403 during scanning because they were private and not attached to the project scope. Attach them anytime to integrate their unique assets in a follow-up build.
