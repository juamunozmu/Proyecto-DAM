package com.unal.nachoquest.ui.screens.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Dónde está una nube de la bruma en un instante: desplazamiento en metros y radio. */
data class EstadoNube(val norteMetros: Double, val esteMetros: Double, val radioMetros: Double)

/**
 * Movimiento de las nubes de la bruma del Olvido. Cada una deriva alrededor de su edificio en una
 * curva suave (una figura de Lissajous) y «respira»: su radio crece y se encoge. Así no tapa
 * siempre los mismos edificios. Cada nube tiene su propio ritmo según su [indice], para que no se
 * muevan todas a la par.
 */
object MovimientoBruma {

    /** Hasta dónde se aleja el centro de la nube de su edificio. */
    const val DERIVA_MAXIMA_METROS = 70.0
    const val RADIO_MINIMO_METROS = 85.0
    const val RADIO_MAXIMO_METROS = 115.0

    // Segundos que tarda una vuelta completa; varían un poco entre nubes
    private const val PERIODO_BASE_S = 48.0

    fun estado(indice: Int, tiempoMs: Long): EstadoNube {
        val t = tiempoMs / 1000.0
        // Fase y ritmo propios de cada nube (números con proporciones que no se repiten pronto)
        val fase = indice * 2.399963 // ángulo áureo, en radianes
        val periodo = PERIODO_BASE_S * (1.0 + 0.17 * (indice % 5))
        val w = 2 * PI / periodo
        // Lissajous 3:2: recorre una curva que pasa por varios lados del edificio
        val norte = DERIVA_MAXIMA_METROS * sin(3 * w * t / 2 + fase)
        val este = DERIVA_MAXIMA_METROS * sin(w * t + fase * 1.7)
        val medio = (RADIO_MINIMO_METROS + RADIO_MAXIMO_METROS) / 2
        val amplitud = (RADIO_MAXIMO_METROS - RADIO_MINIMO_METROS) / 2
        val radio = medio + amplitud * cos(w * t * 1.3 + fase)
        return EstadoNube(norte, este, radio)
    }

    /** Grados de latitud y longitud que corresponden a un desplazamiento en metros. */
    fun desplazarGrados(latitud: Double, norteMetros: Double, esteMetros: Double): Pair<Double, Double> {
        val metrosPorGrado = 111_320.0
        return (norteMetros / metrosPorGrado) to
            (esteMetros / (metrosPorGrado * cos(Math.toRadians(latitud))))
    }
}
