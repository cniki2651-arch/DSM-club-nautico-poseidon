package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.Embarcacion
import com.dsm.clubnauticoposeidon.model.EvaluacionAveria
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AveriasRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val coleccionReportes = firestore.collection("reportes_averias")
    private val coleccionEmbarcaciones = firestore.collection("embarcaciones")

    suspend fun guardarReporte(reporte: EvaluacionAveria): String {
        val user = auth.currentUser
        val email = user?.email.orEmpty()
        val uid = user?.uid.orEmpty()

        val reporteAjustado = reporte.copy(
            operarioEmail = email,
            operarioUid = uid,
            fechaRegistro = System.currentTimeMillis()
        )

        val docRef = coleccionReportes.add(reporteAjustado).await()

        if (reporte.reporteDanioId.isNotBlank()) {
            try {
                ReporteDanioRepository().vincularEvaluacion(reporte.reporteDanioId, docRef.id)
            } catch (_: Exception) {}
        }

        return docRef.id
    }

    fun observarReportes(): Flow<List<EvaluacionAveria>> = callbackFlow {
        val listener = coleccionReportes
            .orderBy("fecha_registro", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(EvaluacionAveria::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.orEmpty()
                trySend(lista)
            }
        awaitClose { listener.remove() }
    }

    suspend fun obtenerEmbarcaciones(): List<Embarcacion> {
        return try {
            val snapshot = coleccionEmbarcaciones.get().await()
            snapshot.documents.mapNotNull { doc ->
                if (doc.id == "seed_placeholder") return@mapNotNull null
                try {
                    doc.toObject(Embarcacion::class.java)?.copy(id = doc.id)
                } catch (_: Exception) {
                    null
                }
            }.sortedBy { it.nombreNave.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun actualizarEstado(reporteId: String, nuevoEstado: String) {
        coleccionReportes.document(reporteId)
            .update("estado", nuevoEstado)
            .await()
    }
}
