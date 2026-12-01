package com.kelompoksix.siencehub.data.repositories

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.kelompoksix.siencehub.R
import com.kelompoksix.siencehub.utils.StreakReminderScheduler
import com.kelompoksix.siencehub.utils.UserSessionManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object AccountRepository {
    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private val userSubcollections = listOf(
        "chapter_completions",
        "learning_days",
        "progress",
        "quiz_history",
        "topic_visits"
    )

    fun hasPasswordProvider(): Boolean {
        return auth.currentUser?.providerData?.any { it.providerId == "password" } == true
    }

    fun hasGoogleProvider(): Boolean {
        return auth.currentUser?.providerData?.any { it.providerId == "google.com" } == true
    }

    suspend fun deleteAccountWithPassword(
        context: Context,
        currentPassword: String
    ): Result<Unit> {
        val appContext = context.applicationContext
        val user = auth.currentUser ?: return deleteLocalSessionOnly(appContext)
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: UserSessionManager.getUserEmail(appContext)

        if (email.isBlank()) {
            return Result.failure(IllegalStateException("Email akun tidak ditemukan untuk verifikasi."))
        }

        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        return executeAuthenticatedDeletion(appContext, credential)
    }

    suspend fun deleteAccountWithGoogleIdToken(
        context: Context,
        idToken: String
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (auth.currentUser == null) {
            return deleteLocalSessionOnly(appContext)
        }
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        return executeAuthenticatedDeletion(appContext, credential)
    }

    suspend fun deleteLocalSessionOnly(context: Context): Result<Unit> {
        return runCatching {
            val appContext = context.applicationContext
            val email = UserSessionManager.getUserEmail(appContext)
            cleanupAllLocalData(appContext, uid = null, email = email)
        }
    }

    private suspend fun executeAuthenticatedDeletion(
        appContext: Context,
        credential: AuthCredential
    ): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sesi pengguna tidak ditemukan. Silakan login ulang."))

        val uid = user.uid
        val email = user.email ?: UserSessionManager.getUserEmail(appContext)

        return try {
            // 1. Verifikasi ulang kredensial pengguna (wajib untuk operasi sensitif Firebase Auth)
            user.reauthenticate(credential).awaitTask()

            // 2. Hentikan listener real-time sebelum dokumen pengguna dihapus
            LeaderboardRepository.stopListening()
            UserProgressRepository.clearAccountProgress(appContext, uid)
            QuizHistoryRepository.clearLocalHistory(appContext)

            // 3. Hapus seluruh data milik pengguna di Cloud Firestore selagi token Auth masih aktif
            deleteAllCloudUserData(uid)

            // 4. Hapus akun dari Firebase Authentication
            user.delete().awaitTask()

            // 5. Putuskan sesi Google Sign-In (jika ada) & bersihkan seluruh penyimpanan lokal
            revokeGoogleClientSilently(appContext)
            cleanupAllLocalData(appContext, uid = uid, email = email)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFriendlyErrorMessage(e), e))
        }
    }

    private suspend fun deleteAllCloudUserData(uid: String) {
        val userDocRef = firestore.collection("users").document(uid)

        // Hapus semua dokumen di tiap subkoleksi users/{uid}/...
        for (subcollection in userSubcollections) {
            runCatching {
                val snapshot = userDocRef.collection(subcollection).get().awaitTask()
                deleteReferencesInBatches(snapshot.documents.map { it.reference })
            }
        }

        // Hapus riwayat kuis global milik user di koleksi quiz_results
        runCatching {
            val quizResultsSnapshot = firestore.collection("quiz_results")
                .whereEqualTo("userId", uid)
                .get()
                .awaitTask()
            deleteReferencesInBatches(quizResultsSnapshot.documents.map { it.reference })
        }

        // Hapus dokumen profil & skor leaderboard utama users/{uid}
        runCatching {
            userDocRef.delete().awaitTask()
        }
    }

    private suspend fun deleteReferencesInBatches(references: List<DocumentReference>) {
        if (references.isEmpty()) return
        for (chunk in references.chunked(400)) {
            val batch = firestore.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().awaitTask()
        }
    }

    private suspend fun revokeGoogleClientSilently(appContext: Context) {
        runCatching {
            val webClientId = appContext.getString(R.string.default_web_client_id)
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            val googleClient = GoogleSignIn.getClient(appContext, gso)
            runCatching { googleClient.revokeAccess().awaitTask() }
            runCatching { googleClient.signOut().awaitTask() }
        }
    }

    fun cleanupAllLocalData(
        context: Context,
        uid: String?,
        email: String?
    ) {
        val appContext = context.applicationContext

        uid?.takeIf { it.isNotBlank() }?.let {
            LocalLearningRepository.clearUserLocalProgress(appContext, it)
            UserProgressRepository.clearAccountProgress(appContext, it)
        }
        email?.takeIf { it.isNotBlank() }?.let {
            LocalLearningRepository.clearUserLocalProgress(appContext, it)
            UserProgressRepository.clearAccountProgress(appContext, it)
        }

        LocalLearningRepository.resetCloudSyncCache()
        QuizHistoryRepository.clearLocalHistory(appContext)
        NotifikasiRepository.resetForUser(appContext)
        StreakReminderScheduler.cancelDailyReminder(appContext)
        UserSessionManager.clearSession(appContext)
    }

    private fun mapFriendlyErrorMessage(error: Throwable): String {
        val raw = error.message.orEmpty()
        return when {
            error is FirebaseAuthInvalidCredentialsException ||
                raw.contains("password is invalid", ignoreCase = true) ||
                raw.contains("invalid credential", ignoreCase = true) ||
                raw.contains("malformed or has expired", ignoreCase = true) ||
                raw.contains("wrong-password", ignoreCase = true) ->
                "Kata sandi yang dimasukkan salah. Periksa kembali kata sandi akun Anda."

            error is FirebaseAuthRecentLoginRequiredException ||
                raw.contains("requires recent authentication", ignoreCase = true) ->
                "Sesi login sudah terlalu lama. Silakan verifikasi ulang akun Anda lalu coba kembali."

            raw.contains("user-mismatch", ignoreCase = true) ->
                "Akun Google yang dipilih tidak sesuai dengan akun yang sedang login saat ini."

            raw.contains("network", ignoreCase = true) ->
                "Koneksi internet bermasalah. Periksa jaringan Anda lalu coba lagi."

            else -> error.localizedMessage ?: "Gagal menghapus akun. Silakan coba lagi."
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                cont.resume(task.result as T)
            } else {
                cont.resumeWithException(
                    task.exception ?: IllegalStateException("Operasi Firebase gagal dijalankan.")
                )
            }
        }
    }
}
