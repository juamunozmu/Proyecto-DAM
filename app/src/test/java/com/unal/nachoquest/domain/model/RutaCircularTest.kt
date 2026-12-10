package com.unal.nachoquest.domain.model

import com.unal.nachoquest.ui.screens.map.LimitesMapa
import com.unal.nachoquest.ui.screens.map.distanciaMetros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime

class RutaCircularTest {

    private val ruta = RutaCircular.desdeJson(
        File("src/main/assets/${RutaCircular.ARCHIVO}").readText(Charsets.UTF_8)
    )

    private fun estado(dia: DayOfWeek, h: Int, m: Int, s: Int = 0) =
        RutaCircular.estado(ruta, dia, LocalTime.of(h, m, s))

    // ---------- Los datos ----------

    @Test
    fun `la vuelta dura 33 minutos y cierra donde empezó`() {
        assertEquals(33 * 60, ruta.duracionVuelta)
        assertEquals(ruta.duracionVuelta, ruta.puntos.last().t)
        val inicio = ruta.puntos.first()
        val fin = ruta.puntos.last()
        assertTrue(distanciaMetros(inicio.lat, inicio.lon, fin.lat, fin.lon) < 30)
    }

    @Test
    fun `los tiempos de los puntos y las paradas van en orden`() {
        ruta.puntos.zipWithNext().forEach { (a, b) -> assertTrue("t=${a.t} y t=${b.t}", a.t < b.t) }
        ruta.paradas.forEach { assertTrue(it.nombre, it.llegada < it.salida) }
        ruta.paradas.zipWithNext().forEach { (a, b) -> assertTrue("${a.nombre} y ${b.nombre}", a.salida <= b.llegada) }
    }

    @Test
    fun `sale de la Sección de Transporte y hace las ocho paradas en orden`() {
        assertEquals("Sección de Transporte", ruta.inicio)
        assertEquals(
            listOf(
                "Colegio IPARM", "Portería Calle 26", "Portería Calle 45 (Carrera 30)", "Edificio Uriel Gutiérrez",
                "CASE", "Portería Carrera 45", "Portería Calle 26", "Portería Calle 45 (Carrera 30)"
            ),
            ruta.paradas.map { it.nombre }
        )
    }

    @Test
    fun `las paradas repetidas se agrupan en un solo lugar`() {
        val lugares = RutaCircular.lugares(ruta)
        assertEquals(6, lugares.size)
        assertEquals(2, lugares.first { it.nombre == "Portería Calle 26" }.pasos.size)
        assertEquals(2, lugares.first { it.nombre == "Portería Calle 45 (Carrera 30)" }.pasos.size)
    }

    @Test
    fun `toda la ruta queda dentro del mapa y cabe a lo ancho con el zoom mínimo`() {
        ruta.puntos.forEach { assertTrue("t=${it.t} fuera del mapa", LimitesMapa.contiene(it.lat, it.lon)) }
        ruta.paradas.forEach { assertTrue("${it.nombre} fuera del mapa", LimitesMapa.contiene(it.lat, it.lon)) }
        val anchoRuta = ruta.puntos.maxOf { it.lon } - ruta.puntos.minOf { it.lon }
        assertTrue(LimitesMapa.ANCHO_VISIBLE_MINIMO > anchoRuta)
    }

    // ---------- El horario ----------

    @Test
    fun `antes de la primera salida espera en el inicio`() {
        val e = estado(DayOfWeek.MONDAY, 6, 44)
        assertTrue(e is EstadoBus.Esperando)
        assertEquals("Sección de Transporte · primera salida a las 6:45 a. m.", e.mensaje)
        assertEquals(ruta.puntos.first(), (e as EstadoBus.Esperando).posicion)
    }

    @Test
    fun `al salir va hacia la primera parada`() {
        val e = estado(DayOfWeek.MONDAY, 6, 45) as EstadoBus.EnRuta
        assertNull(e.parada)
        assertEquals("Colegio IPARM", e.siguiente?.nombre)
        assertEquals(80, e.llegaEnSegundos)
        assertEquals("Va hacia Colegio IPARM · llega en 2 min", e.mensaje)
    }

    @Test
    fun `durante una parada dice dónde está detenido`() {
        // El IPARM va del segundo 80 al 136 de la vuelta
        val e = estado(DayOfWeek.WEDNESDAY, 8, 46, 30) as EstadoBus.EnRuta
        assertEquals("Colegio IPARM", e.parada?.nombre)
        assertEquals("Detenido en Colegio IPARM", e.mensaje)
        assertEquals(e.parada!!.lat, e.posicion.lat, 1e-9)
    }

