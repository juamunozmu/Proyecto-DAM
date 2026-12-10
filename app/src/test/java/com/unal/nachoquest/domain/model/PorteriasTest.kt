package com.unal.nachoquest.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PorteriasTest {

    private val puntos by lazy {
        Json.parseToJsonElement(File("src/main/assets/edificios_unal.json").readText(Charsets.UTF_8))
            .jsonObject.getValue("puntos").jsonArray.map { it.jsonObject }
            .associateBy { it.getValue("id").jsonPrimitive.content }
    }

    @Test
    fun `cada portería está en el json con la categoría de movilidad`() {
        Porterias.todas.forEach { porteria ->
            val punto = puntos[porteria.puntoId]
            assertNotNull("La portería '${porteria.puntoId}' no está en el json", punto)
            assertEquals("MOVILIDAD", punto!!.getValue("categoria").jsonPrimitive.content)
            val alias = punto.getValue("alias").jsonArray.map { it.jsonPrimitive.content }
            assertTrue("'${porteria.puntoId}' no se encuentra buscando «portería»", "portería" in alias)
        }
    }

    @Test
    fun `solo la calle 53 admite vehículos sin registrar`() {
        val sinRegistro = Porterias.todas.filter { it.sinRegistro }.map { it.puntoId }
        assertEquals(listOf("porteria_calle53"), sinRegistro)
        // Y por ella pueden entrar y salir
        assertEquals(Paso.ENTRADA_Y_SALIDA, Porterias.dePunto("porteria_calle53")?.vehiculos)
    }

    @Test
    fun `en la capilla bicicletas y vehículos entran por la calle 26 y salen por la carrera 30`() {
        val ingreso = Porterias.dePunto("porteria_capilla_ingreso")!!
        val salida = Porterias.dePunto("porteria_capilla_salida")!!
        assertEquals(Paso.ENTRADA, ingreso.vehiculos)
        assertEquals(Paso.ENTRADA, ingreso.bicicletas)
        assertEquals(Paso.SALIDA, salida.vehiculos)
        assertEquals(Paso.SALIDA, salida.bicicletas)
    }

    @Test
    fun `las bicicletas pasan por las porterías que confirmó el equipo`() {
        val conBicicletas = Porterias.todas.filter { it.bicicletas.permite }.map { it.puntoId }.toSet()
        assertEquals(
            setOf(
                "porteria_banco_popular", "porteria_carrera40", "porteria_carrera45", "porteria_calle53",
                "porteria_capilla_ingreso", "porteria_capilla_salida", "porteria_hemeroteca"
            ),
            conBicicletas
        )
    }

    @Test
    fun `el texto del paso dice si es entrada, salida o las dos`() {
        assertEquals("Bicicletas: solo entrada", Paso.ENTRADA.texto("bicicletas"))
        assertEquals("Vehículos: entrada y salida", Paso.ENTRADA_Y_SALIDA.texto("vehículos"))
        assertEquals("No pasan vehículos", Paso.NINGUNO.texto("vehículos"))
    }

    private fun reglas(id: String) = Porterias.reglasPara(Porterias.dePunto(id)!!).associate { it.titulo to it.lineas }

    @Test
    fun `las reglas de vehículos solo salen donde pasan vehículos`() {
        assertEquals(listOf("Para entrar", "Bicicletas"), reglas("porteria_hemeroteca").keys.toList())
        assertEquals(listOf("Para entrar"), reglas("edif_235").keys.toList())
        assertEquals(listOf("Para entrar", "Bicicletas", "Vehículos"), reglas("porteria_calle53").keys.toList())
        assertEquals(listOf("Para entrar", "Bicicletas", "Vehículos"), reglas("porteria_capilla_ingreso").keys.toList())
    }

    @Test
    fun `por la capilla no entran visitantes, solo bicicletas y vehículos registrados`() {
        val entrar = reglas("porteria_capilla_ingreso").getValue("Para entrar")
        assertTrue(entrar.none { it.startsWith("Visitantes:") })
        assertTrue(entrar.any { it == "Solo entran bicicletas y vehículos registrados de la comunidad universitaria." })
        assertTrue(entrar.any { it.startsWith("Los visitantes no entran por aquí") })
        assertTrue(reglas("porteria_capilla_ingreso").getValue("Vehículos").none { it.contains("salir") })
    }

    @Test
    fun `por la salida de la capilla no se entra`() {
        val salida = reglas("porteria_capilla_salida")
        assertEquals(listOf("Bicicletas", "Vehículos"), salida.keys.toList())
        assertEquals(listOf("Los vehículos pueden salir hasta las 11:00 p.m."), salida.getValue("Vehículos"))
    }

    @Test
    fun `los visitantes en vehículo solo entran por la calle 53`() {
        assertTrue(reglas("porteria_calle53").getValue("Vehículos").any { it.startsWith("También entran visitantes") })
        val carrera45 = reglas("porteria_carrera45")
        assertTrue(carrera45.getValue("Vehículos").any { it.startsWith("Solo entran vehículos registrados") })
        assertTrue(carrera45.getValue("Vehículos").any { it == "Visitantes y vehículos sin registrar: por la Calle 53." })
        // A pie sí entran visitantes
        assertTrue(carrera45.getValue("Para entrar").any { it.startsWith("Visitantes:") })
    }

    @Test
    fun `la fuente solo cita el sistema vehicular donde pasan vehículos`() {
        assertTrue(Porterias.fuentePara(Porterias.dePunto("porteria_calle53")!!).contains("Gestión Vehicular"))
        assertTrue(!Porterias.fuentePara(Porterias.dePunto("porteria_hemeroteca")!!).contains("Gestión Vehicular"))
    }

    @Test
    fun `solo la portería del CAV deja pasar bicicletas sin registrar`() {
        assertEquals(listOf("porteria_banco_popular"), Porterias.todas.filter { it.bicicletasSinRegistro }.map { it.puntoId })
        Porterias.todas.filter { it.bicicletas.permite && !it.bicicletasSinRegistro }.forEach {
            assertEquals(it.puntoId, "Solo pasan bicicletas registradas.", reglas(it.puntoId).getValue("Bicicletas").first())
        }
    }

    @Test
    fun `por cada portería pasa algo`() {
        Porterias.todas.forEach { p ->
            assertTrue(p.puntoId, p.peatonal != false || p.bicicletas.permite || p.vehiculos.permite)
        }
    }

    @Test
    fun `el ícono distingue las peatonales de las vehiculares`() {
        assertEquals("🚶", Porterias.dePunto("edif_235")?.emoji)
        assertEquals("🚗", Porterias.dePunto("porteria_carrera45")?.emoji)
        assertEquals(null, Porterias.dePunto("edif_102"))
    }
}
