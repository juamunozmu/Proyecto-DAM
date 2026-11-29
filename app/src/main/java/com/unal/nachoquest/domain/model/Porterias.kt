package com.unal.nachoquest.domain.model

/** Por dónde puede pasar algo (bicicletas o vehículos) en una portería. */
enum class Paso {
    NINGUNO, ENTRADA, SALIDA, ENTRADA_Y_SALIDA;

    val permite: Boolean get() = this != NINGUNO

    /** «Bicicletas: solo entrada», «Vehículos: entrada y salida»... */
    fun texto(quien: String): String = when (this) {
        NINGUNO -> "No pasan $quien"
        ENTRADA -> "${quien.replaceFirstChar { it.uppercase() }}: solo entrada"
        SALIDA -> "${quien.replaceFirstChar { it.uppercase() }}: solo salida"
        ENTRADA_Y_SALIDA -> "${quien.replaceFirstChar { it.uppercase() }}: entrada y salida"
    }
}

/**
 * Una portería de la Ciudad Universitaria.
 *
 * @param peatonal si entran y salen peatones, o null si no se sabe.
 * @param sinRegistro si admite vehículos que no están registrados en el Sistema de Gestión
 * Vehicular (visitantes, o quien no tiene el carné a mano).
 * @param porConfirmar si los datos todavía no se han verificado en el campus.
 */
data class Porteria(
    val puntoId: String,
    val peatonal: Boolean?,
    val bicicletas: Paso,
    val vehiculos: Paso,
    val sinRegistro: Boolean = false,
    val porConfirmar: Boolean = false,
    val nota: String? = null
) {
    /**
     * Ícono del marcador: 🚗 si pasan vehículos y 🚶 si no. Las de bicicletas no usan 🚲 para no
     * confundirse con las estaciones de Bicirrun; eso lo dice la ficha.
     */
    val emoji: String get() = if (vehiculos.permite) "🚗" else "🚶"
}

/**
 * Las porterías del campus, con lo que se puede hacer en cada una.
 *
 * Fuentes (consultadas el 28 nov 2026):
 * - Sistema de Gestión Vehicular, movilidad.unal.edu.co (inicio actualizado el 6 feb 2026; preguntas
 *   frecuentes de 2019): los vehículos de la comunidad deben estar registrados para entrar por
 *   cualquier portería, y los visitantes y quien no tenga el carné o el registro entran y salen
 *   solo por la Calle 53, con una tarjeta del dispensador que se devuelve al salir.
 * - Circular 001 de 2026 (25 may 2026), según la prensa del 18 ago 2026 (Infobae, Semana, El
 *   Tiempo): los vehículos solo pueden salir hasta las 11:00 p.m.
 * - Circular de la Vicerrectoría de Sede del 17 ago 2026 (la prensa la cita como n.º 6 y n.º 8):
 *   carné institucional en las porterías; visitantes con documento de identidad y registro.
 * - Qué porterías son peatonales, para bicicletas o vehiculares, y cuál es ingreso o salida en la
 *   Capilla: confirmado por el equipo, que conoce el campus (28 nov 2026). La de la Hemeroteca
 *   está por confirmar. Ubicaciones: OpenStreetMap.
 */
object Porterias {

    const val FUENTE = "Fuentes: Sistema de Gestión Vehicular (movilidad.unal.edu.co), circulares de 2026 de la sede y el equipo de NachoQuest (nov 2026)."

    val todas = listOf(
        Porteria("edif_235", peatonal = true, bicicletas = Paso.NINGUNO, vehiculos = Paso.NINGUNO),
        Porteria(
            "porteria_banco_popular", peatonal = null, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.NINGUNO,
            nota = "Sobre la Calle 26, junto al CAV y el antiguo Banco Popular."
        ),
        Porteria(
            "porteria_calle45", peatonal = true, bicicletas = Paso.NINGUNO, vehiculos = Paso.NINGUNO,
            nota = "Sobre la Carrera 30 (Avenida NQS)."
        ),
        Porteria(
            "porteria_calle53", peatonal = true, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.ENTRADA_Y_SALIDA,
            sinRegistro = true,
            nota = "Es la única por donde entran y salen los vehículos sin registrar: al llegar se saca una tarjeta del dispensador y se devuelve al salir."
        ),
        Porteria(
            "porteria_capilla_ingreso", peatonal = false, bicicletas = Paso.ENTRADA, vehiculos = Paso.ENTRADA,
            nota = "Junto a la Capilla, sobre la Calle 26. Para salir en bicicleta o en vehículo se usa la de la Carrera 30."
        ),
        Porteria(
            "porteria_capilla_salida", peatonal = false, bicicletas = Paso.SALIDA, vehiculos = Paso.SALIDA,
            nota = "Junto a la Capilla, sobre la Carrera 30. Para entrar en bicicleta o en vehículo se usa la de la Calle 26."
        ),
        Porteria(
            "porteria_carrera45", peatonal = true, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.ENTRADA_Y_SALIDA,
            nota = "Al occidente, junto al Edificio Uriel Gutiérrez."
        ),
        Porteria(
            "porteria_carrera40", peatonal = true, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.NINGUNO,
            nota = "Al suroccidente, junto al ICA y cerca de Ciencias Agrarias."
        ),
        Porteria(
            "porteria_hemeroteca", peatonal = true, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.NINGUNO,
            porConfirmar = true,
            nota = "Al occidente, cerca de la Hemeroteca Nacional Universitaria."
        )
    )

    private val porPunto = todas.associateBy { it.puntoId }

    fun dePunto(puntoId: String): Porteria? = porPunto[puntoId]

    /** Reglas que valen para todas las porterías. */
    val reglas = listOf(
        SeccionInfo(
            "🪪", "Para entrar",
            listOf(
                "Estudiantes, docentes, administrativos y egresados: carné institucional.",
                "Visitantes: documento de identidad y registro en la portería."
            )
        ),
        SeccionInfo(
            "🚗", "Vehículos",
            listOf(
                "Los de la comunidad deben estar registrados en el Sistema de Gestión Vehicular (movilidad.unal.edu.co).",
                "Los que no están registrados entran y salen solo por la Calle 53.",
                "Los vehículos pueden salir hasta las 11:00 p.m."
            )
        )
    )
}
