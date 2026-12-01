package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentMood
import com.example.ui.AgentAvatarState
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

fun AgentMood.drawableRes(): Int = when (this) {
    AgentMood.HAPPY -> R.drawable.avatar_happy
    AgentMood.PLAY -> R.drawable.avatar_play
    AgentMood.WALK -> R.drawable.avatar_walk
    AgentMood.SIT -> R.drawable.avatar_sit
    AgentMood.SAD -> R.drawable.avatar_sad
    AgentMood.LOW_BATTERY -> R.drawable.avatar_low_battery
    AgentMood.BORING -> R.drawable.avatar_boring
}

@Composable
fun RobotAvatarImage(
    mood: AgentMood,
    size: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "robot_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val glowColor = when (mood) {
        AgentMood.LOW_BATTERY, AgentMood.SAD -> CoralRed.copy(alpha = 0.25f)
        AgentMood.HAPPY, AgentMood.PLAY -> ElectricAmber.copy(alpha = 0.28f)
        AgentMood.WALK -> EmeraldMint.copy(alpha = 0.24f)
        else -> ElectricAmber.copy(alpha = 0.16f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        radius = this.size.minDimension * 0.55f
                    )
                )
            }
    ) {
        AnimatedContent(
            targetState = mood,
            transitionSpec = {
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                    fadeOut(animationSpec = tween(150))
            },
            label = "avatar_mood"
        ) { currentMood ->
            Image(
                painter = painterResource(id = currentMood.drawableRes()),
                contentDescription = "Avatar del agente MaxBot en estado ${currentMood.name}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size * 0.92f)
                    .offset(y = floatOffset.dp)
            )
        }
    }
}

@Composable
fun RobotAvatarHeroCard(
    avatarState: AgentAvatarState,
    isBusy: Boolean,
    modifier: Modifier = Modifier
) {
    val statusColor = when {
        isBusy -> ElectricAmber
        avatarState.mood == AgentMood.LOW_BATTERY || avatarState.mood == AgentMood.SAD -> CoralRed
        avatarState.mood == AgentMood.SIT -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> EmeraldMint
    }
    val statusLabel = when {
        isBusy -> "IA TRABAJANDO"
        avatarState.mood == AgentMood.WALK -> "SINCRONIZANDO"
        avatarState.mood == AgentMood.LOW_BATTERY -> "REVISAR RED"
        avatarState.mood == AgentMood.SIT -> "EN PAUSA"
        else -> "AGENTE ACTIVO"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ObsidianCardElevated,
                            ObsidianCard
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RobotAvatarImage(
                    mood = avatarState.mood,
                    size = 98.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(statusColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = avatarState.headline,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = avatarState.subtext,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
