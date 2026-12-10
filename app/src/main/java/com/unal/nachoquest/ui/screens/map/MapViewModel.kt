package com.unal.nachoquest.ui.screens.map

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unal.nachoquest.domain.model.Capitulo
import com.unal.nachoquest.domain.model.CatalogoItems
import com.unal.nachoquest.domain.model.CategoriaLugar
import com.unal.nachoquest.domain.model.DatosRutaCircular
import com.unal.nachoquest.domain.model.EstadoBus
import com.unal.nachoquest.domain.model.Historia
import com.unal.nachoquest.domain.model.ItemInventario
import com.unal.nachoquest.domain.model.Logros
import com.unal.nachoquest.domain.model.PointOfInterest
import com.unal.nachoquest.domain.model.LugarParada
import com.unal.nachoquest.domain.model.RetosLugares
import com.unal.nachoquest.domain.model.RutaCircular
import com.unal.nachoquest.domain.model.TrazadoRuta
import com.unal.nachoquest.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.bonuspack.routing.OSRMRoadManager
import org.osmdroid.bonuspack.routing.Road
import org.osmdroid.util.GeoPoint
import java.text.Normalizer
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import javax.inject.Inject

private const val RADIO_RETO_METROS = 75.0
// Quien ya quedó al alcance de un reto sigue estándolo hasta alejarse a más de esto, para que el
// GPS que tiembla en el borde de los 75 m no repita el aviso
private const val RADIO_SALIDA_METROS = 95.0
private const val RADIO_LLEGADA_METROS = 25.0
private const val DESVIO_PARA_RECALCULAR_METROS = 45.0
private const val MS_ENTRE_RECALCULOS = 20_000L
// Velocidad media caminando, para estimar el tiempo si no hay servicio de rutas
private const val VELOCIDAD_PEATON_MS = 1.3

/** Los horarios son los del campus, aunque el teléfono tenga otra zona horaria. */
val ZONA_CAMPUS: ZoneId = ZoneId.of("America/Bogota")

enum class EstadoEdificioReto {
    BLOQUEADO_HISTORIA, // Falta ítem requerido
    FUERA_DE_RANGO,     // Desbloqueado pero a > 75m
    LISTO_PARA_JUGAR,   // En rango (< 75m) o simulación dev activa
    YA_COMPLETADO,      // Reto superado
    SIN_RETO            // Edificio informativo del campus
}

enum class TipoAviso { INFORMACION, DESCUBRIMIENTO, LOGRO, RETO_CERCA }

/**
 * Mensaje breve que el mapa muestra unos segundos (lugar descubierto, logro, falta de GPS, reto
 * cerca). Si trae [punto], al tocarlo se abre la ficha de ese lugar.
 */
data class AvisoMapa(
    val texto: String,
    val tipo: TipoAviso = TipoAviso.INFORMACION,
    val punto: PointOfInterest? = null
)

/** Ruta a pie hacia un lugar del campus. */
data class Ruta(
    val destino: PointOfInterest,
    val puntos: List<GeoPoint>,
    val distanciaTotalMetros: Double,
    val duracionSegundos: Double,
    val distanciaRestanteMetros: Double,
    // true si no hubo conexión con el servicio de rutas y se muestra una línea recta
    val aproximada: Boolean
) {
    val minutosRestantes: Int
        get() {
            val velocidad = if (duracionSegundos > 0) distanciaTotalMetros / duracionSegundos else VELOCIDAD_PEATON_MS
            return maxOf(1, (distanciaRestanteMetros / velocidad / 60).toInt())
        }
}

