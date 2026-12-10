package com.unal.nachoquest.ui.screens.map

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unal.nachoquest.domain.model.Bicirrun
import com.unal.nachoquest.domain.model.Capitulo
import com.unal.nachoquest.domain.model.CategoriaLugar
import com.unal.nachoquest.domain.model.EstadoBus
import com.unal.nachoquest.domain.model.Expresion
import com.unal.nachoquest.domain.model.Historia
import com.unal.nachoquest.domain.model.ItemInventario
import com.unal.nachoquest.domain.model.Paso
import com.unal.nachoquest.domain.model.PointOfInterest
import com.unal.nachoquest.domain.model.Porteria
import com.unal.nachoquest.domain.model.Porterias
import com.unal.nachoquest.domain.model.SeccionInfo
import com.unal.nachoquest.domain.model.RetosLugares
import com.unal.nachoquest.domain.model.RutaCircular
import com.unal.nachoquest.ui.components.BotonJuego
import com.unal.nachoquest.ui.components.Efecto
import com.unal.nachoquest.ui.components.Etiqueta
import com.unal.nachoquest.ui.components.FlechaBrujula
import com.unal.nachoquest.ui.components.Nacho
import com.unal.nachoquest.ui.components.PatronVibracion
import com.unal.nachoquest.ui.components.Sonidos
import com.unal.nachoquest.ui.components.Vibracion
import com.unal.nachoquest.ui.components.giroHaciaRumbo
import com.unal.nachoquest.ui.components.oscurecer
import com.unal.nachoquest.ui.components.pulso
import com.unal.nachoquest.ui.components.rememberOrientacionTelefono
import com.unal.nachoquest.ui.components.tarjetaJuego
import com.unal.nachoquest.ui.theme.CantoCrema
import com.unal.nachoquest.ui.theme.NachoGreen
import com.unal.nachoquest.ui.theme.NachoGreenDark
import com.unal.nachoquest.ui.theme.NachoYellow
import com.unal.nachoquest.ui.theme.Tinta
import kotlinx.coroutines.delay
import org.osmdroid.bonuspack.clustering.RadiusMarkerClusterer
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.TileSystem
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.IMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

private val Azul = Color(0xFF1565C0)

/** Capa de ubicación que avisa de cada nueva posición (la de osmdroid solo avisa la primera). */
private class CapaUbicacion(
    proveedor: GpsMyLocationProvider,
    mapa: MapView,
    private val alMoverse: (Double, Double) -> Unit
) : MyLocationNewOverlay(proveedor, mapa) {
    override fun onLocationChanged(location: Location?, source: IMyLocationProvider?) {
        super.onLocationChanged(location, source)
        location?.let { loc -> mMapView?.post { alMoverse(loc.latitude, loc.longitude) } }
    }
}

/**
 * La bruma del Olvido sobre el mapa: cubre los edificios cuyos capítulos siguen sin completarse
 * y se despeja a medida que el jugador recupera los fragmentos. Cada nube deriva alrededor de su
 * edificio y cambia de tamaño ([MovimientoBruma]), para no tapar siempre los mismos edificios.
 */
private class CapaBruma : Overlay() {
    var centros: List<GeoPoint> = emptyList()
    // Instante que se dibuja; lo avanza la animación de MapScreen
    var tiempoMs: Long = 0L
    private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val punto = Point()
    private val posicion = GeoPoint(0.0, 0.0)
    private val matriz = Matrix()
    // Un solo degradado de radio 1 en el origen: se mueve y escala con la matriz en cada nube,
    // en vez de crear uno nuevo en cada cuadro de la animación
    private val degradado = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0xC86E7076.toInt(), 0x946E7076.toInt(), 0x006E7076),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP
    ).also { pincel.shader = it }

    override fun draw(canvas: Canvas, projection: Projection) {
        centros.forEachIndexed { i, centro ->
            val nube = MovimientoBruma.estado(i, tiempoMs)
            val (dLat, dLon) = MovimientoBruma.desplazarGrados(centro.latitude, nube.norteMetros, nube.esteMetros)
            posicion.setCoords(centro.latitude + dLat, centro.longitude + dLon)
            projection.toPixels(posicion, punto)
            val radio = projection.metersToPixels(nube.radioMetros.toFloat(), posicion.latitude, projection.zoomLevel)
            if (radio <= 0f) return@forEachIndexed
            matriz.setScale(radio, radio)
            matriz.postTranslate(punto.x.toFloat(), punto.y.toFloat())
            degradado.setLocalMatrix(matriz)
            canvas.drawCircle(punto.x.toFloat(), punto.y.toFloat(), radio, pincel)
        }
    }
}

/** Lo que define cómo se ven los marcadores: solo se redibujan si esto cambia. */
private data class FirmaMarcadores(
    val seleccionado: String?,
    val objetivo: String?,
    val retos: Set<String>,
    val items: Set<String>,
    val filtro: CategoriaLugar?
)

private class CacheMapa {
    var firma: FirmaMarcadores? = null
    var puntosRuta: List<GeoPoint>? = null
    var lineaRuta: Polyline? = null
    var clusterer: RadiusMarkerClusterer? = null
    val bruma = CapaBruma()
    // Ruta circular: la línea y las paradas se dibujan una vez; el bus se mueve cada segundo
    var rutaCircularDibujada = false
    val capasRutaCircular = mutableListOf<Overlay>()
    // Las paradas se ven siempre (como el bus); solo la línea depende del botón
    val paradasRutaCircular = mutableListOf<Marker>()
    var marcadorBus: Marker? = null
    // Alto en píxeles de los paneles de arriba (buscador, filtros, avisos); no es estado de
    // Compose para no recomponer la pantalla mientras se animan
    var altoPanelesPx = 0
    val sueltos = mutableListOf<Marker>()
    val pines = mutableMapOf<String, Drawable>()
}

private val PERMISOS_UBICACION = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

