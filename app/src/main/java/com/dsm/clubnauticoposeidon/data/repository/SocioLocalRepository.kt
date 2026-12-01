package com.dsm.clubnauticoposeidon.data.repository

import android.util.Log
import android.content.Context
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.local.aSocioEntity
import com.dsm.clubnauticoposeidon.data.local.entity.SocioEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

/**
 * Copia local (Room) del perfil del socio, para ver su credencial sin internet (HU03).
 * Úsala al iniciar sesión y al abrir el perfil o la credencial: llama a [completarPerfil].
 */
class SocioLocalRepository(context: Context) {

    private val db = AppDatabase.get(context.applicationContext)
    private val firestore = FirebaseFirestore.getInstance()

    // La pantalla lee siempre de Room, así también funciona sin internet
    fun observar(uid: String): Flow<SocioEntity?> = db.socioDao().observarSocio(uid)

    /**
     * Descarga el perfil desde 'usuarios' y deja la fila local completa (nombre, correo, tipo, QR).
     * Sin conexión no cambia nada y conserva lo que ya haya. Devuelve true si se actualizó.
     */
    suspend fun completarPerfil(uid: String): Boolean = try {
        val documento = firestore.collection("usuarios").document(uid).get().await()
        if (documento.exists()) {
            db.socioDao().guardarSocio(documento.aSocioEntity(uid))
            true
        } else {
            false
        }
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.e("SOCIO_LOCAL", "No se pudo actualizar el perfil local", e)
        false
    }

    /**
     * Crea una fila mínima SOLO si no existe (las claves foráneas de consumos y embarcaciones la exigen).
     * Nunca pisa una fila existente.
     */
    suspend fun asegurarExiste(uid: String, dni: String = "", correo: String = "") {
        if (db.socioDao().obtenerSocio(uid) == null) {
            db.socioDao().guardarSocio(SocioEntity(uid = uid, dni = dni, correo = correo))
        }
    }
}