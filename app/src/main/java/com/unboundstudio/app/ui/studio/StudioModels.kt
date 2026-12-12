package com.unboundstudio.app.ui.studio

enum class StudioTab(val etiqueta: String) {
    INICIO("Inicio"),
    ESTUDIO("Estudio"),
    HERRAMIENTAS("Puente"),
    AJUSTES("Ajustes"),
}

enum class StudioPanelState(val etiqueta: String) {
    OCULTO("Oculto"),
    COMPACTO("Compacto"),
    EXPANDIDO("Expandido"),
}

enum class WorkspaceSubTab(val etiqueta: String) {
    PROMPT("Prompt"),
    REGISTRO("Registro"),
    ESCENA("Escena"),
    INSPECTOR("Inspector"),
}

data class SceneNodeItem(
    val nombre: String,
    val clase: String,
    val ruta: String,
    val profundidad: Int,
)

data class NodePropertySnapshot(
    val ruta: String,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotY: Float = 0f,
    val visible: Boolean = true,
    val is3D: Boolean = false,
)

data class ToolLogEntry(
    val herramienta: String,
    val ok: Boolean,
    val resumen: String,
    val latenciaMs: Double,
)

data class StudioUiState(
    val motorConectado: Boolean = false,
    val estadoMotor: String = "Arrancando motor Godot 4.8…",
    val versionMotor: String = "4.8-stable",
    val versionPuente: String = "?",
    val latenciaMs: Double? = null,
    val ocupado: Boolean = false,
    val activeTab: StudioTab = StudioTab.INICIO,
    val panelState: StudioPanelState = StudioPanelState.COMPACTO,
    val workspaceSubTab: WorkspaceSubTab = WorkspaceSubTab.PROMPT,
    val immersiveMode: Boolean = false,
    val promptInput: String = "",
    val lastPromptStatus: String? = null,
    val activeGameScene: String? = null,
    val sceneNodes: List<SceneNodeItem> = emptyList(),
    val selectedNode: NodePropertySnapshot? = null,
    val logs: List<ToolLogEntry> = emptyList(),
    val customToolName: String = "ping",
    val customArgsJson: String = "{}",
    val qualityProfile: String = "medium",
    val adaptiveFps: Boolean = false,
    val targetFps: Int = 30,
    val musicVolume: Float = 0.85f,
    val sfxVolume: Float = 0.85f,
    val uiVolume: Float = 1.0f,
    val musicMuted: Boolean = false,
    val sfxMuted: Boolean = false,
)
