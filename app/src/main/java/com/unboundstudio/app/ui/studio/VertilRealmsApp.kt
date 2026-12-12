package com.unboundstudio.app.ui.studio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unboundstudio.app.bridge.GodotBridgeClient
import com.unboundstudio.app.ui.theme.VertilRealmsMark
import com.unboundstudio.app.ui.theme.VertilRealmsTheme

@Composable
fun VertilRealmsApp(
    cliente: GodotBridgeClient,
    puenteListo: () -> Boolean,
) {
    val vm: StudioViewModel = viewModel(factory = StudioViewModelFactory(cliente, puenteListo))
    val state by vm.uiState.collectAsStateWithLifecycle()

    VertilRealmsTheme {
        BackHandler(enabled = state.fullscreenPreview || state.activeTab != StudioTab.INICIO) {
            if (state.fullscreenPreview) {
                vm.toggleFullscreenPreview(false)
            } else {
                vm.selectTab(StudioTab.INICIO)
            }
        }

        if (state.fullscreenPreview) {
            // Modo Vista Previa Pantalla Completa: deja el motor Godot 100% visible y táctil
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(12.dp),
            ) {
                Surface(
                    onClick = { vm.toggleFullscreenPreview(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("exit_fullscreen_button"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloseFullscreen,
                            contentDescription = "Salir de pantalla completa",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Volver al Estudio",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            return@VertilRealmsTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val isViewportTransparent = state.activeTab == StudioTab.ESTUDIO

            val contentBg = if (isViewportTransparent) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(contentBg),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        header = {
                            VertilRealmsMark(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .size(30.dp),
                            )
                        },
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tab.etiqueta, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        StudioTabContent(state = state, vm = vm)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(contentBg),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .statusBarsPadding(),
                    ) {
                        StudioTabContent(state = state, vm = vm)
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tab.etiqueta, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabContent(state: StudioUiState, vm: StudioViewModel) {
    when (state.activeTab) {
        StudioTab.INICIO -> HomeTab(state = state, vm = vm)
        StudioTab.ESTUDIO -> WorkspaceTab(state = state, vm = vm)
        StudioTab.HERRAMIENTAS -> ToolsLabTab(state = state, vm = vm)
        StudioTab.AJUSTES -> SettingsTab(state = state, vm = vm)
    }
}

@Composable
private fun TabIcon(tab: StudioTab, selected: Boolean) {
    val icon = when (tab) {
        StudioTab.INICIO -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        StudioTab.ESTUDIO -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
        StudioTab.HERRAMIENTAS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
        StudioTab.AJUSTES -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
    Icon(imageVector = icon, contentDescription = tab.etiqueta)
}
