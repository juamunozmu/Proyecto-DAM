package com.unal.nachoquest.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class BrujulaTest {

    @Test
    fun `la diferencia angular toma el camino más corto`() {
        assertEquals(20f, diferenciaAngular(350f, 10f), 0.001f)
        assertEquals(-20f, diferenciaAngular(10f, 350f), 0.001f)
        assertEquals(90f, diferenciaAngular(0f, 90f), 0.001f)
        assertEquals(180f, diferenciaAngular(0f, 180f), 0.001f)
        assertEquals(0f, diferenciaAngular(725f, 5f), 0.001f)
    }

    @Test
    fun `los ángulos se normalizan entre 0 y 360`() {
        assertEquals(350f, normalizarGrados(-10f), 0.001f)
        assertEquals(10f, normalizarGrados(370f), 0.001f)
        assertEquals(0f, normalizarGrados(360f), 0.001f)
    }
}
