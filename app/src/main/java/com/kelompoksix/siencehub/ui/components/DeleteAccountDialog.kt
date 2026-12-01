package com.kelompoksix.siencehub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseAuth
import com.kelompoksix.siencehub.data.repositories.AccountRepository
import com.kelompoksix.siencehub.ui.theme.BorderSubtle
import com.kelompoksix.siencehub.ui.theme.StatusDanger
import com.kelompoksix.siencehub.ui.theme.StatusSuccess
import com.kelompoksix.siencehub.ui.theme.SurfaceOffWhite
import com.kelompoksix.siencehub.ui.theme.SurfaceWhite
import com.kelompoksix.siencehub.ui.theme.TextPrimary
import com.kelompoksix.siencehub.ui.theme.TextSecondary
import com.kelompoksix.siencehub.utils.UserSessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class DeleteAlertPhase {
    CONFIRM,
    DELETING,
    SUCCESS
}

@Composable
fun DeleteAccountDialog(
    onDismiss: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val userEmail = remember {
        FirebaseAuth.getInstance().currentUser?.email?.takeIf { it.isNotBlank() }
            ?: UserSessionManager.getUserEmail(context)
    }

    var phase by remember { mutableStateOf(DeleteAlertPhase.CONFIRM) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Animasi masuk kartu alert (bouncy pop-in)
    val cardScale = remember { Animatable(0.84f) }
    val cardAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            cardAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220)
            )
        }
    }

    val isLocked = phase != DeleteAlertPhase.CONFIRM

    val handleConfirmDelete: () -> Unit = {
        errorMessage = null
        phase = DeleteAlertPhase.DELETING
        coroutineScope.launch {
            // Beri jeda transisi singkat agar animasi loading terlihat halus
            delay(450L)
            val result = AccountRepository.deleteCurrentAccount(context)
            result.onSuccess {
                phase = DeleteAlertPhase.SUCCESS
                delay(1100L)
                onAccountDeleted()
            }.onFailure { err ->
                phase = DeleteAlertPhase.CONFIRM
                errorMessage = err.message ?: "Gagal menghapus akun. Silakan coba lagi."
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isLocked) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isLocked,
            dismissOnClickOutside = !isLocked
        )
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, BorderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .scale(cardScale.value)
                .alpha(cardAlpha.value)
        ) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(240)))
                        .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                },
                label = "DeleteAlertPhaseTransition"
            ) { currentPhase ->
                when (currentPhase) {
                    DeleteAlertPhase.CONFIRM -> ConfirmAlertContent(
                        userEmail = userEmail,
                        errorMessage = errorMessage,
                        onCancel = onDismiss,
                        onConfirm = handleConfirmDelete
                    )

                    DeleteAlertPhase.DELETING -> DeletingProgressContent()

                    DeleteAlertPhase.SUCCESS -> DeletedSuccessContent()
                }
            }
        }
    }
}

@Composable
private fun ConfirmAlertContent(
    userEmail: String,
    errorMessage: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "DangerPulse")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )
    val iconShake by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconShake"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .scale(pulseScale)
                    .alpha(pulseAlpha)
                    .background(StatusDanger, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(StatusDanger.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = StatusDanger,
                    modifier = Modifier
                        .size(32.dp)
                        .rotate(iconShake)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Hapus Akun Permanen?",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        if (userEmail.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = SurfaceOffWhite,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = userEmail,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Seluruh progres belajar, Level, XP, Streak harian, peringkat Leaderboard, dan riwayat kuis Anda akan terhapus selamanya dan tidak dapat dikembalikan.",
            fontSize = 13.5.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = StatusDanger.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = StatusDanger,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SurfaceOffWhite,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    text = "Batal",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp
                )
            }

            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusDanger,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    text = "Ya, Hapus",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        }
    }
}

@Composable
private fun DeletingProgressContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "DeletingBreath")
    val iconScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "deletingIconScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(68.dp),
                color = StatusDanger,
                trackColor = StatusDanger.copy(alpha = 0.15f),
                strokeWidth = 4.dp
            )
            Icon(
                imageVector = Icons.Default.DeleteForever,
                contentDescription = null,
                tint = StatusDanger,
                modifier = Modifier
                    .size(28.dp)
                    .scale(iconScale)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Menghapus Akun...",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Membersihkan data profil, progres, dan riwayat belajarmu.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun DeletedSuccessContent() {
    val badgeScale = remember { Animatable(0.4f) }

    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .scale(badgeScale.value)
                .background(StatusSuccess.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusSuccess,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Akun Berhasil Dihapus",
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Sampai jumpa kembali di SienceHub!",
            fontSize = 13.5.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
