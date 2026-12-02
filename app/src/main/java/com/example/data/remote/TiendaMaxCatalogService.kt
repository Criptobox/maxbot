package com.example.data.remote

import com.example.data.model.TiendaMaxProduct
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class TiendaMaxCatalogService {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val listType = Types.newParameterizedType(List::class.java, TiendaMaxProduct::class.java)
    private val adapter by lazy { moshi.adapter<List<TiendaMaxProduct>>(listType) }
    private val configAdapter by lazy { moshi.adapter(TiendaMaxStoreConfig::class.java) }

    suspend fun fetchLiveCatalog(): Result<List<TiendaMaxProduct>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(CATALOG_URL)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("TiendaMax respondió HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("El catálogo de TiendaMax llegó vacío.")
                    )
                }
                // Solo productos con stock real: lo agotado no se carga, y
                // las tarjetas digitales (aún no disponibles) tampoco.
                val parsed = adapter.fromJson(body).orEmpty()
                    .filter { it.nombre.isNotBlank() && it.stock > 0 && !it.digital }
                    .sortedWith(
                        compareByDescending<TiendaMaxProduct> { it.masVendido }
                            .thenByDescending { it.stock > 0 }
                            .thenByDescending { it.comision }
                    )
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Tasa del dólar de la tienda (tiendamax.org/config.json, actualizada desde
     * elTOQUE). La app ya no usa un valor fijo: se sincroniza con la tienda.
     */
    suspend fun fetchStoreRate(): Result<Double> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(CONFIG_URL)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("TiendaMax respondió HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("La configuración de TiendaMax llegó vacía.")
                    )
                }
                val rate = configAdapter.fromJson(body)?.tasaMN ?: 0.0
                if (rate <= 0) {
                    return@withContext Result.failure(
                        IllegalStateException("La tasa de TiendaMax no trae un valor válido.")
                    )
                }
                Result.success(rate)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val CATALOG_URL = "https://tiendamax.org/productos-lite.json"
        const val CONFIG_URL = "https://tiendamax.org/config.json"
    }
}

/** Solo se lee `tasaMN`; el resto de config.json se ignora. */
data class TiendaMaxStoreConfig(
    val tasaMN: Double = 0.0
)
