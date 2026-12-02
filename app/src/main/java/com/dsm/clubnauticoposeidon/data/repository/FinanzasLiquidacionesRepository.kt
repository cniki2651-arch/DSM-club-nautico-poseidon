package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.FacturaMensual
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import kotlinx.coroutines.flow.Flow

interface FinanzasLiquidacionesRepository {
    fun observarLiquidacionesFinanzas(): Flow<List<SolicitudBajaLiquidacion>>
    suspend fun validarYDerivarAJefatura(
        solicitudId: String,
        montoLiquidacion: Double,
        validadoPor: String
    ): Result<Unit>
    suspend fun registrarDeudaFinanzas(
        solicitudId: String,
        saldoPendiente: Double
    ): Result<Unit>
    suspend fun consultarDeudasRealesSocio(socioId: String, dni: String): Pair<Double, List<FacturaMensual>>
}
