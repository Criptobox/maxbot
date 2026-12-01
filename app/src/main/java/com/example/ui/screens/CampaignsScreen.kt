package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.automation.CampaignNotificationHelper
import com.example.data.model.Campaign
import com.example.data.model.CampaignCadence
import com.example.data.model.CampaignGoal
import com.example.data.model.CampaignStatus
import com.example.data.model.CopyTone
import com.example.data.model.TiendaMaxProduct
import com.example.ui.UiState
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CampaignsScreen(
    campaignsState: UiState<List<Campaign>>,
    catalogState: UiState<List<TiendaMaxProduct>>,
    preselectedProduct: TiendaMaxProduct?,
    isGeneratingPost: Boolean,
    onClearPreselectedProduct: () -> Unit,
    onCreateCampaign: (
        title: String,
        goal: CampaignGoal,
        cadence: CampaignCadence,
        hour: Int,
        minute: Int,
        tone: CopyTone,
        selectedProducts: List<TiendaMaxProduct>
    ) -> Unit,
    onToggleStatus: (Campaign) -> Unit,
    onGenerateNextPost: (Campaign, List<TiendaMaxProduct>) -> Unit,
    onTestCampaignCall: (Campaign) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBuilder by remember(preselectedProduct) { mutableStateOf(preselectedProduct != null) }
    var hasNotifPermission by remember {
        mutableStateOf(CampaignNotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val products = (catalogState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Campañas con Llamada",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "MaxBot te llama cuando toca publicar una solución en Facebook",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showBuilder = true },
                    enabled = products.isNotEmpty(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_campaign_builder_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.new_campaign), fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ElectricAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = ElectricAmber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permite que MaxBot te llame",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Activa los avisos para recibir la llamada de publicación a la hora exacta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        ) {
                            Text(stringResource(R.string.enable_notifications))
                        }
                    }
                }
            }
        }

        when (campaignsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Text(
                            text = campaignsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val campaigns = campaignsState.data
                if (campaigns.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = ElectricAmber,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Aún no tienes campañas programadas",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Programa en 3 pasos qué soluciones necesita La Habana y a qué hora quieres que MaxBot te llame para publicar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { showBuilder = true },
                                    enabled = products.isNotEmpty(),
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricAmber,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Crear primera campaña", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(campaigns, key = { it.id }) { campaign ->
                        CampaignCard(
                            campaign = campaign,
                            isBusy = isGeneratingPost,
                            onToggle = { onToggleStatus(campaign) },
                            onGenerateNext = { onGenerateNextPost(campaign, products) },
                            onTestCall = { onTestCampaignCall(campaign) },
                            onDelete = { onDeleteCampaign(campaign.id) }
                        )
                    }
                }
            }
        }
    }

    if (showBuilder) {
        CampaignBuilderSheet(
            availableProducts = products,
            preselectedProduct = preselectedProduct,
            onDismiss = {
                showBuilder = false
                onClearPreselectedProduct()
            },
            onLaunchCampaign = { title, goal, cadence, hour, minute, tone, selectedProducts ->
                onCreateCampaign(title, goal, cadence, hour, minute, tone, selectedProducts)
                showBuilder = false
                onClearPreselectedProduct()
            }
        )
    }
}

@Composable
private fun CampaignCard(
    campaign: Campaign,
    isBusy: Boolean,
    onToggle: () -> Unit,
    onGenerateNext: () -> Unit,
    onTestCall: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = campaign.parsedStatus == CampaignStatus.ACTIVE
    val nextRunFormatted = remember(campaign.nextRunAtMillis) {
        if (campaign.nextRunAtMillis > 0L) {
            SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault())
                .format(Date(campaign.nextRunAtMillis))
        } else {
            "%02d:%02d".format(campaign.preferredHour, campaign.preferredMinute)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ObsidianCard,
        border = BorderStroke(
            1.dp,
            if (isActive) EmeraldMint.copy(alpha = 0.4f) else ObsidianOutline
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isActive) EmeraldContainer else ObsidianCardElevated
                        ) {
                            Text(
                                text = if (isActive) "ACTIVA" else "PAUSADA",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = campaign.parsedCadence.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = campaign.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = isActive,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = EmeraldMint
                    )
                )
            }

            Text(
                text = "Soluciones (${campaign.productNames.size}): ${campaign.productNames.take(3).joinToString(", ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Llamada: $nextRunFormatted • ${campaign.postsGeneratedCount} posts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar campaña",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onGenerateNext,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Siguiente post", maxLines = 1)
                }

                Button(
                    onClick = onTestCall,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldMint,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Llamarme", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
