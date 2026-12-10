package com.unal.nachoquest.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalTime

/** Un punto de la traza: [t] segundos después de la salida, el bus está en ([lat], [lon]). */
@Serializable
data class PuntoRuta(val t: Int, val lat: Double, val lon: Double)

/** Una parada de la vuelta: el bus llega en el segundo [llegada] y sigue en el segundo [salida]. */
@Serializable
data class ParadaRuta(
    val nombre: String,
    val lat: Double,
    val lon: Double,
    val llegada: Int,
    val salida: Int
)

/** Salidas de los días [dias] (ISO: 1 = lunes ... 7 = domingo), de [primeraSalida] a [ultimaSalida] («HH:mm»). */
@Serializable
data class HorarioRuta(val dias: List<Int>, val primeraSalida: String, val ultimaSalida: String) {
    val primera: LocalTime get() = LocalTime.parse(primeraSalida)
    val ultima: LocalTime get() = LocalTime.parse(ultimaSalida)
}

/**
 * El contenido de assets/ruta_circular/ruta_circular.json. Una parada por la que el bus pasa dos
 * veces aparece dos veces en [paradas] con el mismo nombre.
 */
@Serializable
data class DatosRutaCircular(
    /** De donde sale y a donde vuelve el bus (el primer y el último punto de la traza). */
    val inicio: String,
    val duracionVuelta: Int,
    val segundosPorParada: Int,
    val puntos: List<PuntoRuta>,
    val paradas: List<ParadaRuta>,
    val horario: List<HorarioRuta>,
    val intervaloSalidas: Int
)

/** Dónde está el bus en un momento dado. Siempre tiene una posición: sin servicio queda parqueado en el inicio. */
sealed interface EstadoBus {
    val mensaje: String
    val posicion: PuntoRuta

    /** Hoy no hay más vueltas (fin de semana o ya pasó la última): el bus está parqueado en el inicio. */
    data class SinServicio(override val mensaje: String, override val posicion: PuntoRuta) : EstadoBus

    /** El bus está en [inicio] esperando la próxima salida. */
    data class Esperando(
        val inicio: String,
        override val posicion: PuntoRuta,
        val proximaSalida: LocalTime,
        val esLaPrimera: Boolean
    ) : EstadoBus {
        override val mensaje: String
            get() = "$inicio · " + (if (esLaPrimera) "primera" else "próxima") +
                " salida a las ${RutaCircular.horaLegible(proximaSalida)}"
    }

    /**
     * El bus está dando la vuelta: detenido en [parada] o andando (parada = null). Después de la
     * última parada [siguiente] es null y [llegaEnSegundos] es lo que falta para volver a [inicio].
     */
    data class EnRuta(
        val inicio: String,
        override val posicion: PuntoRuta,
        val parada: ParadaRuta?,
        val siguiente: ParadaRuta?,
        val llegaEnSegundos: Int
    ) : EstadoBus {
        override val mensaje: String
            get() = if (parada != null) {
                "Detenido en ${parada.nombre}"
            } else {
                "Va hacia ${siguiente?.nombre ?: inicio} · llega en ${RutaCircular.minutosLegibles(llegaEnSegundos)}"
            }
    }
}

/** Un lugar donde para el bus, con todas las veces que pasa por él en la vuelta (para un solo pin en el mapa). */
data class LugarParada(val nombre: String, val lat: Double, val lon: Double, val pasos: List<ParadaRuta>)

/**
 * La ruta circular (el bus interno del campus): dónde va el bus según el horario.
 *
 * No hay GPS en vivo: la posición sale de una vuelta grabada con GPS (ruta_circular.json), que
 * se repite a la misma hora en cada salida. Los datos se generan con
 * herramientas/ruta_circular/construir_ruta.py a partir de la traza.
 *
 * Igual que con Bicirrun, el horario no conoce festivos ni vacaciones, y la ficha debe decirlo.
 */
object RutaCircular {

    const val ARCHIVO = "ruta_circular/ruta_circular.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun desdeJson(texto: String): DatosRutaCircular = json.decodeFromString(texto)

    /** El horario de ese día, o null si no hay servicio. */
    fun horarioDe(ruta: DatosRutaCircular, dia: DayOfWeek): HorarioRuta? =
        ruta.horario.find { dia.value in it.dias }

