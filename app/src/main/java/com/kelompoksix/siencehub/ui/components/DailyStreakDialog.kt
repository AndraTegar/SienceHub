package com.kelompoksix.siencehub.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kelompoksix.siencehub.data.repositories.DailyStreakDayItem
import com.kelompoksix.siencehub.ui.theme.BorderSubtle
import com.kelompoksix.siencehub.ui.theme.SagePrimary
import com.kelompoksix.siencehub.ui.theme.SurfaceOffWhite
import com.kelompoksix.siencehub.ui.theme.SurfaceWhite
import com.kelompoksix.siencehub.ui.theme.TextPrimary
import com.kelompoksix.siencehub.ui.theme.TextSecondary
import com.kelompoksix.siencehub.utils.AppSettingsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DailyStreakDialog(
    streakDays: Int,
    weekDays: List<DailyStreakDayItem>,
    onDismiss: () -> Unit
) {
    val safeStreak = streakDays.coerceAtLeast(1)
    val flameOrange = Color(0xFFEA580C)
    val flameAmber = Color(0xFFF59E0B)
    val flameWarmBg = if (AppSettingsManager.isDarkMode) Color(0xFF2B1D13) else Color(0xFFFFF7ED)

    val cardScale = remember { Animatable(0.88f) }
    val cardAlpha = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.55f) }
    val countAnim = remember { Animatable(0f) }
    val todayPopScale = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "flamePulse")
    val flamePulse by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScale"
    )

    LaunchedEffect(safeStreak) {
        launch {
            cardAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(80)
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(140)
            countAnim.animateTo(
                targetValue = safeStreak.toFloat(),
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(340)
            todayPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val displayedStreak = if (safeStreak <= 1) 1 else countAnim.value.roundToInt().coerceAtLeast(1)

    val subtitleMessage = when {
        safeStreak == 1 -> "Langkah pertama hari ini sudah tercatat. Pertahankan besok untuk membangun kebiasaan belajar."
        safeStreak < 5 -> "Konsistensi yang bagus. Tinggal ${5 - safeStreak} hari lagi menuju lencana Si Paling Rajin."
        else -> "Luar biasa! Kamu sudah menjaga ritme belajar sains selama $safeStreak hari tanpa putus."
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, BorderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                    alpha = cardAlpha.value
                }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                // Medali Api Geometris Beranimasi
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = emblemScale.value * flamePulse
                            scaleY = emblemScale.value * flamePulse
                        }
                        .background(flameWarmBg, CircleShape)
                        .border(1.5.dp, flameOrange.copy(alpha = 0.28f), CircleShape)
                ) {
                    Canvas(modifier = Modifier.size(52.dp)) {
                        val w = size.width
                        val h = size.height

                        // Siluet lidah api luar
                        val outerFlame = Path().apply {
                            moveTo(w * 0.50f, h * 0.04f)
                            cubicTo(w * 0.84f, h * 0.30f, w * 0.92f, h * 0.62f, w * 0.76f, h * 0.84f)
                            cubicTo(w * 0.66f, h * 0.95f, w * 0.34f, h * 0.95f, w * 0.24f, h * 0.84f)
                            cubicTo(w * 0.08f, h * 0.62f, w * 0.18f, h * 0.34f, w * 0.50f, h * 0.04f)
                            close()
                        }
                        drawPath(
                            path = outerFlame,
                            brush = Brush.verticalGradient(
                                colors = listOf(flameAmber, flameOrange)
                            )
                        )

                        // Inti api dalam yang lebih terang
                        val innerFlame = Path().apply {
                            moveTo(w * 0.50f, h * 0.34f)
                            cubicTo(w * 0.70f, h * 0.52f, w * 0.72f, h * 0.74f, w * 0.62f, h * 0.86f)
                            cubicTo(w * 0.55f, h * 0.93f, w * 0.45f, h * 0.93f, w * 0.38f, h * 0.86f)
                            cubicTo(w * 0.28f, h * 0.74f, w * 0.30f, h * 0.52f, w * 0.50f, h * 0.34f)
                            close()
                        }
                        drawPath(
                            path = innerFlame,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFFFEF08A), flameAmber)
                            )
                        )

                        // Titik inti hangat di dasar api
                        drawCircle(
                            color = Color(0xFFFFFBEB),
                            radius = w * 0.09f,
                            center = Offset(w * 0.50f, h * 0.76f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$displayedStreak",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = flameOrange
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hari Streak",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitleMessage,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Baris Kalender 7 Hari (Sen - Min)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceOffWhite,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekDays.forEach { day ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = day.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (day.isToday) flameOrange else TextSecondary
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    // Lingkaran dasar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    day.isCompleted && !day.isToday -> SagePrimary
                                                    else -> BorderSubtle.copy(alpha = 0.55f)
                                                }
                                            )
                                    )

                                    if (day.isToday) {
                                        // Lingkaran hari ini terisi dengan animasi pop
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = todayPopScale.value
                                                    scaleY = todayPopScale.value
                                                }
                                                .clip(CircleShape)
                                                .background(flameOrange)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Hadir hari ini",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else if (day.isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Hadir",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Mulai Belajar",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
