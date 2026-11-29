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
import com.unal.nachoquest.domain.model.Expresion
import com.unal.nachoquest.domain.model.Historia
import com.unal.nachoquest.domain.model.ItemInventario
import com.unal.nachoquest.domain.model.Paso
import com.unal.nachoquest.domain.model.PointOfInterest
import com.unal.nachoquest.domain.model.Porteria
import com.unal.nachoquest.domain.model.Porterias
import com.unal.nachoquest.domain.model.SeccionInfo
import com.unal.nachoquest.domain.model.RetosLugares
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
                }
            },
            update = { mapView ->
                actualizarRuta(mapView, state.ruta, cache)
                actualizarMarcadores(mapView, state, cache, context, viewModel)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Parte superior: buscador, filtros y misión / navegación
        Column(modifier = Modifier.align(Alignment.TopCenter)) {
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

            Spacer(modifier = Modifier.height(8.dp))

            // Resultados de búsqueda o filtro
            AnimatedVisibility(visible = state.resultadosBusqueda.isNotEmpty()) {
                ListaResultados(
                    resultados = state.resultadosBusqueda,
                    estado = state,
                    onElegir = { punto ->
                        viewModel.limpiarBusqueda()
                        viewModel.seleccionarPunto(punto)
                        mapViewReference?.let { enfocar(it, punto) }
                    }
                )
            }

            val sinPanelesAbiertos = state.resultadosBusqueda.isEmpty() && state.puntoSeleccionado == null && state.llegadaA == null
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
            else -> {
                val emoji = emojiDe(punto)
                pin("${categoria.name}_$emoji") { crearPin(context, categoria.colorArgb, emoji, grande = false) }
            }
        }

        val marker = Marker(mapView).apply {
            position = GeoPoint(punto.latitud, punto.longitud)
            this.icon = icono
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = punto.nombre
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ ->
                viewModel.seleccionarPunto(punto)
                true
            }
        }
        // El seleccionado y el objetivo nunca se agrupan, para que siempre se vean
        if (seleccionado || esObjetivo) cache.sueltos.add(marker) else clusterer.add(marker)
    }

    mapView.overlays.add(clusterer)
    mapView.overlays.addAll(cache.sueltos)
    cache.clusterer = clusterer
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
    Porterias.dePunto(punto.id)?.emoji ?: punto.categoria.emoji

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
    val apagado = Color(0xFF757575)
    val ambar = Color(0xFF8D6E00)
    if (porteria.porConfirmar) {
        Distintivo("⚠️ Datos por confirmar en el campus", ambar)
        Spacer(modifier = Modifier.height(6.dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (porteria.peatonal) {
            true -> Distintivo("🚶 Peatones: entrada y salida", NachoGreenDark)
            false -> Distintivo("🚶 No pasan peatones", apagado)
            null -> Distintivo("🚶 Paso peatonal por confirmar", ambar)
        }
        Distintivo("🚲 ${porteria.bicicletas.texto("bicicletas")}", if (porteria.bicicletas.permite) colorMovilidad else apagado)
        Distintivo("🚗 ${porteria.vehiculos.texto("vehículos")}", if (porteria.vehiculos.permite) Azul else apagado)
        if (porteria.sinRegistro) Distintivo("🎫 Admite vehículos sin registrar", ambar)
    }
    porteria.nota?.let {
        Spacer(modifier = Modifier.height(8.dp))
        Text(it, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
    }
    Spacer(modifier = Modifier.height(8.dp))
    ListaSecciones(Porterias.reglas, Porterias.FUENTE, colorMovilidad)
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
