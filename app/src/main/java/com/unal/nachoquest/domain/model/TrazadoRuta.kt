package com.unal.nachoquest.domain.model

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

/**
 * Limpia la traza GPS de la ruta circular para dibujarla en el mapa:
 *
 * 1. La suaviza: cada punto se promedia con sus vecinos según la distancia recorrida (no según el
 *    tiempo, para que las paradas no pesen más), lo que quita el zigzag del GPS sin cortar las
 *    esquinas.
 * 2. Une las pasadas repetidas: por donde el bus pasa dos veces, el GPS deja dos líneas corridas
 *    unos metros. Cada punto que va casi por encima de una pasada anterior (y en la misma
 *    dirección o en la contraria, para no pegarse en los cruces) se pone sobre ella.
 * 3. Suaviza un poco otra vez para redondear las uniones.
 *
 * Solo cambian las coordenadas: los tiempos siguen iguales, así que el bus (que sale de los mismos
 * puntos) va siempre sobre la línea dibujada.
 */
object TrazadoRuta {

    private const val METROS_POR_GRADO = 111_320.0
    private const val SUAVIZADO_METROS = 8.0
    private const val SUAVIZADO_UNIONES_METROS = 5.0
    // Distancia máxima a una pasada anterior para considerarla la misma calle
    private const val UNION_METROS = 15.0
    // Una pasada «anterior» es de al menos 3 minutos antes, para no pegarse a sí misma
    private const val SEGUNDOS_ENTRE_PASADAS = 180
    // Qué tan paralelas deben ir (coseno del ángulo entre las dos direcciones)
    private const val PARALELISMO_MINIMO = 0.85
    // Tramo que se mira hacia atrás y hacia adelante para saber hacia dónde va el bus
    private const val METROS_PARA_DIRECCION = 5.0
    // Un punto que no se unió, con puntos unidos a menos de esta cantidad a cada lado, se une también
    private const val VECINOS_PARA_RELLENAR = 3

    fun limpiar(ruta: DatosRutaCircular): DatosRutaCircular {
        val p = ruta.puntos
        if (p.size < 3) return ruta
        val lat0 = p.first().lat
        val lon0 = p.first().lon
        val kx = METROS_POR_GRADO * cos(Math.toRadians(lat0))
        val x = DoubleArray(p.size) { (p[it].lon - lon0) * kx }
        val y = DoubleArray(p.size) { (p[it].lat - lat0) * METROS_POR_GRADO }
        val t = IntArray(p.size) { p[it].t }

        suavizar(x, y, SUAVIZADO_METROS)
        unirPasadas(x, y, t)
        suavizar(x, y, SUAVIZADO_UNIONES_METROS)

        val limpia = ruta.copy(
            puntos = p.mapIndexed { i, punto -> punto.copy(lat = lat0 + y[i] / METROS_POR_GRADO, lon = lon0 + x[i] / kx) }
        )
        // Las paradas quedan sobre la línea, donde está el bus al llegar
        return limpia.copy(
            paradas = ruta.paradas.map { parada ->
                val pos = RutaCircular.posicionEnVuelta(limpia, parada.llegada.toDouble())
                parada.copy(lat = pos.lat, lon = pos.lon)
            }
        )
    }

    /** Distancia recorrida hasta cada punto. */
    private fun recorrido(x: DoubleArray, y: DoubleArray): DoubleArray {
        val s = DoubleArray(x.size)
        for (i in 1 until x.size) s[i] = s[i - 1] + hypot(x[i] - x[i - 1], y[i] - y[i - 1])
        return s
    }

