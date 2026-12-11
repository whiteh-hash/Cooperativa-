# PUENTE.md — Mapa del puente del agente (GodotBridge)

Versión: 1.2 (2026-12-11). Referencia: spec v0.3.1 §8.
Este documento se escribe ANTES de la Fase 1. La Fase 1 no arranca sin él completo.

## 0. Contrato de respuesta estándar

Toda herramienta del puente responde con la misma estructura. Sin excepciones.

```json
{
  "ok": true,
  "error": null,
  "evidencia": "lo que el motor devolvió: valor leído, ruta del nodo, líneas de log",
  "hash_estado": "resumen del estado del proyecto tras la acción (opcional)"
}
```

Reglas:

1. `verify` es parte de la herramienta, no un paso aparte: cada llamada confirma su
   efecto leyendo el estado real del motor antes de responder.
2. Si `ok` es false, `error` contiene el error REAL del motor (línea y carácter en
   scripts; nodo y propiedad en escenas). El agente corrige con ese texto, nunca con
   suposiciones.
3. `hash_estado` cambia si y solo si la acción modificó el proyecto. Sirve para
   detectar acciones que dicen hacer pero no hacen.

## 0bis. Transporte y convenciones (v1.2 — implementado y validado en Fase 0)

**Transporte Kotlin ↔ GDScript** (mismo proceso, decisión v0.3.1 §4): el plugin
Android `UnboundBridge` (Kotlin, `GodotPlugin`) emite la señal
`tool_request(id, herramienta, args_json)`; el autoload GDScript `GodotBridge`
la ejecuta contra el motor real y responde llamando a `UnboundBridge.toolResponse(id, respuesta_json)`
(`@UsedByGodot`). El lado Kotlin espera con un `CompletableFuture` + timeout.
Es el camino JNI oficialmente documentado de Godot 4.8 (verificado contra el AAR
de Maven Central). En headless (CI/sandbox) las llamadas entran por
`GodotBridge.dispatch_json()` / `dispatch_json_async()`.

**Arranque y handshake (v1.2 — lección del teléfono 11-dic-2026):** en el AAR
4.8.0.stable, `emitSignal` falla en silencio si la señal aún no se registró con
el nativo (ocurre en `onInitRenderView`, después de `initEngine`), y el autoload
conecta durante `Main::start`. Por eso el transporte tiene dos vallas: (1)
Kotlin no emite hasta `onGodotMainLoopStarted()` del plugin (bucle principal
arriba ⇒ registro nativo hecho y autoload ejecutado); (2) el autoload, tras
conectar `tool_request` con éxito, llama al handshake `puenteListo(version)`
(@UsedByGodot) para confirmar el camino de vuelta; Kotlin da 5 s de gracia y
reporta errores específicos ("motor sin arrancar" / "handshake ausente") en vez
de timeouts ciegos. La conexión GDScript reintenta hasta 300 frames antes de
rendirse y solo marca "conectado" si `connect()` devolvió OK.

**Contrato de marshalling JSON → Variant**: tipos complejos viajan como
`{"$type": "Vector3", "x": .., "y": .., "z": ..}` (también `Vector2`, `Vector2i`,
`Vector3i`, `Rect2`, `Color`, `NodePath`). El resto: números, strings, bools,
arrays y objetos anidados. La vuelta usa la misma convención.

**Síncrono vs asíncrono**: todas las herramientas responden al instante excepto
`game_input` y `run_headless_test`, que esperan frames del motor antes de
verificar (`dispatch_json_async`). El transporte con Kotlin cubre ambas.

**Rutas de escritura**: en CI/escritorio `res://` es escribible. En dispositivo,
`res://` es de solo lectura (APK): el puente redirige las escrituras a un espejo
`user://unbound/...` y la lectura prueba la ruta original y luego el espejo.
La persistencia real de ajustes en dispositivo va por el punto de control (§9.3
de la spec).

**hash_estado**: string derivado de {contador de escrituras, claves de
ProjectSettings cambiadas, número de nodos del árbol}. Cambia si y solo si la
acción modificó el proyecto. Las herramientas de lectura devuelven el mismo hash
en llamadas consecutivas.

**ping** (spike de Fase 0, §19): herramienta extra fuera de las 24 de Capa 0 —
echo de versiones (puente, Capa 0, motor) y frame actual. La latencia real la
mide el cliente Kotlin con nanotime alrededor de la llamada.

## 1. Regla de admisión de herramientas

Una herramienta nueva solo se crea si cumple las tres:

- **R1**: los genéricos de Capa 0 no lo resuelven en ≤2 llamadas.
- **R2**: el agente la necesita en más de un escenario recurrente (no es un caso único).
- **R3**: es agnóstica al género. Si su nombre o parámetros asumen un género
  ("spawn_tiger"), muere: se expresa como datos del documento de diseño (§12).

Cada herramienta documentada aquí necesita: nombre, argumentos, retorno, criterio de
verify y un test headless. Sin test no se implementa.

