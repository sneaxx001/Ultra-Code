package com.ultracode.app.core

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class Agent(
    val id: String,
    val name: String,
    val tagline: String,
    val description: String,
    val accent: Long,
    val baseDeps: String,
    val installScript: String,
    val launchCommand: String,
    val docsUrl: String
)

object Agents {
    val list = listOf(
        Agent(
            id = "opencode",
            name = "Opencode",
            tagline = "Terminal-first AI coding agent",
            description = "Açıq mənbəli, terminalda işləyən kodlaşdırma agenti. Model seçimi genişdir.",
            accent = 0xFF7C5CFF,
            baseDeps = "curl ca-certificates git",
            installScript = "curl -fsSL https://opencode.ai/install | bash",
            launchCommand = "opencode",
            docsUrl = "https://opencode.ai/docs"
        ),
        Agent(
            id = "kilocode",
            name = "Kilo Code",
            tagline = "Komanda rejimli kod agenti",
            description = "Planlaşdırma, kodlaşdırma və yoxlama rejimləri ilə işləyən AI coding agent.",
            accent = 0xFF22D3EE,
            baseDeps = "curl ca-certificates git nodejs npm",
            installScript = "npm install -g @kilocode/cli@latest",
            launchCommand = "kilocode",
            docsUrl = "https://kilocode.ai"
        ),
        Agent(
            id = "aider",
            name = "Aider",
            tagline = "Reponu bilən cüt proqramçı",
            description = "Git tarixçəsini oxuyan, faylları redaktə edən CLI cüt proqramçı.",
            accent = 0xFF34D399,
            baseDeps = "python3 python3-pip git",
            installScript = "python3 -m pip install --upgrade aider-chat",
            launchCommand = "aider",
            docsUrl = "https://aider.chat"
        ),
        Agent(
            id = "goose",
            name = "Goose",
            tagline = "Lokal işləyə bilən agent",
            description = "Block-un açıq mənbəli agenti: fayl, terminal və MCP alətləri ilə işləyir.",
            accent = 0xFFFBBF24,
            baseDeps = "curl ca-certificates bzip2",
            installScript = "curl -fsSL https://github.com/block/goose/releases/download/stable/download_cli.sh | bash",
            launchCommand = "goose",
            docsUrl = "https://block.github.io/goose"
        )
    )

    fun byId(id: String): Agent = list.firstOrNull { it.id == id } ?: list.first()
}

enum class AgentStatus { NOT_INSTALLED, RUNNING, READY, FAILED }

data class AgentState(
    val status: AgentStatus = AgentStatus.NOT_INSTALLED,
    val progress: Float = 0f,
    val log: List<String> = emptyList(),
    val error: String? = null
)

/**
 * Installs agents *inside* the Ubuntu rootfs (apt + npm/pip + upstream installers)
 * and tracks progress for the UI.
 */
object AgentManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _states = MutableStateFlow<Map<String, AgentState>>(emptyMap())
    val states: StateFlow<Map<String, AgentState>> = _states.asStateFlow()

    fun stateOf(id: String): AgentState = _states.value[id] ?: AgentState()

    private fun update(id: String, block: (AgentState) -> AgentState) {
        val current = _states.value[id] ?: AgentState()
        _states.value = _states.value + (id to block(current))
    }

    fun reset(id: String) {
        _states.value = _states.value - id
    }

    fun install(context: Context, agent: Agent) {
        val current = stateOf(agent.id)
        if (current.status == AgentStatus.RUNNING) return

        if (!Proot.isReady(context)) {
            update(agent.id) {
                it.copy(
                    status = AgentStatus.FAILED,
                    progress = 0f,
                    error = "Ubuntu/PRoot hazır deyil. Ayarlar → Ubuntu bölməsindən quraşdırın.",
                    log = listOf("Ön şərt yoxdur: Ubuntu rootfs və proot ikilisi tapılmadı.")
                )
            }
            return
        }

        val app = context.applicationContext
        update(agent.id) {
            AgentState(status = AgentStatus.RUNNING, progress = 0.05f, log = listOf("Quraşdırma başladı: ${agent.name}"))
        }

        scope.launch {
            val steps = listOf(
                "apt-get update -y",
                "apt-get install -y --no-install-recommends ${agent.baseDeps}",
                agent.installScript
            )
            try {
                steps.forEachIndexed { index, command ->
                    update(agent.id) {
                        it.copy(
                            progress = 0.08f + 0.85f * (index.toFloat() / steps.size),
                            log = (it.log + "$ $command").takeLast(120)
                        )
                    }
                    val code = Proot.exec(app, command) { line ->
                        if (line.isNotBlank()) {
                            update(agent.id) { it.copy(log = (it.log + line).takeLast(120)) }
                        }
                    }
                    if (code != 0) {
                        ErrorLog.w("AGENT", "${agent.id}: '$command' çıxış kodu $code")
                    }
                }
                update(agent.id) {
                    it.copy(
                        status = AgentStatus.READY,
                        progress = 1f,
                        log = (it.log + "✓ ${agent.name} hazırdır. Terminalda '${agent.launchCommand}' ilə açılır.").takeLast(120)
                    )
                }
                ErrorLog.i("AGENT", "${agent.id} quraşdırıldı")
            } catch (t: Throwable) {
                ErrorLog.e("AGENT", "${agent.id} quraşdırılmadı: ${t.message}", t)
                update(agent.id) {
                    it.copy(
                        status = AgentStatus.FAILED,
                        error = t.message ?: t.javaClass.simpleName,
                        log = (it.log + "Xəta: ${t.message}").takeLast(120)
                    )
                }
            }
        }
    }
}
