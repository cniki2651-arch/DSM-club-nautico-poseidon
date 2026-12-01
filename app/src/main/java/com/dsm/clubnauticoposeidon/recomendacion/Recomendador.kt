package com.dsm.clubnauticoposeidon.recomendacion

import com.dsm.clubnauticoposeidon.model.Plato
import kotlin.math.pow
import kotlin.math.sqrt

enum class TipoRecomendacion { HISTORIAL, COLABORATIVO, POPULAR }

// Un pedido pasado: quién lo hizo, qué servicios (ids del catálogo) y cuándo
data class PedidoHistorico(
    val socioUid: String,
    val serviciosIds: List<String>,
    val fechaMillis: Long
)

data class Recomendacion(
    val plato: Plato,
    val tipo: TipoRecomendacion,
    val motivo: String
)

// HU11 - Motor de sugerencias. Combina tres técnicas, en este orden de prioridad:
//  1) Historial personal: lo que el socio pide seguido y hace poco ("Pídelo otra vez").
//  2) Filtrado colaborativo item-item: similitud de coseno entre servicios sobre la
//     matriz socio x servicio ("Porque pediste X").
//  3) Arranque en frío: el servicio más popular de cada categoría.
object Recomendador {

    private const val MAX_TOTAL = 5
    private const val MAX_HISTORIAL = 2
    private const val MAX_COLABORATIVO = 2
    private const val VIDA_MEDIA_DIAS = 30.0   // un pedido de hace 30 días pesa la mitad
    private const val DIA_MS = 86_400_000.0

    fun recomendar(
        socioUid: String,
        platos: List<Plato>,               // solo los disponibles del módulo
        historial: List<PedidoHistorico>,
        ahora: Long = System.currentTimeMillis()
    ): List<Recomendacion> {
        // Solo se puede recomendar lo que tiene id de catálogo
        val porId = platos.filter { it.id.isNotBlank() }.associateBy { it.id }
        if (porId.isEmpty()) return emptyList()

        // Matriz socio x servicio (vectores binarios: ¿el socio pidió el servicio?)
        val usuariosPorServicio = mutableMapOf<String, MutableSet<String>>()
        historial.forEach { pedido ->
            pedido.serviciosIds.forEach { id ->
                usuariosPorServicio.getOrPut(id) { mutableSetOf() }.add(pedido.socioUid)
            }
        }

        // Puntaje personal con peso por antigüedad
        val puntajePersonal = mutableMapOf<String, Double>()
        historial.filter { it.socioUid == socioUid }.forEach { pedido ->
            val dias = (ahora - pedido.fechaMillis).coerceAtLeast(0L) / DIA_MS
            val peso = 0.5.pow(dias / VIDA_MEDIA_DIAS)
            pedido.serviciosIds.forEach { id ->
                puntajePersonal[id] = (puntajePersonal[id] ?: 0.0) + peso
            }
        }

        val resultado = LinkedHashMap<String, Recomendacion>()
        fun agregar(r: Recomendacion) {
            if (resultado.size < MAX_TOTAL && r.plato.id !in resultado) resultado[r.plato.id] = r
        }

        // 1) Historial personal
        puntajePersonal.entries
            .sortedByDescending { it.value }
            .mapNotNull { porId[it.key] }
            .take(MAX_HISTORIAL)
            .forEach { agregar(Recomendacion(it, TipoRecomendacion.HISTORIAL, "Pídelo otra vez")) }

        // 2) Filtrado colaborativo: servicios que el socio aún no pidió
        if (puntajePersonal.isNotEmpty()) {
            data class Candidato(val plato: Plato, val puntaje: Double, val origen: String?)

            val candidatos = porId.values
                .filter { it.id !in puntajePersonal }
                .map { candidato ->
                    var suma = 0.0
                    var mejorSim = 0.0
                    var mejorOrigen: String? = null
                    puntajePersonal.keys.forEach { idPedido ->
                        val sim = similitud(idPedido, candidato.id, usuariosPorServicio)
                        suma += sim
                        val nombre = porId[idPedido]?.nombre
                        if (nombre != null && sim > mejorSim) {
                            mejorSim = sim
                            mejorOrigen = nombre
                        }
                    }
                    Candidato(candidato, suma, mejorOrigen)
                }
                .filter { it.puntaje > 0.0 }
                .sortedByDescending { it.puntaje }
                .take(MAX_COLABORATIVO)

            candidatos.forEach {
                val motivo = it.origen?.let { o -> "Porque pediste $o" }
                    ?: "Lo piden socios como tú"
                agregar(Recomendacion(it.plato, TipoRecomendacion.COLABORATIVO, motivo))
            }
        }

        // 3) Arranque en frío / relleno: el más popular de cada categoría
        porId.values
            .groupBy { it.categoria }
            .mapNotNull { (_, lista) ->
                lista.maxByOrNull { usuariosPorServicio[it.id]?.size ?: 0 }
                    ?.takeIf { (usuariosPorServicio[it.id]?.size ?: 0) > 0 }
            }
            .sortedByDescending { usuariosPorServicio[it.id]?.size ?: 0 }
            .forEach { agregar(Recomendacion(it, TipoRecomendacion.POPULAR, "Popular en ${it.categoria}")) }

        return resultado.values.toList()
    }

    // Coseno entre dos vectores binarios de socios: |A ∩ B| / sqrt(|A| · |B|)
    private fun similitud(
        a: String,
        b: String,
        usuariosPorServicio: Map<String, Set<String>>
    ): Double {
        val ua = usuariosPorServicio[a] ?: return 0.0
        val ub = usuariosPorServicio[b] ?: return 0.0
        val comunes = ua.count { it in ub }
        if (comunes == 0) return 0.0
        return comunes / sqrt(ua.size.toDouble() * ub.size.toDouble())
    }
}