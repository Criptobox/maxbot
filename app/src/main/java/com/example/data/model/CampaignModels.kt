package com.example.data.model

import java.text.NumberFormat
import java.util.Locale

// Límites del export con formato Revolico (v1.9): el título de Revolico
// es corto y la descripción no puede pasar de 1.000 caracteres.
const val REVOLICO_TITLE_MAX_CHARS = 79
const val REVOLICO_DESCRIPTION_MAX_CHARS = 999
const val REVOLICO_WHATSAPP_LINE =
    "Para pagar en MN escríbeme por WhatsApp: https://wa.me/5354320170"

/**
 * Recorta un texto sin cortar a mitad de palabra: corta en el último
 * espacio antes del límite y añade "…" si recortó algo.
 */
internal fun truncateClean(text: String, maxLength: Int): String {
    val clean = text.trim()
    if (clean.length <= maxLength) return clean
    if (maxLength <= 1) return clean.take(maxLength.coerceAtLeast(0))
    val cut = clean.take(maxLength - 1)
    val lastSpace = cut.lastIndexOf(' ')
    val trimmed = if (lastSpace > 0) cut.substring(0, lastSpace) else cut
    return "$trimmed…"
}

enum class AgentMood {
    HAPPY,
    PLAY,
    WALK,
    SIT,
    SAD,
    LOW_BATTERY,
    BORING
}

enum class CampaignGoal(val label: String, val description: String) {
    FLASH_SALE("Alivio Inmediato", "Soluciones urgentes de alta demanda hoy en La Habana"),
    DAILY_BESTSELLERS("Más Buscadas", "Lo que más resuelven y recomiendan las familias"),
    ENERGY_HOME("Cero Apagones", "Soluciones de respaldo eléctrico, ventilación y confort"),
    HIGH_COMMISSION("Máxima Ganancia", "Soluciones con mejor margen y demanda rápida")
}

enum class CampaignCadence(val label: String, val intervalHours: Long) {
    DAILY("Todos los días", 24L),
    WEEKDAYS("Lun - Vie", 24L),
    WEEKENDS("Fin de semana", 48L),
    EVERY_12H("Cada 12 horas", 12L)
}

enum class CopyTone(val label: String) {
    PERSUASIVO("Soluciones"),
    URGENTE("Urgente"),
    CERCANO("Cubano cercano"),
    PROFESIONAL("Ejecutivo")
}

enum class PostFormat(val label: String, val shortLabel: String) {
    FEED("Feed / Grupos FB", "Grupos"),
    MARKETPLACE("FB Marketplace", "Marketplace"),
    WHATSAPP_STATUS("Estado WhatsApp", "WhatsApp"),
    DIASPORA("Exterior / Regalos", "Exterior"),
    REELS("Guion Reels 15s", "Reels 15s"),
    REVOLICO("Revolico", "Revolico")
}

enum class VisualStyle(val label: String) {
    COLLAGE_CARD("Collage multi-foto"),
    PROMO_CARD("Tarjeta precio"),
    CLEAN_PHOTO("Foto limpia")
}

enum class CurrencyDisplay(val label: String) {
    USD_AND_CUP("USD + CUP"),
    CUP_ONLY("Solo CUP"),
    USD_ONLY("Solo USD"),
    MLC("USD + MLC")
}

enum class PostOutcome(val label: String) {
    NONE("Sin registrar"),
    GOT_MESSAGES("Me escribieron"),
    SOLD("Se vendió"),
    NO_INTEREST("Sin interés");

