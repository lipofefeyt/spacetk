package com.example.spacetk.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.spacetk.yamcs.ParameterUpdate
import kotlin.math.sqrt

private const val DIPOLE_X = "/opensvf/mtq_dipole_x"
private const val DIPOLE_Y = "/opensvf/mtq_dipole_y"
private const val DIPOLE_Z = "/opensvf/mtq_dipole_z"
private const val OMEGA_NORM = "/opensvf/omega_norm"
private const val BDOT_GAIN = "/opensvf/bdot_gain"
private val DIPOLE_PARAMETERS = setOf(DIPOLE_X, DIPOLE_Y, DIPOLE_Z)

/** The latest telemetry values and the dipole-magnitude history, built from WebSocket batches. */
class TelemetryState(private val maxSamples: Int = 60) {
    private var dipoleX: Double? = null
    private var dipoleY: Double? = null
    private var dipoleZ: Double? = null

    var omegaNorm by mutableStateOf<Double?>(null)
        private set
    var bdotGain by mutableStateOf<Double?>(null)
        private set

    private val history = mutableStateListOf<Float>()
    val magnitudeHistory: List<Float> get() = history

    /** Applies the values of one server message. */
    fun apply(batch: List<ParameterUpdate>) {
        batch.forEach { update ->
            when (update.name) {
                DIPOLE_X -> dipoleX = update.value
                DIPOLE_Y -> dipoleY = update.value
                DIPOLE_Z -> dipoleZ = update.value
                OMEGA_NORM -> omegaNorm = update.value
                BDOT_GAIN -> bdotGain = update.value
            }
        }
        // One sample per message, taken only after all of its axes have been applied.
        val x = dipoleX ?: return
        val y = dipoleY ?: return
        val z = dipoleZ ?: return
        if (batch.none { it.name in DIPOLE_PARAMETERS }) return
        history.add(sqrt(x * x + y * y + z * z).toFloat())
        if (history.size > maxSamples) history.removeAt(0)
    }

    companion object {
        /** Everything the dashboard subscribes to. */
        val PARAMETERS: List<String> = DIPOLE_PARAMETERS.toList() + OMEGA_NORM + BDOT_GAIN
    }
}
