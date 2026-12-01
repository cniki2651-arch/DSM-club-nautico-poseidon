package com.dsm.clubnauticoposeidon.data.repository

import android.content.Context
import android.util.Log
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.local.dao.CatalogoDao
import com.dsm.clubnauticoposeidon.data.local.entity.CategoriaServicioEntity
import com.dsm.clubnauticoposeidon.data.local.entity.ServicioEntity
import com.dsm.clubnauticoposeidon.model.Plato
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.Normalizer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Menú de cada módulo (catering, limpieza...) desde Firestore, con copia en Room (HU06):
 *  - Mientras Firestore no responde (o no hay conexión) se muestra lo guardado en el celular.
 *  - Cada vez que Firestore entrega datos reales, la copia local se actualiza.
 * Si [context] es null funciona como antes, solo con Firestore.
 */
class CatalogoRepository(private val context: Context? = null) {

    private val ref = FirebaseFirestore.getInstance().collection("catalogo_servicios")

    fun observarPlatos(modulo: String): Flow<List<Plato>> = callbackFlow {
        val dao = context?.let { AppDatabase.get(it).catalogoDao() }
        val nubeLista = AtomicBoolean(false)

        // 1) Lo guardado en el celular, solo hasta que llegue algo de Firestore
        val trabajoLocal = dao?.let { d ->
            launch {
                combine(d.observarPorModulo(modulo), d.observarCategorias()) { servicios, categorias ->
                    val nombres = categorias.associate { it.id to it.nombre }
                    servicios.map { it.aPlato(nombres[it.categoriaId].orEmpty()) }
                }.collect { locales ->
                    if (!nubeLista.get() && locales.isNotEmpty()) trySend(locales)
                }
            }
        }

        // 2) Firestore
        val escucha = ref
            .whereEqualTo("modulo", modulo)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CATALOGO_REPO", "Error leyendo catálogo de $modulo", error)
                    // Con copia local se sigue mostrando; sin ella se avisa del error
                    if (dao == null) {
                        close(error)
                    } else {
                        launch { if (dao.observarPorModulo(modulo).first().isEmpty()) close(error) }
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val platos = snapshot.toObjects(Plato::class.java).filter { it.disponible }
                val deCache = snapshot.metadata.isFromCache

                // Sin conexión y sin nada en la caché de Firestore: se deja lo que haya en Room
                if (deCache && platos.isEmpty()) return@addSnapshotListener

                nubeLista.set(true)
                trySend(platos)
                if (dao != null && !deCache) {
                    launch(Dispatchers.IO) { espejar(dao, modulo, platos) }
                }
            }

        awaitClose {
            escucha.remove()
            trabajoLocal?.cancel()
        }
    }

    /** Deja la copia local igual a lo que hay en Firestore para ese módulo. */
    private suspend fun espejar(dao: CatalogoDao, modulo: String, platos: List<Plato>) {
        try {
            val vigentes = platos.filter { it.id.isNotBlank() }
            if (vigentes.isEmpty()) {
                dao.borrarServiciosDelModulo(modulo)
            } else {
                // Primero las categorías y luego los servicios (clave foránea)
                dao.guardarCategorias(
                    vigentes.map { it.categoria.nombreCategoria() }.distinct().map { nombre ->
                        CategoriaServicioEntity(id = idCategoria(modulo, nombre), nombre = nombre)
                    }
                )
                dao.guardarServicios(vigentes.map { it.aEntidad() })
                dao.borrarServiciosObsoletos(modulo, vigentes.map { it.id })
            }
            dao.borrarCategoriasHuerfanas()
        } catch (e: Exception) {
            Log.e("CATALOGO_REPO", "No se pudo guardar el catálogo local de $modulo", e)
        }
    }
}

// ───────────────────────── Conversiones Plato <-> Room ─────────────────────────

private fun String.nombreCategoria(): String = ifBlank { "General" }

/** Id estable de la categoría dentro de un módulo: "catering_bebidas". */
private fun idCategoria(modulo: String, categoria: String): String {
    val limpio = Normalizer.normalize(categoria.nombreCategoria(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
    return "${modulo}_$limpio"
}

private fun Plato.aEntidad() = ServicioEntity(
    id = id,
    categoriaId = idCategoria(modulo, categoria),
    nombre = nombre,
    descripcion = descripcion,
    precio = precio,
    modulo = modulo,
    imagen = imagen,
    preciosJson = if (precios.isEmpty()) "" else JSONObject(precios).toString()
)

private fun ServicioEntity.aPlato(categoria: String) = Plato(
    id = id,
    nombre = nombre,
    descripcion = descripcion,
    precio = precio,
    categoria = categoria,
    modulo = modulo,
    disponible = true,
    imagen = imagen,
    precios = jsonAPrecios(preciosJson)
)

private fun jsonAPrecios(json: String): Map<String, Double> {
    if (json.isBlank()) return emptyMap()
    return runCatching {
        val obj = JSONObject(json)
        obj.keys().asSequence().associateWith { obj.getDouble(it) }
    }.getOrDefault(emptyMap())
}