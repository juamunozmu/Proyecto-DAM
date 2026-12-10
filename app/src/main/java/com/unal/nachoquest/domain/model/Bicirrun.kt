package com.unal.nachoquest.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/** Un bloque de información del servicio (horario, requisitos...). */
data class SeccionInfo(val emoji: String, val titulo: String, val lineas: List<String>)

/**
 * Bicirrun, el préstamo gratuito de bicicletas de la sede Bogotá para moverse dentro del campus.
 *
 * Fuentes (consultadas el 28 nov 2026):
 * - La página oficial del programa, bicirrun.bogota.unal.edu.co (actualizada en mayo de 2026): a
 *   quién va dirigido, el registro con el correo institucional, la identificación con la TIUN al
 *   pedir la bicicleta, el préstamo de máximo 15 minutos y las cinco estaciones (CyT, Calle 26,
 *   Calle 45, Calle 53 y Uriel). No publica el horario.
 * - Bienestar UNAL Bogotá, En Plural n.º 92 (31 may 2022): el horario y el correo del programa.
 *   El horario lo confirmó en el campus un integrante del equipo el 28 nov 2026 (de 6:45 a.m. a
 *   cerca de las 3:50 p.m.; se deja la hora publicada, 3:45 p.m.).
 * - Bienestar UNAL Bogotá (10 oct 2014): el préstamo es de estación a estación, se puede renovar
 *   en el día y el peatón tiene prioridad.
 * - Ubicación de las estaciones: OpenStreetMap (amenity=bicycle_rental, «BicirrUN»). La del Uriel
 *   no tiene nombre en OSM: es la de la portería 700, que coincide con el plano de la página
 *   oficial. Una sexta que OSM marca junto a la Carrera 40 no está en la página y no se incluye.
 *
 * Los horarios pueden cambiar entre semestres: la ficha enlaza la página oficial y el correo.
 */
object Bicirrun {

    const val PREFIJO_ESTACION = "bicirrun_"
    const val PAGINA = "https://bicirrun.bogota.unal.edu.co/"
    const val CORREO = "bicirrun_bog@unal.edu.co"
    const val FUENTE = "Fuentes: página oficial de Bicirrun y Bienestar UNAL Bogotá; horario confirmado en el campus (nov 2026). No incluye festivos ni vacaciones."

    fun esEstacion(puntoId: String): Boolean = puntoId.startsWith(PREFIJO_ESTACION)

    private val APERTURA: LocalTime = LocalTime.of(6, 45)
    private val CIERRE_LUNES_A_JUEVES: LocalTime = LocalTime.of(15, 45)
    private val CIERRE_VIERNES: LocalTime = LocalTime.of(12, 15)

    /** Hora de cierre de ese día, o null si no presta bicicletas (fin de semana). */
    fun cierre(dia: DayOfWeek): LocalTime? = when (dia) {
        DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> null
        DayOfWeek.FRIDAY -> CIERRE_VIERNES
        else -> CIERRE_LUNES_A_JUEVES
    }

    /** Si según el horario publicado está prestando bicicletas (no conoce festivos ni vacaciones). */
    fun abierto(dia: DayOfWeek, hora: LocalTime): Boolean {
        val cierra = cierre(dia) ?: return false
        return !hora.isBefore(APERTURA) && hora.isBefore(cierra)
    }

    /** Texto corto del estado: «Abierto ahora · cierra a las 3:45 p. m.» o «Cerrado ahora». */
    fun estado(dia: DayOfWeek, hora: LocalTime): String {
        if (!abierto(dia, hora)) return "Cerrado ahora"
        val cierra = cierre(dia) ?: return "Cerrado ahora"
        val h = if (cierra.hour > 12) cierra.hour - 12 else cierra.hour
        val sufijo = if (cierra.hour >= 12) "p. m." else "a. m."
        return "Abierto ahora · cierra a las $h:${"%02d".format(cierra.minute)} $sufijo"
    }

    val secciones = listOf(
        SeccionInfo(
            "🕒", "Horario",
            listOf(
                "Lunes a jueves: 6:45 a.m. a 3:45 p.m.",
                "Viernes: 6:45 a.m. a 12:15 p.m."
            )
        ),
        SeccionInfo(
            "🪪", "Quién puede usarla",
            listOf("Estudiantes, docentes y personal administrativo de la UNAL.")
        ),
        SeccionInfo(
            "📝", "Cómo pedir una bicicleta",
            listOf(
                "Regístrate una vez en la página de Bicirrun con tu correo institucional.",
                "En la estación, identifícate con tu TIUN (Tarjeta Inteligente U.N.).",
                "Dudas: $CORREO."
            )
        ),
        SeccionInfo(
            "🚲", "El préstamo",
            listOf(
                "Es gratis y dura máximo 15 minutos, de una estación a otra.",
                "Se usa por la cicloruta, de una portería a otra, y se puede pedir otra vez en el día.",
                "El peatón tiene prioridad. Quien no siga las reglas puede perder el servicio."
            )
        )
    )
}
