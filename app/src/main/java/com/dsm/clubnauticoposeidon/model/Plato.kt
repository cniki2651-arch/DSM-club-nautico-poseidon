package com.dsm.clubnauticoposeidon.model

import com.google.firebase.firestore.DocumentId

// Plato del menú
data class Plato(
    // Id del documento en catalogo_servicios (Firestore lo rellena al leer)
    @DocumentId val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val precio: Double = 0.0,
    val categoria: String = "",
    val modulo: String = "",
    val disponible: Boolean = true,

    val imagen: String = "",

    // Precio según el tipo de nave: lancha, velero, yate_mediano, yate_grande.
    // Vacío en los documentos que no lo definen (catering, suministros...).
    val precios: Map<String, Double> = emptyMap()
)