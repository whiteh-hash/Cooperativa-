package com.unboundstudio.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.unboundstudio.app.spike.SpikeScreen
import com.unboundstudio.app.bridge.GodotBridgeClient
import com.unboundstudio.app.bridge.UnboundBridgePlugin
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotFragment
import org.godotengine.godot.GodotHost
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.GodotPluginRegistry

/**
 * Host del motor Godot embebido (flujo oficial de embedding de la documentación
 * de Godot 4.8) + panel Compose del spike del puente (Fase 0, punto 4).
 *
 * Nota de rotación: el manifest declara configChanges para que el motor sobreviva
 * a la rotación sin recrear la Activity — exactamente lo que el spike debe medir.
 */
class MainActivity : AppCompatActivity(), GodotHost {

    private var godotFragment: GodotFragment? = null
    private var bridgePlugin: UnboundBridgePlugin? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val actual = supportFragmentManager.findFragmentById(R.id.godot_fragment_container)
        if (actual is GodotFragment) {
            godotFragment = actual
        } else {
            val fragmento = GodotFragment()
            godotFragment = fragmento
            supportFragmentManager.beginTransaction()
                .replace(R.id.godot_fragment_container, fragmento)
                .commitNowAllowingStateLoss()
        }

        // GodotFragment.getGodot() tras commitNow ya está inicializado; si no,
        // Godot.getInstance(Context) devuelve el singleton del motor embebido.
        iniciarPluginSiHaceFalta(godotFragment?.godot ?: Godot.getInstance(applicationContext))

        val overlay = findViewById<androidx.compose.ui.platform.ComposeView>(R.id.compose_overlay)
        overlay.setContent {
            // El ping automático espera al arranque del motor: sin esto, la emisión
            // de tool_request se pierde en silencio (lección del teléfono 11-dic).
            SpikeScreen(
                cliente = GodotBridgeClient(bridgePlugin!!),
                puenteListo = { bridgePlugin?.listo() ?: false },
            )
        }
    }

    private fun iniciarPluginSiHaceFalta(godot: Godot) {
        if (bridgePlugin != null) return
        val existente = runCatching {
            GodotPluginRegistry.getPluginRegistry().getPlugin(UnboundBridgePlugin.NOMBRE)
        }.getOrNull() as? UnboundBridgePlugin
        bridgePlugin = existente ?: UnboundBridgePlugin(godot)
    }

    override fun getActivity() = this

    override fun getGodot(): Godot? = godotFragment?.godot

    /** El registro del plugin en Engine lo hace la biblioteca: GDScript lo ve
     *  como Engine.get_singleton("UnboundBridge") y conecta tool_request. */
    override fun getHostPlugins(godot: Godot): Set<GodotPlugin> {
        iniciarPluginSiHaceFalta(godot)
        return bridgePlugin?.let { setOf(it) } ?: emptySet()
    }
}