private fun tienePermisoUbicacion(context: Context): Boolean = PERMISOS_UBICACION.any {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

/**
 * @param puedePedirUbicacion false mientras haya una escena de historia encima, para que el
 * diálogo del permiso no interrumpa el prólogo.
 */
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel(),
    onIniciarReto: (String) -> Unit = {},
    puedePedirUbicacion: Boolean = true
) {
    val state by viewModel.mapState.collectAsState()
    val context = LocalContext.current

    var mapViewReference by remember { mutableStateOf<MapView?>(null) }
    var locationOverlay by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    val cache = remember { CacheMapa() }
    val sinConexion = rememberSinConexion()

    var permisoUbicacion by remember { mutableStateOf(tienePermisoUbicacion(context)) }
    // Se pide una sola vez por sesión; después, el botón de GPS permite volver a pedirlo
    var permisoSolicitado by rememberSaveable { mutableStateOf(false) }

    // En Android 12+ el permiso preciso debe pedirse junto con el aproximado
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        permisoUbicacion = resultado.values.any { it }
        when {
            resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true -> locationOverlay?.enableMyLocation()
            permisoUbicacion -> {
                locationOverlay?.enableMyLocation()
                Toast.makeText(
                    context,
                    "Con la ubicación aproximada no sabremos si llegaste: activa la ubicación precisa",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> Toast.makeText(context, "Sin GPS no podemos guiarte por el campus", Toast.LENGTH_SHORT).show()
        }
    }
    val pedirPermisoUbicacion = {
        permisoSolicitado = true
        permissionLauncher.launch(PERMISOS_UBICACION)
    }

    LaunchedEffect(puedePedirUbicacion) {
        if (puedePedirUbicacion && !permisoUbicacion && !permisoSolicitado) {
            pedirPermisoUbicacion()
        }
    }

    // El GPS solo funciona con la app en primer plano: MapView.onPause apaga la capa de ubicación
    // y onResume la vuelve a encender. Al salir de la pestaña, osmdroid destruye el mapa y la
    // apaga por su cuenta (MapView.onDetach).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapViewReference) {
        val mapa = mapViewReference
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> {
                    // El jugador pudo dar el permiso desde los ajustes del sistema
                    permisoUbicacion = tienePermisoUbicacion(context)
                    if (permisoUbicacion) mapa?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> mapa?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observador) }
    }

    // Avisos puntuales (lugar descubierto, logro, sin GPS): se muestran unos segundos y se van
    var avisoVisible by remember { mutableStateOf<AvisoMapa?>(null) }
    // Se conserva el último para que su texto no desaparezca mientras el aviso se desvanece
    var ultimoAviso by remember { mutableStateOf<AvisoMapa?>(null) }
    LaunchedEffect(state.aviso) {
        val aviso = state.aviso ?: return@LaunchedEffect
        avisoVisible = aviso
        ultimoAviso = aviso
        viewModel.descartarAviso()
        when (aviso.tipo) {
            TipoAviso.LOGRO -> Sonidos.reproducir(Efecto.LOGRO)
            TipoAviso.DESCUBRIMIENTO -> Sonidos.reproducir(Efecto.ACIERTO)
            TipoAviso.RETO_CERCA -> {
                Sonidos.reproducir(Efecto.LOGRO)
                Vibracion.vibrar(PatronVibracion.RETO_CERCA)
            }
            TipoAviso.INFORMACION -> Unit
        }
    }
    LaunchedEffect(avisoVisible) {
        val aviso = avisoVisible ?: return@LaunchedEffect
        // El de reto cerca se puede tocar, así que dura más
        delay(if (aviso.tipo == TipoAviso.RETO_CERCA) 7000 else 3500)
        avisoVisible = null
    }

    // Al llegar al destino de una ruta
    LaunchedEffect(state.llegadaA) {
        if (state.llegadaA != null) Vibracion.vibrar(PatronVibracion.LLEGADA)
    }

    // Posición real del GPS para la brújula (en el modo de pruebas no tiene sentido)
    val ubicacionReal = state.ubicacionUsuario.takeUnless { state.modoSimulacionGps }

    // La bruma se mueve: se redibuja el mapa unas 20 veces por segundo mientras haya nubes. Usa el
    // reloj de cuadros de Compose, que se detiene con la app en segundo plano
    LaunchedEffect(mapViewReference) {
        val mapa = mapViewReference ?: return@LaunchedEffect
        var ultimo = 0L
        while (true) {
            withFrameMillis { ahora ->
                if (cache.bruma.centros.isNotEmpty() && ahora - ultimo >= 50) {
                    ultimo = ahora
                    cache.bruma.tiempoMs = System.currentTimeMillis()
                    mapa.invalidate()
                }
            }
        }
    }

    // Ruta circular: el bus siempre está en el mapa y se mueve cada segundo según el horario. Se
    // mueve el marcador directamente (sin recomponer la pantalla); el reloj de cuadros de Compose
    // detiene el ciclo con la app en segundo plano
    var estadoBus by remember { mutableStateOf<EstadoBus?>(null) }
    LaunchedEffect(state.rutaCircular, mapViewReference) {
        val ruta = state.rutaCircular ?: return@LaunchedEffect
        val mapa = mapViewReference ?: return@LaunchedEffect
        while (true) {
            withFrameMillis { }
            val ahora = java.time.ZonedDateTime.now(ZONA_CAMPUS)
            val estado = RutaCircular.estado(ruta, ahora.dayOfWeek, ahora.toLocalTime())
            estadoBus = estado
            moverBus(mapa, estado, cache)
            delay(1000)
        }
    }
    val hayEstadoBus by remember { derivedStateOf { estadoBus != null } }
    val listaVisible = state.resultadosBusqueda.isNotEmpty() && state.listaAbierta
    // Al mostrar la ruta circular, encuadrarla completa en el espacio que dejan libre los paneles
    // de arriba. Se espera a que aparezca la franja del bus para medirlos ya con ella
    LaunchedEffect(state.mostrarRutaCircular) {
        val ruta = state.rutaCircular?.takeIf { state.mostrarRutaCircular } ?: return@LaunchedEffect
        delay(350)
        val mapa = mapViewReference ?: return@LaunchedEffect
        encuadrarDebajoDePaneles(mapa, ruta.puntos.map { GeoPoint(it.lat, it.lon) }, cache.altoPanelesPx)
    }

    // Al trazar una ruta nueva, encuadrarla completa
    LaunchedEffect(state.ruta?.puntos) {
        val puntos = state.ruta?.puntos ?: return@LaunchedEffect
        if (puntos.size >= 2) {
            mapViewReference?.post {
                mapViewReference?.zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos).increaseByScale(1.6f), true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Zoom con la rueda del ratón (emulador)
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    if (event.type == PointerEventType.Scroll) {
                        val scrollDelta = event.changes.first().scrollDelta.y
                        if (scrollDelta > 0) mapViewReference?.controller?.zoomOut()
                        else if (scrollDelta < 0) mapViewReference?.controller?.zoomIn()
                    }
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                configurarCacheMapa(ctx)
                MapView(ctx).apply {
                    mapViewReference = this
                    setTileSource(TileSourceFactory.MAPNIK)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    setMultiTouchControls(true)
                    controller.setZoom(LimitesMapa.ZOOM_INICIAL)
                    controller.setCenter(GeoPoint(LimitesMapa.CENTRO_LAT, LimitesMapa.CENTRO_LON))
                    setScrollableAreaLimitDouble(
                        BoundingBox(LimitesMapa.NORTE, LimitesMapa.ESTE, LimitesMapa.SUR, LimitesMapa.OESTE)
                    )
                    minZoomLevel = LimitesMapa.ZOOM_MINIMO_POR_DEFECTO
                    maxZoomLevel = LimitesMapa.ZOOM_MAXIMO
                    // Cuando ya se sabe el ancho de la pantalla, el zoom mínimo se ajusta para que el
                    // campus quepa de lado a lado sin que sobre ciudad alrededor
                    addOnFirstLayoutListener { vista, _, _, _, _ ->
                        val mapa = vista as MapView
                        mapa.minZoomLevel = LimitesMapa.zoomMinimo(mapa.width, TileSystem.getTileSize())
                        if (mapa.zoomLevelDouble < mapa.minZoomLevel) mapa.controller.setZoom(mapa.minZoomLevel)
                    }

                    // La red da una primera posición rápida mientras el GPS consigue señal
                    val proveedor = GpsMyLocationProvider(ctx).apply { addLocationSource(LocationManager.NETWORK_PROVIDER) }
                    val capa = CapaUbicacion(proveedor, this) { lat, lon ->
                        viewModel.actualizarUbicacionUsuario(lat, lon)
                    }
                    if (tienePermisoUbicacion(ctx)) {
                        capa.enableMyLocation()
                    }
                    // La bruma va debajo de los marcadores y del punto de ubicación
                    overlays.add(cache.bruma)
                    overlays.add(capa)
                    locationOverlay = capa
                    // Tocar el mapa (fuera de los marcadores) cierra la lista de resultados
                    overlays.add(0, org.osmdroid.views.overlay.MapEventsOverlay(object : org.osmdroid.events.MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            viewModel.cerrarLista()
                            return false
                        }

                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                    }))
                    // El bus de la ruta circular; aparece cuando se carga la ruta
                    cache.marcadorBus = crearMarcadorBus(this, ctx, viewModel).also { overlays.add(it) }
                }
            },
            update = { mapView ->
                actualizarRuta(mapView, state.ruta, cache)
                actualizarMarcadores(mapView, state, cache, context, viewModel)
                actualizarRutaCircular(mapView, state, cache, context, viewModel)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Parte superior: buscador, filtros y misión / navegación
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onGloballyPositioned { capa ->
                    // Lo que tapan los paneles: el mapa puede bajar esa altura más allá de su
                    // límite norte, para que lo que queda debajo de ellos se pueda ver
                    val alto = capa.size.height
                    if (alto != cache.altoPanelesPx) {
                        cache.altoPanelesPx = alto
                        mapViewReference?.setScrollableAreaLimitLatitude(LimitesMapa.NORTE, LimitesMapa.SUR, alto)
                    }
                }
        ) {
            BarraBusqueda(
                texto = state.searchQuery,
                modoSimulacion = state.modoSimulacionGps,
                onTexto = viewModel::actualizarBusqueda,
                onLimpiar = viewModel::limpiarBusqueda,
                onToggleSimulacion = viewModel::toggleModoSimulacion
            )

            AnimatedVisibility(visible = sinConexion) {
                Text(
                    text = "📴 Sin conexión · se muestra el mapa guardado",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(start = 16.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF455A64))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val activo = state.mostrarRutaCircular
                    Text(
                        text = "🚌 Ruta circular",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activo) Color.White else Color(0xFF333333),
                        modifier = Modifier
                            .shadow(2.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (activo) ColorRutaCircular else Color.White)
                            .clickable { viewModel.alternarRutaCircular() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                items(CategoriaLugar.filtros) { categoria ->
                    val activo = state.filtroCategoria == categoria
                    Text(
                        text = "${categoria.emoji} ${categoria.etiqueta}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activo) Color.White else Color(0xFF333333),
                        modifier = Modifier
                            .shadow(2.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (activo) Color(categoria.colorArgb) else Color.White)
                            .clickable { viewModel.alternarFiltro(categoria) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Dónde va el bus de la ruta circular; al tocarlo, el mapa se centra en él
            AnimatedVisibility(visible = state.mostrarRutaCircular && hayEstadoBus && !listaVisible) {
                // Se lee aquí para que cada segundo solo se recomponga la franja
                val bus = estadoBus
                Text(
                    text = "🚌 " + (bus?.mensaje ?: ""),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(ColorRutaCircular)
                        .clickable {
                            bus?.posicion?.let { mapViewReference?.controller?.animateTo(GeoPoint(it.lat, it.lon), ZOOM_ENFOQUE, 900L) }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Resultados de búsqueda o filtro
            AnimatedVisibility(visible = listaVisible) {
                ListaResultados(
                    resultados = state.resultadosBusqueda,
                    estado = state,
                    onElegir = { punto ->
                        // Desde una categoría, el filtro sigue marcando sus lugares; desde el
                        // buscador, se limpia lo escrito
                        if (state.filtroCategoria != null) viewModel.cerrarLista() else viewModel.limpiarBusqueda()
                        viewModel.seleccionarPunto(punto)
                        mapViewReference?.let { enfocar(it, punto) }
                    }
                )
            }

            val sinPanelesAbiertos = !listaVisible && state.puntoSeleccionado == null && state.llegadaA == null
            AnimatedVisibility(visible = sinPanelesAbiertos && (state.ruta != null || state.calculandoRuta)) {
                BannerNavegacion(state.ruta, state.calculandoRuta, ubicacionReal, onCancelar = viewModel::cancelarRuta)
            }
            AnimatedVisibility(
                visible = avisoVisible != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                ultimoAviso?.let { aviso ->
                    TarjetaAviso(
                        aviso = aviso,
                        onClick = aviso.punto?.let { punto ->
                            {
                                avisoVisible = null
                                viewModel.seleccionarPunto(punto)
                                mapViewReference?.let { enfocar(it, punto) }
                            }
                        }
                    )
                }
            }
            AnimatedVisibility(visible = sinPanelesAbiertos && state.ruta == null && !state.calculandoRuta) {
                BannerObjetivo(
                    capitulo = state.capituloObjetivo,
                    destino = state.puntoObjetivo,
                    ubicacion = ubicacionReal,
                    onIr = {
                        state.puntoObjetivo?.let { punto ->
                            viewModel.seleccionarPunto(punto)
                            mapViewReference?.let { enfocar(it, punto) }
                        }
                    }
                )
            }
        }

        // Botón para centrar en el GPS
        FloatingActionButton(
            onClick = {
                val myLoc = locationOverlay?.myLocation
                if (!permisoUbicacion) {
                    pedirPermisoUbicacion()
                } else if (myLoc != null) {
                    viewModel.actualizarUbicacionUsuario(myLoc.latitude, myLoc.longitude)
                    mapViewReference?.controller?.animateTo(myLoc, 18.0, 1000L)
                } else {
                    Toast.makeText(context, "Esperando señal de GPS...", Toast.LENGTH_SHORT).show()
                }
            },
            containerColor = Color.White,
            contentColor = NachoGreen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "Centrar en mi ubicación")
        }

        // Ficha del lugar seleccionado
        AnimatedVisibility(
            visible = state.puntoSeleccionado != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            state.puntoSeleccionado?.let { punto ->
                FichaLugar(
                    punto = punto,
                    estadoReto = state.obtenerEstadoReto(punto),
                    distanciaMetros = state.calcularDistanciaMetros(punto),
                    itemRequerido = state.obtenerItemRequeridoInfo(punto),
                    modoSimulacion = state.modoSimulacionGps,
                    onComoLlegar = { viewModel.trazarRuta(punto) },
                    onSimularAqui = { viewModel.simularUbicacionEnPunto(punto) },
                    onDismiss = viewModel::cerrarDetalle,
                    onIniciarReto = onIniciarReto
                )
            }
        }

        // Llegada al destino
        AnimatedVisibility(
            visible = state.llegadaA != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            state.llegadaA?.let { punto ->
                TarjetaLlegada(
                    punto = punto,
                    hayReto = state.obtenerEstadoReto(punto) == EstadoEdificioReto.LISTO_PARA_JUGAR,
                    onIniciarReto = {
                        viewModel.cerrarLlegada()
                        onIniciarReto(punto.id)
                    },
                    onCerrar = viewModel::cerrarLlegada
                )
            }
        }
    }
}

// ---------- Overlays de osmdroid ----------

private const val ZOOM_ENFOQUE = 18.0

/**
 * Encuadra [puntos] en la parte del mapa que no tapan los paneles de arriba ([arribaPx] de alto),
 * con un margen alrededor.
 */
private fun encuadrarDebajoDePaneles(mapView: MapView, puntos: List<GeoPoint>, arribaPx: Int) {
    if (puntos.size < 2 || mapView.width == 0) return
    val margen = (24 * mapView.resources.displayMetrics.density).toInt()
    val caja = BoundingBox.fromGeoPoints(puntos)
    val ancho = mapView.width - 2 * margen
    val alto = mapView.height - arribaPx - 2 * margen
    if (ancho <= 0 || alto <= 0) return
    mapView.setScrollableAreaLimitLatitude(LimitesMapa.NORTE, LimitesMapa.SUR, arribaPx)
    val zoom = MapView.getTileSystem().getBoundingBoxZoom(caja, ancho, alto)
        .coerceIn(mapView.minZoomLevel, mapView.maxZoomLevel)
    // El centro del espacio libre está más abajo que el de la pantalla: el mapa se centra un poco
    // más al norte para que la ruta quede en medio de ese espacio
    val bajarPx = arribaPx / 2.0
    val metros = bajarPx * TileSystem.GroundResolution(caja.centerLatitude, zoom)
    val centro = GeoPoint(caja.centerLatitude + metros / 111_320.0, caja.centerLongitude)
    mapView.controller.animateTo(centro, zoom, 900L)
}

/** Centra el mapa en un lugar dejándolo en la mitad superior, para que la ficha no lo tape. */
private fun enfocar(mapView: MapView, punto: PointOfInterest) {
    val metrosPorPixel = TileSystem.GroundResolution(punto.latitud, ZOOM_ENFOQUE)
    val desplazamientoMetros = mapView.height * 0.22 * metrosPorPixel
    val centro = GeoPoint(punto.latitud - desplazamientoMetros / 111_320.0, punto.longitud)
    mapView.controller.animateTo(centro, ZOOM_ENFOQUE, 900L)
}

private fun actualizarRuta(mapView: MapView, ruta: Ruta?, cache: CacheMapa) {
    if (cache.puntosRuta == ruta?.puntos) return
    cache.lineaRuta?.let { mapView.overlays.remove(it) }
    cache.lineaRuta = ruta?.let {
        Polyline(mapView).apply {
            setPoints(it.puntos)
            outlinePaint.color = Azul.toArgb()
            outlinePaint.strokeWidth = 14f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
            if (it.aproximada) {
                outlinePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(30f, 20f), 0f)
            }
            setOnClickListener { _, _, _ -> false }
        }.also { linea -> mapView.overlays.add(0, linea) }
    }
    cache.puntosRuta = ruta?.puntos
    mapView.invalidate()
}

private val ColorRutaCircular = Color(0xFFE65100)

/** Dibuja las paradas (siempre) y pone o quita la línea de la ruta circular (según el botón). */
private fun actualizarRutaCircular(
    mapView: MapView,
    state: MapUiState,
    cache: CacheMapa,
    context: Context,
    viewModel: MapViewModel
) {
    if (cache.paradasRutaCircular.isEmpty()) state.rutaCircular?.let { dibujarParadas(mapView, it, cache, context, viewModel) }
    val ruta = state.rutaCircular?.takeIf { state.mostrarRutaCircular }
    if ((ruta != null) == cache.rutaCircularDibujada) return
    mapView.overlays.removeAll(cache.capasRutaCircular)
    cache.capasRutaCircular.clear()
    cache.rutaCircularDibujada = ruta != null
    if (ruta == null) {
        mapView.invalidate()
        return
    }

    val linea = Polyline(mapView).apply {
        setPoints(ruta.puntos.map { GeoPoint(it.lat, it.lon) })
        // Opaca: donde las dos pasadas se tocan no se ve más oscura
        outlinePaint.color = ColorRutaCircular.toArgb()
        outlinePaint.strokeWidth = 11f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
        setOnClickListener { _, _, _ -> false }
    }
    mapView.overlays.add(0, linea)
    cache.capasRutaCircular.add(linea)

    subirBus(mapView, cache)
    mapView.invalidate()
}

/** Las paradas de la ruta circular: un bus pequeño en cada una, siempre visibles. */
private fun dibujarParadas(
    mapView: MapView,
    ruta: com.unal.nachoquest.domain.model.DatosRutaCircular,
    cache: CacheMapa,
    context: Context,
    viewModel: MapViewModel
) {
    // Las paradas son un bus pequeño del color de la ruta (el que se mueve es rojo y más grande)
    val pinParada = cache.pines.getOrPut("parada_ruta") { crearIconoBus(context, ColorRutaCircular.toArgb(), 30) }
    RutaCircular.lugares(ruta).forEach { lugar ->
        val marker = Marker(mapView).apply {
            position = GeoPoint(lugar.lat, lugar.lon)
            icon = pinParada
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            title = lugar.nombre
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ ->
                viewModel.tocarParadaRuta(lugar)
                true
            }
        }
        mapView.overlays.add(marker)
        cache.paradasRutaCircular.add(marker)
    }

    subirBus(mapView, cache)
    mapView.invalidate()
}

/** El bus: una silueta roja sin pin, para que se distinga de los lugares. Al tocarlo se muestra o se oculta el recorrido. */
private fun crearMarcadorBus(mapView: MapView, context: Context, viewModel: MapViewModel): Marker =
    Marker(mapView).apply {
        icon = crearIconoBus(context, android.graphics.Color.rgb(198, 40, 40), 44)
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        title = "Ruta circular"
        setInfoWindow(null)
        isEnabled = false
        setOnMarkerClickListener { _, _ ->
            viewModel.alternarRutaCircular()
            true
        }
    }

/**
 * Deja las paradas y el bus encima de las demás capas (los marcadores de los lugares se vuelven a
 * agregar cada vez que cambian).
 */
private fun subirBus(mapView: MapView, cache: CacheMapa) {
    mapView.overlays.removeAll(cache.paradasRutaCircular)
    mapView.overlays.addAll(cache.paradasRutaCircular)
    val bus = cache.marcadorBus ?: return
    mapView.overlays.remove(bus)
    mapView.overlays.add(bus)
}

/** Pone el bus donde va; parqueado (esperando o sin servicio) se queda en el punto de inicio. */
private fun moverBus(mapView: MapView, estado: EstadoBus, cache: CacheMapa) {
    val bus = cache.marcadorBus ?: return
    val nueva = GeoPoint(estado.posicion.lat, estado.posicion.lon)
    if (bus.isEnabled && nueva == bus.position) return
    bus.isEnabled = true
    bus.position = nueva
    mapView.invalidate()
}

// Ícono «directions bus» de Material Icons (licencia Apache 2.0), en una cuadrícula de 24 x 24
private const val TRAZO_BUS =
    "M4,16c0,0.88 0.39,1.67 1,2.22V20c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-1h8v1c0,0.55 0.45,1 1,1h1" +
        "c0.55,0 1,-0.45 1,-1v-1.78c0.61,-0.55 1,-1.34 1,-2.22V6c0,-3.5 -3.58,-4 -8,-4s-8,0.5 -8,4v10z" +
        "M7.5,17c-0.83,0 -1.5,-0.67 -1.5,-1.5S6.67,14 7.5,14s1.5,0.67 1.5,1.5S8.33,17 7.5,17z" +
        "M16.5,17c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z" +
        "M18,11H6V6h12v5z"

/** Silueta de bus con borde blanco (resalta sobre las calles y el verde del mapa), de [ladoDp] de lado. */
private fun crearIconoBus(context: Context, color: Int, ladoDp: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val lado = (ladoDp * density).toInt()
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val trazo = androidx.core.graphics.PathParser.createPathFromPathData(TRAZO_BUS).apply {
        fillType = Path.FillType.EVEN_ODD
    }
    // El ícono ocupa 16 x 19 de la cuadrícula: se escala dejando sitio al borde blanco
    val escala = lado / 24f
    canvas.scale(escala, escala)
    canvas.drawPath(trazo, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
        strokeJoin = Paint.Join.ROUND
        setShadowLayer(1.2f, 0f, 0.4f, 0x66000000)
    })
    // Ventana y ruedas en blanco, para que no se vea el mapa a través del bus
    val blanco = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.WHITE }
    canvas.drawRect(6f, 6f, 18f, 11f, blanco)
    canvas.drawCircle(7.5f, 15.5f, 1.5f, blanco)
    canvas.drawCircle(16.5f, 15.5f, 1.5f, blanco)
    canvas.drawPath(trazo, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    return BitmapDrawable(context.resources, bitmap)
}

/** Silueta de bicicleta con borde blanco, sin pin (estaciones de Bicirrun). */
private fun crearIconoBicicleta(context: Context, color: Int, ladoDp: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val lado = (ladoDp * density).toInt()
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(lado / 24f, lado / 24f)
    // Cuadrícula de 24 x 24: ruedas, cuadro, manubrio y sillín
    val bici = Path().apply {
        addCircle(6f, 15f, 4f, Path.Direction.CW)
        addCircle(18f, 15f, 4f, Path.Direction.CW)
        moveTo(6f, 15f); lineTo(11f, 15f); lineTo(15.5f, 9.5f); lineTo(9.6f, 9.5f); close()
        moveTo(11f, 15f); lineTo(9f, 8f)
        moveTo(15.5f, 9.5f); lineTo(18f, 15f)
        moveTo(15.5f, 9.5f); lineTo(14.6f, 6.6f)
        moveTo(13.4f, 6.6f); lineTo(16.6f, 6.6f)
        moveTo(7.6f, 8f); lineTo(10.6f, 8f)
    }
    val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(bici, trazo.apply {
        this.color = android.graphics.Color.WHITE
        strokeWidth = 4.4f
        setShadowLayer(1.2f, 0f, 0.4f, 0x66000000)
    })
    canvas.drawPath(bici, Paint(trazo).apply {
        this.color = color
        strokeWidth = 2.2f
        clearShadowLayer()
    })
    return BitmapDrawable(context.resources, bitmap)
}

/**
 * Insignia redonda con borde (sin pin) para los lugares que deben resaltar entre los edificios:
 * las porterías y la División de Registro.
 */
private fun crearInsignia(context: Context, color: Int, emoji: String, ladoDp: Int, borde: Int = android.graphics.Color.WHITE): Drawable {
    val density = context.resources.displayMetrics.density
    val lado = (ladoDp * density).toInt()
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val centro = lado / 2f
    val grosor = 3f * density
    val radio = centro - grosor - density
    canvas.drawCircle(centro, centro, radio + grosor / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = borde
        setShadowLayer(2f * density, 0f, 1f * density, 0x66000000)
    })
    canvas.drawCircle(centro, centro, radio - grosor / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = radio * 1.05f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(emoji, centro, centro - (texto.descent() + texto.ascent()) / 2, texto)
    return BitmapDrawable(context.resources, bitmap)
}

/** La División de Registro: una dependencia que debe destacar en el mapa. */
private const val ID_REGISTRO = "registro"

private fun actualizarMarcadores(
    mapView: MapView,
    state: MapUiState,
    cache: CacheMapa,
    context: Context,
    viewModel: MapViewModel
) {
    val objetivo = state.puntoObjetivo?.id
    val firma = FirmaMarcadores(state.puntoSeleccionado?.id, objetivo, state.retosCompletados, state.itemsUsuario, state.filtroCategoria)
    if (firma == cache.firma) return
    cache.firma = firma

    cache.clusterer?.let { mapView.overlays.remove(it) }
    cache.sueltos.forEach { mapView.overlays.remove(it) }
    cache.sueltos.clear()

    cache.bruma.centros = Historia.capitulos
        .filter { it.retoId !in state.retosCompletados }
        .mapNotNull { capitulo -> state.puntosDeInteres.find { it.id == capitulo.puntoId } }
        .map { GeoPoint(it.latitud, it.longitud) }

    val clusterer = RadiusMarkerClusterer(context).apply {
        setIcon(crearBurbujaGrupo(context))
        textPaint.textSize = 34f
        textPaint.color = android.graphics.Color.WHITE
        textPaint.isFakeBoldText = true
        mAnchorV = Marker.ANCHOR_CENTER
        mAnchorU = Marker.ANCHOR_CENTER
        setRadius(90)
        // Con zoom cercano se ven todos los edificios; solo se agrupan al alejarse
        setMaxClusteringZoomLevel(17)
    }

    fun pin(clave: String, crear: () -> Drawable) = cache.pines.getOrPut(clave, crear)

    state.puntosDeInteres.forEach { punto ->
        val seleccionado = punto.id == state.puntoSeleccionado?.id
        val esObjetivo = punto.id == objetivo
        val filtrado = state.filtroCategoria == null || punto.categoria == state.filtroCategoria
        // Los edificios internos solo aparecen si se buscan
        if (!seleccionado && !esObjetivo && (!punto.categoria.visibleEnMapa || !filtrado)) return@forEach

        val estado = state.obtenerEstadoReto(punto)
        val categoria = punto.categoria
        // Los lugares de la categoría elegida se resaltan: pin grande y sin agrupar
        val resaltado = state.filtroCategoria != null && punto.categoria == state.filtroCategoria
        val porteria = Porterias.dePunto(punto.id)
        // Los íconos sin pin (insignias y siluetas) se anclan por el centro
        var centrado = false
        val icono = when {
            seleccionado -> pin("sel_${categoria.name}_${emojiDe(punto)}") {
                crearPin(context, android.graphics.Color.rgb(211, 47, 47), emojiDe(punto), grande = true)
            }
            esObjetivo -> pin("objetivo") { crearPin(context, android.graphics.Color.rgb(212, 160, 23), "⭐", grande = true) }
            estado == EstadoEdificioReto.YA_COMPLETADO -> pin("completado") {
                crearPin(context, android.graphics.Color.rgb(30, 136, 229), "✅", grande = false)
            }
            estado == EstadoEdificioReto.BLOQUEADO_HISTORIA -> pin("bloqueado") {
                crearPin(context, android.graphics.Color.rgb(230, 81, 0), "🔒", grande = false)
            }
            // Reto de lugar pendiente: pin morado para que se distinga de los edificios sin reto
            punto.tieneRetoDisponible && punto.capituloHistoria == null -> pin("reto_lugar") {
                crearPin(context, android.graphics.Color.rgb(123, 31, 162), "❓", grande = false)
            }
            punto.id == ID_REGISTRO -> {
                centrado = true
                pin("registro") { crearInsignia(context, android.graphics.Color.rgb(40, 53, 147), "📋", 46, borde = NachoYellow.toArgb()) }
            }
            porteria != null -> {
                centrado = true
                val color = if (porteria.vehiculos.permite) Azul.toArgb() else categoria.colorArgb
                pin("porteria_${porteria.emoji}_$resaltado") { crearInsignia(context, color, porteria.emoji, if (resaltado) 40 else 34) }
            }
            Bicirrun.esEstacion(punto.id) -> {
                centrado = true
                pin("bicirrun_$resaltado") { crearIconoBicicleta(context, categoria.colorArgb, if (resaltado) 40 else 34) }
            }
            else -> {
                val emoji = emojiDe(punto)
                pin("${categoria.name}_${emoji}_$resaltado") { crearPin(context, categoria.colorArgb, emoji, grande = resaltado) }
            }
        }

        val marker = Marker(mapView).apply {
            position = GeoPoint(punto.latitud, punto.longitud)
            this.icon = icono
            setAnchor(Marker.ANCHOR_CENTER, if (centrado) Marker.ANCHOR_CENTER else Marker.ANCHOR_BOTTOM)
            title = punto.nombre
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ ->
                viewModel.seleccionarPunto(punto)
                true
            }
        }
        // El seleccionado, el objetivo, Registro y los de la categoría elegida nunca se agrupan,
        // para que siempre se vean
        if (seleccionado || esObjetivo || resaltado || punto.id == ID_REGISTRO) cache.sueltos.add(marker) else clusterer.add(marker)
    }

    mapView.overlays.add(clusterer)
    mapView.overlays.addAll(cache.sueltos)
    cache.clusterer = clusterer
    subirBus(mapView, cache)
    mapView.invalidate()
}

/** true mientras el teléfono no tenga una red con internet; se actualiza al cambiar la conexión. */
@Composable
private fun rememberSinConexion(): Boolean {
    val context = LocalContext.current
    val conectividad = remember { context.getSystemService(ConnectivityManager::class.java) }
    fun hayInternet(): Boolean = conectividad?.getNetworkCapabilities(conectividad.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    var sinConexion by remember { mutableStateOf(!hayInternet()) }
    DisposableEffect(conectividad) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { sinConexion = false }
            override fun onLost(network: Network) { sinConexion = !hayInternet() }
        }
        conectividad?.registerDefaultNetworkCallback(callback)
        onDispose { conectividad?.unregisterNetworkCallback(callback) }
    }
    return sinConexion
}

