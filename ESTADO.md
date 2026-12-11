# ESTADO — Unbound Studio

Última actualización: 2026-12-11
Versión de la especificación: v0.3.1 (sin cambios de diseño; PUENTE.md sube a 1.1)
Fase actual: Fase 0 (Validación técnica) — **código completo y validado en CI-like headless; APK debug YA compilado localmente con el flujo completo**; pendiente de las pruebas físicas en el teléfono

## Qué se hizo
- **Fase 0, punto 1 (minSdk): RESUELTO.** Godot 4.8.0.stable exige **minSdk 24** —
  leído del manifiesto del AAR real descargado de Maven Central, no de documentación
  secundaria. Fijado `minSdk = 24` en `app/build.gradle.kts`.
- **Fase 0, punto 2 (pin de Maven): RESUELTO.** El artefacto
  `org.godotengine:godot:4.8.0.stable` **existe en Maven Central** (publicado
  10-dic-2026; verificado por listado directo de repo1.maven.org y POM del AAR).
  Pin fijado a `4.8.0.stable`. Actualizar Godot sigue siendo decisión manual (§5).
- **Spike del puente implementado (punto 4, versión código):** transporte
  Kotlin → JNI → GDScript vía el API oficial de plugins (`GodotPlugin`,
  `@UsedByGodot`, `SignalInfo`, `emitSignal`), con contrato JSON completo
  {ok, error, evidencia, hash_estado} y cliente tipado `GodotBridgeClient`.
  La medición de latencia real (x10) está en la pantalla Compose del spike, lista
  para correr en el teléfono.
- **App Android esqueleto:** Gradle Kotlin DSL, `MainActivity` como `GodotHost`
  con `GodotFragment` (flujo oficial de embedding), plugin registrado vía
  `getHostPlugins()`, pantalla Compose del spike sobre el motor, sin permisos.
- **Runtime Godot (esqueleto) + Capa 0 del puente completa:** autoload
  `GodotBridge` con las **24 herramientas de PUENTE.md §2** + `ping`, cada una con
  su verify integrado y el contrato estándar. Análisis estático §7.3 con lista
  negra recursiva (load/preload) y línea/columna reales por error.
- **Pruebas automáticas:** suite headless con **69 pruebas, 0 fallos** (ejecutada
  con el binario oficial Godot 4.8.stable), cubriendo contrato, 24 herramientas,
  análisis estático (OS, red, sintaxis, recursivo), recursos, ajustes, partida
  completa (game_run/input/errors/capture/stop) y semántica de hash_estado.
- **Caso de validación Fase 1 (§15) construido por el puente:** endless runner de
  cubos (tres carriles, salto, obstáculos procedurales, cámara tercera persona,
  HUD de distancia) generado **íntegramente con herramientas de Capa 0** por
  `tools/builder_endless_runner.gd` — **19 pasos, 0 fallos** headless, con
  `game_input` y avance de distancia verificados por el motor.
- **Workflows:** `build.yml` real (plantillas de exportación + export AAR oficial
  + Gradle) y nuevo `bridge-tests.yml` (suite + builder en Actions). YAML validado.
