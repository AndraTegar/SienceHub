package com.kelompoksix.siencehub.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.kelompoksix.siencehub.R
import com.kelompoksix.siencehub.data.repositories.AccountRepository
import com.kelompoksix.siencehub.ui.theme.BorderSubtle
import com.kelompoksix.siencehub.ui.theme.StatusDanger
import com.kelompoksix.siencehub.ui.theme.SurfaceOffWhite
import com.kelompoksix.siencehub.ui.theme.SurfaceWhite
import com.kelompoksix.siencehub.ui.theme.TextPrimary
import com.kelompoksix.siencehub.ui.theme.TextSecondary
import com.kelompoksix.siencehub.utils.UserSessionManager
import kotlinx.coroutines.launch

@Composable
fun DeleteAccountDialog(
    onDismiss: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val currentUser = remember { FirebaseAuth.getInstance().currentUser }
    val userEmail = remember(currentUser) {
        currentUser?.email?.takeIf { it.isNotBlank() } ?: UserSessionManager.getUserEmail(context)
    }
    val hasPasswordProvider = remember(currentUser) { AccountRepository.hasPasswordProvider() }
    val hasGoogleProvider = remember(currentUser) { AccountRepository.hasGoogleProvider() }

    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmationWord by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val webClientId = remember(context) {
        context.getString(R.string.default_web_client_id)
    }
    val googleSignInClient = remember(context, webClientId) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, gso)
    }

    val googleReauthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(activityResult.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken.isNullOrBlank()) {
                isLoading = false
                errorMessage = "Gagal memperoleh token verifikasi Google. Coba ulangi."
            } else {
                coroutineScope.launch {
                    isLoading = true
                    errorMessage = null
                    val result = AccountRepository.deleteAccountWithGoogleIdToken(context, idToken)
                    isLoading = false
                    result.onSuccess {
                        Toast.makeText(
                            context,
                            "Akun Anda telah berhasil dihapus permanen.",
                            Toast.LENGTH_LONG
                        ).show()
                        onAccountDeleted()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Gagal menghapus akun."
                    }
                }
            }
        } catch (e: ApiException) {
            isLoading = false
            if (e.statusCode != 12501) {
                errorMessage = "Verifikasi Google dibatalkan atau gagal (Kode: ${e.statusCode})."
            }
        }
    }

    val isConfirmReady = when {
        isLoading -> false
        currentUser != null && hasPasswordProvider -> passwordInput.isNotBlank()
        else -> confirmationWord.trim().equals("HAPUS", ignoreCase = true)
    }

    val handleConfirmDelete: () -> Unit = {
        errorMessage = null
        when {
            currentUser != null && hasPasswordProvider -> {
                coroutineScope.launch {
                    isLoading = true
                    val result = AccountRepository.deleteAccountWithPassword(context, passwordInput)
                    isLoading = false
                    result.onSuccess {
                        Toast.makeText(
                            context,
                            "Akun Anda telah berhasil dihapus permanen.",
                            Toast.LENGTH_LONG
                        ).show()
                        onAccountDeleted()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Gagal menghapus akun."
                    }
                }
            }

            currentUser != null && hasGoogleProvider -> {
                isLoading = true
                googleSignInClient.signOut().addOnCompleteListener {
                    googleReauthLauncher.launch(googleSignInClient.signInIntent)
                }
            }

            else -> {
                coroutineScope.launch {
                    isLoading = true
                    val result = AccountRepository.deleteLocalSessionOnly(context)
                    isLoading = false
                    result.onSuccess {
                        Toast.makeText(
                            context,
                            "Data akun pada perangkat ini berhasil dihapus.",
                            Toast.LENGTH_LONG
                        ).show()
                        onAccountDeleted()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Gagal menghapus sesi akun."
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isLoading,
            dismissOnClickOutside = !isLoading
        )
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, BorderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(StatusDanger.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = StatusDanger,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hapus Akun Permanen?",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = StatusDanger.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = StatusDanger,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Tindakan ini tidak dapat dibatalkan. Profil akun, Level, XP, Streak harian, posisi Leaderboard, serta seluruh riwayat materi dan kuis Anda akan dihapus selamanya.",
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (currentUser != null && hasPasswordProvider) {
                    Text(
                        text = "Masukkan kata sandi akun Anda untuk konfirmasi keamanan:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        enabled = !isLoading,
                        label = { Text("Kata Sandi Saat Ini", fontSize = 12.5.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = StatusDanger,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.Visibility
                                    } else {
                                        Icons.Outlined.VisibilityOff
                                    },
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StatusDanger,
                            unfocusedBorderColor = BorderSubtle,
                            focusedLabelColor = StatusDanger,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceOffWhite,
                            unfocusedContainerColor = SurfaceOffWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = if (currentUser != null && hasGoogleProvider) {
                            "Ketik kata HAPUS di bawah ini, lalu verifikasi akun Google Anda:"
                        } else {
                            "Ketik kata HAPUS di bawah ini untuk mengonfirmasi penghapusan:"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirmationWord,
                        onValueChange = { confirmationWord = it },
                        enabled = !isLoading,
                        label = { Text("Ketik HAPUS", fontSize = 12.5.sp) },
                        placeholder = { Text("HAPUS") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StatusDanger,
                            unfocusedBorderColor = BorderSubtle,
                            focusedLabelColor = StatusDanger,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceOffWhite,
                            unfocusedContainerColor = SurfaceOffWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = StatusDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = StatusDanger,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Text("Batal", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = handleConfirmDelete,
                        enabled = isConfirmReady,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusDanger,
                            contentColor = Color.White,
                            disabledContainerColor = StatusDanger.copy(alpha = 0.35f),
                            disabledContentColor = Color.White.copy(alpha = 0.8f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menghapus...", fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = if (currentUser != null && !hasPasswordProvider && hasGoogleProvider) {
                                    "Verifikasi & Hapus"
                                } else {
                                    "Hapus Permanen"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
