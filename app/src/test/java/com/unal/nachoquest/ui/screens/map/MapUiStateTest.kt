package com.unal.nachoquest.ui.screens.map

import com.unal.nachoquest.domain.model.PointOfInterest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapUiStateTest {

    // Biblioteca Central: capítulo 2, se abre con el Carné Histórico
    private val biblioteca = PointOfInterest(
        id = "edif_102",
        nombre = "Biblioteca Central",
        edificio = "102",
        descripcion = "",
        latitud = 4.6352789,
        longitud = -74.0832676,
        tieneRetoDisponible = true,
        capituloHistoria = 2,
        itemRequeridoId = "carnet_antiguo"
    )

    // Un punto a ~0,0005° de latitud (≈ 55 m) y otro a ~0,002° (≈ 220 m)
    private val cerca = (biblioteca.latitud + 0.0005) to biblioteca.longitud
    private val lejos = (biblioteca.latitud + 0.002) to biblioteca.longitud

    @Test
    fun `sin el ítem de la historia el capítulo está bloqueado`() {
        val estado = MapUiState(ubicacionUsuario = cerca)
        assertEquals(EstadoEdificioReto.BLOQUEADO_HISTORIA, estado.obtenerEstadoReto(biblioteca))
    }

    @Test
    fun `con el ítem hay que acercarse a menos de 75 metros`() {
        val conCarne = MapUiState(itemsUsuario = setOf("carnet_antiguo"))
        assertEquals(EstadoEdificioReto.FUERA_DE_RANGO, conCarne.obtenerEstadoReto(biblioteca))
        assertEquals(EstadoEdificioReto.FUERA_DE_RANGO, conCarne.copy(ubicacionUsuario = lejos).obtenerEstadoReto(biblioteca))
        assertEquals(EstadoEdificioReto.LISTO_PARA_JUGAR, conCarne.copy(ubicacionUsuario = cerca).obtenerEstadoReto(biblioteca))
    }

    @Test
    fun `el modo de pruebas permite jugar desde cualquier lugar`() {
        val estado = MapUiState(itemsUsuario = setOf("carnet_antiguo"), modoSimulacionGps = true)
        assertEquals(EstadoEdificioReto.LISTO_PARA_JUGAR, estado.obtenerEstadoReto(biblioteca))
    }

    @Test
    fun `un capítulo superado queda como completado`() {
        val estado = MapUiState(retosCompletados = setOf("reto_biblio"))
        assertEquals(EstadoEdificioReto.YA_COMPLETADO, estado.obtenerEstadoReto(biblioteca))
    }

    @Test
    fun `los edificios informativos no tienen reto`() {
        val cafeteria = biblioteca.copy(id = "edif_cafe", tieneRetoDisponible = false, capituloHistoria = null, itemRequeridoId = null)
        assertEquals(EstadoEdificioReto.SIN_RETO, MapUiState().obtenerEstadoReto(cafeteria))
    }

    @Test
    fun `la distancia usa la fórmula de haversine`() {
        // Un milésimo de grado de latitud son unos 111 metros
        assertEquals(111.19, distanciaMetros(4.635, -74.083, 4.636, -74.083), 0.05)
        assertEquals(0.0, distanciaMetros(4.635, -74.083, 4.635, -74.083), 0.0)
    }

    @Test
    fun `las distancias se muestran en metros o kilómetros`() {
        assertEquals("250 m", formatearDistancia(250.7))
        assertEquals("1,5 km", formatearDistancia(1500.0))
    }

    @Test
    fun `el rumbo se mide desde el norte en el sentido del reloj`() {
        val (lat, lon) = 4.635 to -74.083
        assertEquals(0.0, rumboGrados(lat, lon, lat + 0.001, lon), 0.01)
        assertEquals(90.0, rumboGrados(lat, lon, lat, lon + 0.001), 0.01)
        assertEquals(180.0, rumboGrados(lat, lon, lat - 0.001, lon), 0.01)
        assertEquals(270.0, rumboGrados(lat, lon, lat, lon - 0.001), 0.01)
        // Noreste: casi 45° (en el ecuador un grado de longitud mide casi lo mismo que uno de latitud)
        assertEquals(45.0, rumboGrados(lat, lon, lat + 0.001, lon + 0.001), 0.5)
    }

    @Test
    fun `un reto pendiente queda al alcance a menos de 75 metros`() {
        val estado = MapUiState(puntosDeInteres = listOf(biblioteca), itemsUsuario = setOf("carnet_antiguo"))
        assertEquals(setOf("edif_102"), estado.copy(ubicacionUsuario = cerca).retosAlAlcance(emptySet()))
        assertEquals(emptySet<String>(), estado.copy(ubicacionUsuario = lejos).retosAlAlcance(emptySet()))
        assertEquals(emptySet<String>(), estado.retosAlAlcance(emptySet()))
    }

    @Test
    fun `los retos bloqueados o superados no avisan aunque el jugador esté al lado`() {
        val alLado = MapUiState(puntosDeInteres = listOf(biblioteca), ubicacionUsuario = biblioteca.latitud to biblioteca.longitud)
        assertTrue(alLado.retosAlAlcance(emptySet()).isEmpty())
        val superado = alLado.copy(itemsUsuario = setOf("carnet_antiguo"), retosCompletados = setOf("reto_biblio"))
        assertTrue(superado.retosAlAlcance(emptySet()).isEmpty())
    }

    @Test
    fun `quien ya estaba al alcance lo sigue estando hasta alejarse 95 metros`() {
        // ~0,00077° de latitud son unos 85 m: fuera de los 75 m pero dentro de los 95 m
        val borde = (biblioteca.latitud + 0.00077) to biblioteca.longitud
        val estado = MapUiState(
            puntosDeInteres = listOf(biblioteca),
            itemsUsuario = setOf("carnet_antiguo"),
            ubicacionUsuario = borde
        )
        assertEquals(emptySet<String>(), estado.retosAlAlcance(emptySet()))
        assertEquals(setOf("edif_102"), estado.retosAlAlcance(setOf("edif_102")))
        assertEquals(emptySet<String>(), estado.copy(ubicacionUsuario = lejos).retosAlAlcance(setOf("edif_102")))
    }
}
