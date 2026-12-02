package com.example.data.remote

import android.util.Log
import com.example.data.model.CampaignGoal
import com.example.data.model.CopyTone
import com.example.data.model.GeneratedFacebookPostDraft
import com.example.data.model.HavanaMarketAnalysis
import com.example.data.model.HavanaRecommendation
import com.example.data.model.MarketConfig
import com.example.data.model.TiendaMaxProduct
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MarketingAiService {

    private val postSchema = Schema.obj(
        properties = mapOf(
            "solutionHeadline" to Schema.string(
                description = "Nombre corto orientado a la solución humana (no al aparato), ej. 'Cero apagones en tu hogar'."
            ),
            "hook" to Schema.string(
                description = "Gancho emocional de apertura sobre el problema diario en La Habana/Cuba y su alivio."
            ),
            "body" to Schema.string(
                description = "Texto persuasivo para Facebook Feed y Grupos vendiendo la solución y tranquilidad familiar."
            ),
            "cta" to Schema.string(
                description = "Llamado a la acción claro invitando a resolverlo hoy por TiendaMax.org."
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "Entre 4 y 6 hashtags relevantes para Cuba/La Habana."
            ),
            "marketplaceTitle" to Schema.string(
                description = "Título corto y directo para Facebook Marketplace (máx 65 chars, sin URLs)."
            ),
            "marketplaceDescription" to Schema.string(
                description = "Descripción clara para Facebook Marketplace enfocada en el problema que resuelve y entrega en La Habana (sin enlaces externos)."
            ),
            "whatsappStatusCopy" to Schema.string(
                description = "Texto ultra corto (2-3 líneas, máx 180 chars) ideal para Estados de WhatsApp."
            ),
            "diasporaCopy" to Schema.string(
                description = "Texto emotivo dirigido a cubanos en el exterior (EE.UU./España/Europa) para comprar desde afuera y resolverle este problema a su familia en La Habana."
            ),
            "reelsScript" to Schema.string(
                description = "Guion express de 15 segundos en 3 pasos exactos: [0-3s Gancho], [3-10s Solución], [10-15s Cierre] para grabar o subir un Reel."
            ),
            "replyPrice" to Schema.string(
                description = "Respuesta rápida cordial para comentarios/Messenger cuando preguntan '¿Precio?', incluyendo precio convertido y formas de pago en Cuba."
            ),
            "replyDelivery" to Schema.string(
                description = "Respuesta rápida para '¿Dónde entregan / Hacen envío?' mencionando municipios de La Habana."
            ),
            "replyWarranty" to Schema.string(
                description = "Respuesta rápida para '¿Tiene garantía / Cómo se paga?' generando confianza inmediata."
            ),
            "bestTimeHint" to Schema.string(
                description = "Mejor hora recomendada en La Habana para publicar esta solución (ej. Hoy 7:30 PM)."
            )
        )
    )

    private val havanaAnalysisSchema = Schema.obj(
        properties = mapOf(
            "pulseHeadline" to Schema.string(
                description = "Titular breve del pulso actual de demanda en La Habana, Cuba."
            ),
            "havanaInsight" to Schema.string(
                description = "Análisis de 2-3 líneas sobre qué necesidades urgentes tienen las personas en La Habana hoy."
            ),
            "topNeedLabel" to Schema.string(
                description = "Etiqueta de la necesidad #1 actual en La Habana (ej. 'Respaldo eléctrico', 'Alivio del calor', 'Conectividad')."
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "productId" to Schema.integer(description = "ID numérico exacto del producto del catálogo TiendaMax."),
                        "solutionTitle" to Schema.string(description = "Título de la solución que vendes (NO el nombre técnico del producto)."),
                        "problemSolved" to Schema.string(description = "Problema concreto de la vida diaria en La Habana que resuelve."),
                        "whyHavanaNeedsIt" to Schema.string(description = "Por qué la demanda en La Habana es alta ahora mismo."),
                        "targetNeighborhoods" to Schema.string(description = "Perfil de compradores o zonas ideales en La Habana."),
                        "suggestedTime" to Schema.string(description = "Hora ideal para publicar en Facebook Cuba (ej. 07:30 PM)."),
                        "urgencyScore" to Schema.integer(description = "Puntaje de necesidad en La Habana de 70 a 99.")
                    )
                ),
                description = "Top 4 soluciones recomendadas del catálogo real."
            )
        )
    )

    private val postModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postSchema
                temperature = 0.78f
            }
        )
    }

    private val marketModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = havanaAnalysisSchema
                temperature = 0.65f
            }
        )
    }

    suspend fun analyzeHavanaMarket(
        products: List<TiendaMaxProduct>,
        recentFeedbackSummary: String = "",
        recentProductIds: Set<Long> = emptySet()
    ): Result<HavanaMarketAnalysis> {
        if (products.isEmpty()) {
            return Result.failure(IllegalStateException("Catálogo vacío para analizar."))
        }
        return try {
            val havanaTimeFormat = SimpleDateFormat("EEEE dd MMM, HH:mm", Locale.forLanguageTag("es-CU")).apply {
                timeZone = TimeZone.getTimeZone("America/Havana")
            }
            val nowHavana = havanaTimeFormat.format(Date())

            val prioritized = products.sortedBy { it.id in recentProductIds }
            val catalogSummary = prioritized.take(28).joinToString("\n") { p ->
                val specs = p.specs.take(2).joinToString("; ")
                val recentFlag = if (p.id in recentProductIds) " | publicadoReciente=SI" else ""
                "- id=${p.id} | nombre=\"${p.nombre}\" | cat=${p.categoria}/${p.subcategoria} | precio=$${p.precioActual.toInt()} | desc=${p.descuento}% | stock=${p.stock} | masVendido=${p.masVendido}$recentFlag | specs=\"$specs\""
            }

            val learningBlock = if (recentFeedbackSummary.isNotBlank()) {
                "\nHISTORIAL REAL DE RESULTADOS DEL VENDEDOR (prioriza soluciones con mejor respuesta):\n$recentFeedbackSummary\n"
            } else {
                ""
            }

            val prompt = """
                Eres un estratega de marketing experto en el mercado real de Cuba, específicamente La Habana.
                Fecha y hora actual en La Habana: $nowHavana.
                
                Analiza las necesidades cotidianas más urgentes de las personas y familias en La Habana (apagones y respaldo eléctrico, refrigeración y conservación de alimentos, calor/ventilación, conectividad/teléfonos, ahorro doméstico en cocina, movilidad y trabajo) y compáralas con el inventario real de TiendaMax.org.
                $learningBlock
                IMPORTANTE — REGLA DE ORO:
                - Debes recomendar QUÉ SOLUCIONES publicar porque la gente las necesita con urgencia en La Habana.
                - Vende SOLUCIONES, NO PRODUCTOS. El título de cada recomendación debe ser la transformación o alivio que siente el cliente.
                - Prioriza productos que NO tengan publicadoReciente=SI salvo que sean imprescindibles.
                - Usa ÚNICAMENTE productId reales de la lista siguiente:
                
                $catalogSummary
                
                Devuelve exactamente 4 recomendaciones priorizadas por necesidad real en La Habana hoy.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                marketModel.generateContent(prompt)
            }
            val jsonText = response.text
                ?: return Result.failure(IllegalStateException("Análisis vacío de Gemini."))

            val json = JSONObject(jsonText)
            val recsArray = json.optJSONArray("recommendations")
            val validIds = products.map { it.id }.toSet()
            val recs = mutableListOf<HavanaRecommendation>()

            if (recsArray != null) {
                for (i in 0 until recsArray.length()) {
                    val item = recsArray.optJSONObject(i) ?: continue
                    val rawId = item.optLong("productId", 0L)
                    val resolvedId = if (rawId in validIds) {
                        rawId
                    } else {
                        prioritized.getOrNull(i)?.id ?: continue
                    }
                    recs.add(
                        HavanaRecommendation(
                            productId = resolvedId,
                            solutionTitle = item.optString("solutionTitle", "Solución para tu hogar en La Habana"),
                            problemSolved = item.optString("problemSolved", ""),
                            whyHavanaNeedsIt = item.optString("whyHavanaNeedsIt", ""),
                            targetNeighborhoods = item.optString("targetNeighborhoods", "La Habana"),
                            suggestedTime = item.optString("suggestedTime", "07:30 PM"),
                            urgencyScore = item.optInt("urgencyScore", 88).coerceIn(50, 99)
                        )
                    )
                }
            }

            Result.success(
                HavanaMarketAnalysis(
                    pulseHeadline = json.optString("pulseHeadline", "Pulso de demanda en La Habana"),
                    havanaInsight = json.optString("havanaInsight", ""),
                    topNeedLabel = json.optString("topNeedLabel", "Soluciones esenciales"),
                    recommendations = recs
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Havana analysis timed out", e)
            Result.failure(IllegalStateException("El análisis del mercado tardó demasiado. Reintenta."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Havana analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateFacebookPost(
        product: TiendaMaxProduct,
        tone: CopyTone,
        goal: CampaignGoal? = null,
        havanaNeedContext: String? = null,
        marketConfig: MarketConfig = MarketConfig(),
        feedbackLearningContext: String = ""
    ): Result<GeneratedFacebookPostDraft> {
        val specsText = product.specs.take(5).joinToString(" | ")
            .ifBlank { product.seoDescription }
            .ifBlank { "${product.categoria} ${product.subcategoria}".trim() }

        val convertedPrice = marketConfig.formatPriceLabel(product.precioActual)
        val discountNote = if (product.descuento > 0 && product.precioOriginal > product.precioActual) {
            "Precio oferta (-${product.descuento}%): $convertedPrice (antes $${product.precioOriginal.toInt()} USD)."
        } else {
            "Valor de la solución: $convertedPrice."
        }

        val subjectBlock = """
            Producto base de TiendaMax.org: ${product.nombre}
            Categoría: ${product.categoria} / ${product.subcategoria}
            $discountNote
            Capacidades reales: $specsText
            Enlace directo: ${product.productUrl}
        """.trimIndent()

        return generateDraftInternal(
            subjectBlock = subjectBlock,
            convertedPrice = convertedPrice,
            tone = tone,
            goal = goal,
            havanaNeedContext = havanaNeedContext,
            marketConfig = marketConfig,
            feedbackLearningContext = feedbackLearningContext,
            isCombo = false
        )
    }

    suspend fun generateComboPost(
        primary: TiendaMaxProduct,
        secondary: TiendaMaxProduct,
        tone: CopyTone = CopyTone.PERSUASIVO,
        marketConfig: MarketConfig = MarketConfig(),
        feedbackLearningContext: String = ""
    ): Result<GeneratedFacebookPostDraft> {
        val totalUsd = primary.precioActual + secondary.precioActual
        val convertedTotal = marketConfig.formatPriceLabel(totalUsd)

        val subjectBlock = """
            COMBO DE SOLUCIÓN INTEGRAL (2 productos complementarios):
            1) ${primary.nombre} ($${primary.precioActual.toInt()} USD) — ${primary.specs.take(3).joinToString("; ")}
            2) ${secondary.nombre} ($${secondary.precioActual.toInt()} USD) — ${secondary.specs.take(3).joinToString("; ")}
            Valor total del combo: $convertedTotal
            Enlace principal: ${primary.productUrl}
        """.trimIndent()

        return generateDraftInternal(
            subjectBlock = subjectBlock,
            convertedPrice = convertedTotal,
            tone = tone,
            goal = CampaignGoal.ENERGY_HOME,
            havanaNeedContext = "Combo de solución completa en La Habana uniendo ambos equipos para resolver el problema de raíz.",
            marketConfig = marketConfig,
            feedbackLearningContext = feedbackLearningContext,
            isCombo = true
        )
    }

    private suspend fun generateDraftInternal(
        subjectBlock: String,
        convertedPrice: String,
        tone: CopyTone,
        goal: CampaignGoal?,
        havanaNeedContext: String?,
        marketConfig: MarketConfig,
        feedbackLearningContext: String,
        isCombo: Boolean
    ): Result<GeneratedFacebookPostDraft> {
        return try {
            val goalInstruction = when (goal) {
                CampaignGoal.FLASH_SALE -> "Enfoque: Alivio inmediato y solución urgente para hoy en La Habana."
                CampaignGoal.DAILY_BESTSELLERS -> "Enfoque: Solución probada que más tranquilidad da a las familias."
                CampaignGoal.ENERGY_HOME -> "Enfoque: Independencia energética, confort y cuidado del hogar."
                CampaignGoal.HIGH_COMMISSION -> "Enfoque: Solución de alto valor que se paga sola en tranquilidad."
                null -> "Enfoque: Venta consultiva en Facebook enfocada 100% en resolver un problema cotidiano en Cuba / La Habana."
            }

            val prompt = """
                Eres el agente de marketing estrella para Cuba (La Habana) de TiendaMax.org.
                
                REGLA FUNDAMENTAL: **VENDE SOLUCIONES, NO PRODUCTOS.**
                - PROHIBIDO empezar diciendo "Vendo...", "En venta..." o enumerar especificaciones secas al inicio.
                - Empieza conectando con el dolor o necesidad real en La Habana (apagones, calor, conservar comida, comunicarse con la familia, ahorrar tiempo/dinero) y presenta cómo esta solución devuelve tranquilidad y continuidad.
                - Español natural de Cuba / La Habana, cercano, confiable y profesional.
                ${if (isCombo) "- Destaca que es un COMBO SOLUCIÓN completo que resuelve dos necesidades juntas sin complicaciones." else ""}
                
                $subjectBlock
                Precios SIEMPRE solo en USD (nunca escribas precios en CUP ni MLC). Si el cliente quiere pagar en MN, indícale que escriba por WhatsApp (https://wa.me/5354320170) para confirmar el precio del día.
                ${havanaNeedContext?.let { "Contexto de necesidad en La Habana: $it" } ?: ""}
                ${if (feedbackLearningContext.isNotBlank()) "Aprendizaje previo de este vendedor: $feedbackLearningContext" else ""}
                Tono: ${tone.label}
                $goalInstruction
                
                Genera el paquete completo listo para vender en 5 formatos + respuestas rápidas:
                - solutionHeadline: título breve de la solución (máx 46 chars para lucir limpio en la tarjeta/collage).
                - hook: gancho emocional con 1-2 emojis sobre el problema que resuelve (máx 150 chars).
                - body: 3-4 líneas claras para Feed/Grupos mostrando el antes vs después (máx 480 chars).
                - cta: llamado a la acción directo invitando a asegurar la solución en TiendaMax.org (máx 130 chars).
                - hashtags: 4 a 6 hashtags relevantes para Cuba/La Habana.
                - marketplaceTitle: título atractivo para Facebook Marketplace (máx 65 chars).
                - marketplaceDescription: descripción limpia para Marketplace enfocada en solución + entrega en La Habana (sin URLs).
                - whatsappStatusCopy: copy breve de impacto para Estado de WhatsApp (máx 180 chars).
                - diasporaCopy: copy dirigido a cubanos en el exterior (Miami, España, etc.) para regalárselo a su familia en La Habana con compra online segura (máx 360 chars, sin URLs porque el sistema la adjunta).
                - reelsScript: guion corto de 15 segundos en 3 líneas exactas ([0-3s Gancho], [3-10s Solución], [10-15s Cierre]).
                - replyPrice: respuesta cordial a "¿Precio?" mencionando $convertedPrice y pago en USD/CUP/transferencia.
                - replyDelivery: respuesta cordial sobre entrega en municipios de La Habana (Vedado, Playa, Centro Habana, Marianao, etc.).
                - replyWarranty: respuesta corta sobre garantía y prueba al entregar con respaldo TiendaMax.
                - bestTimeHint: mejor horario en La Habana para publicar hoy.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                postModel.generateContent(prompt)
            }
            val jsonString = response.text
                ?: return Result.failure(IllegalStateException("Gemini devolvió una respuesta vacía."))

            val json = JSONObject(jsonString)
            val hashtagsArray = json.optJSONArray("hashtags")
            val hashtags = if (hashtagsArray != null) {
                (0 until hashtagsArray.length())
                    .map { hashtagsArray.optString(it).trim() }
                    .filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }
            } else {
                listOf("#LaHabana", "#Cuba", "#TiendaMax", "#SolucionesHogar")
            }

            val solutionHeadline = json.optString("solutionHeadline", "Solución TiendaMax para tu hogar").trim()
            val hook = json.getString("hook").trim()
            val body = json.getString("body").trim()
            val cta = json.getString("cta").trim()

            Result.success(
                GeneratedFacebookPostDraft(
                    solutionHeadline = solutionHeadline,
                    hook = hook,
                    body = body,
                    cta = cta,
                    hashtags = hashtags,
                    marketplaceTitle = json.optString("marketplaceTitle", solutionHeadline).trim(),
                    marketplaceDescription = json.optString("marketplaceDescription", body).trim(),
                    whatsappStatusCopy = json.optString("whatsappStatusCopy", "$solutionHeadline\n$cta").trim(),
                    diasporaCopy = json.optString("diasporaCopy", "").trim(),
                    reelsScript = json.optString("reelsScript", "").trim(),
                    replyPrice = json.optString("replyPrice", "").trim(),
                    replyDelivery = json.optString("replyDelivery", "").trim(),
                    replyWarranty = json.optString("replyWarranty", "").trim(),
                    bestTimeHint = json.optString("bestTimeHint", "Hoy 7:30 PM La Habana").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini post generation timed out", e)
            Result.failure(IllegalStateException("La generación tardó más de 60 segundos. Intenta nuevamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini post generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "MarketingAiService"
    }
}
