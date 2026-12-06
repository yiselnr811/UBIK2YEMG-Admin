package com.yemg.ubik2admin.feature.orders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.designsystem.FilterRow
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.designsystem.money
import com.yemg.ubik2admin.domain.Order
import com.yemg.ubik2admin.domain.toOrder
import com.yemg.ubik2admin.feature.ResourceViewModel

/** Solo lectura: no se implementan transiciones de estado ni pagos hasta confirmar qué admite el backend. */
@Composable
fun OrdersScreen(vm: ResourceViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val orders = ui.items.mapNotNull { it.toOrder() }
    val statuses = listOf("Todos") + orders.map { it.status }.distinct() // estados reales del backend
    var sel by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<Order?>(null) }
    val shown = if (sel == 0 || sel >= statuses.size) orders else orders.filter { it.status == statuses[sel] }

    Column {
        FilterRow(statuses, sel, { sel = it }, vm::refresh)
        Notice(ui.fromCache, ui.lastSync, ui.error)
        if (shown.isEmpty() && !ui.loading) Text("No hay pedidos.", Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.id }) { o ->
                Card(Modifier.fillMaxWidth().clickable { detail = o }) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Pedido ${o.code}", fontWeight = FontWeight.Bold)
                        Text("${o.date ?: "Sin fecha"} · ${o.status}", style = MaterialTheme.typography.bodySmall)
                        Text(money(o.total, o.currency ?: ""), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    detail?.let { o ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("Pedido ${o.code}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Fecha: ${o.date ?: "—"}")
                    Text("Estado: ${o.status}")
                    Text("Pago: ${o.payment ?: "—"}")
                    o.items.forEach { Text("• ${it.name} × ${it.qty ?: "?"}") }
                    Text("Total: ${money(o.total, o.currency ?: "")}", fontWeight = FontWeight.Bold)
                    o.delivery?.let { Text("Entrega: $it") }
                }
            },
            confirmButton = { TextButton({ detail = null }) { Text("Cerrar") } },
        )
    }
}
