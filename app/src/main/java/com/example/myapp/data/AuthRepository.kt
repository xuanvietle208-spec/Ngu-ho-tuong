package com.example.myapp.data

import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.userProfileChangeRequest
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class Session(val uid: String, val name: String, val email: String) {
    /** Tên gọi: từ cuối của họ tên (Nguyễn Văn An -> An). */
    val firstName: String get() = name.trim().substringAfterLast(' ').ifEmpty { "bạn" }
}

interface AuthRepository {
    val session: StateFlow<Session?>

    /** Các hàm trả về null nếu thành công, hoặc thông báo lỗi. */
    suspend fun register(name: String, email: String, pass: String): String?
    suspend fun login(email: String, pass: String): String?
    suspend fun resetPassword(email: String): String?
    suspend fun logout()
}

/**
 * Xác thực người dùng bằng Firebase Authentication.
 * Quản lý phiên đăng nhập bằng Firebase UID.
 */

class FirebaseAuthRepository(private val finance: FinanceRepository) : AuthRepository {
    private val firebase = FirebaseAuth.getInstance()
    private val state = MutableStateFlow(
        firebase.currentUser?.toSession()
    )
    override val session = state.asStateFlow()

    private fun FirebaseUser.toSession(): Session {
        val address = email.orEmpty()

        return Session(
            uid = uid,
            name = displayName
                ?.takeIf { it.isNotBlank() }
                ?: address.substringBefore("@"),
            email = address
        )
    }

    private suspend fun startSession(user: FirebaseUser, registered: Boolean = false): String? {
        val account = user.toSession()
        try {
            finance.openUser(account)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            firebase.signOut()
            state.value = null
            val prefix = if (registered) "Đã tạo tài khoản. " else ""
            return prefix + "Chưa mở được dữ liệu trên máy. Hãy kiểm tra dung lượng và đăng nhập lại."
        }
        state.value = account
        return null
    }

    override suspend fun register(
        name: String,
        email: String,
        pass: String
    ): String? {

        val e = email.trim().lowercase()
        val n = name.trim()

        return try {
            val result = firebase
                .createUserWithEmailAndPassword(e, pass)
                .await()

            val user = result.user
                ?: return "Không thể tạo tài khoản"

            val profile = userProfileChangeRequest {
                displayName = n
            }

            try {
                user.updateProfile(profile).await()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                // Tài khoản đã được tạo dù cập nhật tên thất bại
                android.util.Log.w(
                    "Auth",
                    "Chưa cập nhật được tên người dùng",
                    ex
                )
            }

            startSession(user, registered = true)

        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            firebase.signOut()
            message(ex)
        }
    }

    override suspend fun login(
        email: String,
        pass: String
    ): String? {

        val e = email.trim().lowercase()

        return try {
            val result = firebase
                .signInWithEmailAndPassword(e, pass)
                .await()

            val user = result.user
                ?: return "Không tìm thấy thông tin tài khoản"

            startSession(user)

        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            firebase.signOut()
            message(ex)
        }
    }

    override suspend fun logout() {
        // Chờ lần ghi đang thực hiện hoàn tất trước khi đóng phiên.
        finance.closeUser()

        // Đăng xuất Firebase
        firebase.signOut()

        // Xóa phiên đăng nhập trong RAM
        state.value = null
    }

    override suspend fun resetPassword(
        email: String
    ): String? {
        return try {
            firebase.sendPasswordResetEmail(
                email.trim().lowercase()
            ).await()

            null

        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            message(ex)
        }
    }

    private suspend fun <T> Task<T>.await(): T =
        suspendCancellableCoroutine { cont ->

            addOnCompleteListener { task ->

                if (task.isSuccessful) {
                    cont.resume(task.result)
                } else {
                    cont.resumeWithException(
                        task.exception
                            ?: IllegalStateException(
                                "Tác vụ bị hủy"
                            )
                    )
                }
            }
        }

    private fun message(e: Exception): String = when {
        e.message.orEmpty().contains("CONFIGURATION_NOT_FOUND") ->
            "Chưa bật Authentication trên Firebase Console"

        e is FirebaseNetworkException ->
            "Không có kết nối mạng"

        e is FirebaseTooManyRequestsException ->
            "Thử quá nhiều lần, vui lòng đợi một lát"

        e is FirebaseAuthException -> when (e.errorCode) {

            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "Email này đã được đăng ký"

            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND" ->
                "Email hoặc mật khẩu không đúng"

            "ERROR_INVALID_EMAIL" ->
                "Email không đúng định dạng"

            "ERROR_WEAK_PASSWORD" ->
                "Mật khẩu quá yếu"

            "ERROR_USER_DISABLED" ->
                "Tài khoản đã bị khóa"

            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Chưa bật đăng nhập Email/Password"

            else ->
                "Không thực hiện được (${e.errorCode})"
        }

        else -> {
            android.util.Log.w(
                "Auth",
                "Lỗi xác thực hoặc mở dữ liệu",
                e
            )

            "Có lỗi xảy ra, vui lòng thử lại"
        }
    }
}
