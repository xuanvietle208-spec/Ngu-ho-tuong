package com.example.myapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import com.example.myapp.ui.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.data.vnd
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.theme.AppType
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.viewmodel.BackupTask
import com.example.myapp.ui.viewmodel.BackupViewModel
import com.example.myapp.ui.viewmodel.appViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun backupTime(millis: Long): String =
    SimpleDateFormat("HH:mm 'ngày' dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).format(Date(millis))

// ---------------- Sao lưu và khôi phục ----------------
@Composable
fun BackupScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { BackupViewModel(finance, backup) }
    val data by vm.data.collectAsStateWithLifecycle()
    val info = vm.info

    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Sao lưu dữ liệu", onBack = { nav.pop() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Text("Bản sao lưu gần nhất", style = AppType.labelLarge, color = c.onHero)
                Text(
                    when {
                        info != null -> backupTime(info.createdAtMillis)
                        vm.task == BackupTask.Checking -> "Đang kiểm tra..."
                        vm.checked -> "Chưa có bản sao lưu"
                        else -> "Chưa kiểm tra được"
                    },
                    style = AppType.titleScreen, color = c.onHero,
                )
                if (info != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${info.counts.wallets} ví · ${info.counts.txns} giao dịch · ${info.counts.budgets} ngân sách · " +
                            "${info.counts.goals} mục tiêu · ${info.counts.categories} danh mục",
                        style = AppType.body, color = c.onHero,
                    )
                }
            }

            AppCard {
                Text("Trên máy này", style = AppType.titleCard, color = c.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${data.wallets.size} ví · ${data.txns.size} giao dịch · tổng số dư ${data.totalBalance.vnd()}",
                    style = AppType.body, color = c.textMuted,
                )
            }

            vm.message?.let { Text(it, style = AppType.bodyBold, color = c.primary) }
            vm.error?.let { Text(it, style = AppType.bodyBold, color = c.expense) }

            AppButton(
                text = if (vm.task == BackupTask.Backup) "Đang sao lưu..." else "Sao lưu ngay",
                onClick = { vm.askBackup() },
                enabled = !vm.busy,
                icon = Icons.Rounded.CloudUpload,
                loading = vm.task == BackupTask.Backup,
            )
            AppButton(
                text = if (vm.task == BackupTask.Restore) "Đang khôi phục..." else "Khôi phục từ bản sao lưu",
                onClick = { vm.askRestore() },
                enabled = !vm.busy && info != null,
                style = BtnStyle.Secondary,
                icon = Icons.Rounded.CloudDownload,
                loading = vm.task == BackupTask.Restore,
            )
            if (!vm.checked && !vm.busy) {
                AppButton("Kiểm tra lại", { vm.refresh() }, style = BtnStyle.Text)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, null, tint = c.textMuted)
                Text(
                    "Sao lưu gồm ví, giao dịch, ngân sách, mục tiêu và danh mục, gắn với tài khoản đăng nhập. " +
                        "Mỗi lần sao lưu thay thế bản trước. Nhóm chia tiền đã được lưu riêng trên đám mây nên không nằm trong bản sao lưu.",
                    style = AppType.body, color = c.textMuted,
                )
            }
        }
    }

    vm.overwriteTarget?.let { target ->
        val risky = vm.overwriteLosesData
        AlertDialog(
            onDismissRequest = { vm.cancelOverwrite() },
            icon = { Icon(Icons.Rounded.CloudUpload, null) },
            title = { Text("Thay thế bản sao lưu hiện có?") },
            text = {
                Text(
                    "Trên đám mây đang có bản sao lưu lúc ${backupTime(target.createdAtMillis)} " +
                        "(${target.counts.txns} giao dịch, ${target.counts.wallets} ví). " +
                        "Sao lưu sẽ thay hoàn toàn bản đó bằng dữ liệu trên máy (${data.txns.size} giao dịch, ${data.wallets.size} ví)." +
                        if (risky) {
                            "\n\nDữ liệu trên máy ÍT hơn bản sao lưu. Nếu bạn vừa cài lại ứng dụng, " +
                                "hãy chọn Khôi phục trước, đừng sao lưu đè."
                        } else {
                            ""
                        },
                )
            },
            confirmButton = {
                TextButton({ vm.confirmOverwrite() }) { Text(if (risky) "Vẫn thay thế" else "Thay thế") }
            },
            dismissButton = { TextButton({ vm.cancelOverwrite() }) { Text("Hủy") } },
        )
    }

    vm.restoreTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { vm.cancelRestore() },
            icon = { Icon(Icons.Rounded.CloudDownload, null) },
            title = { Text("Khôi phục dữ liệu?") },
            text = {
                Text(
                    "Bản sao lưu gồm ${target.counts.wallets} ví, ${target.counts.txns} giao dịch và ${target.counts.goals} mục tiêu. " +
                        "Toàn bộ ví, giao dịch, ngân sách, mục tiêu và danh mục trên máy sẽ bị thay bằng bản sao lưu lúc " +
                        "${backupTime(target.createdAtMillis)}. Những thay đổi sau thời điểm đó sẽ mất.",
                )
            },
            confirmButton = { TextButton({ vm.confirmRestore() }) { Text("Khôi phục") } },
            dismissButton = { TextButton({ vm.cancelRestore() }) { Text("Hủy") } },
        )
    }
}
