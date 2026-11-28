package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.ReclamoConsulta
import kotlinx.coroutines.flow.Flow

interface ReclamosRepository {
    val currentUserId: String?
    val currentUserEmail: String?
    fun observarReclamosSocio(socioId: String): Flow<List<ReclamoConsulta>>
    fun observarTodosReclamos(): Flow<List<ReclamoConsulta>>
    suspend fun crearReclamoConsulta(reclamo: ReclamoConsulta): Result<Unit>
    suspend fun obtenerDatosSocioActual(userId: String): Map<String, String>
    suspend fun marcarEnRevision(id: String): Result<Unit>
    suspend fun responderReclamo(id: String, respuesta: String, atendidoPor: String): Result<Unit>
}
