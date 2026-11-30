package vn.bunalone

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OwnerPromos(vm: AppVm) {
    val today = java.time.LocalDate.now()
    var code by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("PERCENTAGE") }
    var value by remember { mutableStateOf("") }
    var minO by remember { mutableStateOf("") }
    var maxD by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    var perUser by remember { mutableStateOf("1") }
    var start by remember { mutableStateOf(today.toString()) }
    var end by remember { mutableStateOf(today.plusDays(30).toString()) }
    val dateOk = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("Tạo mã giảm giá", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(code, { code = it }, label = { Text("Mã, ví dụ GIAM15") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row {
                for (t in listOf("PERCENTAGE" to "Giảm theo %", "FIXED_AMOUNT" to "Giảm số tiền")) {
                    FilterChip(type == t.first, { type = t.first }, { Text(t.second) }, Modifier.padding(end = 8.dp))
                }
            }
            OutlinedTextField(value, { value = it }, label = { Text(if (type == "PERCENTAGE") "Giá trị (%)" else "Giá trị (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(minO, { minO = it }, label = { Text("Đơn tối thiểu (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(maxD, { maxD = it }, label = { Text("Giảm tối đa (đ, bỏ trống = không giới hạn)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(limit, { limit = it }, label = { Text("Tổng số lượt dùng (bỏ trống = không giới hạn)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(perUser, { perUser = it }, label = { Text("Mỗi khách dùng tối đa (lượt)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, label = { Text("Từ ngày") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(end, { end = it }, label = { Text("Đến ngày") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Button({
                val c = code.trim().uppercase()
                val per = perUser.trim().toIntOrNull()
                if (c.isBlank() || money(value) <= 0) vm.msg = "Nhập mã và giá trị giảm"
                else if (!dateOk.matches(start.trim()) || !dateOk.matches(end.trim())) vm.msg = "Ngày theo dạng yyyy-MM-dd"
                else if (type == "PERCENTAGE" && money(value) > 100) vm.msg = "Giảm % tối đa 100"
                else if (per == null || per < 1) vm.msg = "Mỗi khách phải dùng ít nhất 1 lượt"
                else {
                    vm.addPromo(
                        PromoReq(
                            c, c, type, money(value), money(minO), money(maxD).takeIf { it > 0 },
                            limit.trim().toIntOrNull()?.takeIf { it > 0 }, per, start.trim(), end.trim(),
                        )
                    )
                    code = ""; value = ""; minO = ""; maxD = ""; limit = ""
                }
            }, Modifier.fillMaxWidth()) { Text("Tạo mã") }
            Text("Mã hiện có", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            if (vm.promos.isEmpty()) Text("Chưa có mã nào.", color = Color.Gray)
        }
        items(vm.promos) { p ->
            val expired = p.end.isNotBlank() && p.end < today.toString()
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(p.code, fontWeight = FontWeight.Bold)
                        Text(
                            if (expired) "Hết hạn" else if (p.status == "ACTIVE") "Đang chạy" else "Đã tắt",
                            color = if (expired || p.status != "ACTIVE") MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                        )
                    }
                    Text((if (p.type == "PERCENTAGE") "Giảm ${money(p.value).toLong()}%" else "Giảm ${vnd(money(p.value))}") + " · đơn từ ${vnd(money(p.minOrder))}")
                    Text(
                        "${p.start} → ${p.end}" + (p.usageLimit?.let { " · tối đa $it lượt" } ?: "") + " · mỗi khách ${p.userUsageLimit ?: 1} lượt",
                        color = Color.Gray, style = MaterialTheme.typography.bodySmall,
                    )
                    Row {
                        TextButton({ vm.togglePromo(p) }) { Text(if (p.status == "ACTIVE") "Tắt mã" else "Bật mã") }
                        TextButton({ vm.delPromo(p.id) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
