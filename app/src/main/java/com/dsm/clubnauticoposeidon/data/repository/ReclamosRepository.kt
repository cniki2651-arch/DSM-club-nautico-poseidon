package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.ReclamoConsulta
import kotlinx.coroutines.flow.Flow

interface ReclamosRepository {
    val currentUserId: String?
    fun observarReclamosSocio(socioId: String): Flow<List<ReclamoConsulta>>
    suspend fun crearReclamoConsulta(reclamo: ReclamoConsulta): Result<Unit>
    suspend fun obtenerDatosSocioActual(userId: String): Map<String, String>
}