/**
 * Caché de las imágenes del mapa: cada tesela que se descarga queda guardada en el teléfono y se
 * muestra aunque no haya red. No se descarga nada por adelantado (las reglas del servidor de
 * OpenStreetMap no lo permiten): el campus queda disponible sin conexión a medida que se recorre.
 */
private fun configurarCacheMapa(contexto: Context) {
    val config = Configuration.getInstance()
    config.load(contexto, contexto.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    config.userAgentValue = contexto.packageName
    // Carpeta propia de la app (no necesita permisos y se borra al desinstalar)
    config.osmdroidBasePath = java.io.File(contexto.filesDir, "osmdroid")
    config.osmdroidTileCache = java.io.File(config.osmdroidBasePath, "teselas")
    // Hasta ~200 MB; el campus completo en todos los zoom ocupa mucho menos
    config.tileFileSystemCacheMaxBytes = 200L * 1024 * 1024
    config.tileFileSystemCacheTrimBytes = 180L * 1024 * 1024
    // Una tesela guardada se da por buena durante 30 días antes de volver a pedirla
    config.expirationOverrideDuration = 30L * 24 * 60 * 60 * 1000
}

/** Pin con forma de gota y un emoji en el centro. */
private fun crearPin(context: Context, color: Int, emoji: String, grande: Boolean): Drawable {
    val density = context.resources.displayMetrics.density
    val width = ((if (grande) 42 else 32) * density).toInt()
    val height = ((if (grande) 54 else 42) * density).toInt()
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = width / 2f

    val path = Path().apply {
        arcTo(RectF(0f, 0f, width.toFloat(), width.toFloat()), 160f, 220f, false)
        lineTo(radius, height.toFloat())
        close()
    }
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
    })
    canvas.drawCircle(radius, radius, radius * 0.68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.WHITE })

    val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = radius * 0.9f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(emoji, radius, radius - (texto.descent() + texto.ascent()) / 2, texto)
    return BitmapDrawable(context.resources, bitmap)
}

