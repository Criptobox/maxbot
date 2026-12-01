package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CampaignCadence
import com.example.data.model.CampaignGoal
import com.example.data.model.CopyTone
import com.example.data.model.TiendaMaxProduct
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

private data class TimePreset(val label: String, val hour: Int, val minute: Int)

private val TIME_PRESETS = listOf(
    TimePreset("09:00 AM Mañana", 9, 0),
    TimePreset("12:30 PM Mediodía", 12, 30),
    TimePreset("06:30 PM Apagón", 18, 30),
    TimePreset("07:30 PM Hora pico", 19, 30)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CampaignBuilderSheet(
    availableProducts: List<TiendaMaxProduct>,
    preselectedProduct: TiendaMaxProduct?,
    onDismiss: () -> Unit,
    onLaunchCampaign: (
        title: String,
        goal: CampaignGoal,
        cadence: CampaignCadence,
        hour: Int,
        minute: Int,
        tone: CopyTone,
        selectedProducts: List<TiendaMaxProduct>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedGoal by remember { mutableStateOf(CampaignGoal.FLASH_SALE) }
    var title by remember {
        mutableStateOf(
            preselectedProduct?.let { "Promo ${it.nombre.take(28)}" } ?: "Campaña Ofertas TiendaMax"
        )
    }
    var selectedCadence by remember { mutableStateOf(CampaignCadence.DAILY) }
    var selectedTimeIndex by remember { mutableIntStateOf(0) }
    var selectedTone by remember { mutableStateOf(CopyTone.PERSUASIVO) }

    val selectedIds = remember(preselectedProduct, availableProducts) {
        mutableStateListOf<Long>().apply {
            if (preselectedProduct != null) {
                add(preselectedProduct.id)
            } else {
                availableProducts.take(3).forEach { add(it.id) }
            }
        }
    }

    val chosenProducts = availableProducts.filter { it.id in selectedIds }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Programar campaña automática",
                style = MaterialTheme.typography.headlineSmall
            )

            // Step 1: Objective & Name
            Text(
                text = "1. Elige el objetivo",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricAmber
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampaignGoal.entries.forEach { goal ->
                    FilterChip(
                        selected = selectedGoal == goal,
                        onClick = { selectedGoal = goal },
                        label = { Text(goal.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricAmber
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Nombre de la campaña") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campaign_title_input")
            )

            // Step 2: Schedule Cadence & Time
            Text(
                text = "2. Frecuencia y horario de publicación",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricAmber
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampaignCadence.entries.forEach { cadence ->
                    FilterChip(
                        selected = selectedCadence == cadence,
                        onClick = { selectedCadence = cadence },
                        label = { Text(cadence.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricAmber
                        )
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TIME_PRESETS.forEachIndexed { idx, preset ->
                    FilterChip(
                        selected = selectedTimeIndex == idx,
                        onClick = { selectedTimeIndex = idx },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldMint.copy(alpha = 0.18f),
                            selectedLabelColor = EmeraldMint
                        )
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CopyTone.entries.forEach { tone ->
                    FilterChip(
                        selected = selectedTone == tone,
                        onClick = { selectedTone = tone },
                        label = { Text("Tono: ${tone.label}") }
                    )
                }
            }

            // Step 3: Products
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3. Productos TiendaMax (${chosenProducts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricAmber
                )
                OutlinedButton(
                    onClick = {
                        selectedIds.clear()
                        availableProducts.take(3).forEach { selectedIds.add(it.id) }
                    }
                ) {
                    Text("Top 3 auto")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                availableProducts.take(10).forEach { prod ->
                    val checked = prod.id in selectedIds
                    Surface(
                        onClick = {
                            if (checked) {
                                selectedIds.remove(prod.id)
                            } else if (selectedIds.size < 20) {
                                selectedIds.add(prod.id)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (checked) ObsidianCardElevated else ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (checked) ElectricAmber else ObsidianOutline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (checked) ElectricAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = prod.nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$${prod.precioActual.toInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricAmber
                            )
                        }
                    }
                }
            }

            val preset = TIME_PRESETS[selectedTimeIndex]
            Button(
                onClick = {
                    onLaunchCampaign(
                        title,
                        selectedGoal,
                        selectedCadence,
                        preset.hour,
                        preset.minute,
                        selectedTone,
                        chosenProducts
                    )
                },
                enabled = chosenProducts.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("launch_campaign_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricAmber,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Activar campaña y generar primer post",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
