package com.unal.nachoquest.ui.screens.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MovimientoBrumaTest {

    // Diez minutos, cuadro a cuadro de a medio segundo
    private val instantes = (0L..600_000L step 500L)

    @Test
    fun `la nube no se aleja de su edificio más de lo permitido`() {
        for (nube in 0 until 18) {
            instantes.forEach { t ->
                val e = MovimientoBruma.estado(nube, t)
                assertTrue(abs(e.norteMetros) <= MovimientoBruma.DERIVA_MAXIMA_METROS + 1e-9)
                assertTrue(abs(e.esteMetros) <= MovimientoBruma.DERIVA_MAXIMA_METROS + 1e-9)
                assertTrue(e.radioMetros in MovimientoBruma.RADIO_MINIMO_METROS - 1e-9..MovimientoBruma.RADIO_MAXIMO_METROS + 1e-9)
            }
        }
    }

    @Test
    fun `con el tiempo la nube deja ver el edificio`() {
        // En algún momento el edificio queda casi en el borde de la nube (o fuera de ella)
        val masLejos = instantes.maxOf { t ->
            val e = MovimientoBruma.estado(0, t)
            Math.hypot(e.norteMetros, e.esteMetros) / e.radioMetros
        }
        assertTrue("La nube nunca se aparta del edificio", masLejos > 0.6)
    }

    @Test
    fun `el movimiento es suave`() {
        // En 50 ms (un cuadro de la animación) la nube avanza menos de un metro
        instantes.forEach { t ->
            val a = MovimientoBruma.estado(3, t)
            val b = MovimientoBruma.estado(3, t + 50)
            assertTrue(Math.hypot(b.norteMetros - a.norteMetros, b.esteMetros - a.esteMetros) < 1.0)
        }
    }

    @Test
    fun `cada nube se mueve a su ritmo`() {
        val t = 12_345L
        assertNotEquals(MovimientoBruma.estado(0, t), MovimientoBruma.estado(1, t))
    }

    @Test
    fun `los metros se convierten a grados`() {
        // 111,32 m al norte son una milésima de grado de latitud
        val (dLat, dLon) = MovimientoBruma.desplazarGrados(4.636, 111.32, 0.0)
        assertEquals(0.001, dLat, 1e-9)
        assertEquals(0.0, dLon, 1e-12)
        // Cerca del ecuador, un grado de longitud mide casi lo mismo que uno de latitud
        val (_, dLon2) = MovimientoBruma.desplazarGrados(4.636, 0.0, 111.32)
        assertEquals(0.001, dLon2, 0.00001)
    }
}