- PUENTE.md actualizado a **v1.1** (transporte, convenciones JSON, sync/async,
  espejo user://).

## Qué se rompió
- Nada rompiendo: no había código previo. Dos hallazgos de diseño registrados
  (no contradicen la spec, la concretan):
  1. `game_input` y `run_headless_test` son **asíncronas** (esperan frames del
     motor para verificar): el puente expone `dispatch_json_async` para ellas y
     el resto responde síncrono. Documentado en PUENTE.md v1.1.
  2. En dispositivo `res://` es de solo lectura (APK): el puente redirige las
     escrituras a un espejo `user://unbound/` (PUENTE.md v1.1) y la persistencia
     real de ajustes va por el punto de control §9.3.

## Compilación local (11-dic-2026): APK debug producido y verificado

Cadena ejecutada de punta a punta en sandbox Linux (2 núcleos, 3 GB RAM):
editor Godot `4.8.stable.official.6b1d9928d` headless → export AAR
("Android AAR", export_format=2, flujo Gradle con plantilla 4.8: wrapper Gradle
8.14.5 + AGP 8.13.2) → `unbound-runtime.aar` (210 KB, **fused library**) →
Gradle 8.10.2 + AGP 8.7.3 (app) → `app-debug.apk` **74 MB, arm64-v8a, firmado
con certificado debug y verificado con aapt2 + apksigner**.

Hallazgos y correcciones (todos aplicados al repo):
1. **Bug de CI corregido:** las plantillas de Godot se publican como `.tpz`
   (formato ZIP), no `.tgz`. El workflow usaba `tar`; ahora `unzip`.
2. **Estructura de plantillas cambió en 4.8:** ya no existe
   `android/release/release.aar` precompilado; solo `android_source.zip` (208 MB,
   ahora incluye `libs/debug` y `libs/release` con los godot-lib AAR completos).
3. **Plantilla instalada a mano exige marcadores:** `android/.build_version`
   (identificador de versión, validado por `ExportTemplateManager`) y
   `android/build/.gdignore`. Sin ellos el export rechaza `res://android/build`.
   Ambos se crean ahora en el workflow.
4. **El export exige rutas en Editor Settings** (`export/android/java_sdk_path` y
   `android_sdk_path`): NO lee ANDROID_HOME/JAVA_HOME del entorno. Paso nuevo en
   el workflow que escribe `editor_settings-4.tres`.
5. **El AAR exportado en 4.8 es una "fused library":** contiene SOLO los assets
   del proyecto (`project.binary`, `_cl_`, sparsepck, autoloads .gdc) sin motor.
   La app consume el motor de Maven (`org.godotengine:godot:4.8.0.stable`, que es
   byte-a-byte el `godot-lib.template_release.aar` de las plantillas — 101,307,689
   bytes verificados) + el AAR fused. Requiere
   `android.experimental.fusedLibrarySupport=true` en `gradle.properties`.
6. **Rate-limit 429 de Maven Central** (repo.maven.apache.org y repo1) bajo
   ráfagas de Gradle desde redes compartidas: espejos Aliyun/Tencent añadidos en
   `settings.gradle.kts` (oficiales quedan de respaldo).
7. **Código:** `org.json.JSONArray.joinToString` no compila (no es Iterable) →
   helper `unir()` en SpikeScreen; `MainActivity` endurecido (init del plugin con
   fallback `Godot.getInstance(Context)`, `getHostPlugins` sin `!!`);
   `fragment-ktx` alineado a 1.8.6 (versión de la plantilla Godot); `abiFilters`
   arm64-v8a (el APK pasaría de 74 MB a ~250 MB sin él); `buildToolsVersion`
   36.1.0 y `suppressUnsupportedCompileSdk=36` (AGP 8.7.3 aún no declara API 36).
8. **APK verificado:** package `com.unboundstudio.app` v0.3.1-fase0, minSdk 24,
   targetSdk 36, launchable `MainActivity`, assets del proyecto embebidos,
   `libgodot_android.so` arm64 (65 MB), meta-data fusionados correctos
   (`rendering.method=gl_compatibility`, `editor.version=4.8.stable`,
   `library.version=4.8.0.stable`), firma debug OK.
9. **Añadidos:** `.gitignore` (artefactos regenerables fuera del repo) e
   `INSTALAR.md` (guía de instalación en teléfono + checklist de medición).

## Primera prueba en teléfono (11-dic-2026): timeout del puente — causa raíz y arreglo

Síntoma en el dispositivo: el motor arranca y la escena principal muestra
"puente conectado al plugin Kotlin", pero el ping automático del spike termina en
`timeout de 20000 ms esperando al motor para ping`.

**Causa raíz (verificada desensamblando el AAR 4.8.0.stable real, no documentación):**
1. En Godot 4.8, `GodotPlugin.emitSignal(...)` lanza
   `IllegalArgumentException("Signal X is not registered for this plugin")` si la
   señal aún no se registró con el nativo, y el `catch` interno lo **traga con un
   simple `Log.w`** — la emisión se pierde en silencio, sin crash.
2. Las señales se registran (`registeredSignals`) en
   `onRegisterPluginWithGodotNative()`, que `GodotFragment` invoca desde
   `onInitRenderView` — **después** de `initEngine`.
3. El autoload GDScript conecta la señal durante `Main::start` (aún más tarde), y
   el ping automático de la UI (`LaunchedEffect(Unit)`) disparaba en cuanto se
   componía la pantalla — **antes que todo lo anterior**. Tres carreras contra el
   arranque del motor; la UI ganaba siempre y perdía la emisión.

**Arreglo (tres capas defensivas, todas en el repo):**
- **Kotlin `UnboundBridgePlugin`:** espera activa antes de emitir — hasta
  `onGodotMainLoopStarted()` (bucle principal arriba ⇒ plugin registrado y
  autoload ejecutado) y hasta 5 s de gracia por el **handshake** nuevo
  `puenteListo(version)` (@UsedByGodot): el autoload confirma el camino
  GDScript → Kotlin en cuanto conecta. Si algo no llega, el error es específico
  ("motor sin arrancar" vs "handshake ausente") en vez de un timeout ciego.
- **GDScript `godot_bridge.gd` (v1.0.1):** `_conectar_plugin()` reintenta hasta
  300 frames (solo Android), exige `has_signal("tool_request")` y éxito de
  `connect()`, y solo entonces marca `_plugin` (estado honesto para
  `esta_conectado_al_plugin()`) y manda el handshake.
- **UI `SpikeScreen`:** el ping automático espera al arranque mostrando
  "Arrancando el motor…"; `main.gd` también espera la conexión antes de poner la
  etiqueta de estado.

**Rebuild r2 (versionCode 2, `0.3.1-fase0.1`):** export AAR + Gradle reejecutados;
verificado que el `.gdc` del puente dentro del APK final contiene el fix
(bytecode comprimido ZSTD descomprimido y comprobado). Suite 69/69, builder 19/19
y smoke OK tras el cambio. Nota: el certificado debug del rebuild es nuevo (el
keystore de la primera build no persistió) → **desinstalar la app vieja antes de
instalar la r2**.

## Qué sigue (Fase 0 — lo que exige el teléfono real)
1. **Instalar el APK ya compilado** (`unbound-studio-v0.3.1-fase0-debug.apk`,
   ver INSTALAR.md). El push a GitHub y `build.yml` quedan para reproducibilidad
   del flujo (el flujo ya se validó localmente; bugs corregidos, ver sección
   "Compilación local").
2. **Spike del puente en el teléfono:** medir latencia ping x10 en la pantalla del
   spike y **supervivencia a rotación** (el manifest ya declara `configChanges`).
   Si la señal `tool_request` no llega, revisar registro del plugin en logcat.
3. Medir FPS y RAM base del motor vacío (escena principal) en el teléfono.
4. Validar KTX2 con `GLTFDocument` en runtime; dejar definida la cadena de fallback.
5. Validar Terrain3D, LimboAI y la extensión de meshoptimizer en arm64-v8a vía CI.
6. Ciclo cero-PC: disparar `assets.yml` desde el teléfono, procesar un asset pesado
   de Poly Haven sin LOD y consumirlo en la app dentro de presupuesto.
7. Si `build.yml` falla en el paso de export AAR: revisar versión de
   `androidResources.ignoreAssetsPattern` en el DSL (única línea de riesgo
   sintáctico) y que la plantilla Android se haya instalado en `res://android/build`.

## Decisiones
Decididas (v0.3.1, 2026-12-11):
- [x] Esquema de capacidades: lista blanca amplia + lista negra explícita y recursiva.
- [x] Meta de rendimiento: 30 FPS estables en 4 GB con Compatibility.
- [x] Alcance del agente en v1: datos + scripts restringidos.
- [x] Conteo del puente: dos capas, ~100–130 herramientas en v1.

Nuevas (esta sesión, 2026-12-11):
- [x] **Pin Maven: `org.godotengine:godot:4.8.0.stable`** (verificado en Maven
      Central: publicado 10-dic-2026). Cierra el punto 2 de Fase 0.
- [x] **minSdk = 24** (manifiesto del AAR 4.8.0.stable). Cierra el punto 1.
- [x] Transporte del puente: API oficial de plugins Android (`GodotPlugin` +
      `@UsedByGodot` + `emitSignal`) como implementación del "JNI directo" de §4 —
      es JNI por debajo y es el camino documentado por Godot. Spike en teléfono
      confirma latencia y rotación antes de considerar alternativas.

Pendientes:
- [ ] Nombre público de la app (conflicto con "Unbound Studio" en Play). Decisión de
      marca: no delegable.
- [ ] Verificar licencia de TRELLIS antes de integrarlo.
- [ ] `applicationId`/paquete provisional: `com.unboundstudio.app` (cambiable al
      decidir la marca).

## Estado de fases
- [~] Fase 0 — Validación técnica: código y CI listos; falta validar en el
      teléfono real (puntos 3-8 del bloque anterior)
- [ ] Fase 1 — Núcleo general + puente mínimo (endless runner de cubos ya
      validado vía Capa 0; falta el núcleo de módulos y compuestos Capa 1)
- [ ] Fase 2 — Compuestos de dominio (endless runner real)
- [ ] Fase 3 — Plantilla de mundo abierto
- [ ] Fase 4 — Agente Kotlin completo
- [ ] Fase 5 — App Compose completa
- [ ] Fase 6 — Exportador ZIP + GitHub Actions
- [ ] Fase 7 — Repositorio propio de assets

## Riesgos activos
- Conflicto de marca "Unbound Studio".
- Rendimiento en 4 GB: 30 FPS alcanzable, 60 FPS en mundo abierto no.
- ~~Artefacto Maven de Godot 4.8 puede tardar~~ → RESUELTO: 4.8.0.stable ya en
  Maven Central y fijado como pin.
- ~~La primera corrida de `build.yml` es la que revela fricciones~~ → MITIGADO:
  el flujo completo se ejecutó y depuró localmente (11-dic-2026); los bugs
  encontrados están corregidos en el workflow (ver "Compilación local").
- La latencia y supervivencia a rotación del puente solo se miden en hardware:
  el spike Compose está listo para eso.
- KTX2 en runtime sin soporte completo confirmado (godot-proposals #13660). La
  validación en teléfono decide la cadena de fallback.

## Cómo continuar
Leer `AGENTS.md`, la especificación v0.3.1 (`plan.md`), `PUENTE.md` (v1.1) e
`INSTALAR.md`. Retomar por el primer punto de "Qué sigue": instalar el APK en el
teléfono y registrar latencia/rotación del spike; después subir a GitHub para
dejar la CI verde.
