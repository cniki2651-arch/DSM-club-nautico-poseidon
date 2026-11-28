package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.dsm.clubnauticoposeidon.model.UsuarioGestion
import kotlinx.coroutines.flow.Flow

interface SecretariaBajasRepository {
    fun observarSolicitudesBaja(): Flow<List<SolicitudBajaLiquidacion>>
    suspend fun crearSolicitudBaja(solicitud: SolicitudBajaLiquidacion): Result<Unit>
    suspend fun verificarDeudaSocio(dni: String): Pair<Boolean, Double>
    suspend fun actualizarEstadoDeuda(
        solicitudId: String,
        tieneDeuda: Boolean,
        deudaVerificada: Boolean,
        saldoPendiente: Double,
        nuevoEstado: String
    ): Result<Unit>
    suspend fun buscarSocios(query: String): List<UsuarioGestion>
}
