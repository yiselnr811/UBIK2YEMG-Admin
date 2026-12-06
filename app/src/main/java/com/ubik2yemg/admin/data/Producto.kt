package com.ubik2yemg.admin.data

data class Producto(
    val id: String? = null,
    val nombre: String,
    val precio: Double,
    val categoria: String,
    val tipo_medicamento: String? = null,
    val en_oferta: Boolean = false,
    val disponible: Boolean = true
)
