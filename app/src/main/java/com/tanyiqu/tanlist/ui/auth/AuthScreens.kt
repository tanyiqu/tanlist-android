package com.tanyiqu.tanlist.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tanyiqu.tanlist.ui.components.AppTextField
import com.tanyiqu.tanlist.ui.components.FormLabel
import com.tanyiqu.tanlist.ui.components.PrimaryButton
import com.tanyiqu.tanlist.ui.theme.Background
import com.tanyiqu.tanlist.ui.theme.DangerColor
import com.tanyiqu.tanlist.ui.theme.Primary
import com.tanyiqu.tanlist.ui.theme.SurfaceWhite
import com.tanyiqu.tanlist.ui.theme.TextPrimary
import com.tanyiqu.tanlist.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    onNavigateRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    AuthLayout(
        title = "登录",
        subtitle = "登录后即可在手机上管理你的待办清单",
    ) {
        FormLabel("用户名")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = username,
            onValueChange = { username = it; viewModel.clearError() },
            placeholder = "请输入用户名",
            singleLine = true,
            maxLength = 32,
        )
        Spacer(Modifier.height(14.dp))
        FormLabel("密码")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it; viewModel.clearError() },
            placeholder = "请输入密码",
            singleLine = true,
            maxLength = 72,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        viewModel.error?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(message, color = DangerColor, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = if (viewModel.loading) "登录中…" else "登录",
            onClick = { viewModel.login(username, password) },
            enabled = !viewModel.loading,
            loading = viewModel.loading,
        )
        Spacer(Modifier.height(16.dp))
        RowLink(text = "还没有账号？", action = "去注册", onClick = onNavigateRegister)
    }
}

@Composable
fun RegisterScreen(
    onBackToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    AuthLayout(
        title = "注册账号",
        subtitle = "用户名 3–32 位小写字母、数字或下划线，密码至少 8 位",
    ) {
        FormLabel("用户名")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = username,
            onValueChange = { username = it; viewModel.clearError() },
            placeholder = "例如 zhangsan",
            singleLine = true,
            maxLength = 32,
        )
        Spacer(Modifier.height(14.dp))
        FormLabel("显示名称（选填）")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = displayName,
            onValueChange = { displayName = it; viewModel.clearError() },
            placeholder = "不填则使用用户名",
            singleLine = true,
            maxLength = 30,
        )
        Spacer(Modifier.height(14.dp))
        FormLabel("密码")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it; viewModel.clearError() },
            placeholder = "8–72 个字符",
            singleLine = true,
            maxLength = 72,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(14.dp))
        FormLabel("确认密码")
        Spacer(Modifier.height(6.dp))
        AppTextField(
            value = confirm,
            onValueChange = { confirm = it; viewModel.clearError() },
            placeholder = "再次输入密码",
            singleLine = true,
            maxLength = 72,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        viewModel.error?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(message, color = DangerColor, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = if (viewModel.loading) "注册中…" else "注册并登录",
            onClick = { viewModel.register(username, displayName, password, confirm) },
            enabled = !viewModel.loading,
            loading = viewModel.loading,
        )
        Spacer(Modifier.height(16.dp))
        RowLink(text = "已有账号？", action = "返回登录", onClick = onBackToLogin)
    }
}

@Composable
private fun RowLink(text: String, action: String, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.size(4.dp))
        Text(
            text = action,
            fontSize = 13.sp,
            color = Primary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AuthLayout(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 48.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Primary),
                contentAlignment = Alignment.Center,
            ) {
                Text("✓", color = SurfaceWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceWhite)
                    .padding(18.dp),
            ) {
                content()
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "数据保存在你自己的服务器上",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
