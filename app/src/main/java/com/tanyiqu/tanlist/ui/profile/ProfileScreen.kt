package com.tanyiqu.tanlist.ui.profile

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanyiqu.tanlist.data.session.SessionState
import com.tanyiqu.tanlist.domain.avatarColorFor
import com.tanyiqu.tanlist.domain.validateDisplayName
import com.tanyiqu.tanlist.domain.validatePassword
import com.tanyiqu.tanlist.reminder.Notifications
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.FormLabel
import com.tanyiqu.tanlist.ui.components.parseHexColor
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary
import com.tanyiqu.tanlist.ui.theme.TextTertiary

@Composable
fun ProfileScreen(
    onOpenTags: () -> Unit,
    onOpenCompleted: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val user = (session as? SessionState.LoggedIn)?.user
    val context = LocalContext.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(Notifications.canPostNotifications(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = Notifications.canPostNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = "我的",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 10.dp),
        )

        if (user != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceWhite)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(avatarColorFor(user.id))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user.displayName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "@${user.username}",
                        fontSize = 12.sp,
                        color = TextTertiary,
                    )
                }
                Text(
                    text = "改名称",
                    fontSize = 13.sp,
                    color = Primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showNameDialog = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceWhite),
        ) {
            SettingRow("完成记录", "查看已完成的任务", onClick = onOpenCompleted)
            SettingRow("标签管理", "新建、重命名、删除标签", onClick = onOpenTags)
            SettingRow(
                title = "任务提醒",
                subtitle = if (notificationsEnabled) "通知已开启，提醒时间由任务截止时间与提前量决定" else "通知权限未开启，请在系统设置中允许通知",
                actionText = if (notificationsEnabled) "已开启" else "去开启",
                actionColor = if (notificationsEnabled) TextTertiary else Primary,
                onClick = {
                    if (notificationsEnabled) {
                        notificationsEnabled = Notifications.canPostNotifications(context)
                    } else {
                        runCatching {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            context.startActivity(intent)
                        }.onFailure {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        }
                    }
                },
            )
            SettingRow("修改密码", "修改后需要重新登录", onClick = { showPasswordDialog = true })
        }

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceWhite),
        ) {
            SettingRow(
                title = "关于",
                subtitle = "一曲清单 v1.0.0 · 自托管待办与日程清单，数据保存在你自己的服务器上",
                onClick = {},
            )
        }

        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceWhite)
                .clickable { confirmLogout = true }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("退出登录", color = DangerColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(90.dp))
    }

    if (showNameDialog && user != null) {
        var name by remember { mutableStateOf(user.displayName) }
        var error by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!saving) showNameDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("修改显示名称", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Column {
                    FormLabel("显示名称（1–30 个字符）")
                    Spacer(Modifier.height(6.dp))
                    AppTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        placeholder = "请输入显示名称",
                        singleLine = true,
                        maxLength = 30,
                        enabled = !saving,
                    )
                    error?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = DangerColor, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val validation = validateDisplayName(name)
                        if (validation != null) {
                            error = validation
                        } else {
                            saving = true
                            viewModel.updateDisplayName(name) { result ->
                                saving = false
                                result.onSuccess {
                                    showNameDialog = false
                                    showMessage("显示名称已更新")
                                }.onFailure { error = it.message ?: "保存失败，请稍后重试" }
                            }
                        }
                    },
                ) {
                    Text(if (saving) "保存中…" else "保存", color = Primary, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }, enabled = !saving) {
                    Text("取消", color = TextSecondary)
                }
            },
        )
    }

    if (showPasswordDialog) {
        var oldPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!saving) showPasswordDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("修改密码", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "修改成功后需要重新登录，其他设备上的登录状态也会失效。",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    FormLabel("原密码")
                    Spacer(Modifier.height(6.dp))
                    AppTextField(
                        value = oldPassword,
                        onValueChange = { oldPassword = it; error = null },
                        placeholder = "请输入原密码",
                        singleLine = true,
                        maxLength = 72,
                        enabled = !saving,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(10.dp))
                    FormLabel("新密码")
                    Spacer(Modifier.height(6.dp))
                    AppTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; error = null },
                        placeholder = "8–72 个字符",
                        singleLine = true,
                        maxLength = 72,
                        enabled = !saving,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(10.dp))
                    FormLabel("确认新密码")
                    Spacer(Modifier.height(6.dp))
                    AppTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; error = null },
                        placeholder = "再次输入新密码",
                        singleLine = true,
                        maxLength = 72,
                        enabled = !saving,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    error?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = DangerColor, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val problem = when {
                            oldPassword.isEmpty() -> "请输入原密码"
                            validatePassword(newPassword) != null -> validatePassword(newPassword)
                            newPassword != confirmPassword -> "两次输入的新密码不一致"
                            else -> null
                        }
                        if (problem != null) {
                            error = problem
                        } else {
                            saving = true
                            viewModel.changePassword(oldPassword, newPassword) { result ->
                                saving = false
                                result.onFailure { error = it.message ?: "修改失败，请稍后重试" }
                            }
                        }
                    },
                ) {
                    Text(if (saving) "提交中…" else "确认修改", color = Primary, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }, enabled = !saving) {
                    Text("取消", color = TextSecondary)
                }
            },
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = SurfaceWhite,
            title = { Text("退出登录", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary) },
            text = {
                Text(
                    "退出后需要重新登录才能继续使用，本地缓存的任务与提醒会被清除。",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    viewModel.logout {}
                }) {
                    Text("退出", color = DangerColor, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text("取消", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    actionText: String? = null,
    actionColor: Color = Primary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = TextTertiary, lineHeight = 17.sp)
            }
        }
        if (actionText != null) {
            Spacer(Modifier.size(8.dp))
            Text(actionText, fontSize = 13.sp, color = actionColor)
        }
    }
}
