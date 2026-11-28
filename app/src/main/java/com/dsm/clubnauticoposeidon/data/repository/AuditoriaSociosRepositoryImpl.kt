package com.dsm.clubnauticoposeidon.data.repository

import com.dsm.clubnauticoposeidon.model.AuditoriaSocioItem
import com.dsm.clubnauticoposeidon.model.DetalleAuditoriaSocio
import com.dsm.clubnauticoposeidon.model.Embarcacion
import com.dsm.clubnauticoposeidon.model.EventoAuditoria
import com.dsm.clubnauticoposeidon.model.SolicitudBajaLiquidacion
import com.dsm.clubnauticoposeidon.ui.screens.zarpe.SolicitudZarpe
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuditoriaSociosRepositoryImpl(
    db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AuditoriaSociosRepository {

    private val usuariosRef = db.collection("usuarios")
    private val embarcacionesRef = db.collection("embarcaciones")
    private val zarpesRef = db.collection("zarpes")
    private val bajasRef = db.collection("bajas_liquidaciones")

    override fun observarSociosAuditables(): Flow<List<AuditoriaSocioItem>> = callbackFlow {
        val listener = usuariosRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            val lista = snapshot?.documents?.mapNotNull { doc ->
                val rol = doc.getString("rol")?.trim()?.lowercase() ?: ""
                val esSocio = rol == "socio" || rol == "aprobado"
                if (!esSocio) return@mapNotNull null

                val id = doc.id
                val nombre = doc.getString("nombre") ?: ""
                val apellidos = doc.getString("apellidos") ?: ""
                val nombreCompleto = if (nombre.isBlank() && apellidos.isBlank()) "Socio ${doc.getString("dni") ?: ""}" else "$nombre $apellidos".trim()
                val dni = doc.getString("dni") ?: ""
                val correo = doc.getString("correo") ?: ""
                val telefono = doc.getString("telefono") ?: ""
                val estadoSocio = doc.getString("estado") ?: "activo"
                val fechaReg = doc.getLong("fechaRegistro") ?: System.currentTimeMillis()

                AuditoriaSocioItem(
                    socioId = id,
                    nombreCompleto = nombreCompleto,
                    dni = dni,
                    correo = correo,
                    telefono = telefono,
                    estadoSocio = estadoSocio,
                    fechaRegistro = fechaReg
                )
            } ?: emptyList()

            trySend(lista)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun cargarExpedienteSocio(socioItem: AuditoriaSocioItem): Result<DetalleAuditoriaSocio> = runCatching {
        // 1. Consultar embarcaciones del socio (por dni)
        val navesSnap = embarcacionesRef.whereEqualTo("dni_socio", socioItem.dni).get().await()
        val naves = navesSnap.documents.mapNotNull { doc ->
            doc.toObject(Embarcacion::class.java)?.copy(id = doc.id)
        }

        // 2. Consultar zarpes del socio (por socioId o dni)
        val zarpesSnap = zarpesRef.whereEqualTo("socioId", socioItem.socioId).get().await()
        val zarpes = zarpesSnap.documents.mapNotNull { doc ->
            doc.toObject(SolicitudZarpe::class.java)?.copy(id = doc.id)
        }.sortedByDescending { it.fechaSolicitud }

        val ultimoZarpe = zarpes.firstOrNull()

        // 3. Consultar solicitud de baja (por dni o socioId)
        val bajaSnap = bajasRef.whereEqualTo("dni", socioItem.dni).get().await()
        val solicitudBaja = bajaSnap.documents.mapNotNull { doc ->
            doc.toObject(SolicitudBajaLiquidacion::class.java)?.copy(id = doc.id)
        }.maxByOrNull { it.fechaSolicitud }

        // 4. Construir Línea de Tiempo de Eventos Náuticos y Administrativos
        val eventos = mutableListOf<EventoAuditoria>()

        if (socioItem.fechaRegistro > 0) {
            eventos.add(
                EventoAuditoria(
                    titulo = "Ingreso al Club",
                    descripcion = "Registro oficial de membresía como Socio Titular",
                    fecha = socioItem.fechaRegistro,
                    tipo = "registro"
                )
            )
        }

        naves.forEach { nave ->
            eventos.add(
                EventoAuditoria(
                    titulo = "Registro de Nave",
                    descripcion = "Matrícula ${nave.matricula} (${nave.nombreNave}) - Tipo: ${nave.tipo}",
                    fecha = socioItem.fechaRegistro + 1000,
                    tipo = "info"
                )
            )
        }

        zarpes.take(5).forEach { z ->
            eventos.add(
                EventoAuditoria(
                    titulo = "Zarpe Registrado (${z.estado.uppercase()})",
                    descripcion = "Destino: ${z.destino} | Nave: ${z.embarcacionNombre}",
                    fecha = z.fechaSolicitud,
                    tipo = "zarpe"
                )
            )
        }

        if (solicitudBaja != null) {
            eventos.add(
                EventoAuditoria(
                    titulo = "Solicitud de Baja (${solicitudBaja.estado.uppercase()})",
                    descripcion = "Motivo: ${solicitudBaja.motivo}",
                    fecha = solicitudBaja.fechaSolicitud,
                    tipo = "baja"
                )
            )
            if (solicitudBaja.fechaAprobacionJefatura > 0) {
                eventos.add(
                    EventoAuditoria(
                        titulo = "Conformidad de Jefatura",
                        descripcion = "Aprobado por: ${solicitudBaja.aprobadoJefaturaPor}",
                        fecha = solicitudBaja.fechaAprobacionJefatura,
                        tipo = "baja"
                    )
                )
            }
        }

        val eventosOrdenados = eventos.sortedByDescending { it.fecha }

        val socioActualizado = socioItem.copy(
            estadoBajaSolicitud = solicitudBaja?.estado,
            totalEmbarcaciones = naves.size,
            totalZarpes = zarpes.size
        )

        DetalleAuditoriaSocio(
            socio = socioActualizado,
            embarcaciones = naves,
            ultimoZarpe = ultimoZarpe,
            solicitudBaja = solicitudBaja,
            lineaTiempoEventos = eventosOrdenados
        )
    }
}