data class MapUiState(
    val puntosDeInteres: List<PointOfInterest> = emptyList(),
    val puntoSeleccionado: PointOfInterest? = null,
    val itemsUsuario: Set<String> = emptySet(),
    val retosCompletados: Set<String> = emptySet(),
    val ubicacionUsuario: Pair<Double, Double>? = null,
    val modoSimulacionGps: Boolean = false,
    val searchQuery: String = "",
    val filtroCategoria: CategoriaLugar? = null,
    val resultadosBusqueda: List<PointOfInterest> = emptyList(),
    // La lista de resultados se cierra al tocar el mapa; el filtro sigue marcando sus lugares
    val listaAbierta: Boolean = true,
    val ruta: Ruta? = null,
    val calculandoRuta: Boolean = false,
    val llegadaA: PointOfInterest? = null,
    val aviso: AvisoMapa? = null,
    // La ruta circular (null mientras se carga o si el archivo no se pudo leer)
    val rutaCircular: DatosRutaCircular? = null,
    val mostrarRutaCircular: Boolean = false
) {
    /** Capítulo de la historia que el jugador debe jugar ahora (null si ya terminó). */
    val capituloObjetivo: Capitulo?
        get() = Historia.capituloActual(retosCompletados)

    val puntoObjetivo: PointOfInterest?
        get() = capituloObjetivo?.let { cap -> puntosDeInteres.find { it.id == cap.puntoId } }

    fun calcularDistanciaMetros(punto: PointOfInterest): Double? {
        if (modoSimulacionGps) return 0.0
        val ubi = ubicacionUsuario ?: return null
        return distanciaMetros(ubi.first, ubi.second, punto.latitud, punto.longitud)
    }

    fun obtenerEstadoReto(punto: PointOfInterest): EstadoEdificioReto {
        if (!punto.tieneRetoDisponible) return EstadoEdificioReto.SIN_RETO

        if (Historia.retoIdParaPunto(punto.id) in retosCompletados) {
            return EstadoEdificioReto.YA_COMPLETADO
        }

        // Validar si requiere ítem de historia que no se posee
        val reqItem = punto.itemRequeridoId
        if (reqItem != null && !itemsUsuario.contains(reqItem)) {
            return EstadoEdificioReto.BLOQUEADO_HISTORIA
        }

        val dist = calcularDistanciaMetros(punto)
        return if (dist == null || dist > RADIO_RETO_METROS) {
            EstadoEdificioReto.FUERA_DE_RANGO
        } else {
            EstadoEdificioReto.LISTO_PARA_JUGAR
        }
    }

    /**
     * Lugares con un reto pendiente (ni bloqueado ni superado) que el GPS pone al alcance del
     * jugador: a menos de 75 m, o a menos de [RADIO_SALIDA_METROS] si ya estaban en [yaAlAlcance].
     * No usa el modo de pruebas, que pone todos los lugares a 0 m.
     */
    fun retosAlAlcance(yaAlAlcance: Set<String>): Set<String> {
        val (lat, lon) = ubicacionUsuario ?: return emptySet()
        return puntosDeInteres.filter { punto ->
            val estado = obtenerEstadoReto(punto)
            if (estado != EstadoEdificioReto.LISTO_PARA_JUGAR && estado != EstadoEdificioReto.FUERA_DE_RANGO) {
                return@filter false
            }
            val radio = if (punto.id in yaAlAlcance) RADIO_SALIDA_METROS else RADIO_RETO_METROS
            distanciaMetros(lat, lon, punto.latitud, punto.longitud) <= radio
        }.mapTo(mutableSetOf()) { it.id }
    }

    fun obtenerItemRequeridoInfo(punto: PointOfInterest): ItemInventario? {
        val reqId = punto.itemRequeridoId ?: return null
        return CatalogoItems.obtenerPorId(reqId)
    }
}

