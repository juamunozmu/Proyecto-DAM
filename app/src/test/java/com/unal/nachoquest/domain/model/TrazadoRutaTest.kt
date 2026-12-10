package com.unal.nachoquest.domain.model

import com.unal.nachoquest.ui.screens.map.LimitesMapa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot

class TrazadoRutaTest {

    private val original = RutaCircular.desdeJson(File("src/main/assets/${RutaCircular.ARCHIVO}").readText(Charsets.UTF_8))
    private val limpia = TrazadoRuta.limpiar(original)

    // Coordenadas en metros alrededor del primer punto
    private val kx = 111_320.0 * cos(Math.toRadians(original.puntos.first().lat))
    private fun metros(p: PuntoRuta) = (p.lon - original.puntos.first().lon) * kx to (p.lat - original.puntos.first().lat) * 111_320.0

    /** Distancia de [p] a la línea formada por [linea]. */
    private fun distanciaALinea(p: PuntoRuta, linea: List<PuntoRuta>): Double {
        val (px, py) = metros(p)
        return linea.zipWithNext().minOf { (a, b) ->
            val (ax, ay) = metros(a)
            val (bx, by) = metros(b)
            val sx = bx - ax
            val sy = by - ay
            val largo2 = sx * sx + sy * sy
            val u = if (largo2 == 0.0) 0.0 else (((px - ax) * sx + (py - ay) * sy) / largo2).coerceIn(0.0, 1.0)
            hypot(px - ax - u * sx, py - ay - u * sy)
        }
    }

    private fun tramo(desde: Int, hasta: Int) = limpia.puntos.filter { it.t in desde..hasta }

    @Test
    fun `solo cambian las coordenadas, no los tiempos`() {
        assertEquals(original.puntos.map { it.t }, limpia.puntos.map { it.t })
        assertEquals(original.paradas.map { Triple(it.nombre, it.llegada, it.salida) }, limpia.paradas.map { Triple(it.nombre, it.llegada, it.salida) })
        assertEquals(original.duracionVuelta, limpia.duracionVuelta)
    }

    @Test
    fun `el trazado no se aleja de la traza GPS`() {
        // Lo más que se mueve un punto: hasta 15 m al unirlo a la otra pasada, y algo más al suavizar
        original.puntos.zip(limpia.puntos).forEach { (a, b) ->
            val (ax, ay) = metros(a)
            val (bx, by) = metros(b)
            assertTrue("t=${a.t} se movió ${hypot(ax - bx, ay - by)} m", hypot(ax - bx, ay - by) < 20)
        }
        limpia.puntos.forEach { assertTrue(LimitesMapa.contiene(it.lat, it.lon)) }
    }

    @Test
    fun `el segundo paso por la Calle 26 y la Carrera 30 va sobre el primero`() {
        // Primer paso: del IPARM a la Carrera 30 (segundos 140 a 640). Segundo: de la Portería
        // Carrera 45 de vuelta a la Sección de Transporte (1460 a 1970)
        val primero = tramo(0, 700)
        tramo(1460, 1970).forEach { p ->
            val d = distanciaALinea(p, primero)
            assertTrue("t=${p.t} queda a $d m del primer paso", d < 1.5)
        }
    }

    @Test
    fun `la ida y la vuelta entre el Uriel y la Carrera 45 van sobre la misma línea`() {
        val ida = tramo(650, 800)
        tramo(1410, 1450).forEach { p ->
            val d = distanciaALinea(p, ida)
            assertTrue("t=${p.t} queda a $d m de la ida", d < 1.5)
        }
    }

    @Test
    fun `las paradas quedan sobre la línea`() {
        limpia.paradas.forEach { parada ->
            val pos = RutaCircular.posicionEnVuelta(limpia, parada.llegada.toDouble())
            assertEquals(parada.nombre, pos.lat, parada.lat, 1e-9)
            assertEquals(parada.nombre, pos.lon, parada.lon, 1e-9)
        }
    }

    @Test
    fun `el trazado tiene menos quiebres que la traza GPS`() {
        fun quiebres(puntos: List<PuntoRuta>): Int {
            val xy = puntos.map { metros(it) }
            return xy.windowed(3).count { (a, b, c) ->
                val ux = b.first - a.first
                val uy = b.second - a.second
                val vx = c.first - b.first
                val vy = c.second - b.second
                if (hypot(ux, uy) < 1 || hypot(vx, vy) < 1) return@count false
                val angulo = Math.toDegrees(kotlin.math.atan2(ux * vy - uy * vx, ux * vx + uy * vy))
                kotlin.math.abs(angulo) > 20
            }
        }
        val antes = quiebres(original.puntos)
        val despues = quiebres(limpia.puntos)
        println("Quiebres de más de 20°: $antes en la traza GPS, $despues en el trazado")
        assertTrue("antes $antes, después $despues", despues < antes)
    }
}
