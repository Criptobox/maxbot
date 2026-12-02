package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TiendaMaxSpecItem(
    val k: String = "",
    val v: String = "",
    val nota: String? = null
)

@JsonClass(generateAdapter = true)
data class TiendaMaxProduct(
    val id: Long = 0L,
    val nombre: String = "",
    val precioActual: Double = 0.0,
    val precioOriginal: Double = 0.0,
    val imagen: String = "",
    val categoria: String = "",
    val subcategoria: String = "",
    val stock: Int = 0,
    val masVendido: Boolean = false,
    val usado: Boolean = false,
    // Tarjetas digitales (aún no disponibles): vienen con stock 99 en el
    // catálogo, pero no se venden todavía, así que la app no las carga.
    val digital: Boolean = false,
    val garantia: String = "",
    val devolucion: Boolean = false,
    val descuento: Int = 0,
    val slug: String = "",
    val comision: Double = 0.0,
    val comisionMoneda: String = "USD",
    val imagenes: List<String> = emptyList(),
    val specs: List<String> = emptyList(),
    val seoTitle: String = "",
    val seoDescription: String = "",
    val ficha: List<TiendaMaxSpecItem> = emptyList()
) {
    val productUrl: String
        get() = if (slug.isNotBlank()) "https://tiendamax.org/p/$slug" else "https://tiendamax.org/"

    val primaryImageUrl: String
        get() = imagen.ifBlank { imagenes.firstOrNull().orEmpty() }

    val availableInStock: Boolean
        get() = stock > 0
}