    fun estado(ruta: DatosRutaCircular, dia: DayOfWeek, hora: LocalTime): EstadoBus {
        val puntoInicio = ruta.puntos.first()
        val horario = horarioDe(ruta, dia) ?: return EstadoBus.SinServicio("Hoy no hay servicio", puntoInicio)
        val ahora = hora.toNanoOfDay() / 1e9
        val primera = horario.primera.toSecondOfDay()
        val ultima = horario.ultima.toSecondOfDay()
        val intervalo = ruta.intervaloSalidas
        val duracion = ruta.duracionVuelta

        if (ahora < primera) return EstadoBus.Esperando(ruta.inicio, puntoInicio, horario.primera, esLaPrimera = true)
        if (ahora >= ultima + duracion) return EstadoBus.SinServicio("El servicio de hoy terminó", puntoInicio)

        // La salida más reciente (sin pasar de la última del día)
        val vuelta = minOf(((ahora - primera) / intervalo).toInt(), (ultima - primera) / intervalo)
        val salida = primera + vuelta * intervalo
        val t = ahora - salida

        if (t >= duracion) {
            return EstadoBus.Esperando(ruta.inicio, puntoInicio, LocalTime.ofSecondOfDay((salida + intervalo).toLong()), esLaPrimera = false)
        }

        val parada = ruta.paradas.find { t >= it.llegada && t < it.salida }
        val siguiente = ruta.paradas.find { it.llegada > t }
        return EstadoBus.EnRuta(
            inicio = ruta.inicio,
            posicion = posicionEnVuelta(ruta, t),
            parada = parada,
            siguiente = siguiente,
            llegaEnSegundos = kotlin.math.ceil((siguiente?.llegada ?: duracion) - t).toInt()
        )
    }

    /**
     * A qué hora llega el próximo bus a la parada [nombre] (incluye uno que llegue justo ahora), o
     * null si hoy ya no pasa ninguno.
     */
    fun proximaLlegada(ruta: DatosRutaCircular, nombre: String, dia: DayOfWeek, hora: LocalTime): LocalTime? {
        val horario = horarioDe(ruta, dia) ?: return null
        val pasos = ruta.paradas.filter { it.nombre == nombre }
        val ahora = hora.toSecondOfDay()
        var salida = horario.primera.toSecondOfDay()
        // Las salidas y las paradas van en orden, así que la primera que no ha pasado es la próxima
        while (salida <= horario.ultima.toSecondOfDay()) {
            pasos.firstOrNull { salida + it.llegada >= ahora }?.let {
                return LocalTime.ofSecondOfDay((salida + it.llegada).toLong())
            }
            salida += ruta.intervaloSalidas
        }
        return null
    }

    /** Posición interpolada [t] segundos después de la salida. */
    fun posicionEnVuelta(ruta: DatosRutaCircular, t: Double): PuntoRuta {
        val p = ruta.puntos
        if (t <= p.first().t) return p.first()
        if (t >= p.last().t) return p.last()
        // Primer punto con tiempo mayor que t (los tiempos van en orden)
        var bajo = 0
        var alto = p.lastIndex
        while (bajo < alto) {
            val medio = (bajo + alto) / 2
            if (p[medio].t > t) alto = medio else bajo = medio + 1
        }
        val a = p[bajo - 1]
        val b = p[bajo]
        val f = (t - a.t) / (b.t - a.t)
        return PuntoRuta(t.toInt(), a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f)
    }

    /** Las paradas agrupadas por lugar, en el orden en que el bus llega a cada una la primera vez. */
    fun lugares(ruta: DatosRutaCircular): List<LugarParada> =
        ruta.paradas.groupBy { it.nombre }.map { (nombre, pasos) ->
            LugarParada(nombre, pasos.first().lat, pasos.first().lon, pasos)
        }

    /** 6:45 → «6:45 a. m.», 16:45 → «4:45 p. m.». */
    fun horaLegible(hora: LocalTime): String {
        val h = (hora.hour + 11) % 12 + 1
        val sufijo = if (hora.hour >= 12) "p. m." else "a. m."
        return "$h:${"%02d".format(hora.minute)} $sufijo"
    }

    /** 30 → «menos de 1 min», 125 → «3 min» (redondea hacia arriba). */
    fun minutosLegibles(segundos: Int): String =
        if (segundos < 60) "menos de 1 min" else "${(segundos + 59) / 60} min"
}