## 2. Capa 0 — Genéricos de reflexión (24 herramientas, Fase 1)

Tocan cualquier clase del motor porque clase, propiedad y método van como parámetros.
Reutilizan las implementaciones GDScript de Beckett Lite (§8.5 de la spec) sin su
envoltorio MCP.

| # | Herramienta | Argumentos | Verify |
|---|---|---|---|
| 1 | `classdb_list` | `filtro?` | lista devuelta; vacía solo si el filtro no matchea |
| 2 | `classdb_describe` | `clase` | la clase existe en ClassDB; devuelve propiedades, métodos y señales |
| 3 | `scene_tree_walk` | `ruta?` | devuelve el subárbol desde la raíz o la ruta |
| 4 | `node_create` | `padre, clase, nombre` | `get_node` existe y `get_class()` coincide |
| 5 | `node_delete` | `ruta` | `get_node` falla tras el borrado |
| 6 | `node_reparent` | `ruta, nuevo_padre` | el nuevo padre contiene el nodo |
| 7 | `node_set_property` | `ruta, propiedad, valor` | `node_get_property` devuelve el valor puesto |
| 8 | `node_get_property` | `ruta, propiedad` | valor real del motor |
| 9 | `node_call_method` | `ruta, metodo, args, esperado?` | sin error; retorno comparado si se declara `esperado` |
| 10 | `node_connect_signal` | `emisor, señal, receptor, metodo` | la conexión aparece en `get_signal_connection_list` |
| 11 | `script_write` | `ruta, fuente` | análisis estático pasa (lista blanca/negra recursiva, §7.3) y el archivo re-lee idéntico |
| 12 | `script_compile` | `ruta` | compila (`GDScript.reload() == OK`); si falla, error con código de motor y detalle línea/carácter en el log |
| 13 | `script_attach` | `nodo, ruta_script` | `get_script()` devuelve la ruta adjunta |
| 14 | `list_allowed_apis` | — | devuelve la lista negra vigente con su versión |
| 15 | `resource_load` | `ruta, tipo?` | recurso != null y tipo esperado |
| 16 | `resource_save` | `ruta, nodo?` | archivo existe y re-carga sin errores |
| 17 | `project_settings_get` | `clave` | valor real persistido |
| 18 | `project_settings_set` | `clave, valor` | lectura posterior == valor |
| 19 | `game_run` | `escena?, segundos_max?` | proceso arriba; errores capturados se devuelven |
| 20 | `game_stop` | — | proceso detenido y limpio |
| 21 | `game_errors` | `desde?` | responde siempre (aunque sea vacío) |
| 22 | `game_capture` | `ruta?` | imagen no vacía y no negra (heurística de histograma); honesto en headless |
| 23 | `game_input` *(async)* | `accion, params, cambio_esperado?` | sin crash; estado cambia si se declara |
| 24 | `run_headless_test` *(async)* | `escena, segundos, objetivo_fps?` | sin errores; FPS >= objetivo si se mide |

## 2bis. Estado de implementación de la Capa 0 (v1.1, 2026-12-11)

Las 24 herramientas están **implementadas y probadas**: suite headless con 69
pruebas (0 fallos, binario oficial Godot 4.8.stable) en `runtime-godot/tests/`
y workflow `bridge-tests.yml`. El análisis estático de `script_write` aplica la
lista negra de §5 con línea/columna reales y análisis recursivo de
`load()/preload()` (§7.3 de la spec), probado con cargadores buenos y malos.
El caso de validación del endless runner de cubos (§15 de la spec) se construye
íntegramente vía estas 24 herramientas por `tools/builder_endless_runner.gd`
(19 pasos, 0 fallos headless).

## 3. Capa 1 — Compuestos mínimos de Fase 1 (16 herramientas)

Existen para ahorrar llamadas al agente y para integrar verify propio. Con las 24 de
la Capa 0 suman las ~40 de la Fase 1.

