package com.dsm.clubnauticoposeidon.data.local

import com.dsm.clubnauticoposeidon.data.local.entity.SocioEntity
import com.google.firebase.firestore.DocumentSnapshot

/**
 * Convierte un documento de "usuarios" (Firestore) en la fila local del socio (Room).
 *
 * Campos reales de Firestore: nombre, apellidos, correo, dni, clasificacion, estado, estado_deuda.
 * OJO: guardarSocio() es @Upsert y reemplaza la fila COMPLETA. Todo el que guarde un socio debe usar
 * esta función, para no dejar campos vacíos ni borrar los que ya estaban.
 */
fun DocumentSnapshot.aSocioEntity(): SocioEntity {
    val nombre = getString("nombre").orEmpty()
    val apellidos = getString("apellidos").orEmpty()

    // Provisional: la HU13 (control de morosidad) será quien decida de forma definitiva el estado y el bloqueo
    val moroso = getString("estado_deuda").orEmpty().equals("moroso", ignoreCase = true)

    return SocioEntity(
        uid = id,
        dni = getString("dni").orEmpty(),
        nombres = "$nombre $apellidos".trim(),   // la columna se llama 'nombres' pero guarda el nombre completo
        correo = getString("correo").orEmpty(),
        estadoSocio = if (moroso) "moroso" else "habil",
        tipoSocio = getString("clasificacion").orEmpty(),   // "socio pagador", etc.
        bloqueadoZarpe = moroso,
        qrData = id                                  // el QR lleva solo el uid; los datos se consultan al escanear
    )
}