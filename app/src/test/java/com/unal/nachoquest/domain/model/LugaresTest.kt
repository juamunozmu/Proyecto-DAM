package com.unal.nachoquest.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LugaresTest {

    private val puntos: Map<String, JsonObject> by lazy {
        Json.parseToJsonElement(File("src/main/assets/edificios_unal.json").readText(Charsets.UTF_8))
            .jsonObject.getValue("puntos").jsonArray.map { it.jsonObject }
            .associateBy { it.getValue("id").jsonPrimitive.content }
    }

    private fun JsonObject.texto(clave: String) = getValue(clave).jsonPrimitive.content

    @Test
    fun `todos los lugares tienen una descripción`() {
        val sin = puntos.values.filter { it.texto("descripcion").isBlank() }.map { it.texto("id") }
        assertEquals(emptyList<String>(), sin)
    }

    @Test
    fun `la División de Registro está en el Polideportivo y se encuentra buscando registro`() {
        val registro = puntos.getValue("registro")
        assertEquals("103", registro.texto("edificio"))
        assertEquals("SERVICIOS", registro.texto("categoria"))
        assertTrue("registro" in registro.getValue("alias").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun `el Aula Viva de Saberes está en el mapa`() {
        val aula = puntos.getValue("aula_viva_saberes")
        assertEquals("CULTURA", aula.texto("categoria"))
        assertTrue("aula viva" in aula.getValue("alias").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun `el antiguo Banco Popular es el Centro de Atención a Visitantes`() {
        assertEquals("Centro de Atención a Visitantes (CAV)", puntos.getValue("edif_230").texto("nombre"))
        // Quien lo busque por su nombre viejo lo sigue encontrando
        assertTrue("Banco Popular" in puntos.getValue("edif_230").getValue("alias").jsonArray.map { it.jsonPrimitive.content })
    }
}