    companion object {
        fun fromRaw(raw: String): PostOutcome =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class LeadStage(val label: String) {
    ASKED("Preguntó"),
    TO_CONFIRM("Por confirmar"),
    DELIVERED("En entrega"),
    SOLD("Cerrado");

    companion object {
        fun fromRaw(raw: String): LeadStage =
            entries.firstOrNull { it.name == raw } ?: ASKED
    }
}

enum class CampaignStatus {
    ACTIVE,
    PAUSED,
    COMPLETED;

    companion object {
        fun fromRaw(raw: String): CampaignStatus =
            entries.firstOrNull { it.name == raw } ?: PAUSED
    }
}

enum class PostStatus(val label: String) {
    SCHEDULED("Programado"),
    READY("Listo para FB"),
    PUBLISHED("Publicado"),
    ARCHIVED("Archivado");

    companion object {
        fun fromRaw(raw: String): PostStatus =
            entries.firstOrNull { it.name == raw } ?: READY
    }
}

data class MarketConfig(
    // Valor inicial; se actualiza solo desde tiendamax.org/config.json (tasaMN)
    // cada vez que se sincroniza el catálogo. Antes era 325 fijo y quedaba viejo.
    val cupPerUsd: Double = 985.0,
    val mlcPerUsd: Double = 1.15,
    val preferredCurrency: CurrencyDisplay = CurrencyDisplay.USD_AND_CUP,
    val favoriteGroups: List<String> = listOf(
        "Revolico La Habana",
        "Ventas La Habana Hoy",
        "Electrodomésticos Cuba"
    ),
    val githubRepo: String = ""
) {
    // Precios SOLO en USD por decisión del dueño: el CUP se prestaba a
    // confusión (la tasa de la tienda y la de la página no coinciden) y
    // para pagar en MN el cliente escribe por WhatsApp.
    fun formatPriceLabel(usdAmount: Double): String {
        return "$${usdAmount.toInt()} USD"
    }

    fun formatCompactOverlayPrice(usdAmount: Double): String {
        return "$${usdAmount.toInt()} USD"
    }

    fun formatCupOnly(usdAmount: Double): String {
        val nf = NumberFormat.getIntegerInstance(Locale("es", "CU"))
        return "${nf.format((usdAmount * cupPerUsd).toInt())} CUP"
    }
}

data class ClientLead(
    val id: String = "",
    val name: String = "",
    val contact: String = "",
    val municipality: String = "Vedado / Plaza",
    val solutionTitle: String = "",
    val productId: Long = 0L,
    val estimatedCommissionUsd: Double = 0.0,
    val stage: String = LeadStage.ASKED.name,
    val notes: String = "",
    val followUpAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val parsedStage: LeadStage
        get() = LeadStage.fromRaw(stage)
}

data class Campaign(
    val id: String = "",
    val title: String = "",
    val goal: String = CampaignGoal.ENERGY_HOME.name,
    val cadence: String = CampaignCadence.DAILY.name,
    val preferredHour: Int = 19,
    val preferredMinute: Int = 30,
    val tone: String = CopyTone.PERSUASIVO.name,
    val status: String = CampaignStatus.ACTIVE.name,
    val productSlugs: List<String> = emptyList(),
    val productNames: List<String> = emptyList(),
    val postsGeneratedCount: Int = 0,
    val postsPublishedCount: Int = 0,
    val nextRunAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val parsedGoal: CampaignGoal
        get() = CampaignGoal.entries.firstOrNull { it.name == goal } ?: CampaignGoal.ENERGY_HOME

    val parsedCadence: CampaignCadence
        get() = CampaignCadence.entries.firstOrNull { it.name == cadence } ?: CampaignCadence.DAILY

    val parsedTone: CopyTone
        get() = CopyTone.entries.firstOrNull { it.name == tone } ?: CopyTone.PERSUASIVO

    val parsedStatus: CampaignStatus
        get() = CampaignStatus.fromRaw(status)
}

data class ScheduledPost(
    val id: String = "",
    val campaignId: String = "",
    val productId: Long = 0L,
    val productName: String = "",
    val productPrice: Double = 0.0,
    val productImageUrl: String = "",
    val extraImageUrls: List<String> = emptyList(),
    val productUrl: String = "",
    val commissionUsd: Double = 0.0,
    val isCombo: Boolean = false,
    val comboSummary: String = "",
    val solutionHeadline: String = "",
    val hook: String = "",
    val body: String = "",
    val cta: String = "",
    val hashtags: List<String> = emptyList(),
    val marketplaceTitle: String = "",
    val marketplaceDescription: String = "",
    val whatsappStatusCopy: String = "",
    val diasporaCopy: String = "",
    val reelsScript: String = "",
    val replyPrice: String = "",
    val replyDelivery: String = "",
    val replyWarranty: String = "",
    val outcome: String = PostOutcome.NONE.name,
    val bestTimeHint: String = "",
    val tone: String = CopyTone.PERSUASIVO.name,
    val status: String = PostStatus.READY.name,
    val scheduledAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val parsedStatus: PostStatus
        get() = PostStatus.fromRaw(status)

    val parsedTone: CopyTone
        get() = CopyTone.entries.firstOrNull { it.name == tone } ?: CopyTone.PERSUASIVO

    val parsedOutcome: PostOutcome
        get() = PostOutcome.fromRaw(outcome)

    val allImageUrls: List<String>
        get() = (listOf(productImageUrl) + extraImageUrls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    fun formattedFacebookCopy(): String = buildString {
        appendLine(hook.trim())
        appendLine()
        appendLine(body.trim())
        appendLine()
        appendLine(cta.trim())
        if (productUrl.isNotBlank()) {
            appendLine(productUrl.trim())
        }
        if (hashtags.isNotEmpty()) {
            appendLine()
            append(hashtags.joinToString(" ") { tag ->
                val clean = tag.trim()
                if (clean.startsWith("#")) clean else "#$clean"
            })
        }
    }.trim()

    // --- Export con formato Revolico (v1.9) ---
    // Revolico pide título y descripción por separado. El título es el
    // nombre del producto + el ángulo de solución, con menos de 80
    // caracteres; la descripción abre con el problema/beneficio
    // (solución-primero), las specs van después como apoyo, el precio
    // SOLO en USD y la línea de WhatsApp para pagar en MN. Nunca se
    // muestran comisiones. Se deriva de los campos que ya generan la IA
    // y el generador local, así que funciona en los dos caminos sin
    // tocar el esquema de Room ni el esquema de la IA.
    fun revolicoTitle(): String {
        val headline = solutionHeadline.trim()
        val base = if (headline.isNotBlank()) {
            "${productName.trim()} — $headline"
        } else {
            productName.trim()
        }
        return truncateClean(base, REVOLICO_TITLE_MAX_CHARS)
    }

    fun revolicoDescription(config: MarketConfig): String {
        val priceTag = config.formatPriceLabel(productPrice)
        val priceLine = "Precio: $priceTag"
        val tail = "\n\n$priceLine\n\n$REVOLICO_WHATSAPP_LINE"
        // Cuerpo solución-primero: gancho + texto, sin hashtags.
        val main = buildString {
            val hookText = hook.trim()
            val bodyText = body.trim()
            if (hookText.isNotBlank()) append(hookText)
            if (bodyText.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(bodyText)
            }
            if (isBlank()) append(solutionHeadline.ifBlank { productName }.trim())
        }.trim()
        // El truncado nunca se come la cola: el precio y el WhatsApp
        // van fuera del presupuesto del cuerpo.
        val mainBudget = REVOLICO_DESCRIPTION_MAX_CHARS - tail.length
        return (truncateClean(main, mainBudget) + tail).trim()
    }

    fun formattedCopyFor(format: PostFormat, config: MarketConfig): String {
        val priceTag = config.formatPriceLabel(productPrice)
        return when (format) {
            PostFormat.FEED -> buildString {
                appendLine(hook.trim())
                appendLine()
                appendLine(body.trim())
                appendLine()
                appendLine("Valor solución: $priceTag")
                appendLine("💬 Para pagar en MN escríbeme por WhatsApp: https://wa.me/5354320170")
                appendLine(cta.trim())
                if (productUrl.isNotBlank()) {
                    appendLine(productUrl.trim())
                }
                if (hashtags.isNotEmpty()) {
                    appendLine()
                    append(hashtags.joinToString(" ") { tag ->
                        val clean = tag.trim()
                        if (clean.startsWith("#")) clean else "#$clean"
                    })
                }
            }.trim()

            PostFormat.MARKETPLACE -> {
                val mpTitle = marketplaceTitle.ifBlank { solutionHeadline.ifBlank { productName } }
                val mpBody = marketplaceDescription.ifBlank { "${hook.trim()}\n\n${body.trim()}" }
                buildString {
                    appendLine(mpTitle.trim())
                    appendLine("Precio: $priceTag")
                    appendLine()
                    appendLine(mpBody.trim())
                    appendLine()
                    append("Entrega rápida en La Habana. Escríbeme al privado para coordinar hoy.")
                }.trim()
            }

            PostFormat.WHATSAPP_STATUS -> {
                val waText = whatsappStatusCopy.ifBlank {
                    "${solutionHeadline.ifBlank { hook }} 🔥\n\n$cta\nPrecio: $priceTag"
                }
                buildString {
                    appendLine(waText.trim())
                    if (productUrl.isNotBlank()) {
                        appendLine()
                        append(productUrl.trim())
                    }
                }.trim()
            }

            PostFormat.DIASPORA -> {
                val exText = diasporaCopy.ifBlank {
                    "¿Tu familia en La Habana sufre con esto todos los días? 💙\n\nResuélveselo hoy desde afuera con ${solutionHeadline.ifBlank { productName }} ($${productPrice.toInt()} USD) y entrega rápida en La Habana.\n\nCompra segura online:"
                }
                buildString {
                    appendLine(exText.trim())
                    if (productUrl.isNotBlank()) {
                        appendLine()
                        append(productUrl.trim())
                    }
                    appendLine()
                    append("#CubanosEnMiami #CubanosEnEspaña #FamiliaEnCuba #LaHabana #TiendaMax")
                }.trim()
            }

            PostFormat.REELS -> {
                reelsScript.ifBlank {
                    """
                    🎬 GUION REELS (15 SEGUNDOS)
                    • [0-3s Gancho]: "${hook.trim()}"
                    • [3-10s Solución]: Muestra el problema diario en La Habana y cómo ${solutionHeadline.ifBlank { productName }} lo resuelve al instante.
                    • [10-15s Cierre]: "Disponible hoy con entrega en La Habana por $priceTag. Escríbeme o entra al link de TiendaMax."
                    """.trimIndent()
                }
            }

            PostFormat.REVOLICO -> {
                // Título en la primera línea y descripción después: en
                // Revolico se pegan en dos campos distintos.
                buildString {
                    appendLine(revolicoTitle())
                    appendLine()
                    append(revolicoDescription(config))
                }.trim()
            }
        }
    }

    fun resolvedPriceReply(config: MarketConfig): String {
        val priceTag = config.formatPriceLabel(productPrice)
        return replyPrice.ifBlank {
            "¡Hola! Esta solución ($solutionHeadline) está en $priceTag. Para pagar en MN escríbeme por WhatsApp y te confirmo el precio del día: https://wa.me/5354320170 ¿En qué municipio de La Habana te encuentras?"
        }
    }

    fun resolvedDeliveryReply(): String = replyDelivery.ifBlank {
        "Hacemos entrega rápida en La Habana (Vedado, Playa, Centro Habana, Plaza, Cerro, Marianao y municipios cercanos). También puedes ver detalles en: $productUrl"
    }

    fun resolvedWarrantyReply(): String = replyWarranty.ifBlank {
        "Totalmente nuevo y probado antes de entregarte, con respaldo directo de TiendaMax.org. Si deseas asegurarlo hoy, dime tu zona y coordinamos."
    }
}

data class GeneratedFacebookPostDraft(
    val solutionHeadline: String,
    val hook: String,
    val body: String,
    val cta: String,
    val hashtags: List<String>,
    val marketplaceTitle: String,
    val marketplaceDescription: String,
    val whatsappStatusCopy: String,
    val diasporaCopy: String,
    val reelsScript: String,
    val replyPrice: String,
    val replyDelivery: String,
    val replyWarranty: String,
    val bestTimeHint: String
)

data class HavanaRecommendation(
    val productId: Long,
    val solutionTitle: String,
    val problemSolved: String,
    val whyHavanaNeedsIt: String,
    val targetNeighborhoods: String,
    val suggestedTime: String,
    val urgencyScore: Int
)

data class HavanaMarketAnalysis(
    val pulseHeadline: String,
    val havanaInsight: String,
    val topNeedLabel: String,
    val recommendations: List<HavanaRecommendation>,
    val analyzedAtMillis: Long = System.currentTimeMillis()
)

data class AgentCallPayload(
    val callTitle: String,
    val solutionPitch: String,
    val reasonToPublishNow: String,
    val post: ScheduledPost?
)
