package com.unal.nachoquest.ui.components

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// Altura aproximada del campus sobre el nivel del mar, para la declinación magnética
private const val ALTITUD_BOGOTA_M = 2600f
// Cuánto pesa cada lectura nueva del sensor: más bajo es más suave pero más lento
private const val SUAVIZADO = 0.15f
// Por debajo de este cambio no se redibuja la flecha
private const val CAMBIO_MINIMO_GRADOS = 1f

/** Diferencia más corta para girar de [desde] a [hacia], en grados entre -180 y 180. */
fun diferenciaAngular(desde: Float, hacia: Float): Float {
    val d = ((hacia - desde) % 360f + 540f) % 360f - 180f
    return if (d == -180f) 180f else d
}

/** Lleva un ángulo cualquiera al rango de 0 a 360 grados. */
fun normalizarGrados(grados: Float): Float = (grados % 360f + 360f) % 360f

/**
 * Hacia dónde apunta la parte de arriba de la pantalla, en grados desde el norte magnético, o null
 * si el teléfono no tiene brújula. Los sensores solo están encendidos mientras la app está en
 * primer plano y este composable en pantalla.
 */
@Composable
fun rememberOrientacionTelefono(): Float? {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var orientacion by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(context, lifecycleOwner) {
        val sensores = context.getSystemService(SensorManager::class.java)
        val oyente = OyenteOrientacion(context) { nueva ->
            val actual = orientacion
            if (actual == null || kotlin.math.abs(diferenciaAngular(actual, nueva)) >= CAMBIO_MINIMO_GRADOS) {
                orientacion = nueva
            }
        }
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> oyente.registrar(sensores)
                Lifecycle.Event.ON_PAUSE -> oyente.quitar(sensores)
                else -> Unit
            }
        }
        // Al agregarlo recibe los eventos hasta el estado actual: si ya está en primer plano, registra
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
            oyente.quitar(sensores)
        }
    }
    return orientacion
}

/**
 * Lee la orientación con el sensor de vector de rotación (que ya combina giroscopio, brújula y
 * acelerómetro). Si el teléfono no lo tiene, usa el acelerómetro y la brújula por separado.
 */
private class OyenteOrientacion(
    private val context: Context,
    private val alCambiar: (Float) -> Unit
) : SensorEventListener {

    private val rotacion = FloatArray(9)
    private val remapeada = FloatArray(9)
    private val angulos = FloatArray(3)
    private var gravedad: FloatArray? = null
    private var campo: FloatArray? = null
    private var suavizada: Float? = null
    private var registrado = false

    fun registrar(sensores: SensorManager?) {
        if (registrado || sensores == null) return
        val vector = sensores.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensores.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        registrado = if (vector != null) {
            sensores.registerListener(this, vector, SensorManager.SENSOR_DELAY_UI)
        } else {
            val acelerometro = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magnetometro = sensores.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            acelerometro != null && magnetometro != null &&
                sensores.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI) &&
                sensores.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun quitar(sensores: SensorManager?) {
        if (!registrado) return
        sensores?.unregisterListener(this)
        registrado = false
    }

    override fun onSensorChanged(evento: SensorEvent) {
        val listo = when (evento.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotacion, evento.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                gravedad = evento.values.clone()
                calcularConBrujula()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                campo = evento.values.clone()
                calcularConBrujula()
            }
            else -> false
        }
        if (!listo) return

        // Con la pantalla girada (tabletas en horizontal), «arriba» es otro eje del teléfono
        val (ejeX, ejeY) = when (rotacionPantalla()) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotacion, ejeX, ejeY, remapeada)
        SensorManager.getOrientation(remapeada, angulos)
        val medida = normalizarGrados(Math.toDegrees(angulos[0].toDouble()).toFloat())

        val anterior = suavizada
        val nueva = if (anterior == null) medida else normalizarGrados(anterior + SUAVIZADO * diferenciaAngular(anterior, medida))
        suavizada = nueva
        alCambiar(nueva)
    }

    private fun calcularConBrujula(): Boolean {
        val g = gravedad ?: return false
        val m = campo ?: return false
        return SensorManager.getRotationMatrix(rotacion, null, g, m)
    }

    private fun rotacionPantalla(): Int = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display.rotation
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(WindowManager::class.java).defaultDisplay.rotation
        }
    } catch (_: RuntimeException) {
        Surface.ROTATION_0
    }

    override fun onAccuracyChanged(sensor: Sensor?, precision: Int) = Unit
}

/**
 * Cuánto hay que girar una flecha que apunta hacia arriba en la pantalla para que señale un
 * [rumbo] (grados desde el norte geográfico), dada la [orientacion] del teléfono respecto al norte
 * magnético. La declinación magnética en Bogotá es de unos 7° al oeste.
 */
fun giroHaciaRumbo(rumbo: Double, orientacion: Float, latitud: Double, longitud: Double): Float {
    val declinacion = GeomagneticField(
        latitud.toFloat(), longitud.toFloat(), ALTITUD_BOGOTA_M, System.currentTimeMillis()
    ).declination
    return normalizarGrados(rumbo.toFloat() - (orientacion + declinacion))
}

/**
 * Flecha de brújula que apunta hacia arriba girada [grados] en el sentido del reloj. Gira siempre
 * por el camino más corto (de 350° a 10° da 20° y no una vuelta entera).
 */
@Composable
fun FlechaBrujula(
    grados: Float,
    modifier: Modifier = Modifier,
    tamano: Dp = 30.dp,
    color: Color = Color.White,
    contorno: Color = Color.Black.copy(alpha = 0.35f)
) {
    // Ángulo sin normalizar (puede pasar de 360): no es estado de Compose porque solo sigue a grados
    val acumulado = remember { floatArrayOf(grados) }
    acumulado[0] += diferenciaAngular(normalizarGrados(acumulado[0]), grados)
    val giro by animateFloatAsState(acumulado[0], tween(250), label = "giroBrujula")

    Canvas(modifier = modifier.size(tamano)) {
        val w = size.width
        val h = size.height
        val punta = Path().apply {
            moveTo(w / 2, h * 0.06f)
            lineTo(w * 0.84f, h * 0.88f)
            lineTo(w / 2, h * 0.68f)
            lineTo(w * 0.16f, h * 0.88f)
            close()
        }
        rotate(giro, pivot = Offset(w / 2, h / 2)) {
            drawPath(punta, color)
            drawPath(punta, contorno, style = Stroke(width = w * 0.05f))
        }
    }
}
