package com.unal.nachoquest.ui.screens.map

import androidx.annotation.DrawableRes
import com.unal.nachoquest.R

/**
 * Foto real de un lugar, con el crédito de su autor. Las de Wikimedia Commons llevan además la
 * licencia y la fuente; las que aportó el equipo (con permiso de su autor) solo el autor.
 */
data class FotoLugar(
    @DrawableRes val recurso: Int,
    val autor: String,
    val licencia: String? = null,
    val fuente: String? = "Wikimedia Commons"
) {
    val credito: String get() = listOfNotNull("Foto: $autor", licencia, fuente).joinToString(" · ")
}

/**
 * Fotos reales de los lugares del campus (reducidas a 800 px de ancho). Unas son de Wikimedia
 * Commons, con licencia libre: las licencias CC BY y CC BY-SA obligan a dar crédito al autor. Las
 * otras las aportó el equipo en diciembre de 2026, con permiso de sus autores. Por eso la ficha
 * del lugar muestra [FotoLugar.credito] debajo de la foto. La lista completa está en la sección
 * «Créditos» del README.
 */
object FotosLugares {

    private val fotos = mapOf(
        "poi_plaza_che" to FotoLugar(R.drawable.foto_poi_plaza_che, "Carlos25i", "CC BY-SA 4.0"),
        "edif_102" to FotoLugar(R.drawable.foto_edif_102, "Smcamposa", "CC BY-SA 3.0"),
        "edif_104" to FotoLugar(R.drawable.foto_edif_104, "JuanGris (Lucía Estévez)", "CC BY-SA 3.0"),
        "edif_205" to FotoLugar(R.drawable.foto_edif_205, "Felipe Restrepo Acosta", "CC BY-SA 3.0"),
        "edif_207" to FotoLugar(R.drawable.foto_edif_207, "MizhyMonroy", "CC BY-SA 3.0"),
        "edif_401" to FotoLugar(R.drawable.foto_edif_401, "Carlos25i", "CC BY-SA 4.0"),
        "edif_413" to FotoLugar(R.drawable.foto_edif_413, "Luscus9", "CC BY 4.0"),
        "edif_404" to FotoLugar(R.drawable.foto_edif_404, "Gaaplex", "CC BY-SA 4.0"),
        "edif_501" to FotoLugar(R.drawable.foto_edif_501, "JuanGris (Lucía Estévez)", "CC BY-SA 3.0"),
        // Aportadas por el equipo (con permiso de sus autores)
        "aula_viva_saberes" to FotoLugar(R.drawable.foto_aula_viva_saberes, "Equipo NachoQuest", fuente = null),
        "edif_301" to FotoLugar(R.drawable.foto_edif_301, "Andrés Felipe Castaño Jiménez", fuente = null),
        "edif_305" to FotoLugar(R.drawable.foto_edif_305, "Juan Sebastián Silva", fuente = null),
        "edif_861" to FotoLugar(R.drawable.foto_edif_861, "Equipo NachoQuest", fuente = null),
        "edif_201" to FotoLugar(R.drawable.foto_edif_201, "Equipo NachoQuest", fuente = null),
        "edif_225" to FotoLugar(R.drawable.foto_edif_225, "Equipo NachoQuest", fuente = null),
        "edif_214" to FotoLugar(R.drawable.foto_edif_214, "Equipo NachoQuest", fuente = null),
        "edif_217" to FotoLugar(R.drawable.foto_edif_217, "Equipo NachoQuest", fuente = null),
        "edif_224" to FotoLugar(R.drawable.foto_edif_224, "Andrés Felipe Castaño Jiménez", fuente = null),
        "edif_471" to FotoLugar(R.drawable.foto_edif_471, "Brandon Pinto", fuente = null)
    )

    fun dePunto(puntoId: String): FotoLugar? = fotos[puntoId]
}
