package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.automation.AppUpdateManager
import com.example.automation.AppUpdateUiState
import com.example.data.model.Campaign
import com.example.data.model.CampaignGoal
import com.example.data.model.CampaignStatus
import com.example.data.model.CopyTone
import com.example.data.model.HavanaMarketAnalysis
import com.example.data.model.HavanaRecommendation
import com.example.data.model.MarketConfig
import com.example.data.model.PostFormat
import com.example.data.model.PostOutcome
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.TiendaMaxProduct
import com.example.ui.AgentAvatarState
import com.example.ui.UiState
import com.example.ui.components.RobotAvatarHeroCard
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.FacebookBlueContainer
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

private data class HavanaMomentPreset(
    val title: String,
    val subtitle: String,
    val goal: CampaignGoal,
    val hour: Int,
    val minute: Int,
    val tone: CopyTone
)

private val HAVANA_MOMENTS = listOf(
    HavanaMomentPreset(
        title = "Hora pico noche",
        subtitle = "07:30 PM • Máx. conexión",
        goal = CampaignGoal.DAILY_BESTSELLERS,
        hour = 19,
        minute = 30,
        tone = CopyTone.PERSUASIVO
    ),
    HavanaMomentPreset(
        title = "Cero apagones",
        subtitle = "06:30 PM • Respaldo hogar",
        goal = CampaignGoal.ENERGY_HOME,
        hour = 18,
        minute = 30,
        tone = CopyTone.URGENTE
    ),
    HavanaMomentPreset(
        title = "Alerta calor",
        subtitle = "12:30 PM • Ventilación/frío",
        goal = CampaignGoal.FLASH_SALE,
        hour = 12,
        minute = 30,
        tone = CopyTone.CERCANO
    ),
    HavanaMomentPreset(
        title = "Quincena / Finde",
        subtitle = "10:00 AM • Mayor ganancia",
        goal = CampaignGoal.HIGH_COMMISSION,
        hour = 10,
        minute = 0,
        tone = CopyTone.PERSUASIVO
    )
)

