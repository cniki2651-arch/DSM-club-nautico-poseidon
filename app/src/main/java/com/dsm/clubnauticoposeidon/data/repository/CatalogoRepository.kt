package com.dsm.clubnauticoposeidon.data.repository

import android.content.Context
import android.util.Log
import com.dsm.clubnauticoposeidon.data.local.AppDatabase
import com.dsm.clubnauticoposeidon.data.local.aIdCategoria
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
import java.util.concurrent.atomic.AtomicBoolean

class CatalogoRepository(private val context: Context? = null) {

    private val ref = FirebaseFirestore.getInstance().collection("catalogo_servicios")

    fun observarPlatos(modulo: String): Flow<List<Plato>> = callbackFlow {
        val dao = context?.let { AppDatabase.get(it).catalogoDao() }
        val nubeLista = AtomicBoolean(false)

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

        val escucha = ref
            .whereEqualTo("modulo", modulo)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CATALOGO_REPO", "Error leyendo catálogo de $modulo", error)
                    if (dao == null) {
                        close(error)
                    } else {
                        launch { if (dao.observarPorModulo(modulo).first().isEmpty()) close(error) }
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val platos = snapshot.documents.mapNotNull { doc ->
                    if (doc.id == "seed_placeholder") return@mapNotNull null
                    try {
                        doc.toObject(Plato::class.java)?.copy(id = doc.id)
                    } catch (_: Exception) {
                        null
                    }
                }.filter { it.disponible }

                val deCache = snapshot.metadata.isFromCache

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

    private suspend fun espejar(dao: CatalogoDao, modulo: String, platos: List<Plato>) {
        try {
            val vigentes = platos.filter { it.id.isNotBlank() }
            if (vigentes.isEmpty()) {
                dao.borrarServiciosDelModulo(modulo)
            } else {
                dao.guardarCategorias(
                    vigentes.map { it.categoria }.distinctBy { it.aIdCategoria() }.map { cat ->
                        CategoriaServicioEntity(id = cat.aIdCategoria(), nombre = cat.nombreCategoria())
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

private fun String.nombreCategoria(): String = trim().ifBlank { "Sin categoría" }

private fun Plato.aEntidad() = ServicioEntity(
    id = id,
    categoriaId = categoria.aIdCategoria(),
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