/** Burbuja para los grupos de marcadores cercanos. */
private fun crearBurbujaGrupo(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val lado = (40 * density).toInt()
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawCircle(lado / 2f, lado / 2f, lado / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NachoGreen.toArgb() })
    canvas.drawCircle(lado / 2f, lado / 2f, lado / 2f - 2 * density, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    })
    return bitmap
}

// ---------- Componentes de la interfaz ----------

@Composable
private fun BarraBusqueda(
    texto: String,
    modoSimulacion: Boolean,
    onTexto: (String) -> Unit,
    onLimpiar: () -> Unit,
    onToggleSimulacion: () -> Unit
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onTexto,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
            .shadow(4.dp, RoundedCornerShape(28.dp)),
        placeholder = { Text("¿A dónde vas? (ej: 401, cafetería)", maxLines = 1) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = onLimpiar) { Icon(Icons.Default.Close, contentDescription = "Limpiar") }
            } else {
                // Modo de pruebas: permite jugar los retos sin estar en el campus
                Text(
                    text = if (modoSimulacion) "DEV" else "🛰️",
                    fontSize = if (modoSimulacion) 11.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (modoSimulacion) Color.White else Color.Gray,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (modoSimulacion) NachoGreenDark else Color.Transparent)
                        .clickable(onClick = onToggleSimulacion)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = NachoGreen
        )
    )
}

