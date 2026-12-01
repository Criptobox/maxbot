package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyDisplay
import com.example.data.model.MarketConfig
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketRatesDialog(
    initialConfig: MarketConfig,
    onDismiss: () -> Unit,
    onSave: (MarketConfig) -> Unit
) {
    var cupInput by remember(initialConfig) {
        mutableStateOf(initialConfig.cupPerUsd.toInt().toString())
    }
    var mlcInput by remember(initialConfig) {
        mutableStateOf(initialConfig.mlcPerUsd.toString())
    }
    var selectedCurrency by remember(initialConfig) {
        mutableStateOf(initialConfig.preferredCurrency)
    }
    val groups = remember(initialConfig) {
        mutableStateListOf<String>().apply { addAll(initialConfig.favoriteGroups) }
    }
    var newGroupName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    tint = ElectricAmber
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tasa del día y Grupos")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MaxBot convertirá automáticamente los precios de TiendaMax y tus tarjetas visuales.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = cupInput,
                        onValueChange = { cupInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("1 USD en CUP") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cup_rate_input")
                    )
                    OutlinedTextField(
                        value = mlcInput,
                        onValueChange = { mlcInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("1 USD en MLC") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mlc_rate_input")
                    )
                }

                Text(
                    text = "Mostrar precios como:",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricAmber
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurrencyDisplay.entries.forEach { display ->
                        FilterChip(
                            selected = selectedCurrency == display,
                            onClick = { selectedCurrency = display },
                            label = { Text(display.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricAmber
                            )
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tus grupos frecuentes en La Habana",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldMint
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            groups.forEach { group ->
                                InputChip(
                                    selected = true,
                                    onClick = {},
                                    label = { Text(group) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { groups.remove(group) },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Quitar grupo",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newGroupName,
                                onValueChange = { newGroupName = it },
                                placeholder = { Text("Agregar grupo de Facebook") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val clean = newGroupName.trim()
                                    if (clean.isNotBlank() && clean !in groups) {
                                        groups.add(clean)
                                        newGroupName = ""
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Agregar grupo",
                                    tint = ElectricAmber
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cup = cupInput.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialConfig.cupPerUsd
                    val mlc = mlcInput.toDoubleOrNull()?.coerceAtLeast(0.1) ?: initialConfig.mlcPerUsd
                    onSave(
                        MarketConfig(
                            cupPerUsd = cup,
                            mlcPerUsd = mlc,
                            preferredCurrency = selectedCurrency,
                            favoriteGroups = groups.toList().ifEmpty { MarketConfig().favoriteGroups },
                            githubRepo = initialConfig.githubRepo
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricAmber,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
