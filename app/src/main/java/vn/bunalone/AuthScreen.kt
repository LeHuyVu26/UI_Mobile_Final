package vn.bunalone

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AuthScreen(vm: AppVm) {
    var reg by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("CUSTOMER") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("🍜 FoodApp", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(if (reg) "Tạo tài khoản" else "Đăng nhập", Modifier.padding(bottom = 16.dp))
        if (reg) Row {
            for (r in listOf("CUSTOMER" to "Khách hàng", "OWNER" to "Chủ quán")) {
                FilterChip(role == r.first, { role = r.first }, { Text(r.second) }, Modifier.padding(end = 8.dp))
            }
        }
        if (reg) {
            OutlinedTextField(name, { name = it }, label = { Text("Họ tên") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            pw, { pw = it }, label = { Text("Mật khẩu (≥ 8 ký tự)") }, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
        )
        Button(
            { if (reg) vm.register(email, phone, pw, name, role) else vm.login(email, pw) },
            Modifier.fillMaxWidth().padding(top = 12.dp),
        ) { Text(if (reg) "Đăng ký" else "Đăng nhập") }
        TextButton({ reg = !reg }) {
            Text(if (reg) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký")
        }
    }
}