@HiltViewModel
class MapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _mapState = MutableStateFlow(
        MapUiState(puntosDeInteres = puntosIniciales())
    )
    val mapState: StateFlow<MapUiState> = _mapState.asStateFlow()

    private val roadManager by lazy {
        OSRMRoadManager(context, context.packageName).apply { setMean(OSRMRoadManager.MEAN_BY_FOOT) }
    }
    private var trabajoRuta: Job? = null
    private var ultimoCalculoRuta = 0L
    // Retos que ya se avisaron porque el jugador está junto a ellos
    private var retosCerca: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            val ruta = withContext(Dispatchers.IO) {
                try {
                    val texto = context.assets.open(RutaCircular.ARCHIVO).bufferedReader(Charsets.UTF_8).use { it.readText() }
                    // Trazado suavizado y con las pasadas repetidas unidas (el bus va sobre él)
                    TrazadoRuta.limpiar(RutaCircular.desdeJson(texto))
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
            _mapState.update { it.copy(rutaCircular = ruta) }
        }
        viewModelScope.launch {
            userRepository.userProfileFlow.collect { perfil ->
                _mapState.update {
                    it.copy(
                        itemsUsuario = perfil.itemsDesbloqueados.toSet(),
                        retosCompletados = perfil.retosCompletados.toSet()
                    )
                }
            }
        }
    }

    fun actualizarUbicacionUsuario(lat: Double, lon: Double) {
        if (_mapState.value.modoSimulacionGps) return
        _mapState.update { it.copy(ubicacionUsuario = lat to lon) }
        seguirRuta(lat, lon)
        avisarRetoCerca()
    }

    /** Avisa (con vibración, desde la pantalla) cuando el jugador queda junto a un reto pendiente. */
    private fun avisarRetoCerca() {
        val estado = _mapState.value
        val alAlcance = estado.retosAlAlcance(retosCerca)
        val nuevos = alAlcance - retosCerca
        retosCerca = alAlcance
        if (nuevos.isEmpty()) return

        // Si hay varios a la vez, primero el capítulo de la historia y luego el más cercano
        val punto = estado.puntosDeInteres
            .filter { it.id in nuevos }
            .minWithOrNull(
                compareBy<PointOfInterest> { it.capituloHistoria == null }
                    .thenBy { estado.calcularDistanciaMetros(it) ?: Double.MAX_VALUE }
            ) ?: return
        val texto = punto.capituloHistoria?.let { "🎯 Estás en ${punto.nombre}: ¡el capítulo $it te espera!" }
            ?: "❓ Estás en ${punto.nombre}: tiene un reto para ti"
        _mapState.update { it.copy(aviso = AvisoMapa(texto, TipoAviso.RETO_CERCA, punto)) }
    }

    fun toggleModoSimulacion() {
        _mapState.update { it.copy(modoSimulacionGps = !it.modoSimulacionGps) }
    }

    fun simularUbicacionEnPunto(punto: PointOfInterest) {
        _mapState.update {
            it.copy(
                ubicacionUsuario = Pair(punto.latitud, punto.longitud),
                modoSimulacionGps = true
            )
        }
    }

    fun actualizarBusqueda(query: String) {
        _mapState.update {
            // Al escribir se quita el botón elegido (un filtro o la ruta circular)
            it.copy(
                searchQuery = query,
                filtroCategoria = null,
                mostrarRutaCircular = it.mostrarRutaCircular && query.isBlank()
            ).conResultados()
        }
    }

    // Los botones de la fila (la ruta circular y los filtros) se eligen de a uno: tocar uno
    // apaga el que estuviera elegido, y tocar el elegido lo apaga

    fun alternarFiltro(categoria: CategoriaLugar) {
        _mapState.update {
            // Si el filtro ya estaba elegido pero su lista se había cerrado, se vuelve a abrir
            if (it.filtroCategoria == categoria && !it.listaAbierta) return@update it.copy(listaAbierta = true)
            val nuevo = if (it.filtroCategoria == categoria) null else categoria
            it.copy(filtroCategoria = nuevo, searchQuery = "", mostrarRutaCircular = false).conResultados()
        }
    }

    /** Cierra la lista de resultados (al tocar el mapa), sin quitar el filtro ni lo escrito. */
    fun cerrarLista() {
        if (_mapState.value.listaAbierta) _mapState.update { it.copy(listaAbierta = false) }
    }

    // ---------- Ruta circular ----------

    fun alternarRutaCircular() {
        if (_mapState.value.rutaCircular == null) {
            _mapState.update { it.copy(aviso = AvisoMapa("No se pudo cargar la ruta circular")) }
            return
        }
        _mapState.update {
            if (it.mostrarRutaCircular) {
                it.copy(mostrarRutaCircular = false)
            } else {
                it.copy(mostrarRutaCircular = true, filtroCategoria = null, searchQuery = "", resultadosBusqueda = emptyList())
            }
        }
    }

    /** Al tocar una parada: cuándo llega el próximo bus. */
    fun tocarParadaRuta(lugar: LugarParada) {
        val ruta = _mapState.value.rutaCircular ?: return
        val ahora = ZonedDateTime.now(ZONA_CAMPUS)
        val dia = ahora.dayOfWeek
        val hora = ahora.toLocalTime()
        val bus = RutaCircular.estado(ruta, dia, hora)
        val texto = when {
            bus is EstadoBus.EnRuta && bus.parada?.nombre == lugar.nombre -> "🚌 ${lugar.nombre}: el bus está aquí ahora"
            else -> RutaCircular.proximaLlegada(ruta, lugar.nombre, dia, hora)
                ?.let { "🚏 ${lugar.nombre}: próximo bus a las ${RutaCircular.horaLegible(it)}" }
                ?: "🚏 ${lugar.nombre}: hoy ya no pasa el bus"
        }
        _mapState.update { it.copy(aviso = AvisoMapa(texto)) }
    }

    fun limpiarBusqueda() {
        _mapState.update { it.copy(searchQuery = "", filtroCategoria = null, resultadosBusqueda = emptyList()) }
    }

    private fun MapUiState.conResultados(): MapUiState {
        val q = normalizar(searchQuery)
        val resultados = when {
            filtroCategoria != null -> puntosDeInteres.filter { it.categoria == filtroCategoria }
            q.isBlank() -> emptyList()
            else -> puntosDeInteres.filter { punto ->
                normalizar(punto.nombre).contains(q) ||
                    normalizar(punto.edificio).contains(q) ||
                    punto.alias.any { normalizar(it).contains(q) }
            }
        }
        return copy(
            resultadosBusqueda = resultados.sortedBy { p -> calcularDistanciaMetros(p) ?: Double.MAX_VALUE },
            listaAbierta = true
        )
    }

    fun seleccionarPunto(punto: PointOfInterest) {
        val perfilAntes = userRepository.userProfileFlow.value
        val esNuevo = userRepository.registrarLugarDescubierto(punto.id)
        val perfil = userRepository.userProfileFlow.value
        val logro = Logros.nuevos(perfilAntes, perfil).firstOrNull()
        val aviso = when {
            logro != null -> AvisoMapa("${logro.emoji} Logro desbloqueado: ${logro.titulo}", TipoAviso.LOGRO)
            esNuevo -> AvisoMapa(
                "📍 ¡Lugar descubierto! +${UserRepository.XP_POR_LUGAR} XP · llevas ${perfil.lugaresDescubiertos.size}",
                TipoAviso.DESCUBRIMIENTO
            )
            else -> null
        }
        _mapState.update { it.copy(puntoSeleccionado = punto, aviso = aviso ?: it.aviso, listaAbierta = false) }
    }

    fun cerrarDetalle() {
        _mapState.update { it.copy(puntoSeleccionado = null) }
    }

    fun descartarAviso() {
        _mapState.update { it.copy(aviso = null) }
    }

    fun cerrarLlegada() {
        _mapState.update { it.copy(llegadaA = null) }
    }

    // ---------- Rutas a pie ----------

    fun trazarRuta(destino: PointOfInterest) {
        val origen = _mapState.value.ubicacionUsuario
        if (origen == null) {
            _mapState.update { it.copy(aviso = AvisoMapa("Aún no tenemos tu ubicación. Activa el GPS y espera unos segundos.")) }
            return
        }
        _mapState.update { it.copy(puntoSeleccionado = null, llegadaA = null, calculandoRuta = true) }
        calcularRuta(origen, destino)
    }

    fun cancelarRuta() {
        trabajoRuta?.cancel()
        _mapState.update { it.copy(ruta = null, calculandoRuta = false) }
    }

    private fun calcularRuta(origen: Pair<Double, Double>, destino: PointOfInterest) {
        trabajoRuta?.cancel()
        ultimoCalculoRuta = System.currentTimeMillis()
        trabajoRuta = viewModelScope.launch {
            val desde = GeoPoint(origen.first, origen.second)
            val hasta = GeoPoint(destino.latitud, destino.longitud)
            val road = withContext(Dispatchers.IO) {
                try {
                    roadManager.getRoad(arrayListOf(desde, hasta))
                } catch (e: Exception) {
                    null
                }
            }
            val ruta = if (road != null && road.mStatus == Road.STATUS_OK && road.mRouteHigh.size >= 2) {
                Ruta(
                    destino = destino,
                    puntos = road.mRouteHigh,
                    distanciaTotalMetros = road.mLength * 1000,
                    duracionSegundos = road.mDuration,
                    distanciaRestanteMetros = road.mLength * 1000,
                    aproximada = false
                )
            } else {
                val metros = distanciaMetros(desde.latitude, desde.longitude, hasta.latitude, hasta.longitude)
                Ruta(destino, listOf(desde, hasta), metros, metros / VELOCIDAD_PEATON_MS, metros, aproximada = true)
            }
            _mapState.update { it.copy(ruta = ruta, calculandoRuta = false) }
        }
    }

    /** Actualiza la distancia restante, detecta la llegada y recalcula si el jugador se desvía. */
    private fun seguirRuta(lat: Double, lon: Double) {
        val ruta = _mapState.value.ruta ?: return
        val destino = ruta.destino

        if (distanciaMetros(lat, lon, destino.latitud, destino.longitud) <= RADIO_LLEGADA_METROS) {
            _mapState.update { it.copy(ruta = null, llegadaA = destino, puntoSeleccionado = null) }
            return
        }

        // Punto de la ruta más cercano al jugador
        val (indice, desvio) = ruta.puntos.withIndex()
            .map { (i, p) -> i to distanciaMetros(lat, lon, p.latitude, p.longitude) }
            .minBy { it.second }

        if (!ruta.aproximada && desvio > DESVIO_PARA_RECALCULAR_METROS &&
            System.currentTimeMillis() - ultimoCalculoRuta > MS_ENTRE_RECALCULOS
        ) {
            calcularRuta(lat to lon, destino)
            return
        }

        var restante = desvio
        for (i in indice until ruta.puntos.lastIndex) {
            val a = ruta.puntos[i]
            val b = ruta.puntos[i + 1]
            restante += distanciaMetros(a.latitude, a.longitude, b.latitude, b.longitude)
        }
        if (ruta.aproximada) restante = distanciaMetros(lat, lon, destino.latitud, destino.longitud)
        _mapState.update { it.copy(ruta = ruta.copy(distanciaRestanteMetros = restante)) }
    }

    // ---------- Datos ----------

    private fun puntosIniciales(): List<PointOfInterest> {
        val puntos = mutableListOf<PointOfInterest>()
        try {
            val jsonString = context.assets.open("edificios_unal.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val jsonArray = JSONObject(jsonString).getJSONArray("puntos")

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)

                val aliasArray = item.getJSONArray("alias")
                val aliasList = List(aliasArray.length()) { j -> aliasArray.getString(j) }

                puntos.add(
                    PointOfInterest(
                        id = item.getString("id"),
                        nombre = item.getString("nombre"),
                        edificio = item.getString("edificio"),
                        descripcion = item.optString("descripcion"),
                        latitud = item.getDouble("latitud"),
                        longitud = item.getDouble("longitud"),
                        categoria = CategoriaLugar.desde(item.optString("categoria")),
                        tieneRetoDisponible = item.optBoolean("tieneRetoDisponible", false),
                        alias = aliasList
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            puntos.add(
                PointOfInterest(
                    id = "poi_plaza_che",
                    nombre = "Plaza Central Santander (Plaza Che)",
                    edificio = "Plaza Central",
                    descripcion = "El corazón neurálgico y punto de encuentro más icónico de la UNAL.",
                    latitud = 4.63545,
                    longitud = -74.08274,
                    categoria = CategoriaLugar.PLAZA
                )
            )
        }

        // Marcar los puntos que son capítulos de la historia (y el ítem que exige cada uno)
        // o que tienen un reto de lugar
        return puntos.map { punto ->
            val capitulo = Historia.capituloPorPunto(punto.id)
                ?: return@map if (RetosLugares.tieneReto(punto.id)) punto.copy(tieneRetoDisponible = true) else punto
            punto.copy(
                tieneRetoDisponible = true,
                capituloHistoria = capitulo.numero,
                itemRequeridoId = capitulo.itemRequeridoId
            )
        }
    }
}

fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
        Math.sin(dLon / 2) * Math.sin(dLon / 2)
    return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

/**
 * Rumbo inicial desde el punto 1 hacia el punto 2, en grados desde el norte geográfico (0 = norte,
 * 90 = este), entre 0 y 360.
 */
fun rumboGrados(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val f1 = Math.toRadians(lat1)
    val f2 = Math.toRadians(lat2)
    val dLon = Math.toRadians(lon2 - lon1)
    val y = Math.sin(dLon) * Math.cos(f2)
    val x = Math.cos(f1) * Math.sin(f2) - Math.sin(f1) * Math.cos(f2) * Math.cos(dLon)
    return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360
}

private val LOCALE_ES: Locale = Locale.forLanguageTag("es-CO")

fun formatearDistancia(metros: Double): String =
    if (metros >= 1000) String.format(LOCALE_ES, "%.1f km", metros / 1000) else "${metros.toInt()} m"

private fun normalizar(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").trim()
