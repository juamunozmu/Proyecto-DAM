package com.unal.nachoquest.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime

class BicirrunTest {

    @Test
    fun `de lunes a jueves presta de 6 y 45 a 3 y 45`() {
        assertFalse(Bicirrun.abierto(DayOfWeek.MONDAY, LocalTime.of(6, 44)))
        assertTrue(Bicirrun.abierto(DayOfWeek.MONDAY, LocalTime.of(6, 45)))
        assertTrue(Bicirrun.abierto(DayOfWeek.THURSDAY, LocalTime.of(15, 44)))
        assertFalse(Bicirrun.abierto(DayOfWeek.THURSDAY, LocalTime.of(15, 45)))
    }

    @Test
    fun `el viernes cierra a mediodía y el fin de semana no presta`() {
        assertTrue(Bicirrun.abierto(DayOfWeek.FRIDAY, LocalTime.of(12, 0)))
        assertFalse(Bicirrun.abierto(DayOfWeek.FRIDAY, LocalTime.of(12, 15)))
        assertFalse(Bicirrun.abierto(DayOfWeek.SATURDAY, LocalTime.of(10, 0)))
        assertFalse(Bicirrun.abierto(DayOfWeek.SUNDAY, LocalTime.of(10, 0)))
    }

    @Test
    fun `el estado dice a qué hora cierra`() {
        assertEquals("Abierto ahora · cierra a las 3:45 p. m.", Bicirrun.estado(DayOfWeek.TUESDAY, LocalTime.of(9, 0)))
        assertEquals("Abierto ahora · cierra a las 12:15 p. m.", Bicirrun.estado(DayOfWeek.FRIDAY, LocalTime.of(9, 0)))
        assertEquals("Cerrado ahora", Bicirrun.estado(DayOfWeek.TUESDAY, LocalTime.of(20, 0)))
    }

    @Test
    fun `las estaciones del json son de movilidad y se buscan por bicirrun`() {
        val puntos = Json.parseToJsonElement(File("src/main/assets/edificios_unal.json").readText(Charsets.UTF_8))
            .jsonObject.getValue("puntos").jsonArray.map { it.jsonObject }
        val estaciones = puntos.filter { Bicirrun.esEstacion(it.getValue("id").jsonPrimitive.content) }

        // Los cinco puntos de préstamo que publica la sede
        assertEquals(5, estaciones.size)
        estaciones.forEach { estacion ->
            val id = estacion.getValue("id").jsonPrimitive.content
            assertEquals("$id debe ser de movilidad", "MOVILIDAD", estacion.getValue("categoria").jsonPrimitive.content)
            val alias = estacion.getValue("alias").jsonArray.map { it.jsonPrimitive.content }
            assertTrue("$id no se encuentra buscando «bicirrun»", "bicirrun" in alias)
        }
        assertTrue(CategoriaLugar.MOVILIDAD in CategoriaLugar.filtros)
    }
}
