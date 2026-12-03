package com.example.ui.screens

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentCallPayload
import com.example.data.model.AgentMood
import com.example.data.model.MarketConfig
import com.example.data.model.PostFormat
import com.example.data.model.ScheduledPost
import com.example.data.model.VisualStyle
import com.example.ui.components.RobotAvatarImage
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomingAgentCallScreen(
    callPayload: AgentCallPayload,
    marketConfig: MarketConfig,
    isBusy: Boolean,
    onPublishNow: (ScheduledPost, PostFormat, VisualStyle) -> Unit,
    onSwitchUrgentTone: () -> Unit,
    onEditPost: (ScheduledPost) -> Unit,
    onSnooze15Min: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var answered by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(PostFormat.FEED) }
    var selectedStyle by remember { mutableStateOf(VisualStyle.COLLAGE_CARD) }

    val ringtone: Ringtone? = remember(context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)
        }.getOrNull()
    }

    val vibrator: Vibrator? = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale("es", "ES")
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(answered) {
        if (!answered) {
            runCatching { ringtone?.play() }
            runCatching {
                val pattern = longArrayOf(0L, 450L, 350L, 450L, 800L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            }
        } else {
            runCatching { ringtone?.stop() }
            runCatching { vibrator?.cancel() }
        }
        onDispose {
            runCatching { ringtone?.stop() }
            runCatching { vibrator?.cancel() }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ringtone?.stop() }
            runCatching { vibrator?.cancel() }
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    LaunchedEffect(answered, ttsReady) {
        if (answered && ttsReady) {
            val priceNote = callPayload.post?.let { post ->
                " El precio listo es ${post.productPrice.toInt()} dólares. Para pagar en MN, escríbeme por WhatsApp."
            }.orEmpty()
            val speech = buildString {
                append("Hola, soy MaxBot. ")
                append(callPayload.reasonToPublishNow)
                append(" La solución recomendada para La Habana es: ")
                append(callPayload.solutionPitch)
                append(".")
                append(priceNote)
                append(" Puedes publicar ahora mismo en Grupos, Marketplace o Estado de WhatsApp.")
            }
            runCatching {
                tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "maxbot_call_brief")
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianCardElevated, ObsidianBg, ObsidianBg)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (answered) EmeraldMint else ElectricAmber).copy(alpha = 0.16f),
                    border = BorderStroke(
                        1.dp,
                        (if (answered) EmeraldMint else ElectricAmber).copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (answered) Icons.Rounded.GraphicEq else Icons.Rounded.Call,
                            contentDescription = null,
                            tint = if (answered) EmeraldMint else ElectricAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (answered) "EN LLAMADA • MAXBOT" else "LLAMADA DEL AGENTE • PUBLICAR AHORA",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (answered) EmeraldMint else ElectricAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = callPayload.callTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = callPayload.reasonToPublishNow,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .scale(if (!answered) pulseScale else 1.04f)
                        .background(
                            color = (if (answered) EmeraldMint else ElectricAmber).copy(alpha = 0.12f),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .background(
                            color = (if (answered) EmeraldMint else ElectricAmber).copy(alpha = 0.18f),
                            shape = CircleShape
                        )
                )
                RobotAvatarImage(
                    mood = if (answered) AgentMood.HAPPY else AgentMood.PLAY,
                    size = 136.dp
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Solución lista para La Habana",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricAmber
                    )
                    Text(
                        text = callPayload.solutionPitch,
                        style = MaterialTheme.typography.titleLarge
                    )
                    callPayload.post?.let { post ->
                        Text(
                            text = marketConfig.formatPriceLabel(post.productPrice),
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldMint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = post.hook,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!answered) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("decline_call_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = CoralRed,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.decline_call),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.decline_call),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onSnooze15Min,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("snooze_call_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = ObsidianCardElevated,
                                contentColor = ElectricAmber
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = stringResource(R.string.snooze_call),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.snooze_call),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = { answered = true },
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("answer_call_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = EmeraldMint,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = stringResource(R.string.answer_call),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.answer_call),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val readyPost = callPayload.post
                    if (readyPost != null) {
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
                            FilterChip(
                                selected = selectedStyle != VisualStyle.CLEAN_PHOTO,
                                onClick = {
                                    selectedStyle = if (selectedStyle == VisualStyle.COLLAGE_CARD) {
                                        VisualStyle.CLEAN_PHOTO
                                    } else {
                                        VisualStyle.COLLAGE_CARD
                                    }
                                },
                                label = { Text(if (selectedStyle == VisualStyle.CLEAN_PHOTO) "Foto limpia" else "Collage / Tarjeta") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricAmber.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricAmber
                                )
                            )
                        }

                        Button(
                            onClick = { onPublishNow(readyPost, selectedFormat, selectedStyle) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("call_publish_facebook_button"),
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
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (selectedFormat) {
                                    PostFormat.FEED -> "Publicar solución en Facebook"
                                    PostFormat.MARKETPLACE -> "Publicar en Marketplace"
                                    PostFormat.WHATSAPP_STATUS -> "Subir a Estado WhatsApp"
                                    PostFormat.DIASPORA -> "Publicar para Exterior"
                                    PostFormat.REELS -> "Compartir Guion Reels"
                                    PostFormat.REVOLICO -> "Copiar para Revolico"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSwitchUrgentTone,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Más urgente")
                            }

                            OutlinedButton(
                                onClick = { onEditPost(readyPost) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Editar / Respuestas")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Terminar llamada")
                    }
                }
            }
        }
    }
}