@Composable
fun AgentHomeScreen(
    avatarState: AgentAvatarState,
    marketConfig: MarketConfig,
    catalogState: UiState<List<TiendaMaxProduct>>,
    havanaAnalysisState: UiState<HavanaMarketAnalysis>,
    campaignsState: UiState<List<Campaign>>,
    postsState: UiState<List<ScheduledPost>>,
    appUpdateState: AppUpdateUiState,
    isGeneratingPost: Boolean,
    onRefreshHavanaAnalysis: () -> Unit,
    onTriggerCallNow: () -> Unit,
    onOpenRatesDialog: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onLaunchQuickMoment: (title: String, goal: CampaignGoal, hour: Int, minute: Int, tone: CopyTone) -> Unit,
    onGenerateFromRecommendation: (HavanaRecommendation) -> Unit,
    onOpenPost: (ScheduledPost) -> Unit,
    onPublishPost: (ScheduledPost, PostFormat, com.example.data.model.VisualStyle) -> Unit,
    onRecordPostOutcome: (String, PostOutcome) -> Unit,
    onDeletePost: (String) -> Unit,
    onNavigateToCampaigns: () -> Unit,
    modifier: Modifier = Modifier
) {
    val products = (catalogState as? UiState.Success)?.data.orEmpty()
    val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()

    val activeCampaignsCount = campaigns.count { it.parsedStatus == CampaignStatus.ACTIVE }
    val readyPosts = posts.filter { it.parsedStatus != PostStatus.ARCHIVED }
    val soldPosts = posts.filter { it.parsedOutcome == PostOutcome.SOLD }
    val earnedCommissionUsd = soldPosts.sumOf { it.commissionUsd }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            RobotAvatarHeroCard(
                avatarState = avatarState,
                isBusy = isGeneratingPost
            )
        }

        if (appUpdateState is AppUpdateUiState.UpdateAvailable ||
            appUpdateState is AppUpdateUiState.Downloading ||
            appUpdateState is AppUpdateUiState.ReadyToInstall
        ) {
            item {
                AppUpdateAvailableBanner(
                    updateState = appUpdateState,
                    onClick = onOpenUpdateDialog
                )
            }
        }

        // Quick KPI + Instant Agent Call Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMiniCard(
                    label = "Campañas activas",
                    value = activeCampaignsCount.toString(),
                    accent = EmeraldMint,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToCampaigns() }
                )
                KpiMiniCard(
                    label = "Ventas cerradas",
                    value = "${soldPosts.size}",
                    accent = ElectricAmber,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onTriggerCallNow,
                    shape = MaterialTheme.shapes.medium,
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("test_agent_call_button")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = EmeraldMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Llamarme",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldMint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Probar aviso ahora",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Currency Exchange Rate & Commission Strip
        item {
            Surface(
                onClick = onOpenRatesDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_rates_banner"),
                shape = MaterialTheme.shapes.medium,
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = null,
                            tint = ElectricAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tasa hoy: 1 USD = ${marketConfig.cupPerUsd.toInt()} CUP • ${marketConfig.preferredCurrency.label}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = if (earnedCommissionUsd > 0) {
                                    "Comisión acumulada: +$${earnedCommissionUsd.toInt()} USD (${marketConfig.formatCupOnly(earnedCommissionUsd)})"
                                } else {
                                    "Toca para ajustar CUP/MLC y tus grupos frecuentes"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint
                            )
                        }
                    }
                    Text(
                        text = "Ajustar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Smart Peak-Hour Moments in Havana
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Llamadas inteligentes por momento clave",
                    style = MaterialTheme.typography.titleMedium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(HAVANA_MOMENTS) { preset ->
                        Surface(
                            onClick = {
                                onLaunchQuickMoment(
                                    preset.title,
                                    preset.goal,
                                    preset.hour,
                                    preset.minute,
                                    preset.tone
                                )
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = ObsidianCardElevated,
                            border = BorderStroke(1.dp, ElectricAmber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = ElectricAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Havana Cuba Market Intelligence Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = ObsidianCard,
                border = BorderStroke(1.dp, ElectricAmber.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = ElectricAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Radar Cuba • La Habana",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Qué necesitan más las personas hoy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricAmber
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshHavanaAnalysis,
                            modifier = Modifier.testTag("refresh_havana_radar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Actualizar análisis de La Habana",
                                tint = ElectricAmber
                            )
                        }
                    }

                    when (havanaAnalysisState) {
                        is UiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Analizando necesidades reales en La Habana y stock de TiendaMax.org...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        is UiState.Error -> {
                            Text(
                                text = havanaAnalysisState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralRed
                            )
                            OutlinedButton(
                                onClick = onRefreshHavanaAnalysis,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reintentar análisis de La Habana")
                            }
                        }

                        is UiState.Success -> {
                            val analysis = havanaAnalysisState.data
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = ObsidianCardElevated,
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = EmeraldMint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = analysis.pulseHeadline,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ElectricAmber
                                        )
                                    }
                                    Text(
                                        text = analysis.havanaInsight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                analysis.recommendations.forEach { rec ->
                                    val product = products.firstOrNull { it.id == rec.productId }
                                    HavanaSolutionRecommendationCard(
                                        recommendation = rec,
                                        product = product,
                                        marketConfig = marketConfig,
                                        isBusy = isGeneratingPost,
                                        onPublishSolution = { onGenerateFromRecommendation(rec) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Queue of ready/scheduled posts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Soluciones listas y resultados",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${readyPosts.size} en cola",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (postsState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (readyPosts.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Aún no hay anuncios en tu cola",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Toca 'Crear y publicar esta solución' arriba para generar texto, tarjeta visual y respuestas rápidas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(readyPosts, key = { it.id }) { post ->
                ScheduledPostCard(
                    post = post,
                    marketConfig = marketConfig,
                    onOpen = { onOpenPost(post) },
                    onPublish = { onPublishPost(post, PostFormat.FEED, com.example.data.model.VisualStyle.COLLAGE_CARD) },
                    onRecordOutcome = { outcome -> onRecordPostOutcome(post.id, outcome) },
                    onDelete = { onDeletePost(post.id) }
                )
            }
        }
    }
}

@Composable
private fun HavanaSolutionRecommendationCard(
    recommendation: HavanaRecommendation,
    product: TiendaMaxProduct?,
    marketConfig: MarketConfig,
    isBusy: Boolean,
    onPublishSolution: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianCardElevated,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (product != null) {
                    AsyncImage(
                        model = product.primaryImageUrl,
                        contentDescription = recommendation.solutionTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = "${recommendation.urgencyScore}% demanda La Habana",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = ElectricAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = recommendation.suggestedTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricAmber
                            )
                        }
                    }

                    Text(
                        text = recommendation.solutionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = recommendation.problemSolved,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (product != null) {
                        Text(
                            text = "${marketConfig.formatPriceLabel(product.precioActual)} • Público: ${recommendation.targetNeighborhoods}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricAmber.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            Button(
                onClick = onPublishSolution,
                enabled = !isBusy && product != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricAmber,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Crear paquete FB / Marketplace / WhatsApp", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledPostCard(
    post: ScheduledPost,
    marketConfig: MarketConfig,
    onOpen: () -> Unit,
    onPublish: () -> Unit,
    onRecordOutcome: (PostOutcome) -> Unit,
    onDelete: () -> Unit
) {
    val isPublished = post.parsedStatus == PostStatus.PUBLISHED
    val badgeBg = if (isPublished) EmeraldContainer else FacebookBlueContainer
    val badgeFg = if (isPublished) EmeraldMint else FacebookBlue

    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = post.productImageUrl,
                    contentDescription = post.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = post.parsedStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar publicación",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = post.solutionHeadline.ifBlank { post.productName },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = marketConfig.formatPriceLabel(post.productPrice),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricAmber
                    )
                    Text(
                        text = post.hook,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isPublished) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        PostOutcome.GOT_MESSAGES to ElectricAmber,
                        PostOutcome.SOLD to EmeraldMint,
                        PostOutcome.NO_INTEREST to CoralRed
                    ).forEach { (outcome, accent) ->
                        FilterChip(
                            selected = post.parsedOutcome == outcome,
                            onClick = { onRecordOutcome(outcome) },
                            label = { Text(outcome.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = accent
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Formatos / Resp.")
                }

                Button(
                    onClick = onPublish,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FacebookBlue,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPublished) "Republicar FB" else "Publicar FB")
                }
            }
        }
    }
}

@Composable
private fun AppUpdateAvailableBanner(
    updateState: AppUpdateUiState,
    onClick: () -> Unit
) {
    val (title, subtitle, ctaText) = when (updateState) {
        is AppUpdateUiState.UpdateAvailable -> {
            val size = AppUpdateManager.formatSizeMb(updateState.release.apkSizeBytes)
            Triple(
                "Nueva versión ${updateState.release.tagName} disponible",
                if (size.isNotBlank()) "Descarga directa ($size) e instala sin salir." else "Lista para descargar e instalar.",
                "Actualizar"
            )
        }
        is AppUpdateUiState.Downloading -> Triple(
            "Descargando ${updateState.release.tagName} (${updateState.progressPercent}%)",
            "Toca para ver el progreso",
            "${updateState.progressPercent}%"
        )
        is AppUpdateUiState.ReadyToInstall -> Triple(
            "Actualización ${updateState.release.tagName} lista",
            "Toca para instalar ahora",
            "Instalar"
        )
        else -> return
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_update_banner"),
        shape = MaterialTheme.shapes.medium,
        color = EmeraldContainer,
        border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = EmeraldMint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldMint,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldMint
            ) {
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