    @Test
    fun `entre vueltas espera la siguiente salida`() {
        val e = estado(DayOfWeek.TUESDAY, 7, 18)
        assertEquals("Sección de Transporte · próxima salida a las 7:45 a. m.", e.mensaje)
    }

    @Test
    fun `después de la última parada vuelve a la Sección de Transporte`() {
        // La última parada termina en el segundo 1767 de la vuelta, y la vuelta en el 1980 (7:18)
        val e = estado(DayOfWeek.MONDAY, 7, 15) as EstadoBus.EnRuta
        assertNull(e.parada)
        assertNull(e.siguiente)
        assertEquals(180, e.llegaEnSegundos)
        assertEquals("Va hacia Sección de Transporte · llega en 3 min", e.mensaje)
    }

    @Test
    fun `de lunes a jueves la última vuelta sale a las 4 y 45`() {
        assertTrue(estado(DayOfWeek.THURSDAY, 17, 17, 59) is EstadoBus.EnRuta)
        assertEquals("El servicio de hoy terminó", estado(DayOfWeek.THURSDAY, 17, 18).mensaje)
    }

    @Test
    fun `el viernes la última vuelta sale a las 3 y 45`() {
        assertTrue(estado(DayOfWeek.FRIDAY, 16, 0) is EstadoBus.EnRuta)
        assertTrue(estado(DayOfWeek.FRIDAY, 16, 18) is EstadoBus.SinServicio)
    }

    @Test
    fun `el fin de semana no hay servicio`() {
        assertEquals("Hoy no hay servicio", estado(DayOfWeek.SATURDAY, 10, 0).mensaje)
        assertEquals("Hoy no hay servicio", estado(DayOfWeek.SUNDAY, 10, 0).mensaje)
    }

    @Test
    fun `sin servicio el bus queda parqueado en la Sección de Transporte`() {
        assertEquals(ruta.puntos.first(), estado(DayOfWeek.SUNDAY, 10, 0).posicion)
        assertEquals(ruta.puntos.first(), estado(DayOfWeek.MONDAY, 20, 0).posicion)
    }

    @Test
    fun `próximo bus en una parada`() {
        // El IPARM es al segundo 80 de cada vuelta: 6:46:20, 7:46:20...
        assertEquals(LocalTime.of(6, 46, 20), RutaCircular.proximaLlegada(ruta, "Colegio IPARM", DayOfWeek.MONDAY, LocalTime.of(5, 0)))
        assertEquals(LocalTime.of(7, 46, 20), RutaCircular.proximaLlegada(ruta, "Colegio IPARM", DayOfWeek.MONDAY, LocalTime.of(6, 47)))
        // La Portería Calle 26 tiene dos pasos por vuelta: 290 s (6:49:50) y 1566 s (7:11:06)
        assertEquals(LocalTime.of(7, 11, 6), RutaCircular.proximaLlegada(ruta, "Portería Calle 26", DayOfWeek.MONDAY, LocalTime.of(6, 50)))
    }

    @Test
    fun `sin más buses hoy no hay próxima llegada`() {
        assertNull(RutaCircular.proximaLlegada(ruta, "Colegio IPARM", DayOfWeek.FRIDAY, LocalTime.of(16, 0)))
        assertNull(RutaCircular.proximaLlegada(ruta, "Colegio IPARM", DayOfWeek.SUNDAY, LocalTime.of(8, 0)))
    }

    // ---------- La posición ----------

    @Test
    fun `entre dos puntos la posición queda en medio`() {
        val a = ruta.puntos[0]
        val b = ruta.puntos[1]
        val medio = RutaCircular.posicionEnVuelta(ruta, (a.t + b.t) / 2.0)
        assertEquals((a.lat + b.lat) / 2, medio.lat, 1e-9)
        assertEquals((a.lon + b.lon) / 2, medio.lon, 1e-9)
    }

    @Test
    fun `fuera de la vuelta la posición se queda en los extremos`() {
        assertEquals(ruta.puntos.first(), RutaCircular.posicionEnVuelta(ruta, -5.0))
        assertEquals(ruta.puntos.last(), RutaCircular.posicionEnVuelta(ruta, 99999.0))
    }

    @Test
    fun `textos de hora y minutos`() {
        assertEquals("12:15 p. m.", RutaCircular.horaLegible(LocalTime.of(12, 15)))
        assertEquals("4:45 p. m.", RutaCircular.horaLegible(LocalTime.of(16, 45)))
        assertEquals("menos de 1 min", RutaCircular.minutosLegibles(30))
        assertEquals("3 min", RutaCircular.minutosLegibles(125))
    }
}
