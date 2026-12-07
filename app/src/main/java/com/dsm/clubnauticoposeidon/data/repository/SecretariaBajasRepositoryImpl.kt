package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SecretariaBajasRepositoryImpl(
    db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SecretariaBajasRepository {

    private val bajasRef = db.collection("bajas_liquidaciones")
    private val usuariosRef = db.collection("usuarios")

    override fun observarSolicitudesBaja(): Flow<List<SolicitudBajaLiquidacion>> = callbackFlow {
        val listener = bajasRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                val item = runCatching { doc.toObject(SolicitudBajaLiquidacion::class.java) }.getOrNull()
                item?.copy(id = doc.id)
            }?.sortedByDescending { it.fechaSolicitud } ?: emptyList()

            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun crearSolicitudBaja(solicitud: SolicitudBajaLiquidacion): Result<Unit> = runCatching {
        // Validación anti-duplicados previa en Firestore
        val queryDni = bajasRef.whereEqualTo("dni", solicitud.dni).get().await()
        val yaExistePorDni = queryDni.documents.any { doc ->
            val estado = doc.getString("estado")?.trim()?.lowercase() ?: ""
            estado != "rechazado"
        }
        if (yaExistePorDni) {
            throw IllegalStateException("Este socio ya cuenta con una solicitud de baja registrada y activa.")
        }

        if (solicitud.socioId.isNotBlank()) {
            val queryId = bajasRef.whereEqualTo("socioId", solicitud.socioId).get().await()
            val yaExistePorId = queryId.documents.any { doc ->
                val estado = doc.getString("estado")?.trim()?.lowercase() ?: ""
                estado != "rechazado"
            }
            if (yaExistePorId) {
                throw IllegalStateException("Este socio ya cuenta con una solicitud de baja registrada y activa.")
            }
        }

        val docRef = if (solicitud.id.isNotBlank()) bajasRef.document(solicitud.id) else bajasRef.document()
        val datos = hashMapOf(
            "socioId" to solicitud.socioId,
            "socioNombre" to solicitud.socioNombre,
            "dni" to solicitud.dni,
            "correo" to solicitud.correo.trim().lowercase(),
            "motivo" to solicitud.motivo,
            "fechaSolicitud" to if (solicitud.fechaSolicitud > 0) solicitud.fechaSolicitud else System.currentTimeMillis(),
            "estado" to "pendiente_finanzas",
            "tieneDeuda" to solicitud.tieneDeuda,
            "deudaVerificada" to solicitud.deudaVerificada,
            "saldoPendiente" to solicitud.saldoPendiente,
            "montoLiquidacion" to solicitud.montoLiquidacion,
            "validadoFinanzasPor" to solicitud.validadoFinanzasPor,
            "observaciones" to solicitud.observaciones
        )
        docRef.set(datos).await()
    }

    override suspend fun verificarDeudaSocio(dni: String): Pair<Boolean, Double> {
        val result = usuariosRef.whereEqualTo("dni", dni).limit(1).get().await()
        if (result.isEmpty) return Pair(false, 0.0)

        val doc = result.documents[0]
        val estadoDeuda = doc.getString("estado_deuda") ?: "al_dia"
        val clasificacion = doc.getString("clasificacion") ?: ""
        val saldo = doc.getDouble("saldoPendiente") ?: doc.getDouble("montoDeuda") ?: 0.0

        val tieneDeuda = estadoDeuda == "moroso" ||
                clasificacion == "socio renuente a pago" ||
                saldo > 0.0

        val montoFinal = if (tieneDeuda && saldo <= 0.0) 150.0 else saldo
        return Pair(tieneDeuda, montoFinal)
    }

    override suspend fun actualizarEstadoDeuda(
        solicitudId: String,
        tieneDeuda: Boolean,
        deudaVerificada: Boolean,
        saldoPendiente: Double,
        nuevoEstado: String
    ): Result<Unit> = runCatching {
        bajasRef.document(solicitudId).update(
            mapOf(
                "tieneDeuda" to tieneDeuda,
                "deudaVerificada" to deudaVerificada,
                "saldoPendiente" to saldoPendiente,
                "estado" to nuevoEstado
            )
        ).await()
    }

    override suspend fun buscarSocios(query: String): List<UsuarioGestion> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()

        return try {
            val bajasSnap = bajasRef.get().await()
            val dnisConBajaActiva = bajasSnap.documents.mapNotNull { doc ->
                val estado = doc.getString("estado")?.trim()?.lowercase() ?: ""
                if (estado != "rechazado") doc.getString("dni") else null
            }.toSet()

            val socioIdsConBajaActiva = bajasSnap.documents.mapNotNull { doc ->
                val estado = doc.getString("estado")?.trim()?.lowercase() ?: ""
                if (estado != "rechazado") doc.getString("socioId") else null
            }.toSet()

            val snapshot = usuariosRef.get().await()
            snapshot.documents.mapNotNull { doc ->
                runCatching { doc.toObject(UsuarioGestion::class.java)?.copy(id = doc.id) }.getOrNull()
            }.filter { u ->
                val esSocio = u.rol == "socio" || u.rol == "aprobado"
                val activo = u.estado.lowercase() != "baja" && u.estado.lowercase() != "inactivo"
                val sinBajaActiva = u.dni !in dnisConBajaActiva && u.id !in socioIdsConBajaActiva
                val coincideQuery = u.dni.lowercase().contains(q) ||
                        u.nombreCompleto.lowercase().contains(q) ||
                        u.correo.lowercase().contains(q)
                esSocio && activo && sinBajaActiva && coincideQuery
            }.take(5)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
