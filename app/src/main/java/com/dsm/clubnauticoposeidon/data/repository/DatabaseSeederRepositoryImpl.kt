package com.dsm.clubnauticoposeidon.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class DatabaseSeederRepositoryImpl(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : DatabaseSeederRepository {

    override suspend fun ejecutarSeeder(): Result<Map<String, Int>> = runCatching {
        val userActual = auth.currentUser
        var usedAnonymousAuth = false
        if (userActual == null) {
            auth.signInAnonymously().await()
            usedAnonymousAuth = true
        }

        try {
            val resumenConteo = mutableMapOf<String, Int>()

            // 1. USUARIOS / SOCIOS Y STAFF
            val usuariosRef = db.collection("usuarios")
            val sociosSeed = listOf(
                Pair("seed_socio_01", mapOf("nombre" to "Carlos", "apellidos" to "Mendoza Silva", "dni" to "44556677", "correo" to "carlos@test.com", "telefono" to "987654321", "rol" to "socio", "estado" to "activo", "estado_deuda" to "al_dia", "fechaRegistro" to System.currentTimeMillis() - 864000000L, "id" to FieldValue.delete())),
                Pair("seed_socio_02", mapOf("nombre" to "Lucía", "apellidos" to "Fernández Prada", "dni" to "22334455", "correo" to "lucia@test.com", "telefono" to "912345678", "rol" to "socio", "estado" to "activo", "estado_deuda" to "al_dia", "fechaRegistro" to System.currentTimeMillis() - 500000000L, "id" to FieldValue.delete())),
                Pair("seed_socio_03", mapOf("nombre" to "Mateo", "apellidos" to "Benavides Roa", "dni" to "77889900", "correo" to "mateo@test.com", "telefono" to "945612378", "rol" to "socio", "estado" to "activo", "estado_deuda" to "moroso", "fechaRegistro" to System.currentTimeMillis() - 300000000L, "id" to FieldValue.delete())),
                Pair("seed_admin_secretaria", mapOf("nombre" to "Rosa", "apellidos" to "Secretaría", "dni" to "10000001", "correo" to "secretaria@test.com", "rol" to "secretaria", "estado" to "activo", "id" to FieldValue.delete())),
                Pair("seed_admin_finanzas", mapOf("nombre" to "Andrés", "apellidos" to "Finanzas", "dni" to "10000002", "correo" to "finanzas@test.com", "rol" to "finanzas", "estado" to "activo", "id" to FieldValue.delete())),
                Pair("seed_admin_jefatura", mapOf("nombre" to "Comandante", "apellidos" to "Jefe", "dni" to "10000003", "correo" to "jefe@test.com", "rol" to "jefe", "estado" to "activo", "id" to FieldValue.delete()))
            )
            val batch1 = db.batch()
            sociosSeed.forEach { (docId, datos) ->
                batch1.set(usuariosRef.document(docId), datos, SetOptions.merge())
            }
            batch1.commit().await()
            resumenConteo["usuarios"] = sociosSeed.size

            // 2. SOLICITUDES DE MEMBRESÍA / POSTULANTES
            val solicitudesRef = db.collection("solicitudes_membresia")
            val postulantesSeed = listOf(
                Pair("seed_postulante_01", mapOf("nombre" to "Valeria", "apellidos" to "Ríos Campos", "dni" to "88776655", "correo" to "valeria@test.com", "telefono" to "998877665", "rol" to "postulante", "estado" to "pendiente", "fechaRegistro" to System.currentTimeMillis(), "id" to FieldValue.delete())),
                Pair("seed_postulante_02", mapOf("nombre" to "Diego", "apellidos" to "Alvarado Paz", "dni" to "33445566", "correo" to "diego@test.com", "telefono" to "922334455", "rol" to "postulante", "estado" to "pendiente", "fechaRegistro" to System.currentTimeMillis(), "id" to FieldValue.delete()))
            )
            val batch2 = db.batch()
            postulantesSeed.forEach { (docId, datos) ->
                batch2.set(solicitudesRef.document(docId), datos, SetOptions.merge())
                batch2.set(usuariosRef.document(docId), datos, SetOptions.merge())
            }
            batch2.commit().await()
            resumenConteo["solicitudes_membresia"] = postulantesSeed.size

            // 3. EMBARCACIONES, RADAS Y ASIGNACIONES
            val navesRef = db.collection("embarcaciones")
            val navesSeed = listOf(
                Pair("seed_nave_01", mapOf("matricula" to "PT-001", "nombre_nave" to "Mar de Plata", "eslora" to 35.0, "dni_socio" to "44556677", "tipo" to "yate_mediano", "id" to FieldValue.delete())),
                Pair("seed_nave_02", mapOf("matricula" to "PT-002", "nombre_nave" to "Viento Sur", "eslora" to 42.0, "dni_socio" to "44556677", "tipo" to "yate_grande", "id" to FieldValue.delete())),
                Pair("seed_nave_03", mapOf("matricula" to "PT-003", "nombre_nave" to "Poseidón I", "eslora" to 28.0, "dni_socio" to "22334455", "tipo" to "lancha", "id" to FieldValue.delete()))
            )
            val batch3 = db.batch()
            navesSeed.forEach { (docId, datos) ->
                batch3.set(navesRef.document(docId), datos, SetOptions.merge())
            }

            val radasRef = db.collection("radas")
            for (i in 1..5) {
                val numeroFormateado = i.toString().padStart(2, '0')
                val docId = "seed_rada_$numeroFormateado"
                val codigoLegible = "R-$numeroFormateado"
                val radaData = mapOf(
                    "codigo" to codigoLegible,
                    "muelle" to "Muelle Principal",
                    "estado" to if (i <= 3) "ocupado" else "disponible",
                    "tipo" to "yate_mediano",
                    "id" to FieldValue.delete()
                )
                batch3.set(radasRef.document(docId), radaData, SetOptions.merge())
            }

            val asigRef = db.collection("asignaciones")
            val asigSeed = mapOf("matricula" to "PT-001", "dni_socio" to "44556677", "rada_asignada" to "seed_rada_01", "estado" to "activa", "fecha_ingreso" to "01/11/2026", "fecha_salida" to "31/12/2026", "id" to FieldValue.delete())
            batch3.set(asigRef.document("seed_asig_01"), asigSeed, SetOptions.merge())

            batch3.commit().await()
            resumenConteo["embarcaciones"] = navesSeed.size
            resumenConteo["radas"] = 5

            // 4. FACTURACIÓN MENSUAL Y PAGOS
            val facturasRef = db.collection("facturas_mensuales")
            val facturasSeed = listOf(
                Pair("seed_fac_01", mapOf("numero_factura" to "FAC-202611-001", "socio_uid" to "seed_socio_01", "socio_nombre" to "Carlos Mendoza Silva", "socio_dni" to "44556677", "socio_correo" to "carlos@test.com", "periodo" to "2026-11", "monto_cuota" to 450.0, "monto_radas" to 250.0, "monto_consumos" to 100.0, "subtotal" to 800.0, "total" to 800.0, "estado" to "Pagada", "fecha_emision" to System.currentTimeMillis() - 2592000000L, "id" to FieldValue.delete())),
                Pair("seed_fac_02", mapOf("numero_factura" to "FAC-202611-002", "socio_uid" to "seed_socio_03", "socio_nombre" to "Mateo Benavides Roa", "socio_dni" to "77889900", "socio_correo" to "mateo@test.com", "periodo" to "2026-11", "monto_cuota" to 450.0, "monto_radas" to 250.0, "monto_consumos" to 350.0, "subtotal" to 1050.0, "total" to 1050.0, "estado" to "Pendiente", "fecha_emision" to System.currentTimeMillis() - 1000000000L, "id" to FieldValue.delete()))
            )
            val batch4 = db.batch()
            facturasSeed.forEach { (docId, datos) ->
                batch4.set(facturasRef.document(docId), datos, SetOptions.merge())
            }

            val pagosRef = db.collection("pagos")
            val pagoSeed = mapOf("uid_socio" to "seed_socio_01", "dni_socio" to "44556677", "socio_nombre" to "Carlos Mendoza Silva", "monto" to 800.0, "tipo" to "factura", "estado" to "confirmado", "fecha_pago" to System.currentTimeMillis() - 2000000000L, "id" to FieldValue.delete())
            batch4.set(pagosRef.document("seed_pago_01"), pagoSeed, SetOptions.merge())

            batch4.commit().await()
            resumenConteo["facturas_mensuales"] = facturasSeed.size

            // 5. RECLAMOS Y CONSULTAS
            val reclamosRef = db.collection("reclamos_consultas")
            val reclamosSeed = listOf(
                Pair("seed_rec_01", mapOf("socioId" to "seed_socio_01", "socioNombre" to "Carlos Mendoza Silva", "documento" to "44556677", "correo" to "carlos@test.com", "tipo" to "Consulta", "categoria" to "Facturación y Cuotas", "asunto" to "Duda sobre recargo de rada", "descripcion" to "Quisiera verificar el prorrateo de mi espacio en muelle.", "estado" to "pendiente", "fechaCreacion" to System.currentTimeMillis() - 86400000L, "id" to FieldValue.delete())),
                Pair("seed_rec_02", mapOf("socioId" to "seed_socio_02", "socioNombre" to "Lucía Fernández Prada", "documento" to "22334455", "correo" to "lucia@test.com", "tipo" to "Reclamo", "categoria" to "Servicios del Club", "asunto" to "Demora en suministro de hielo", "descripcion" to "El pedido demoró más de 45 minutos en llegar a embarcación.", "estado" to "en_revision", "fechaCreacion" to System.currentTimeMillis() - 200000000L, "id" to FieldValue.delete())),
                Pair("seed_rec_03", mapOf("socioId" to "seed_socio_01", "socioNombre" to "Carlos Mendoza Silva", "documento" to "44556677", "correo" to "carlos@test.com", "tipo" to "Consulta", "categoria" to "Atención y Secretaría", "asunto" to "Actualización de carnet náutico", "descripcion" to "Ya envié mis documentos, ¿cuándo se actualiza?", "estado" to "atendido", "fechaCreacion" to System.currentTimeMillis() - 400000000L, "respuestaSecretaria" to "Estimado Carlos, su carnet ya fue renovado y está disponible en secretaría.", "atendidoPor" to "secretaria@test.com", "fechaRespuesta" to System.currentTimeMillis() - 200000000L, "id" to FieldValue.delete()))
            )
            val batch5 = db.batch()
            reclamosSeed.forEach { (docId, datos) ->
                batch5.set(reclamosRef.document(docId), datos, SetOptions.merge())
            }
            batch5.commit().await()
            resumenConteo["reclamos_consultas"] = reclamosSeed.size

            // 6. BAJAS Y LIQUIDACIONES
            val bajasRef = db.collection("bajas_liquidaciones")
            val bajasSeed = listOf(
                Pair("seed_baja_01", mapOf("socioId" to "seed_socio_02", "socioNombre" to "Lucía Fernández Prada", "dni" to "22334455", "correo" to "lucia@test.com", "motivo" to "Traslado de ciudad", "estado" to "pendiente_finanzas", "tieneDeuda" to false, "deudaVerificada" to true, "saldoPendiente" to 0.0, "montoLiquidacion" to 0.0, "fechaSolicitud" to System.currentTimeMillis() - 100000000L, "id" to FieldValue.delete())),
                Pair("seed_baja_02", mapOf("socioId" to "seed_socio_03", "socioNombre" to "Mateo Benavides Roa", "dni" to "77889900", "correo" to "mateo@test.com", "motivo" to "Venta de embarcación", "estado" to "pendiente_jefatura", "tieneDeuda" to false, "deudaVerificada" to true, "saldoPendiente" to 0.0, "montoLiquidacion" to 250.0, "validadoFinanzasPor" to "finanzas@test.com", "fechaSolicitud" to System.currentTimeMillis() - 300000000L, "id" to FieldValue.delete()))
            )
            val batch6 = db.batch()
            bajasSeed.forEach { (docId, datos) ->
                batch6.set(bajasRef.document(docId), datos, SetOptions.merge())
            }
            batch6.commit().await()
            resumenConteo["bajas_liquidaciones"] = bajasSeed.size

            // 7. REPORTES DE DAÑOS Y AVERÍAS, TRIPULANTES, ZARPES Y LIMPIEZA DE PLACEHOLDERS
            val danosRef = db.collection("reportes_danio")
            val danosSeed = listOf(
                Pair("seed_danio_01", mapOf("socioId" to "seed_socio_01", "socioNombre" to "Carlos Mendoza Silva", "ubicacion" to "Muelle Principal - Postigo 3", "descripcion" to "Desgaste en la argolla de amarre principal.", "estado" to "pendiente", "fechaReporte" to System.currentTimeMillis() - 150000000L, "id" to FieldValue.delete())),
                Pair("seed_danio_02", mapOf("socioId" to "seed_socio_02", "socioNombre" to "Lucía Fernández Prada", "ubicacion" to "Rada R-02", "descripcion" to "Falla menor en iluminación de baliza.", "estado" to "atendido", "fechaReporte" to System.currentTimeMillis() - 450000000L, "id" to FieldValue.delete()))
            )
            val batch7 = db.batch()
            danosSeed.forEach { (docId, datos) ->
                batch7.set(danosRef.document(docId), datos, SetOptions.merge())
            }

            val averiasRef = db.collection("reportes_averias")
            val averiaSeed = mapOf("nombre_nave" to "Mar de Plata", "matricula" to "PT-001", "gravedad" to "LEVE", "tipo_danio" to "Desgaste", "zonaAfectada" to "Casco", "estado" to "resuelto", "fecha_registro" to System.currentTimeMillis() - 100000000L, "id" to FieldValue.delete())
            batch7.set(averiasRef.document("seed_averia_01"), averiaSeed, SetOptions.merge())

            val tripulantesRef = db.collection("tripulantes")
            val tripulanteSeed = mapOf("nombreCompleto" to "Juan Capitán Pérez", "dni" to "11223344", "numeroLicencia" to "LIC-998877", "cargo" to "Patrón de Yate", "estado" to "autorizado", "id" to FieldValue.delete())
            batch7.set(tripulantesRef.document("seed_tripulante_01"), tripulanteSeed, SetOptions.merge())

            val zarpesRef = db.collection("zarpes")
            val zarpeSeed = mapOf("socioId" to "seed_socio_01", "embarcacionId" to "seed_nave_01", "embarcacionNombre" to "Mar de Plata", "matricula" to "PT-001", "destino" to "Bahía de Paracas", "estado" to "activo", "fechaSolicitud" to System.currentTimeMillis() - 50000000L, "id" to FieldValue.delete())
            batch7.set(zarpesRef.document("seed_zarpe_01"), zarpeSeed, SetOptions.merge())

            // Eliminar de Firestore en la nube cualquier documento 'seed_placeholder' residual
            val coleccionesProductivas = listOf(
                "usuarios", "solicitudes_password", "embarcaciones", "radas",
                "solicitudes_rada", "asignaciones", "zarpes", "tripulantes",
                "catalogo_servicios", "solicitudes_servicios", "facturas_mensuales",
                "pagos", "reportes_danio", "reportes_averias", "reclamos_consultas", "bajas_liquidaciones"
            )
            coleccionesProductivas.forEach { colName ->
                batch7.delete(db.collection(colName).document("seed_placeholder"))
            }

            batch7.commit().await()
            resumenConteo["reportes_danio"] = danosSeed.size

            resumenConteo
        } finally {
            if (usedAnonymousAuth) {
                runCatching { auth.signOut() }
            }
        }
    }
}
