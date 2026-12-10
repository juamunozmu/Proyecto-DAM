package com.unal.nachoquest.domain.model

/** Por dónde puede pasar algo (bicicletas o vehículos) en una portería. */
enum class Paso {
    NINGUNO, ENTRADA, SALIDA, ENTRADA_Y_SALIDA;

    val permite: Boolean get() = this != NINGUNO
    val entra: Boolean get() = this == ENTRADA || this == ENTRADA_Y_SALIDA
    val sale: Boolean get() = this == SALIDA || this == ENTRADA_Y_SALIDA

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
 * @param bicicletasSinRegistro si deja pasar bicicletas que no están registradas (en las demás
 * solo pasan las registradas).
 * @param porConfirmar si los datos todavía no se han verificado en el campus.
 */
data class Porteria(
    val puntoId: String,
    val peatonal: Boolean?,
    val bicicletas: Paso,
    val vehiculos: Paso,
    val sinRegistro: Boolean = false,
    val bicicletasSinRegistro: Boolean = false,
    val porConfirmar: Boolean = false,
    val nota: String? = null
) {
    /**
     * Ícono del marcador: 🚗 si pasan vehículos y 🚶 si no. Las de bicicletas no usan 🚲 para no
     * confundirse con las estaciones de Bicirrun; eso lo dice la ficha.
     */
    val emoji: String get() = if (vehiculos.permite) "🚗" else "🚶"

    /** Si por aquí se puede entrar al campus de alguna forma (a pie, en bicicleta o en vehículo). */
    val seEntra: Boolean get() = peatonal != false || bicicletas.entra || vehiculos.entra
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
 * - Bicicletas: solo pasan las registradas, salvo por la portería del Centro de Atención a
 *   Visitantes, que admite las que no lo están (el equipo, 9 dic 2026).
 * - El antiguo local del Banco Popular es desde el 27 jun 2023 el Centro de Atención a Visitantes
 *   (Oficina de Planeación y Estadística de la sede, boletín de julio de 2023).
 */
object Porterias {


    val todas = listOf(
        Porteria("edif_235", peatonal = true, bicicletas = Paso.NINGUNO, vehiculos = Paso.NINGUNO),
        Porteria(
            "porteria_banco_popular", peatonal = null, bicicletas = Paso.ENTRADA_Y_SALIDA, vehiculos = Paso.NINGUNO,
            bicicletasSinRegistro = true,
            nota = "Sobre la Calle 26, junto al Centro de Atención a Visitantes (el antiguo local del Banco Popular)."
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
            nota = "Sobre la Avenida Calle 26, junto a la Hemeroteca Nacional Universitaria."
        )
    )

    private val porPunto = todas.associateBy { it.puntoId }

    fun dePunto(puntoId: String): Porteria? = porPunto[puntoId]

    /**
     * Las reglas que aplican en esa portería:
     * - Para entrar: solo si se puede entrar. Los visitantes entran a pie, con su documento, por
     *   las porterías peatonales; en vehículo, solo por la Calle 53. Por donde no entran peatones
     *   (la Capilla) solo entran bicicletas y vehículos registrados de la comunidad.
     * - Vehículos: solo donde pasan vehículos, y lo de entrar o salir según lo que permita.
     */
    fun reglasPara(porteria: Porteria): List<SeccionInfo> =
        listOfNotNull(paraEntrar(porteria), bicicletas(porteria), vehiculos(porteria))

    private fun bicicletas(p: Porteria): SeccionInfo? {
        if (!p.bicicletas.permite) return null
        val lineas = if (p.bicicletasSinRegistro) {
            listOf("Pasan bicicletas aunque no estén registradas: es la única portería que lo permite.")
        } else {
            listOf(
                "Solo pasan bicicletas registradas.",
                "Las que no están registradas pasan por la portería del Centro de Atención a Visitantes, sobre la Calle 26."
            )
        }
        return SeccionInfo("🚲", "Bicicletas", lineas)
    }

    private fun paraEntrar(p: Porteria): SeccionInfo? {
        if (!p.seEntra) return null
        val lineas = mutableListOf("Estudiantes, docentes, administrativos y egresados: carné institucional.")
        if (p.peatonal != false) {
            lineas += "Visitantes: documento de identidad y registro en la portería."
        } else {
            val quienes = listOfNotNull("bicicletas".takeIf { p.bicicletas.entra }, "vehículos".takeIf { p.vehiculos.entra })
            lineas += "Solo entran ${quienes.joinToString(" y ")} registrados de la comunidad universitaria."
            // En vehículo entran por la Calle 53: eso lo dice la sección de vehículos
            lineas += "Los visitantes no entran por aquí: a pie, por una portería peatonal."
        }
        return SeccionInfo("🪪", "Para entrar", lineas)
    }

    private fun vehiculos(p: Porteria): SeccionInfo? {
        if (!p.vehiculos.permite) return null
        val lineas = mutableListOf<String>()
        if (p.vehiculos.entra) {
            if (p.sinRegistro) {
                lineas += "Entran los vehículos registrados en el Sistema de Gestión Vehicular (movilidad.unal.edu.co)."
                lineas += "También entran visitantes y vehículos sin registrar: es la única portería que los admite."
            } else {
                lineas += "Solo entran vehículos registrados en el Sistema de Gestión Vehicular (movilidad.unal.edu.co)."
                lineas += "Visitantes y vehículos sin registrar: por la Calle 53."
            }
        }
        if (p.vehiculos.sale) lineas += "Los vehículos pueden salir hasta las 11:00 p.m."
        return SeccionInfo("🚗", "Vehículos", lineas)
    }

    /** De dónde sale la información de esa portería. */
    fun fuentePara(porteria: Porteria): String =
        if (porteria.vehiculos.permite) {
            "Fuentes: Sistema de Gestión Vehicular (movilidad.unal.edu.co), circulares de 2026 de la sede y el equipo de NachoQuest (nov 2026)."
        } else {
            "Fuentes: circulares de 2026 de la sede y el equipo de NachoQuest (nov 2026)."
        }
}
