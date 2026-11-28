package com.example.spacetk.session

import com.example.spacetk.yamcs.ParameterUpdate
import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetryStateTest {
    private fun dipoles(x: Double, y: Double, z: Double) = listOf(
        ParameterUpdate("/opensvf/mtq_dipole_x", x),
        ParameterUpdate("/opensvf/mtq_dipole_y", y),
        ParameterUpdate("/opensvf/mtq_dipole_z", z),
    )

    @Test
    fun oneMessageWithThreeAxesAddsOneSample() {
        val state = TelemetryState()
        state.apply(dipoles(3.0, 4.0, 0.0))
        state.apply(dipoles(2.0, 3.0, 6.0))
        assertEquals(listOf(5f, 7f), state.magnitudeHistory)
    }

    @Test
    fun noSampleUntilEveryAxisHasAValue() {
        val state = TelemetryState()
        state.apply(dipoles(3.0, 4.0, 0.0).take(2))
        assertEquals(emptyList<Float>(), state.magnitudeHistory)
    }

    @Test
    fun otherParametersUpdateValuesWithoutAddingSamples() {
        val state = TelemetryState()
        state.apply(dipoles(3.0, 4.0, 0.0))
        state.apply(
            listOf(
                ParameterUpdate("/opensvf/omega_norm", 0.06),
                ParameterUpdate("/opensvf/bdot_gain", 10000.0),
            ),
        )
        assertEquals(listOf(5f), state.magnitudeHistory)
        assertEquals(0.06, state.omegaNorm!!, 0.0)
        assertEquals(10000.0, state.bdotGain!!, 0.0)
    }

    @Test
    fun historyKeepsOnlyTheNewestSamples() {
        val state = TelemetryState(maxSamples = 2)
        listOf(1.0, 2.0, 3.0).forEach { state.apply(dipoles(it, 0.0, 0.0)) }
        assertEquals(listOf(2f, 3f), state.magnitudeHistory)
    }
}
