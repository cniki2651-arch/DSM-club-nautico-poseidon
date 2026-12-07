package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.ReclamoConsulta
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReclamosRepositoryImpl(
    db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ReclamosRepository {

    private val ref = db.collection("reclamos_consultas")
    private val usuariosRef = db.collection("usuarios")

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override val currentUserEmail: String?
        get() = auth.currentUser?.email ?: auth.currentUser?.displayName

    override fun observarReclamosSocio(socioId: String): Flow<List<ReclamoConsulta>> = callbackFlow {
        if (socioId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = ref.whereEqualTo("socioId", socioId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(ReclamoConsulta::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }?.sortedByDescending { it.fechaCreacion } ?: emptyList()

                trySend(lista)
            }
        awaitClose { listener.remove() }
    }

    override fun observarTodosReclamos(): Flow<List<ReclamoConsulta>> = callbackFlow {
        val listener = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                if (doc.id == "seed_placeholder") return@mapNotNull null
                try {
                    doc.toObject(ReclamoConsulta::class.java)?.copy(id = doc.id)
                } catch (_: Exception) {
                    null
                }
            }?.sortedByDescending { it.fechaCreacion } ?: emptyList()

            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun crearReclamoConsulta(reclamo: ReclamoConsulta): Result<Unit> = runCatching {
        val docRef = if (reclamo.id.isNotBlank()) ref.document(reclamo.id) else ref.document()
        val datos = hashMapOf(
            "socioId" to reclamo.socioId,
            "socioNombre" to reclamo.socioNombre,
            "documento" to reclamo.documento,
            "correo" to reclamo.correo.trim().lowercase(),
            "tipo" to reclamo.tipo,
            "categoria" to reclamo.categoria,
            "asunto" to reclamo.asunto,
            "descripcion" to reclamo.descripcion,
            "estado" to "pendiente",
            "fechaCreacion" to if (reclamo.fechaCreacion > 0) reclamo.fechaCreacion else System.currentTimeMillis(),
            "respuestaSecretaria" to "",
            "atendidoPor" to "",
            "fechaRespuesta" to 0L
        )
        docRef.set(datos).await()
    }

    override suspend fun obtenerDatosSocioActual(userId: String): Map<String, String> {
        return try {
            val doc = usuariosRef.document(userId).get().await()
            val nombre = doc.getString("nombre") ?: ""
            val apellidos = doc.getString("apellidos") ?: ""
            val nombreCompleto = if (nombre.isBlank() && apellidos.isBlank()) "Socio" else "$nombre $apellidos".trim()
            val dni = doc.getString("dni") ?: ""
            val correo = doc.getString("correo") ?: auth.currentUser?.email ?: ""
            mapOf("nombreCompleto" to nombreCompleto, "dni" to dni, "correo" to correo)
        } catch (_: Exception) {
            mapOf("nombreCompleto" to "Socio", "dni" to "", "correo" to (auth.currentUser?.email ?: ""))
        }
    }

    override suspend fun marcarEnRevision(id: String): Result<Unit> = runCatching {
        require(id.isNotBlank()) { "ID de reclamo inválido" }
        ref.document(id).update("estado", "en_revision").await()
    }

    override suspend fun responderReclamo(id: String, respuesta: String, atendidoPor: String): Result<Unit> = runCatching {
        require(id.isNotBlank()) { "ID de reclamo inválido" }
        require(respuesta.isNotBlank()) { "La respuesta de Secretaría no puede estar vacía" }

        val updates = mapOf(
            "estado" to "atendido",
            "respuestaSecretaria" to respuesta.trim(),
            "atendidoPor" to atendidoPor.ifBlank { currentUserEmail ?: "Secretaría" },
            "fechaRespuesta" to System.currentTimeMillis()
        )
        ref.document(id).update(updates).await()
    }
}