| # | Herramienta | Qué hace | Verify |
|---|---|---|---|
| 25 | `entity_define` | crea la escena de una entidad desde arquetipo + componentes (§12) | escena guarda y instancia sin errores |
| 26 | `rule_define` | registra una regla genérica condición → acción | regla listada y disparable en test headless |
| 27 | `camera_setup_follow` | cámara primera/tercera/orbital/fija con parámetros | posición de la cámara sigue al objetivo tras N frames |
| 28 | `input_map_action` | mapea una acción abstracta a gesto táctil, tecla o mando | `InputMap` contiene la acción con el dispositivo pedido |
| 29 | `physics_setup_body` | cuerpo (CharacterBody/RigidBody/StaticBody) con capas y forma | nodos de colisión presentes y capas correctas |
| 30 | `movement_setup` | cinemática básica (velocidad, salto, gravedad) | smoke test headless de movimiento y aterrizaje |
| 31 | `ui_build_screen` | construye pantallas desde datos: menú, pausa, carga, victoria, derrota, créditos, opciones (§13) | escena guarda; botones conectados; navegación completa |
| 32 | `ui_build_hud` | HUD desde datos (puntuación, barras, contadores) | HUD visible en `game_capture` |
| 33 | `save_configure` | guardado por slots con serialización de estado | roundtrip guardar/cargar restaura el estado |
| 34 | `scene_register` | registra escena con tipo y transición | el registro la contiene y `game_run` la carga |
| 35 | `spawn_define` | reglas de spawn por densidad, no por cantidad fija | regla listada; densidad respetada en test |
| 36 | `victory_define` | condición de victoria (§12) | condición listada y evaluada en test |
| 37 | `defeat_define` | condición de derrota (§12) | condición listada y evaluada en test |
| 38 | `quality_adaptive_configure` | objetivo de FPS y degradación (sombras, distancia, resolución) | ajustes aplicados y legibles en ProjectSettings |
| 39 | `project_metadata_set` | nombre, icono, orientación, idiomas en project.godot | ProjectSettings refleja los valores |
| 40 | `test_run_design_checks` | ejecuta las pruebas automáticas de §9.2 derivadas del documento de diseño | informe con cada prueba: pasada/fallada + evidencia |

## 4. Capa 1 — Compuestos de Fases 2 y siguientes (catálogo nominal)

Se implementan al llegar su fase, cumpliendo la regla de admisión. ~55–70 nombres
previstos; el total de v1 queda en ~100–130 herramientas.

**Fase 2 — presentación y feedback:**
`shader_create`, `shader_set_param`, `material_create_pbr`, `material_set_param`,
`material_assign_mesh`, `environment_setup` (tonemapping, niebla, exposición — §7.1),
`light_setup_shadows`, `animation_add_clip`, `animation_play_control`,
`particles_emit_setup`, `audio_setup_buses`, `audio_play_2d3d`, `audio_attach_sfx`,
`mesh_lod_generate` (Capa 3 de §10.3), `mesh_import_validate`.

**Fase 3 — mundo abierto:**
`chunk_stream_configure`, `biome_define`, `procedural_seed_set`, `multimesh_populate`,
`occluder_generate`, `impostor_assign`, `pool_configure`, `npc_density_define`.

**Fases 4–5 — soporte del agente y de la app:**
`asset_search`, `asset_info`, `asset_resolve`, `asset_validate_budget`,
`asset_register_license`, `i18n_add_locale`, `i18n_translate_key`,
`accessibility_set` (escalado UI, subtítulos), `options_bind` (enlaza Ajustes §18.6),
`profile_capture` (FPS/RAM en juego), `export_zip_build`, `credits_manifest_build`,
`store_cache_list` (tienda §18.5), `dialogue_tree_define`, `vehicle_setup`,
`joint_setup`, `navmesh_bake`, `ai_behavior_define` (estados + percepción, LimboAI),
`tilemap_paint_rule`, `network_deny_audit` (verifica que no quede superficie de red).

**Dominios postergados explícitamente (v1 no los implementa):**
XR (dominio 23) y Networking en tiempo de juego (dominio 14) quedan sin herramientas
en v1; el mapa de cobertura los lista para que no queden huérfanos, pero el costo no
se paga hasta que haya demanda real.

## 5. Lista negra (§8.3 formalizada)

Prohibida para los scripts del juego generado; auditada recursivamente (§7.3):

- Clases/singleton: `OS`, `Expression`, `Marshalls`, `Time` en modo tiempo real del
  sistema (solo uso permitido: delta del motor).
- Archivos: `DirAccess` y `FileAccess` fuera de `res://` del proyecto.
- Procesos e hilos: `OS.execute`, `OS.create_process`, `Thread`, `Mutex`,
  `Semaphore` (el runtime decide el paralelismo).
- Red desde scripts del juego: `HTTPRequest`, `StreamPeerTCP`, `StreamPeerTLS`,
  `PacketPeerUDP`, `WebSocketPeer`, `UDPServer`, `TCPServer`. La red de la app (IA,
  assets) vive en Kotlin, fuera del sandbox de scripts.
- Motor: `Engine.crash` y cualquier API marcada como interna.

Modo técnico (§18.6): el usuario puede ampliar la lista blanca; la lista negra de
procesos y red nunca se amplía por defecto.

## 6. Mapa de la Fase 1 en cifras

| Concepto | Cifra |
|---|---|
| Capa 0 (genéricos de reflexión) | 24 |
| Capa 1 (compuestos mínimos) | 16 |
| **Total Fase 1** | **40** |
| Compuestos Fase 2 | ~14–15 |
| Compuestos Fase 3 | ~8 |
| Compuestos Fases 4–5 | ~16–18 |
| **Total previsto v1** | **~100–130** |
| Dominios de cobertura garantizados | 34 |
| Herramientas por prompt del agente | 15–30 (filtrado por fase) |
