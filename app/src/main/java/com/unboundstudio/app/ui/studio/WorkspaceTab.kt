package com.unboundstudio.app.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unboundstudio.app.ui.theme.JetBrainsMonoFontFamily

@Composable
fun WorkspaceTab(state: StudioUiState, vm: StudioViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Parte superior transparente: expone el viewport vivo de GodotFragment detrás
        Box(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { vm.refrescarArbolEscena() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("workspace_refresh_tree"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refrescar árbol",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (state.activeGameScene != null) {
                    Surface(
                        onClick = { vm.detenerEscenaActiva() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("workspace_stop_scene"),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Detener",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "Stop",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onError,
                            )
                        }
                    }
                }
                Surface(
                    onClick = { vm.toggleFullscreenPreview(true) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("workspace_fullscreen_button"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "Pantalla completa",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            "Vista",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Panel inferior unificado: Puente / Escena / Inspector
        Surface(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = state.workspaceSubTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    WorkspaceSubTab.entries.forEach { sub ->
                        Tab(
                            selected = state.workspaceSubTab == sub,
                            onClick = { vm.selectWorkspaceSubTab(sub) },
                            modifier = Modifier.testTag("workspace_subtab_${sub.name.lowercase()}"),
                            text = { Text(sub.etiqueta, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }

                when (state.workspaceSubTab) {
                    WorkspaceSubTab.PUENTE -> WorkspaceBridgePane(state = state, vm = vm)
                    WorkspaceSubTab.ESCENA -> WorkspaceSceneTreePane(state = state, vm = vm)
                    WorkspaceSubTab.INSPECTOR -> WorkspaceInspectorPane(state = state, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun WorkspaceBridgePane(state: StudioUiState, vm: StudioViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = false,
                onClick = { vm.construirMundoStreamingFase3() },
                enabled = state.motorConectado && !state.ocupado,
                label = { Text("Mundo 3D") },
            )
            FilterChip(
                selected = false,
                onClick = { vm.construirShowcasePresentacionFase2() },
                enabled = state.motorConectado && !state.ocupado,
                label = { Text("FX Fase 2") },
            )
            FilterChip(
                selected = false,
                onClick = { vm.ejecutarEscenaGuardada("res://generado/fase3_world_showcase.tscn") },
                enabled = state.motorConectado && !state.ocupado,
                label = { Text("Run Showcase") },
            )
        }

        OutlinedTextField(
            value = state.customToolName,
            onValueChange = { vm.updateCustomTool(it, state.customArgsJson) },
            label = { Text("Herramienta del puente (62 disponibles)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workspace_tool_name_input"),
        )

        OutlinedTextField(
            value = state.customArgsJson,
            onValueChange = { vm.updateCustomTool(state.customToolName, it) },
            label = { Text("Argumentos JSON") },
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workspace_tool_args_input"),
        )

        Button(
            onClick = { vm.ejecutarHerramientaPersonalizada() },
            enabled = state.motorConectado && !state.ocupado,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("workspace_execute_tool_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.padding(end = 6.dp),
            )
            Text("Ejecutar en Godot")
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (log in state.logs.take(5)) {
                Text(
                    text = "${if (log.ok) "OK" else "ERR"} [${log.herramienta}] (${"%.1f".format(log.latenciaMs)} ms): ${log.resumen}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = if (log.ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun WorkspaceSceneTreePane(state: StudioUiState, vm: StudioViewModel) {
    if (state.sceneNodes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Toca Refrescar para leer el árbol vivo de Godot",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(state.sceneNodes, key = { it.ruta }) { node ->
            val selected = state.selectedNode?.ruta == node.ruta
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (node.profundidad.coerceAtMost(5) * 12).dp)
                    .minimumInteractiveComponentSize()
                    .clickable { vm.seleccionarNodoParaInspector(node.ruta) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = node.nombre,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = node.clase,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceInspectorPane(state: StudioUiState, vm: StudioViewModel) {
    val node = state.selectedNode
    if (node == null) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Selecciona un nodo en la pestaña Escena para editar sus propiedades reales en vivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    var x by remember(node.ruta) { mutableFloatStateOf(node.posX) }
    var y by remember(node.ruta) { mutableFloatStateOf(node.posY) }
    var z by remember(node.ruta) { mutableFloatStateOf(node.posZ) }
    var rotY by remember(node.ruta) { mutableFloatStateOf(node.rotY) }
    var visible by remember(node.ruta) { mutableStateOf(node.visible) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = node.ruta,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        if (node.is3D) {
            TransformSliderRow("Pos X", x, -25f..25f) { x = it }
            TransformSliderRow("Pos Y", y, -10f..25f) { y = it }
            TransformSliderRow("Pos Z", z, -25f..25f) { z = it }
            TransformSliderRow("Rot Y", rotY, -180f..180f) { rotY = it }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Visible", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = visible, onCheckedChange = { visible = it })
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { vm.seleccionarNodoParaInspector(node.ruta) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
                Text("Releer")
            }
            Button(
                onClick = { vm.aplicarTransformacionNodo(x, y, z, rotY, visible) },
                enabled = !state.ocupado,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("inspector_apply_button"),
            ) {
                Text("Aplicar")
            }
        }
    }
}

@Composable
private fun TransformSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                "%.2f".format(value),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}
