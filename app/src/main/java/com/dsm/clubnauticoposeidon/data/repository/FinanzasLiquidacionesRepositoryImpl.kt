package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FinanzasLiquidacionesRepositoryImpl(
    db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : FinanzasLiquidacionesRepository {

    private val bajasRef = db.collection("bajas_liquidaciones")

    val currentUserEmail: String?
        get() = auth.currentUser?.email ?: auth.currentUser?.displayName

    override fun observarLiquidacionesFinanzas(): Flow<List<SolicitudBajaLiquidacion>> = callbackFlow {
        val listener = bajasRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(SolicitudBajaLiquidacion::class.java)?.copy(id = doc.id)
            }?.sortedByDescending { it.fechaSolicitud } ?: emptyList()

            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun validarYDerivarAJefatura(
        solicitudId: String,
        montoLiquidacion: Double,
        validadoPor: String
    ): Result<Unit> = runCatching {
        require(solicitudId.isNotBlank()) { "ID de solicitud inválido" }

        val updates = mapOf(
            "estado" to "pendiente_jefatura",
            "tieneDeuda" to false,
            "saldoPendiente" to 0.0,
            "montoLiquidacion" to montoLiquidacion,
            "validadoFinanzasPor" to validadoPor.ifBlank { currentUserEmail ?: "Finanzas" }
        )
        bajasRef.document(solicitudId).update(updates).await()
    }

    override suspend fun registrarDeudaFinanzas(
        solicitudId: String,
        saldoPendiente: Double
    ): Result<Unit> = runCatching {
        require(solicitudId.isNotBlank()) { "ID de solicitud inválido" }
        require(saldoPendiente > 0.0) { "El saldo pendiente debe ser mayor a 0" }

        val updates = mapOf(
            "estado" to "con_deuda",
            "tieneDeuda" to true,
            "saldoPendiente" to saldoPendiente
        )
        bajasRef.document(solicitudId).update(updates).await()
    }
}
