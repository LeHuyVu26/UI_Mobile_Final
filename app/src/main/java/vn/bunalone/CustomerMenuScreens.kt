package vn.bunalone

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CustomerApp(vm: AppVm) {
    var tab by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<OrderDto?>(null) }
    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(tab == 0, { tab = 0; detail = null }, { Icon(Icons.Default.Restaurant, null) }, label = { Text("Thực đơn") })
            NavigationBarItem(
                tab == 1, { tab = 1; detail = null },
                { BadgedBox({ if (vm.cart.isNotEmpty()) Badge { Text("${vm.cart.sumOf { it.qty }}") } }) { Icon(Icons.Filled.ShoppingCart, null) } },
                label = { Text("Giỏ hàng") },
            )
            NavigationBarItem(tab == 2, { tab = 2; vm.refreshOrders() }, { Icon(Icons.Filled.Receipt, null) }, label = { Text("Đơn hàng") })
        }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            when {
                tab == 0 -> MenuTab(vm)
                tab == 1 -> CartTab(vm) { tab = 2 }
                detail != null -> OrderDetail(vm, detail!!) { detail = null }
                else -> OrdersTab(vm) { detail = it; vm.loadDelivery(it.id) }
            }
        }
    }
}

@Composable
fun MenuTab(vm: AppVm) {
    var pick by remember { mutableStateOf<MenuItemDto?>(null) }
    var showRestPicker by remember { mutableStateOf(false) }

    if (showRestPicker) {
        AlertDialog(
            onDismissRequest = { showRestPicker = false },
            title = { Text("Chọn nhà hàng") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(vm.restaurants) { r ->
                        Card(
                            Modifier.fillMaxWidth().clickable {
                                vm.pickRestaurant(r)
                                showRestPicker = false
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (vm.rest?.id == r.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(r.name, fontWeight = FontWeight.Bold)
                                Text("Phí giao: ${vnd(money(r.deliveryFee))} · Tối thiểu: ${vnd(money(r.minOrder))}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showRestPicker = false }) { Text("Đóng") } }
        )
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { showRestPicker = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(vm.rest?.name ?: "Chọn quán ▼", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Nhấn để đổi quán", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Row {
                    TextButton({ vm.refreshMenu() }) { Icon(Icons.Default.Refresh, null); Text(" Tải lại") }
                    TextButton({ vm.logout() }) { Text("Đăng xuất") }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Xin chào, ${vm.user?.fullName ?: "Khách hàng"}", color = Color.Gray)
            vm.rest?.let { Text("Phí giao ${vnd(money(it.deliveryFee))} · đơn tối thiểu ${vnd(money(it.minOrder))}", color = Color.Gray) }
            vm.promos.filter { it.status == "ACTIVE" }.forEach {
                Text("🎟️ ${it.code}: ${it.title}", color = MaterialTheme.colorScheme.primary)
            }
        }
        vm.cats.forEach { c ->
            val list = vm.items.filter { it.categoryId == c.id }
            if (list.isNotEmpty()) {
                item { Text(c.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
                items(list) { m ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.name, fontWeight = FontWeight.SemiBold)
                                m.description?.let { Text(it, color = Color.Gray, style = MaterialTheme.typography.bodySmall) }
                                if (m.allergens.isNotEmpty()) {
                                    Text("Dị ứng: ${m.allergens.joinToString(", ")}", color = Color(0xFFB71C1C), style = MaterialTheme.typography.bodySmall)
                                }
                                Text(vnd(unitPrice(m)), color = MaterialTheme.colorScheme.primary)
                            }
                            if (m.status == "AVAILABLE") FilledTonalIconButton({ pick = m }) { Icon(Icons.Default.Add, "Thêm") }
                            else Text("Hết món", color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
    pick?.let { m -> ItemPicker(vm, m) { pick = null } }
}

@Composable
private fun ItemPicker(vm: AppVm, m: MenuItemDto, onClose: () -> Unit) {
    var note by remember { mutableStateOf("") }
    val selected = remember { mutableStateMapOf<String, MutableList<String>>() }
    val ids = selected.values.flatten().toList()
    val valid = m.modifierGroups.all { g -> (selected[g.id]?.size ?: 0) >= g.minSelection }
    val itemAvailable = m.status == "AVAILABLE"
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(m.name) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!itemAvailable) {
                    Text("Món này đã hết", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
                if (m.allergens.isNotEmpty()) Text("Chất dị ứng: ${m.allergens.joinToString(", ")}", color = Color(0xFFB71C1C))
                m.modifierGroups.forEach { g ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text(g.name, fontWeight = FontWeight.SemiBold)
                                Text("Chọn ${g.minSelection}-${g.maxSelection}", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            }
                            g.modifiers.forEach { mod ->
                                val chosen = selected.getOrPut(g.id) { mutableListOf() }.contains(mod.id)
                                val count = selected[g.id]?.size ?: 0
                                val enabled = chosen || count < g.maxSelection
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text("${mod.name} +${vnd(money(mod.price))}")
                                    if (g.maxSelection == 1) {
                                        RadioButton(chosen, { selected[g.id] = mutableListOf(mod.id) }, enabled = enabled)
                                    } else {
                                        Checkbox(chosen, { c ->
                                            val list = selected.getOrPut(g.id) { mutableListOf() }
                                            if (c && enabled) list.add(mod.id) else if (!c) list.remove(mod.id)
                                        }, enabled = enabled)
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text("Yêu cầu (không hành, dị ứng…)") }, modifier = Modifier.fillMaxWidth())
                if (!valid) Text("Chọn đủ số lượng tùy chọn bắt buộc", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button({
                val names = m.modifierGroups.flatMap { g ->
                    (selected[g.id] ?: emptyList()).mapNotNull { id -> g.modifiers.firstOrNull { it.id == id }?.name }
                }
                val fullNote = listOf(note.trim(), names.joinToString(", ")).filter { it.isNotBlank() }.joinToString("; ")
                vm.addToCart(m, fullNote, ids)
                onClose()
            }, enabled = valid && itemAvailable) { Text("Thêm · ${vnd(unitPrice(m) + ids.sumOf { id -> money(m.modifierGroups.flatMap { it.modifiers }.firstOrNull { it.id == id }?.price ?: "0") })}") }
        },
        dismissButton = { TextButton(onClose) { Text("Huỷ") } },
    )
}