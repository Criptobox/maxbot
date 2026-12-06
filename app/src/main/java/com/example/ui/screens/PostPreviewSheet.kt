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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.automation.FacebookShareHelper
import com.example.data.model.LeadStage
import com.example.data.model.MarketConfig
import com.example.data.model.PostFormat
import com.example.data.model.PostOutcome
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.VisualStyle
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostPreviewSheet(
    post: ScheduledPost,
    marketConfig: MarketConfig,
    onDismiss: () -> Unit,
    onSaveEdits: (hook: String, body: String, cta: String, hashtags: List<String>) -> Unit,
    onRecordOutcome: (String, PostOutcome) -> Unit,
    onAddLeadFromPost: (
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
    onPublishFacebook: (ScheduledPost, PostFormat, VisualStyle) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedFormat by remember { mutableStateOf(PostFormat.FEED) }
    var selectedVisualStyle by remember(post.id) {
        mutableStateOf(
            if (post.allImageUrls.size > 1) VisualStyle.COLLAGE_CARD else VisualStyle.PROMO_CARD
        )
    }
    var promoPreviewFile by remember(post.id, marketConfig, selectedVisualStyle) {
        mutableStateOf<File?>(null)
    }
    var showAddLeadDialog by remember { mutableStateOf(false) }

    var hook by remember(post.id) { mutableStateOf(post.hook) }
    var body by remember(post.id) { mutableStateOf(post.body) }
    var cta by remember(post.id) { mutableStateOf(post.cta) }
    var hashtagsText by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ")) }
    var copiedTag by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(post.id, post.productImageUrl, post.solutionHeadline, marketConfig, selectedVisualStyle) {
        if (selectedVisualStyle != VisualStyle.CLEAN_PHOTO) {
            promoPreviewFile = FacebookShareHelper.preparePromoPreviewFile(
                context = context,
                post = post,
                marketConfig = marketConfig,
                visualStyle = selectedVisualStyle
            )
        } else {
            promoPreviewFile = null
        }
    }

    val canEditCopy = post.parsedStatus != PostStatus.PUBLISHED && post.parsedStatus != PostStatus.ARCHIVED
    val livePost = post.copy(
        hook = hook,
        body = body,
        cta = cta,
        hashtags = hashtagsText.split(Regex("\\s+")).filter { it.isNotBlank() }
    )

    val displayImageModel: Any = if (selectedVisualStyle != VisualStyle.CLEAN_PHOTO && promoPreviewFile != null) {
        promoPreviewFile!!
    } else {
        post.productImageUrl
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = displayImageModel,
                    contentDescription = post.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (post.isCombo) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricAmber.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "COMBO 2 SOLUCIONES",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (post.solutionHeadline.isNotBlank()) {
                        Text(
                            text = post.solutionHeadline,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricAmber,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = post.productName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = marketConfig.formatPriceLabel(post.productPrice),
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Visual image style selector: Collage / Price Card / Clean Photo
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Diseño de imagen (${post.allImageUrls.size} fotos disponibles)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricAmber
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VisualStyle.entries.forEach { style ->
                        FilterChip(
                            selected = selectedVisualStyle == style,
                            onClick = { selectedVisualStyle = style },
                            label = { Text(style.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricAmber
                            )
                        )
                    }
                }
            }

            // 6 formatos: Grupos / Marketplace / WhatsApp / Exterior / Reels 15s / Revolico
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Canal y formato del texto",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricAmber
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PostFormat.entries.forEach { format ->
                        FilterChip(
                            selected = selectedFormat == format,
                            onClick = { selectedFormat = format },
                            label = { Text(format.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FacebookBlue.copy(alpha = 0.22f),
                                selectedLabelColor = FacebookBlue
                            )
                        )
                    }
                }
            }

            if (post.bestTimeHint.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = ElectricAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Horario sugerido: ${post.bestTimeHint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedFormat == PostFormat.FEED) {
                OutlinedTextField(
                    value = hook,
                    onValueChange = { if (canEditCopy) hook = it },
                    enabled = canEditCopy,
                    label = { Text("Gancho inicial") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_hook_input")
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { if (canEditCopy) body = it },
                    enabled = canEditCopy,
                    label = { Text("Texto del anuncio") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_body_input")
                )

                OutlinedTextField(
                    value = cta,
                    onValueChange = { if (canEditCopy) cta = it },
                    enabled = canEditCopy,
                    label = { Text("Llamado a la acción") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_cta_input")
                )

                OutlinedTextField(
                    value = hashtagsText,
                    onValueChange = { if (canEditCopy) hashtagsText = it },
                    enabled = canEditCopy,
                    label = { Text("Hashtags") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (canEditCopy && post.id.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onSaveEdits(
                                hook,
                                body,
                                cta,
                                hashtagsText.split(Regex("\\s+")).filter { it.isNotBlank() }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_post_edits_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Guardar cambios del anuncio")
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, FacebookBlue.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Vista lista para ${selectedFormat.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = FacebookBlue
                        )
                        if (selectedFormat == PostFormat.REVOLICO) {
                            Text(
                                text = "Título: ${livePost.revolicoTitle().length}/79 · Descripción: ${livePost.revolicoDescription(marketConfig).length}/999 — pega el título arriba y la descripción abajo en Revolico.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = livePost.formattedCopyFor(selectedFormat, marketConfig),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Guía para publicar en grupos: en FEED y Marketplace se abre la lista
            // de grupos de Facebook y la foto queda guardada en la galería para
            // elegirla; nunca en Revolico ni WhatsApp. En Marketplace la guía es el
            // flujo «Vender algo» (hasta 20 grupos a la vez); en FEED es grupo por
            // grupo. Es una línea informativa, no un diálogo.
            if (selectedFormat == PostFormat.FEED || selectedFormat == PostFormat.MARKETPLACE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (selectedFormat == PostFormat.MARKETPLACE) "Vender en hasta 20 grupos a la vez: entra a un grupo de compraventa y toca Vender algo. Elige la foto de la galería, pega la primera línea en Título, el precio en Precio y el resto en Descripción. Toca Siguiente, marca los grupos y publica. Solo salen los grupos que aceptan ventas." else "Se abre tu lista de grupos: entra al grupo, pega el texto y elige la foto de la galería. Es grupo por grupo.",
                        
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricAmber
                    )
                    if (marketConfig.favoriteGroups.isNotEmpty()) {
                        Text(
                            text = "Grupos recomendados para pegar",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            marketConfig.favoriteGroups.forEach { groupName ->
                                Surface(
                                    onClick = {
                                        FacebookShareHelper.copyPostText(context, groupName)
                                        copiedTag = groupName
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianCardElevated,
                                    border = BorderStroke(1.dp, ObsidianOutline)
                                ) {
                                    Text(
                                        text = if (copiedTag == groupName) "✓ $groupName" else groupName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick closing replies + 1-tap Save interested buyer to CRM
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = ObsidianCardElevated,
                border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = EmeraldMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Respuestas rápidas Messenger",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldMint
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddLeadDialog = true },
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Anotar cliente", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    QuickReplyRow(
                        question = "¿Precio?",
                        reply = livePost.resolvedPriceReply(marketConfig),
                        copied = copiedTag == "price",
                        onCopy = {
                            FacebookShareHelper.copyPostText(context, livePost.resolvedPriceReply(marketConfig))
                            copiedTag = "price"
                        }
                    )
                    QuickReplyRow(
                        question = "¿Dónde entregan?",
                        reply = livePost.resolvedDeliveryReply(),
                        copied = copiedTag == "delivery",
                        onCopy = {
                            FacebookShareHelper.copyPostText(context, livePost.resolvedDeliveryReply())
                            copiedTag = "delivery"
                        }
                    )
                    QuickReplyRow(
                        question = "¿Garantía / Pago?",
                        reply = livePost.resolvedWarrantyReply(),
                        copied = copiedTag == "warranty",
                        onCopy = {
                            FacebookShareHelper.copyPostText(context, livePost.resolvedWarrantyReply())
                            copiedTag = "warranty"
                        }
                    )
                }
            }

            if (post.id.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "¿Cómo funcionó este anuncio? (MaxBot aprende)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            PostOutcome.GOT_MESSAGES to ElectricAmber,
                            PostOutcome.SOLD to EmeraldMint,
                            PostOutcome.NO_INTEREST to CoralRed
                        ).forEach { (outcome, accent) ->
                            val selected = post.parsedOutcome == outcome
                            FilterChip(
                                selected = selected,
                                onClick = { onRecordOutcome(post.id, outcome) },
                                label = { Text(outcome.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent
                                )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        FacebookShareHelper.copyPostText(
                            context,
                            livePost.formattedCopyFor(selectedFormat, marketConfig)
                        )
                        copiedTag = "full_copy"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("copy_post_button")
                ) {
                    Icon(
                        imageVector = if (copiedTag == "full_copy") Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (copiedTag == "full_copy") "¡Copiado!" else stringResource(R.string.copy_post))
                }

                Button(
                    onClick = { onPublishFacebook(livePost, selectedFormat, selectedVisualStyle) },
                    modifier = Modifier
                        .weight(1.45f)
                        .height(52.dp)
                        .testTag("publish_facebook_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedFormat == PostFormat.WHATSAPP_STATUS) EmeraldMint else FacebookBlue,
                        contentColor = if (selectedFormat == PostFormat.WHATSAPP_STATUS) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onSecondary
                        }
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (selectedFormat) {
                            PostFormat.FEED -> "Publicar en FB"
                            PostFormat.MARKETPLACE -> "Vender en grupos"
                            PostFormat.WHATSAPP_STATUS -> "Subir a Estado"
                            PostFormat.DIASPORA -> "Publicar Exterior"
                            PostFormat.REELS -> "Compartir Reel"
                            PostFormat.REVOLICO -> "Copiar Revolico"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showAddLeadDialog) {
        AddLeadDialog(
            initialSolutionTitle = post.solutionHeadline.ifBlank { post.productName },
            initialProductId = post.productId,
            initialCommissionUsd = post.commissionUsd,
            onDismiss = { showAddLeadDialog = false },
            onSave = { name, contact, municipality, solution, prodId, comm, stage, notes, hours ->
                onAddLeadFromPost(name, contact, municipality, solution, prodId, comm, stage, notes, hours)
                showAddLeadDialog = false
            }
        )
    }
}

@Composable
private fun QuickReplyRow(
    question: String,
    reply: String,
    copied: Boolean,
    onCopy: () -> Unit
) {
    Surface(
        onClick = onCopy,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, if (copied) EmeraldMint else ObsidianOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricAmber,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = reply,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Icon(
                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = "Copiar respuesta",
                tint = if (copied) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
