package com.unboundstudio.app.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unboundstudio.app.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SettingsTab(state: StudioUiState, vm: StudioViewModel) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Ajustes del Motor",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Conectados en directo a QualityService y AudioService",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Rendimiento y Calidad", style = MaterialTheme.typography.titleMedium)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf("low" to "Baja", "medium" to "Media", "high" to "Alta").forEach { (id, label) ->
                                FilterChip(
                                    selected = state.qualityProfile == id,
                                    onClick = { vm.aplicarCalidad(id, state.adaptiveFps, state.targetFps) },
                                    enabled = state.motorConectado,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quality_chip_$id"),
                                    label = { Text(label) },
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf(30, 60).forEach { fps ->
                                FilterChip(
                                    selected = state.targetFps == fps,
                                    onClick = { vm.aplicarCalidad(state.qualityProfile, state.adaptiveFps, fps) },
                                    enabled = state.motorConectado,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("fps_chip_$fps"),
                                    label = { Text("$fps FPS") },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Escala adaptativa por FPS", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Degrada calidad automáticamente si cae bajo objetivo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.adaptiveFps,
                                onCheckedChange = { vm.aplicarCalidad(state.qualityProfile, it, state.targetFps) },
                                enabled = state.motorConectado,
                                modifier = Modifier.testTag("adaptive_fps_switch"),
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Buses de Audio (AudioServer)", style = MaterialTheme.typography.titleMedium)

                        AudioBusRow(
                            label = "Música",
                            volume = state.musicVolume,
                            muted = state.musicMuted,
                            enabled = state.motorConectado,
                            onVolumeChange = {
                                vm.aplicarAudio(it, state.sfxVolume, state.uiVolume, state.musicMuted, state.sfxMuted)
                            },
                            onMuteChange = {
                                vm.aplicarAudio(state.musicVolume, state.sfxVolume, state.uiVolume, it, state.sfxMuted)
                            },
                        )

                        AudioBusRow(
                            label = "Efectos (SFX)",
                            volume = state.sfxVolume,
                            muted = state.sfxMuted,
                            enabled = state.motorConectado,
                            onVolumeChange = {
                                vm.aplicarAudio(state.musicVolume, it, state.uiVolume, state.musicMuted, state.sfxMuted)
                            },
                            onMuteChange = {
                                vm.aplicarAudio(state.musicVolume, state.sfxVolume, state.uiVolume, state.musicMuted, it)
                            },
                        )

                        AudioBusRow(
                            label = "Interfaz (UI)",
                            volume = state.uiVolume,
                            muted = false,
                            showMute = false,
                            enabled = state.motorConectado,
                            onVolumeChange = {
                                vm.aplicarAudio(state.musicVolume, state.sfxVolume, it, state.musicMuted, state.sfxMuted)
                            },
                            onMuteChange = {},
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Runtime y Puente", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Motor: ${state.versionMotor} · Puente: ${state.versionPuente}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Capas activas: Capa 0 (24+ping) + Capa 1 (16) + Fase 2 (14) + Fase 3 (8)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioBusRow(
    label: String,
    volume: Float,
    muted: Boolean,
    enabled: Boolean,
    showMute: Boolean = true,
    onVolumeChange: (Float) -> Unit,
    onMuteChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "${(volume * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (showMute) {
                    Switch(
                        checked = !muted,
                        onCheckedChange = { active -> onMuteChange(!active) },
                        enabled = enabled,
                    )
                }
            }
        }
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            enabled = enabled,
            valueRange = 0f..1f,
        )
    }
}
