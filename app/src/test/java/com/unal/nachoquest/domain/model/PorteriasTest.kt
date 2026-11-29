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

    @Test
    fun `el ícono distingue las peatonales de las vehiculares`() {
        assertEquals("🚶", Porterias.dePunto("edif_235")?.emoji)
        assertEquals("🚗", Porterias.dePunto("porteria_carrera45")?.emoji)
        assertEquals(null, Porterias.dePunto("edif_102"))
    }
}
