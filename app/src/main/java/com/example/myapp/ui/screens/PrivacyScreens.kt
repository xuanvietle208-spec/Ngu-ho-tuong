package com.example.myapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.AppField
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.viewmodel.AccountViewModel

internal enum class Policy(val title: String, val sections: List<String>) {
    TERMS("Điều khoản sử dụng", listOf(
        "Ứng dụng giúp bạn ghi thu chi và đối chiếu công nợ. Việc xác nhận trong nhóm chỉ ghi nhận giao dịch mà các bên đã thực hiện bên ngoài ứng dụng.",
        "Hãy bảo vệ mật khẩu, kiểm tra số tiền trước khi xác nhận và chỉ chia sẻ mã mời với người bạn tin tưởng.",
        "Không đăng nội dung quấy rối, mạo danh, lừa đảo, trái pháp luật hay thông tin riêng tư của người khác khi chưa được đồng ý.",
        "Bạn có thể báo cáo nội dung trong chi tiết khoản chi hoặc báo cáo người dùng từ danh sách thành viên. Chủ nhóm có thể mời thành viên đã tất toán ra khỏi nhóm.",
    )),
    PRIVACY("Chính sách quyền riêng tư", listOf(
        "Tên, email và mã tài khoản dùng để đăng nhập và nhận diện bạn. Firebase Authentication xử lý mật khẩu.",
        "Ví, giao dịch cá nhân và kế hoạch được lưu riêng theo tài khoản trên thiết bị. Đăng xuất không xóa dữ liệu này. Cài đặt hiển thị và khóa ứng dụng dùng chung trên thiết bị.",
        "Khi bạn chọn Sao lưu, dữ liệu cá nhân được gửi lên Cloud Firestore. Bản hoàn tất mới thay thế bản trước. Khi khôi phục, dữ liệu trên máy sẽ bị thay thế.",
        "Tên hiển thị, khoản chi chung và xác nhận thanh toán được lưu trực tuyến và hiển thị cho thành viên nhóm. Chủ nhóm thấy tên người xin tham gia. Lịch sử công nợ có thể được giữ để đối chiếu sau khi thành viên rời nhóm.",
        "Báo cáo vi phạm gửi mã tài khoản, nhóm và đối tượng bị báo cáo để người quản lý xem xét. Các tệp bạn đã xuất hoặc chia sẻ do bạn và người nhận quản lý.",
        "Chọn Tài khoản → Yêu cầu xóa tài khoản để yêu cầu xử lý tài khoản, bản sao lưu và dữ liệu liên quan. Gửi yêu cầu chưa xóa ngay tài khoản. Bạn có thể xóa dữ liệu trên thiết bị này sau khi gửi.",
    )),
}

@Composable
internal fun PolicyDialog(policy: Policy, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(policy.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                policy.sections.forEach { Text(it) }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Đóng") } },
    )
}

@Composable
internal fun DeletionDialog(vm: AccountViewModel, close: () -> Unit, onLogout: (Boolean) -> Unit) {
    var password by remember { mutableStateOf("") }
    val busy = vm.requestingDeletion || vm.loggingOut
    val sent = vm.deletionSent
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(if (sent) "Đã gửi yêu cầu" else "Yêu cầu xóa tài khoản") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sent) {
                    Text("Yêu cầu xóa tài khoản và bản sao lưu đang chờ xử lý. Tài khoản vẫn hoạt động cho đến khi được xử lý.")
                    Text("Nếu chọn xóa dữ liệu trên máy, bạn sẽ đăng xuất và mất toàn bộ dữ liệu cá nhân của tài khoản này trên thiết bị, kể cả các giao dịch chưa sao lưu.")
                } else {
                    Text("Xác nhận mật khẩu của ${vm.email} để gửi yêu cầu xóa tài khoản và bản sao lưu. Lịch sử nhóm cần đối chiếu công nợ có thể được giữ lại.")
                    AppField("Mật khẩu", password, { password = it }, password = true,
                        readOnly = busy, keyboardType = KeyboardType.Password)
                }
                vm.deletionError?.let { Text(it, color = AppTheme.colors.expense) }
            }
        },
        confirmButton = {
            if (sent) {
                TextButton(enabled = !busy, onClick = { vm.eraseLocal(onLogout) }) {
                    Text("Xóa dữ liệu trên máy và đăng xuất", color = AppTheme.colors.expense)
                }
            } else {
                TextButton(enabled = !busy && password.isNotEmpty(), onClick = {
                    vm.requestDeletion(password)
                    password = ""
                }) { Text(if (busy) "Đang gửi…" else "Gửi yêu cầu") }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = close) { Text(if (sent) "Giữ dữ liệu trên máy" else "Hủy") }
        },
    )
}
