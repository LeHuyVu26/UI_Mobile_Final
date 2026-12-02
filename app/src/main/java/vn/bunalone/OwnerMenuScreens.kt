package vn.bunalone

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OwnerMenu(vm: AppVm) {
    var catName by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf("") }
    var iname by remember { mutableStateOf("") }
    var iprice by remember { mutableStateOf("") }
    var idesc by remember { mutableStateOf("") }
    var allergens by remember { mutableStateOf("") }
    var priceEdit by remember { mutableStateOf<MenuItemDto?>(null) }
    var groupEdit by remember { mutableStateOf<MenuItemDto?>(null) }
    val groups = remember { mutableStateListOf<ModifierGroupReq>() }
    val catId = vm.cats.firstOrNull { it.id == sel }?.id ?: vm.cats.firstOrNull()?.id

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            vm.rest?.let { r ->
                Text(r.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Text("Thực đơn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(catName, { catName = it }, label = { Text("Tên danh mục mới") }, modifier = Modifier.weight(1f), singleLine = true)
                Button({ if (catName.isBlank()) vm.msg = "Nhập tên danh mục" else { vm.addCat(catName); catName = "" } }) { Text("Thêm") }
            }
        }
        vm.cats.forEach { c ->
            val list = vm.items.filter { it.categoryId == c.id }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton({ vm.delCat(c.id) }) { Text("Xoá danh mục", color = MaterialTheme.colorScheme.error) }
                }
                if (list.isEmpty()) Text("Chưa có món.", color = Color.Gray)
            }
            items(list) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold)
                        Text("${vnd(unitPrice(m))} · ${if (m.status == "AVAILABLE") "Đang bán" else "Tạm hết"}", color = Color.Gray)
                        if (m.allergens.isNotEmpty()) Text("Dị ứng: ${m.allergens.joinToString(", ")}", color = Color(0xFFB71C1C), style = MaterialTheme.typography.bodySmall)
                        m.modifierGroups.forEach { g ->
                            Text("${g.name}: chọn ${g.minSelection}-${g.maxSelection} (${g.modifiers.joinToString(", ") { it.name }})", style = MaterialTheme.typography.bodySmall)
                        }
                        Row {
                            TextButton({ vm.toggleItem(m) }) { Text(if (m.status == "AVAILABLE") "Báo hết" else "Bán lại") }
                            TextButton({ priceEdit = m }) { Text("Đổi giá") }
                            TextButton({ groupEdit = m }) { Text("Tùy chọn") }
                            TextButton({ vm.delItem(m.id) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
        item {
            Text("Thêm món mới", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            if (catId == null) {
                Text("Tạo danh mục trước khi thêm món.", color = Color.Gray)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    vm.cats.forEach { c -> FilterChip(c.id == catId, { sel = c.id }, { Text(c.name) }, Modifier.padding(end = 8.dp)) }
                }
                OutlinedTextField(iname, { iname = it }, label = { Text("Tên món") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(iprice, { iprice = it }, label = { Text("Giá (đ)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(idesc, { idesc = it }, label = { Text("Mô tả ngắn") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(allergens, { allergens = it }, label = { Text("Chất dị ứng (phân bằng dấu phẩy)") }, modifier = Modifier.fillMaxWidth())
                Text("Nhóm tùy chọn (size, topping…)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                groups.forEachIndexed { i, g ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${g.name} · chọn ${g.minSelection}-${g.maxSelection}", fontWeight = FontWeight.SemiBold)
                            Text(g.modifiers.joinToString(", ") { "${it.name} (+${vnd(money(it.price.toString()))})" }, style = MaterialTheme.typography.bodySmall)
                            TextButton({ groups.removeAt(i) }) { Text("Xoá nhóm", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
                Button({ groupEdit = null; groups.add(ModifierGroupReq("Size", 1, 1, groups.size, listOf(ModifierReq("Nhỏ", 0.0), ModifierReq("Lớn", 10000.0)))) }, Modifier.fillMaxWidth()) {
                    Text("Thêm nhóm tùy chọn")
                }
                Button({
                    if (iname.isBlank() || money(iprice) <= 0) vm.msg = "Nhập tên món và giá lớn hơn 0"
                    else {
                        val list = allergens.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        vm.addItem(catId, iname, idesc, money(iprice), list, groups.toList())
                        iname = ""; iprice = ""; idesc = ""; allergens = ""; groups.clear()
                    }
                }, Modifier.fillMaxWidth()) { Text("Thêm món") }
            }
        }
    }
    priceEdit?.let { m ->
        var v by remember { mutableStateOf(money(m.price).toLong().toString()) }
        AlertDialog(
            onDismissRequest = { priceEdit = null }, title = { Text("Đổi giá · ${m.name}") },
            text = { OutlinedTextField(v, { v = it }, label = { Text("Giá mới (đ)") }, singleLine = true) },
            confirmButton = { Button({ if (money(v) > 0) { vm.setPrice(m.id, money(v)); priceEdit = null } }) { Text("Lưu") } },
            dismissButton = { TextButton({ priceEdit = null }) { Text("Đóng") } },
        )
    }
    groupEdit?.let { m ->
        var name by remember { mutableStateOf("") }
        var min by remember { mutableStateOf("0") }
        var max by remember { mutableStateOf("1") }
        val mods = remember { mutableStateListOf<Pair<String, String>>() }
        AlertDialog(
            onDismissRequest = { groupEdit = null }, title = { Text("Tùy chọn · ${m.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Tên nhóm (VD Size)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row {
                        OutlinedTextField(min, { min = it }, label = { Text("Chọn tối thiểu") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(max, { max = it }, label = { Text("Chọn tối đa") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    mods.forEachIndexed { i, p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${p.first} (+${vnd(money(p.second))})", Modifier.weight(1f))
                            IconButton({ mods.removeAt(i) }) { Icon(Icons.Default.Delete, "Xoá") }
                        }
                    }
                    var mn by remember { mutableStateOf("") }
                    var mp by remember { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(mn, { mn = it }, label = { Text("Tên tuỳ chọn") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(mp, { mp = it }, label = { Text("Giá thêm") }, modifier = Modifier.weight(1f), singleLine = true)
                        Button({ if (mn.isNotBlank()) { mods.add(mn.trim() to mp.trim()); mn = ""; mp = "" } }) { Text("+") }
                    }
                }
            },
            confirmButton = {
                Button({
                    val lo = min.toIntOrNull() ?: 0
                    val hi = max.toIntOrNull() ?: 1
                    if (name.isBlank() || hi < lo || hi < 1) vm.msg = "Kiểm tra tên và số lượng chọn"
                    else {
                        val req = ModifierGroupReq(name.trim(), lo, hi, m.modifierGroups.size, mods.map { ModifierReq(it.first, money(it.second)) })
                        vm.patchItem(m.id, ItemPatch(modifierGroups = listOf(req)))
                        groupEdit = null
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton({ groupEdit = null }) { Text("Đóng") } },
        )
    }
}