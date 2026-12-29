package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CelebrationEvent
import com.example.ui.theme.SkillShareThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val colorIndex: Int,
    val rotationSpeed: Float,
    val isCircle: Boolean,
)

@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    onDismiss: () -> Unit,
) {
    val ext = SkillShareThemeTokens.extended
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current

    val palette = remember(ext) {
        listOf(ext.tutoringAccent, ext.skillShareAccent, ext.success, ext.warning, ext.indigoAccent)
    }
    val particles = remember(event) {
        val rng = Random(event?.hashCode() ?: 42)
        List(38) {
            ConfettiParticle(
                angleRad = (rng.nextFloat() * 360f) * (Math.PI.toFloat() / 180f),
                speed = 0.25f + rng.nextFloat() * 0.75f,
                radius = 6f + rng.nextFloat() * 9f,
                colorIndex = rng.nextInt(5),
                rotationSpeed = (rng.nextFloat() - 0.5f) * 360f,
                isCircle = rng.nextBoolean(),
            )
        }
    }

    val burstProgress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.7f) }

    LaunchedEffect(event) {
        if (event != null) {
            burstProgress.snapTo(0f)
            cardScale.snapTo(0.72f)
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            burstProgress.animateTo(1f, animationSpec = tween(durationMillis = 1200))
            if (event.voucherCode == null) {
                delay(2400)
                onDismiss()
            }
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
    ) {
        if (event != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x880B0E14))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            ) {
                // Smooth Canvas confetti burst behind & around card
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = burstProgress.value
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f - 40f
                    val maxDist = size.minDimension * 0.58f
                    val alpha = (1f - (p * 0.75f)).coerceIn(0f, 1f)

                    particles.forEach { particle ->
                        val dist = maxDist * particle.speed * p
                        val gravity = 220f * p * p
                        val x = centerX + cos(particle.angleRad) * dist
                        val y = centerY + sin(particle.angleRad) * dist + gravity
                        val color = palette[particle.colorIndex].copy(alpha = alpha)

                        if (particle.isCircle) {
                            drawCircle(
                                color = color,
                                radius = particle.radius,
                                center = Offset(x, y),
                            )
                        } else {
                            rotate(degrees = particle.rotationSpeed * p, pivot = Offset(x, y)) {
                                drawRect(
                                    color = color,
                                    topLeft = Offset(x - particle.radius, y - particle.radius * 0.45f),
                                    size = Size(particle.radius * 2f, particle.radius * 0.9f),
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = cs.surfaceContainerLowest,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 340.dp)
                        .scale(cardScale.value)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .testTag("celebration_card"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    ) {
                        EditorialImage(
                            resId = R.drawable.img_3d_celebration,
                            contentDescription = "Celebration trophy",
                            modifier = Modifier
                                .size(140.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = event.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        if (event.xpGain > 0 || event.creditGain > 0) {
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (event.xpGain > 0) {
                                    Surface(
                                        color = ext.tutoringContainer,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, tint = ext.tutoringAccent, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "+${event.xpGain} XP",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ext.onTutoringContainer,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                if (event.creditGain > 0) {
                                    Surface(
                                        color = ext.warningContainer,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = ext.warning, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "+${event.creditGain} cr",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ext.onWarningContainer,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!event.voucherCode.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                color = ext.indigoContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, ext.indigoAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        clipboard.setText(AnnotatedString(event.voucherCode))
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = event.voucherCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.onIndigoContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy voucher code",
                                        tint = ext.indigoAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap code to copy • Saved in Wallet ledger",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.tutoringAccent),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("celebration_done_button"),
                        ) {
                            Text("Awesome!")
                        }
                    }
                }
            }
        }
    }
}
