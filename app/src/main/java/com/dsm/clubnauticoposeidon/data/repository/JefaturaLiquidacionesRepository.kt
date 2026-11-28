package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import kotlinx.coroutines.flow.Flow

interface JefaturaLiquidacionesRepository {
    fun observarLiquidacionesJefatura(): Flow<List<SolicitudBajaLiquidacion>>
    suspend fun darConformidadBaja(
        solicitud: SolicitudBajaLiquidacion,
        jefeEmailNombre: String
    ): Result<Unit>
    suspend fun observarLiquidacion(
        solicitudId: String,
        observacion: String
    ): Result<Unit>
}