@Composable
private fun ListaResultados(
    resultados: List<PointOfInterest>,
    estado: MapUiState,
    onElegir: (PointOfInterest) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(max = 300.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
    ) {
        items(resultados, key = { it.id }) { punto ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onElegir(punto) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(punto.categoria.colorArgb).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(punto.categoria.emoji, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(punto.nombre, fontWeight = FontWeight.Bold, color = Color(0xFF1E1E1E), maxLines = 1)
                    Text(textoEdificio(punto), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                estado.calcularDistanciaMetros(punto)?.takeIf { !estado.modoSimulacionGps }?.let {
                    Text(formatearDistancia(it), fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun textoEdificio(punto: PointOfInterest): String =
    if (punto.edificio.any { it.isDigit() }) "Edificio ${punto.edificio} · ${punto.categoria.etiqueta}"
    else punto.categoria.etiqueta

@Composable
private fun BannerNavegacion(
    ruta: Ruta?,
    calculando: Boolean,
    ubicacion: Pair<Double, Double>?,
    onCancelar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Azul)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (calculando || ruta == null) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("Buscando el mejor camino...", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        } else {
            val giro = ubicacion?.let { giroHacia(it, ruta.destino) }
            if (giro != null) {
                FlechaBrujula(grados = giro, tamano = 30.dp, color = NachoYellow)
            } else {
                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${formatearDistancia(ruta.distanciaRestanteMetros)} · ${ruta.minutosRestantes} min a pie",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text("Hacia ${ruta.destino.nombre}", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1)
                if (giro != null) {
                    Text("La flecha señala el destino en línea recta", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                }
                if (ruta.aproximada) {
                    Text("Sin conexión: se muestra la dirección en línea recta", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
        }
        IconButton(onClick = onCancelar) {
            Icon(Icons.Default.Close, contentDescription = "Terminar navegación", tint = Color.White)
        }
    }
}

@Composable
private fun BannerObjetivo(
    capitulo: Capitulo?,
    destino: PointOfInterest?,
    ubicacion: Pair<Double, Double>?,
    onIr: () -> Unit
) {
    if (capitulo == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(NachoGreenDark)
            .clickable(onClick = onIr)
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Nacho(modifier = Modifier.size(40.dp), expresion = Expresion.DECIDIDO)
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Etiqueta("MISIÓN · CAPÍTULO ${capitulo.numero}", color = NachoYellow)
            Text(
                capitulo.lugar,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp
            )
        }
        // Brújula hacia el capítulo, si se sabe dónde está el jugador y el teléfono tiene brújula
        if (destino != null && ubicacion != null) {
            val giro = giroHacia(ubicacion, destino)
            if (giro != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FlechaBrujula(grados = giro, tamano = 24.dp, color = NachoYellow)
                    Text(
                        formatearDistancia(distanciaMetros(ubicacion.first, ubicacion.second, destino.latitud, destino.longitud)),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .pulso()
                .clip(RoundedCornerShape(10.dp))
                .background(NachoYellow)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text("Ver ➜", color = NachoGreenDark, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/**
 * Giro de la flecha de brújula para señalar [destino] desde [ubicacion], o null si el teléfono no
 * tiene brújula (entonces no se muestra la flecha).
 */
@Composable
private fun giroHacia(ubicacion: Pair<Double, Double>, destino: PointOfInterest): Float? {
    val orientacion = rememberOrientacionTelefono() ?: return null
    val (lat, lon) = ubicacion
    return giroHaciaRumbo(rumboGrados(lat, lon, destino.latitud, destino.longitud), orientacion, lat, lon)
}

@Composable
private fun TarjetaAviso(aviso: AvisoMapa, onClick: (() -> Unit)? = null) {
    val esLogro = aviso.tipo == TipoAviso.LOGRO
    Text(
        text = if (onClick != null) "${aviso.texto} ➜" else aviso.texto,
        color = if (esLogro) NachoGreenDark else Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .tarjetaJuego(
                fondo = if (esLogro) NachoYellow else NachoGreenDark,
                borde = if (esLogro) NachoYellow.oscurecer() else NachoYellow,
                radio = 14.dp,
                canto = 3.dp
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

@Composable
private fun FichaLugar(
    punto: PointOfInterest,
    estadoReto: EstadoEdificioReto,
    distanciaMetros: Double?,
    itemRequerido: ItemInventario?,
    modoSimulacion: Boolean,
    onComoLlegar: () -> Unit,
    onSimularAqui: () -> Unit,
    onDismiss: () -> Unit,
    onIniciarReto: (String) -> Unit
) {
    val categoria = punto.categoria
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(categoria.colorArgb).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emojiDe(punto), fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(punto.nombre, style = MaterialTheme.typography.titleLarge, fontSize = 24.sp, lineHeight = 25.sp, color = Tinta)
                val distancia = distanciaMetros?.takeIf { !modoSimulacion }?.let { " · a ${formatearDistancia(it)}" }.orEmpty()
                Text(textoEdificio(punto) + distancia, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.Gray)
            }
        }

        // Foto real del lugar (en los principales), con el crédito que pide su licencia
        FotosLugares.dePunto(punto.id)?.let { foto ->
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                painter = painterResource(foto.recurso),
                contentDescription = "Foto de ${punto.nombre}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                foto.credito,
                fontSize = 10.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (punto.descripcion.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(punto.descripcion, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
        }

        if (Bicirrun.esEstacion(punto.id)) {
            Spacer(modifier = Modifier.height(10.dp))
            InfoBicirrun()
        }

        Porterias.dePunto(punto.id)?.let { porteria ->
            Spacer(modifier = Modifier.height(10.dp))
            InfoPorteria(porteria)
        }

        // Estado del capítulo de la historia (o del reto de lugar) en este lugar
        if (punto.tieneRetoDisponible && estadoReto != EstadoEdificioReto.SIN_RETO) {
            Spacer(modifier = Modifier.height(10.dp))
            val esCapitulo = punto.capituloHistoria != null
            val (fondo, colorTexto, texto) = when (estadoReto) {
                EstadoEdificioReto.BLOQUEADO_HISTORIA -> Triple(
                    Color(0xFFFFF3E0), Color(0xFFE65100),
                    "🔒 Capítulo ${punto.capituloHistoria} bloqueado · Necesitas: ${itemRequerido?.nombre ?: "un ítem"}"
                )
                EstadoEdificioReto.FUERA_DE_RANGO -> Triple(
                    Color(0xFFE3F2FD), Azul,
                    if (esCapitulo) "📖 Aquí está el capítulo ${punto.capituloHistoria}. Acércate a menos de 75 m para jugarlo."
                    else "❓ Este lugar tiene un reto (+${RetosLugares.XP_RECOMPENSA} XP). Acércate a menos de 75 m para jugarlo."
                )
                EstadoEdificioReto.LISTO_PARA_JUGAR -> Triple(
                    NachoGreen.copy(alpha = 0.1f), NachoGreenDark,
                    if (modoSimulacion) "⚡ Modo de pruebas: reto disponible" else "⚡ ¡Estás aquí! El reto está disponible"
                )
                else -> Triple(
                    NachoYellow.copy(alpha = 0.2f), Color(0xFF8D6E00),
                    "✅ ${if (esCapitulo) "Capítulo" else "Reto"} completado. Puedes repetirlo para mejorar tus estrellas."
                )
            }
            Text(
                texto,
                color = colorTexto,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(fondo)
                    .padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val puedeJugar = estadoReto == EstadoEdificioReto.LISTO_PARA_JUGAR || estadoReto == EstadoEdificioReto.YA_COMPLETADO
            if (puedeJugar) {
                BotonJuego(
                    texto = if (estadoReto == EstadoEdificioReto.YA_COMPLETADO) "Repetir" else "Jugar",
                    onClick = { onIniciarReto(punto.id) },
                    icono = Icons.Default.PlayArrow,
                    alto = 48.dp,
                    modifier = Modifier.weight(1f)
                )
                BotonJuego(
                    texto = "Cómo llegar",
                    onClick = onComoLlegar,
                    color = Color.White,
                    colorTexto = Azul,
                    borde = CantoCrema,
                    alto = 48.dp,
                    tamanoTexto = 15.sp,
                    modifier = Modifier.weight(1f)
                )
            } else {
                BotonJuego(
                    texto = "Cómo llegar",
                    onClick = onComoLlegar,
                    color = Azul,
                    icono = Icons.AutoMirrored.Filled.DirectionsWalk,
                    alto = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Atajo para probar los retos sin ir al campus
        if (estadoReto == EstadoEdificioReto.FUERA_DE_RANGO) {
            Text(
                "⚡ Simular que estoy aquí (modo de pruebas)",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSimularAqui)
                    .padding(6.dp)
            )
        }
    }
}

/** Ícono de un lugar: el de su categoría, salvo en las porterías (🚶 peatonal o 🚗 vehicular). */
private fun emojiDe(punto: PointOfInterest): String =
    if (punto.id == ID_REGISTRO) "📋" else Porterias.dePunto(punto.id)?.emoji ?: punto.categoria.emoji

/** Etiqueta de color, como «🚶 Peatonal» o «🎫 Vehículos sin registrar». */
@Composable
private fun Distintivo(texto: String, color: Color) {
    Text(
        texto,
        color = color,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

/** Bloques de información con título (horario, requisitos, reglas...). */
@Composable
private fun ListaSecciones(secciones: List<SeccionInfo>, fuente: String, color: Color) {
    // Con desplazamiento propio, para que la ficha no tape todo el mapa en pantallas pequeñas
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 230.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        secciones.forEach { seccion ->
            Column {
                Text("${seccion.emoji} ${seccion.titulo}", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                seccion.lineas.forEach { linea ->
                    Text("• $linea", color = Tinta, fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
        }
        Text(fuente, color = Color.Gray, fontSize = 11.sp, lineHeight = 14.sp)
    }
}

/** Qué pueden hacer peatones, bicicletas y vehículos en una portería, y las reglas de ingreso. */
@Composable
private fun InfoPorteria(porteria: Porteria) {
    val colorMovilidad = Color(CategoriaLugar.MOVILIDAD.colorArgb)
    val ambar = Color(0xFF8D6E00)
    if (porteria.porConfirmar) {
        Distintivo("⚠️ Datos por confirmar en el campus", ambar)
        Spacer(modifier = Modifier.height(6.dp))
    }
    // Solo lo que pasa por esta portería (lo que no pasa no se menciona)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (porteria.peatonal) {
            true -> Distintivo("🚶 Peatones: entrada y salida", NachoGreenDark)
            false -> Unit
            null -> Distintivo("🚶 Paso peatonal por confirmar", ambar)
        }
        if (porteria.bicicletas.permite) Distintivo("🚲 ${porteria.bicicletas.texto("bicicletas")}", colorMovilidad)
        if (porteria.vehiculos.permite) Distintivo("🚗 ${porteria.vehiculos.texto("vehículos")}", Azul)
        if (porteria.sinRegistro) Distintivo("🎫 Admite vehículos sin registrar", ambar)
    }
    porteria.nota?.let {
        Spacer(modifier = Modifier.height(8.dp))
        Text(it, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
    }
    Spacer(modifier = Modifier.height(8.dp))
    ListaSecciones(Porterias.reglasPara(porteria), Porterias.fuentePara(porteria), colorMovilidad)
}

/** Horario, requisitos y contacto de Bicirrun, en la ficha de cada estación. */
@Composable
private fun InfoBicirrun() {
    val context = LocalContext.current
    val colorMovilidad = Color(CategoriaLugar.MOVILIDAD.colorArgb)
    // El horario es el del campus, aunque el teléfono tenga otra zona horaria
    val ahora = remember { java.time.ZonedDateTime.now(java.time.ZoneId.of("America/Bogota")) }
    val abierto = Bicirrun.abierto(ahora.dayOfWeek, ahora.toLocalTime())

    Text(
        (if (abierto) "🟢 " else "⚪ ") + Bicirrun.estado(ahora.dayOfWeek, ahora.toLocalTime()),
        color = if (abierto) NachoGreenDark else Color.DarkGray,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (abierto) NachoGreen.copy(alpha = 0.12f) else Color(0xFFEEEEEE))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
    Spacer(modifier = Modifier.height(8.dp))
    ListaSecciones(Bicirrun.secciones, Bicirrun.FUENTE, colorMovilidad)
    Text(
        "🌐 Registrarse en Bicirrun",
        color = colorMovilidad,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Bicirrun.PAGINA)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Entra a ${Bicirrun.PAGINA}", Toast.LENGTH_LONG).show()
                }
            }
            .padding(6.dp)
    )
}

@Composable
private fun TarjetaLlegada(
    punto: PointOfInterest,
    hayReto: Boolean,
    onIniciarReto: () -> Unit,
    onCerrar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Nacho(modifier = Modifier.size(80.dp), expresion = Expresion.FELIZ, saltando = true)
        Text("¡Llegaste!", style = MaterialTheme.typography.headlineMedium, color = NachoGreenDark)
        Text(punto.nombre, color = Color.DarkGray, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hayReto) {
                BotonJuego(
                    texto = if (punto.capituloHistoria != null) "Jugar el capítulo" else "Jugar el reto",
                    onClick = onIniciarReto,
                    alto = 48.dp,
                    tamanoTexto = 15.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            BotonJuego(
                texto = "Listo",
                onClick = onCerrar,
                color = Color.White,
                colorTexto = NachoGreenDark,
                borde = CantoCrema,
                alto = 48.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
