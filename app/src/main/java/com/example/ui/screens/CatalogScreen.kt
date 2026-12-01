package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CopyTone
import com.example.data.model.MarketConfig
import com.example.data.model.TiendaMaxProduct
import com.example.ui.UiState
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

private fun TiendaMaxProduct.solutionAngle(): String {
    val text = "$categoria $subcategoria $nombre".uppercase()
    return when {
        "INVERSOR" in text || "BATER" in text || "SOLAR" in text || "ENERGIA" in text || "PLANTA" in text ->
            "Solución: Respaldo eléctrico ante apagones"
        "VENTILADOR" in text || "AIRE" in text || "CLIMA" in text ->
            "Solución: Frescura y descanso sin calor"
        "REFRIG" in text || "FREEZER" in text || "NEVERA" in text ->
            "Solución: Conserva alimentos sin pérdidas"
        "TELEFON" in text || "CELULAR" in text || "ROUTER" in text || "MODEM" in text ->
            "Solución: Conexión y comunicación continua"
        "OLLA" in text || "COCINA" in text || "HORNILLA" in text || "FREIDORA" in text ->
            "Solución: Cocina rápida con menor consumo"
        else -> "Solución práctica para el hogar en Cuba"
    }
}

@Composable
fun CatalogScreen(
    catalogState: UiState<List<TiendaMaxProduct>>,
    marketConfig: MarketConfig,
    isOfflineCatalog: Boolean,
    comboFirstProduct: TiendaMaxProduct?,
    searchQuery: String,
    selectedCategory: String,
    isGeneratingPost: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onOpenRatesDialog: () -> Unit,
    onRefresh: () -> Unit,
    onQuickFacebookPost: (TiendaMaxProduct, CopyTone) -> Unit,
    onComboClick: (TiendaMaxProduct) -> Unit,
    onCancelCombo: () -> Unit,
    onAddToCampaign: (TiendaMaxProduct) -> Unit,
    modifier: Modifier = Modifier
) {
    val allProducts = (catalogState as? UiState.Success)?.data.orEmpty()
    val categories = remember(allProducts) {
        listOf("TODAS") + allProducts.map { it.categoria.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val filteredProducts = remember(allProducts, searchQuery, selectedCategory) {
        allProducts.filter { product ->
            val matchesCat = selectedCategory == "TODAS" ||
                product.categoria.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                product.nombre.contains(q, ignoreCase = true) ||
                product.categoria.contains(q, ignoreCase = true) ||
                product.subcategoria.contains(q, ignoreCase = true) ||
                product.solutionAngle().contains(q, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Soluciones TiendaMax.org",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isOfflineCatalog) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = ElectricAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (allProducts.isNotEmpty()) {
                                val modeTag = if (isOfflineCatalog) "Caché offline" else "En vivo"
                                "${filteredProducts.size} • $modeTag • 1 USD=${marketConfig.cupPerUsd.toInt()} CUP"
                            } else {
                                "Sincronización directa en vivo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOfflineCatalog) ElectricAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onOpenRatesDialog) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Ajustar tasa de cambio",
                            tint = EmeraldMint
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Actualizar soluciones",
                            tint = ElectricAmber
                        )
                    }
                }
            }

            // Combo active banner when user picked first item
            if (comboFirstProduct != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ElectricAmber)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Armando Combo 2x1",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricAmber,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Base: ${comboFirstProduct.nombre}. Toca 'Sumar Combo' en otro producto.",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onCancelCombo) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar combo")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar necesidad: apagones, calor, cocina...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Apagones", "Calor", "Cocina", "Conectividad")) { need ->
                    FilterChip(
                        selected = searchQuery.equals(need, ignoreCase = true),
                        onClick = {
                            onSearchChange(if (searchQuery.equals(need, ignoreCase = true)) "" else need)
                        },
                        label = { Text(need) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldMint
                        )
                    )
                }
                if (categories.size > 1) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onCategorySelect(category) },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricAmber
                            )
                        )
                    }
                }
            }
        }

        when (catalogState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Cargando soluciones de tiendamax.org...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = catalogState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CoralRed
                        )
                        Button(onClick = onRefresh) {
                            Text("Reintentar sincronización")
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No se encontraron soluciones con ese filtro.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            TiendaMaxSolutionCard(
                                product = product,
                                marketConfig = marketConfig,
                                comboFirstProduct = comboFirstProduct,
                                isGeneratingPost = isGeneratingPost,
                                onQuickPost = { onQuickFacebookPost(product, CopyTone.PERSUASIVO) },
                                onComboClick = { onComboClick(product) },
                                onAddToCampaign = { onAddToCampaign(product) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TiendaMaxSolutionCard(
    product: TiendaMaxProduct,
    marketConfig: MarketConfig,
    comboFirstProduct: TiendaMaxProduct?,
    isGeneratingPost: Boolean,
    onQuickPost: () -> Unit,
    onComboClick: () -> Unit,
    onAddToCampaign: () -> Unit
) {
    val isComboBase = comboFirstProduct?.id == product.id
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianCard,
        border = BorderStroke(1.dp, if (isComboBase) ElectricAmber else ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                AsyncImage(
                    model = product.primaryImageUrl,
                    contentDescription = product.nombre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricAmber.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = product.solutionAngle(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (product.descuento > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CoralContainer
                            ) {
                                Text(
                                    text = "-${product.descuento}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = product.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = marketConfig.formatPriceLabel(product.precioActual),
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricAmber,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.precioOriginal > product.precioActual) {
                            Text(
                                text = "$${product.precioOriginal.toInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    if (product.comision > 0) {
                        Text(
                            text = "Tu ganancia: +$${product.comision.toInt()} ${product.comisionMoneda} (${marketConfig.formatCupOnly(product.comision)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMint,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (product.specs.isNotEmpty()) {
                        Text(
                            text = product.specs.take(2).joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onComboClick,
                    enabled = !isGeneratingPost,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            isComboBase -> "Base"
                            comboFirstProduct != null -> "Sumar Combo"
                            else -> "Combo"
                        },
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onAddToCampaign,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScheduleSend,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Campaña", maxLines = 1)
                }

                Button(
                    onClick = onQuickPost,
                    enabled = !isGeneratingPost,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Vender", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