    /**
     * Promedio gaussiano según la distancia recorrida. La vuelta termina donde empezó, así que se
     * trata como cerrada: el inicio se promedia también con el final.
     */
    private fun suavizar(x: DoubleArray, y: DoubleArray, sigma: Double) {
        val n = x.size
        val s = recorrido(x, y)
        val total = s[n - 1] + hypot(x[0] - x[n - 1], y[0] - y[n - 1])
        val alcance = 3 * sigma
        val nx = DoubleArray(n)
        val ny = DoubleArray(n)
        for (i in 0 until n) {
            var sumaPeso = 0.0
            var sx = 0.0
            var sy = 0.0
            for (j in 0 until n) {
                val directa = abs(s[j] - s[i])
                val d = min(directa, total - directa)
                if (d > alcance) continue
                val peso = exp(-d * d / (2 * sigma * sigma))
                sumaPeso += peso
                sx += peso * x[j]
                sy += peso * y[j]
            }
            nx[i] = sx / sumaPeso
            ny[i] = sy / sumaPeso
        }
        nx.copyInto(x)
        ny.copyInto(y)
    }

    /** Pone sobre la pasada anterior cada punto que va casi por encima de ella. */
    private fun unirPasadas(x: DoubleArray, y: DoubleArray, t: IntArray) {
        val n = x.size
        val s = recorrido(x, y)
        val unido = BooleanArray(n)
        for (i in 0 until n) {
            val dir = direccion(x, y, s, i) ?: continue
            unido[i] = pegar(x, y, t, i, dir)
        }
        // Un punto suelto entre puntos ya unidos (el GPS tembló justo ahí y la dirección salió
        // torcida) se une también, sin mirar la dirección
        for (i in 0 until n) {
            if (unido[i]) continue
            val antes = (maxOf(0, i - VECINOS_PARA_RELLENAR) until i).any { unido[it] }
            val despues = (i + 1..minOf(n - 1, i + VECINOS_PARA_RELLENAR)).any { unido[it] }
            if (antes && despues) unido[i] = pegar(x, y, t, i, null)
        }
    }

    /**
     * Pone el punto [i] sobre el tramo más cercano de una pasada anterior, si está a menos de
     * [UNION_METROS] y (si se da [dir]) va paralelo a él. Devuelve si lo movió.
     */
    private fun pegar(x: DoubleArray, y: DoubleArray, t: IntArray, i: Int, dir: Pair<Double, Double>?): Boolean {
        var mejor = UNION_METROS
        var px = 0.0
        var py = 0.0
        for (j in 0 until x.size - 1) {
            if (t[j + 1] > t[i] - SEGUNDOS_ENTRE_PASADAS) break
            val ax = x[j]
            val ay = y[j]
            val sx = x[j + 1] - ax
            val sy = y[j + 1] - ay
            val largo = hypot(sx, sy)
            if (largo < 0.01) continue
            if (dir != null && abs((dir.first * sx + dir.second * sy) / largo) < PARALELISMO_MINIMO) continue
            val u = (((x[i] - ax) * sx + (y[i] - ay) * sy) / (largo * largo)).coerceIn(0.0, 1.0)
            val qx = ax + u * sx
            val qy = ay + u * sy
            val d = hypot(x[i] - qx, y[i] - qy)
            if (d < mejor) {
                mejor = d
                px = qx
                py = qy
            }
        }
        if (mejor >= UNION_METROS) return false
        x[i] = px
        y[i] = py
        return true
    }

    /**
     * Dirección (unitaria) hacia donde va el bus en el punto [i], mirando unos metros atrás y
     * adelante (en una parada hay muchos puntos iguales seguidos). Null si casi no se mueve.
     */
    private fun direccion(x: DoubleArray, y: DoubleArray, s: DoubleArray, i: Int): Pair<Double, Double>? {
        var a = i
        while (a > 0 && s[i] - s[a] < METROS_PARA_DIRECCION) a--
        var b = i
        while (b < x.lastIndex && s[b] - s[i] < METROS_PARA_DIRECCION) b++
        val dx = x[b] - x[a]
        val dy = y[b] - y[a]
        val largo = hypot(dx, dy)
        return if (largo < 1.0) null else (dx / largo) to (dy / largo)
    }
}
