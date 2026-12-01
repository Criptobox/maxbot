package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.FacebookShareHelper
import com.example.data.model.ClientLead
import com.example.data.model.LeadStage
import com.example.data.model.MarketConfig
import com.example.ui.UiState
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HAVANA_MUNICIPALITIES = listOf(
    "Vedado / Plaza",
    "Playa",
    "Centro Habana",
    "Cerro",
    "Marianao",
    "Diez de Octubre",
    "Boyeros",
    "Habana del Este"
)

@Composable
fun LeadsScreen(
    leadsState: UiState<List<ClientLead>>,
    marketConfig: MarketConfig,
    onAddLead: (
        name: String,
        contact: String,
        municipality: String,
        solutionTitle: String,
        productId: Long,
        estimatedCommissionUsd: Double,
        stage: LeadStage,
        notes: String,
        followUpHours: Int
    ) -> Unit,
    onUpdateStage: (ClientLead, LeadStage) -> Unit,
    onScheduleReminder: (ClientLead, Int) -> Unit,
    onDeleteLead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val leads = (leadsState as? UiState.Success)?.data.orEmpty()
    val pendingLeadsCount = leads.count {
        it.parsedStage == LeadStage.ASKED || it.parsedStage == LeadStage.TO_CONFIRM
    }
    val closedLeadsCount = leads.count { it.parsedStage == LeadStage.SOLD }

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
                        text = "Agenda de Clientes",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "$pendingLeadsCount por cerrar • $closedLeadsCount cerrados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_lead_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anotar", fontWeight = FontWeight.Bold)
                }
            }
        }

        when (leadsState) {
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
                    Text(
                        text = leadsState.message,
                        color = CoralRed,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                if (leads.isEmpty()) {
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
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = ElectricAmber,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Anota a quienes te escriban",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Guarda su nombre, municipio en La Habana y programa un aviso para no perder ventas que quedan 'por confirmar'.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricAmber,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Anotar primer interesado", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(leads, key = { it.id }) { lead ->
                        ClientLeadCard(
                            lead = lead,
                            marketConfig = marketConfig,
                            onUpdateStage = { stage -> onUpdateStage(lead, stage) },
                            onRemind3h = { onScheduleReminder(lead, 3) },
                            onRemind24h = { onScheduleReminder(lead, 24) },
                            onDelete = { onDeleteLead(lead.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLeadDialog(
            initialSolutionTitle = "",
            initialProductId = 0L,
            initialCommissionUsd = 0.0,
            onDismiss = { showAddDialog = false },
            onSave = { name, contact, municipality, solution, prodId, comm, stage, notes, hours ->
                onAddLead(name, contact, municipality, solution, prodId, comm, stage, notes, hours)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientLeadCard(
    lead: ClientLead,
    marketConfig: MarketConfig,
    onUpdateStage: (LeadStage) -> Unit,
    onRemind3h: () -> Unit,
    onRemind24h: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val reminderLabel = remember(lead.followUpAtMillis) {
        if (lead.followUpAtMillis > System.currentTimeMillis()) {
            val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault())
            "Aviso: ${fmt.format(Date(lead.followUpAtMillis))}"
        } else {
            ""
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ObsidianCard,
        border = BorderStroke(
            1.dp,
            if (lead.parsedStage == LeadStage.SOLD) EmeraldMint.copy(alpha = 0.5f) else ObsidianOutline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = ElectricAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lead.municipality,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricAmber
                        )
                        if (lead.estimatedCommissionUsd > 0) {
                            Text(
                                text = "• +$${lead.estimatedCommissionUsd.toInt()} (${marketConfig.formatCupOnly(lead.estimatedCommissionUsd)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint
                            )
                        }
                    }
                }
                Row {
                    if (lead.contact.isNotBlank()) {
                        IconButton(
                            onClick = { FacebookShareHelper.copyPostText(context, lead.contact) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar contacto",
                                tint = FacebookBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar cliente",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianCardElevated
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = lead.solutionTitle,
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (lead.contact.isNotBlank()) {
                        Text(
                            text = "Contacto: ${lead.contact}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (lead.notes.isNotBlank()) {
                        Text(
                            text = lead.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (reminderLabel.isNotBlank()) {
                        Text(
                            text = reminderLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LeadStage.entries.forEach { stage ->
                    val selected = lead.parsedStage == stage
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateStage(stage) },
                        label = { Text(stage.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (stage == LeadStage.SOLD) {
                                EmeraldContainer
                            } else {
                                ElectricAmber.copy(alpha = 0.2f)
                            },
                            selectedLabelColor = if (stage == LeadStage.SOLD) EmeraldMint else ElectricAmber
                        )
                    )
                }
            }

            if (lead.parsedStage != LeadStage.SOLD) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRemind3h,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Avisar en 3h")
                    }
                    OutlinedButton(
                        onClick = onRemind24h,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Avisar mañana")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddLeadDialog(
    initialSolutionTitle: String,
    initialProductId: Long,
    initialCommissionUsd: Double,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        contact: String,
        municipality: String,
        solutionTitle: String,
        productId: Long,
        estimatedCommissionUsd: Double,
        stage: LeadStage,
        notes: String,
        followUpHours: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var municipality by remember { mutableStateOf(HAVANA_MUNICIPALITIES.first()) }
    var solutionTitle by remember(initialSolutionTitle) {
        mutableStateOf(initialSolutionTitle.ifBlank { "Solución TiendaMax" })
    }
    var notes by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(LeadStage.TO_CONFIRM) }
    var followUpHours by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Anotar cliente interesado") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre en Facebook / WhatsApp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Teléfono o usuario Messenger") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = solutionTitle,
                    onValueChange = { solutionTitle = it },
                    label = { Text("Solución que preguntó") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Municipio en La Habana",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricAmber
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HAVANA_MUNICIPALITIES.forEach { muni ->
                        FilterChip(
                            selected = municipality == muni,
                            onClick = { municipality = muni },
                            label = { Text(muni, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Nota rápida (ej. paga en CUP al recibir)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Recordatorio de seguimiento",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldMint
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0 to "Sin aviso", 3 to "En 3 horas", 24 to "Mañana").forEach { (hrs, lbl) ->
                        FilterChip(
                            selected = followUpHours == hrs,
                            onClick = { followUpHours = hrs },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        contact,
                        municipality,
                        solutionTitle,
                        initialProductId,
                        initialCommissionUsd,
                        stage,
                        notes,
                        followUpHours
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricAmber,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Guardar cliente", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
