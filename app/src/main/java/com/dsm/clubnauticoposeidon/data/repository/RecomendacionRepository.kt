package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.recomendacion.PedidoHistorico
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

// Lee los pedidos de un módulo para alimentar el motor de recomendaciones (HU11).
// Solo se toma uid_socio, los servicio_id y la fecha; no se usa nada más del pedido.
class RecomendacionRepository {

    private val ref = FirebaseFirestore.getInstance().collection("solicitudes_servicios")

    suspend fun historial(modulo: String): List<PedidoHistorico> {
        val consulta = ref
            .whereEqualTo("modulo", modulo)
            .limit(500)
            .get()
            .await()

        return consulta.documents.mapNotNull { doc ->
            val uid = doc.getString("uid_socio") ?: return@mapNotNull null
            val items = doc.get("items_solicitados") as? List<*> ?: return@mapNotNull null
            val ids = items
                .mapNotNull { (it as? Map<*, *>)?.get("servicio_id") as? String }
                .filter { it.isNotBlank() }
                .distinct()
            if (ids.isEmpty()) return@mapNotNull null

            PedidoHistorico(
                socioUid = uid,
                serviciosIds = ids,
                fechaMillis = doc.getTimestamp("fecha_solicitud")?.toDate()?.time ?: 0L
            )
        }
    }
}