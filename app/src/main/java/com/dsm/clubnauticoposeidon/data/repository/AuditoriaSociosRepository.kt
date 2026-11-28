package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.AuditoriaSocioItem
import com.dsm.clubnauticoposeidon.model.DetalleAuditoriaSocio
import kotlinx.coroutines.flow.Flow

interface AuditoriaSociosRepository {
    fun observarSociosAuditables(): Flow<List<AuditoriaSocioItem>>
    suspend fun cargarExpedienteSocio(socioItem: AuditoriaSocioItem): Result<DetalleAuditoriaSocio>
}
