package com.unboundstudio.app.spike

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unboundstudio.app.bridge.GodotBridgeClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla del spike del puente (Fase 0, punto 4 de ESTADO.md).
 * Mide la latencia Kotlin → JNI → GodotBridge.ping() y prueba herramientas
 * reales de la Capa 0 contra el motor vivo. El motor corre detrás de este panel.
 *
 * Lección del teléfono (11-dic-2026): el ping automático disparaba antes de que
 * el motor terminara de arrancar y la emisión se perdía en silencio (timeout).
 * Ahora espera a que el plugin Kotlin marque el bucle principal como arrancado.
 */
@Composable
fun SpikeScreen(cliente: GodotBridgeClient, puenteListo: () -> Boolean = { true }) {
    val scope = rememberCoroutineScope()
    var lineas by remember { mutableStateOf(listOf("Esperando primer ping...")) }
    var ocupado by remember { mutableStateOf(false) }

    fun ejecutar(titulo: String, bloque: suspend () -> String) {
        if (ocupado) return
        ocupado = true
        scope.launch {
            val salida = withContext(Dispatchers.IO) { bloque() }
            lineas = lineas + salida
            ocupado = false
        }
    }

    LaunchedEffect(Unit) {
        // El motor tarda varios segundos en arrancar; no disparar ping antes de tiempo.
        if (!puenteListo()) {
            lineas = listOf("Arrancando el motor… el ping se dispara cuando esté listo")
        }
        while (!puenteListo()) {
            delay(400)
        }
        val salida = withContext(Dispatchers.IO) { cliente.ping().resumen() }
        lineas = listOf(salida)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xE6161B2E),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Spike del puente — Fase 0 (punto 4)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF5FD0E8),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        ejecutar("ping") { cliente.ping().resumen() }
                    }, modifier = Modifier.weight(1f)) { Text("Ping") }
                    Button(onClick = {
                        ejecutar("latencia") {
                            val tiempos = mutableListOf<Double>()
                            repeat(10) { tiempos.add(cliente.ping("t$it").latenciaMs) }
                            tiempos.sort()
                            val media = tiempos.average()
                            "Latencia ping x10 — media %.2f ms · mín %.2f · máx %.2f"
                                .format(media, tiempos.first(), tiempos.last())
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Latencia x10") }
                    Button(onClick = {
                        ejecutar("apis") {
                            val r = cliente.llamar("list_allowed_apis")
                            r.resumen() + " · lista negra: " +
                                (r.evidencia?.optJSONArray("lista_negra")?.unir(", ") ?: "?")
                        }
                    }, modifier = Modifier.weight(1f)) { Text("list_allowed_apis") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        ejecutar("classdb") {
                            val r = cliente.llamar(
                                "classdb_list",
                                org.json.JSONObject().put("filtro", "CharacterBody"),
                            )
                            "classdb_list(CharacterBody): " +
                                (r.evidencia?.optJSONArray("clases")?.unir(", ") ?: r.error ?: "?")
                        }
                    }, modifier = Modifier.weight(1f)) { Text("classdb_list") }
                    Button(onClick = {
                        ejecutar("nodo") {
                            val crear = cliente.llamar(
                                "node_create",
                                org.json.JSONObject()
                                    .put("padre", "/root")
                                    .put("clase", "Label")
                                    .put("nombre", "NodoDelSpike"),
                            )
                            val borrar = cliente.llamar(
                                "node_delete",
                                org.json.JSONObject().put("ruta", "/root/NodoDelSpike"),
                            )
                            "node_create+delete: crear ${crear.ok} (${crear.evidencia?.optString("ruta", "?")}) · borrar ${borrar.ok}"
                        }
                    }, modifier = Modifier.weight(1f)) { Text("node_create") }
                    Button(onClick = {
                        ejecutar("errores") {
                            val r = cliente.llamar("game_errors")
                            "game_errors: total ${r.evidencia?.optInt("total", -1)}"
                        }
                    }, modifier = Modifier.weight(1f)) { Text("game_errors") }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .background(Color(0xFF0D1120), RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                ) {
                    for (linea in lineas.takeLast(12)) {
                        Text(
                            linea,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = Color(0xFFC9D6E3),
                        )
                    }
                }
            }
        }
    }
}

/** Resumen legible de una respuesta con el contrato estándar. */
private fun GodotBridgeClient.Respuesta.resumen(): String = if (ok) {
    "ping ok — ${String.format("%.2f", latenciaMs)} ms · ${evidencia?.optString("motor", "?")} · puente ${evidencia?.optString("version_puente", "?")}"
} else {
    "ERROR: $error"
}

/** org.json.JSONArray no es Iterable: unir sus elementos a mano. */
private fun org.json.JSONArray.unir(separador: String): String {
    val partes = mutableListOf<String>()
    for (i in 0 until length()) partes.add(optString(i))
    return partes.joinToString(separador)
}
