package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class JefaturaLiquidacionesRepositoryImpl(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : JefaturaLiquidacionesRepository {

    private val bajasRef = db.collection("bajas_liquidaciones")
    private val usuariosRef = db.collection("usuarios")

    val currentJefeUser: String
        get() = auth.currentUser?.email ?: auth.currentUser?.displayName ?: "Jefatura"

    override fun observarLiquidacionesJefatura(): Flow<List<SolicitudBajaLiquidacion>> = callbackFlow {
        val listener = bajasRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                if (doc.id == "seed_placeholder") return@mapNotNull null
                try {
                    doc.toObject(SolicitudBajaLiquidacion::class.java)?.copy(id = doc.id)
                } catch (_: Exception) {
                    null
                }
            }?.sortedByDescending { it.fechaSolicitud } ?: emptyList()

            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun darConformidadBaja(
        solicitud: SolicitudBajaLiquidacion,
        jefeEmailNombre: String
    ): Result<Unit> = runCatching {
        if (solicitud.tieneDeuda || solicitud.saldoPendiente > 0.0) {
            throw IllegalStateException("No se puede dar conformidad porque la cuenta registra deudas pendientes.")
        }

        val batch = db.batch()

        val bajaDocRef = bajasRef.document(solicitud.id)
        val datosBaja = mapOf(
            "estado" to "aprobado",
            "aprobadoJefaturaPor" to jefeEmailNombre.ifBlank { currentJefeUser },
            "fechaAprobacionJefatura" to System.currentTimeMillis()
        )
        batch.update(bajaDocRef, datosBaja)

        if (solicitud.socioId.isNotBlank()) {
            val socioRef = usuariosRef.document(solicitud.socioId)
            batch.update(socioRef, mapOf("estado" to "baja"))
        } else if (solicitud.dni.isNotBlank()) {
            val q = usuariosRef.whereEqualTo("dni", solicitud.dni).limit(1).get().await()
            if (!q.isEmpty) {
                val docRef = q.documents[0].reference
                batch.update(docRef, mapOf("estado" to "baja"))
            }
        }

        batch.commit().await()
    }

    override suspend fun observarLiquidacion(
        solicitudId: String,
        observacion: String
    ): Result<Unit> = runCatching {
        require(solicitudId.isNotBlank()) { "ID de solicitud inválido" }
        require(observacion.isNotBlank()) { "La observación de Jefatura es obligatoria" }

        bajasRef.document(solicitudId).update(
            mapOf(
                "estado" to "observado",
                "observacionJefatura" to observacion.trim()
            )
        ).await()
    }
}
