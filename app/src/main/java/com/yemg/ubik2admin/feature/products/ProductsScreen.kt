package com.yemg.ubik2admin.feature.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yemg.ubik2admin.core.designsystem.FilterRow
import com.yemg.ubik2admin.core.designsystem.Notice
import com.yemg.ubik2admin.core.designsystem.money
import com.yemg.ubik2admin.domain.Product
import com.yemg.ubik2admin.domain.Session
import com.yemg.ubik2admin.domain.StockState

@Composable
fun ProductsScreen(vm: ProductsViewModel, session: Session) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) { ui.message?.let { snack.showSnackbar(it); vm.clearMessage() } }
    var filter by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Product?>(null) }
    val filters = listOf(PFilter.ALL, PFilter.ACTIVE, PFilter.INACTIVE, PFilter.OUT)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = { FloatingActionButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, "Nuevo producto") } },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                ui.query, vm::setQuery, Modifier.fillMaxWidth().padding(12.dp),
                label = { Text("Buscar producto o categoría") }, leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
            )
            FilterRow(filters.map { it.label }, filter, { filter = it }, vm::refresh)
            Notice(ui.fromCache, ui.lastSync, ui.error)
            if (ui.loading && ui.all.isEmpty()) CircularProgressIndicator(Modifier.padding(24.dp).align(Alignment.CenterHorizontally))
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.visible(filters[filter]), key = { it.id }) { p ->
                    ProductRow(p, canDelete = !session.isEmployee, onToggle = { vm.toggleActive(p) }, onEdit = { editing = p }, onDelete = { deleting = p })
                }
            }
        }
    }

    if (creating || editing != null) {
        ProductFormDialog(editing, onDismiss = { creating = false; editing = null }) { n, pr, c ->
            vm.save(editing, n, pr, c); creating = false; editing = null
        }
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar producto") }, text = { Text("¿Eliminar \"${p.name}\"? El servidor validará la autorización.") },
            confirmButton = { TextButton({ vm.delete(p); deleting = null }) { Text("Eliminar") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ProductRow(p: Product, canDelete: Boolean, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, fontWeight = FontWeight.Bold)
                    Text("${money(p.price, p.currency)} · ${p.stock?.let { "Existencia: $it" } ?: "Existencia pendiente de confirmación"}", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = p.active, onCheckedChange = { onToggle() })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val warn = p.stockState == StockState.OUT || p.stockState == StockState.UNKNOWN
                Text(
                    if (p.active) p.stockState.label else "Desactivado",
                    Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                    color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                IconButton(onEdit) { Icon(Icons.Filled.Edit, "Editar") }
                if (canDelete) IconButton(onDelete) { Icon(Icons.Filled.Delete, "Eliminar") }
            }
        }
    }
}

@Composable
private fun ProductFormDialog(initial: Product?, onDismiss: () -> Unit, onSave: (String, Double, String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var cur by remember { mutableStateOf(initial?.currency?.takeIf { it != "—" } ?: "USD") }
    val priceVal = price.replace(',', '.').toDoubleOrNull()
    val valid = name.isNotBlank() && priceVal != null && priceVal > 0 && cur.trim().length in 3..5
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nuevo producto" else "Editar producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(price, { price = it }, label = { Text("Precio") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(cur, { cur = it.uppercase() }, label = { Text("Moneda") }, singleLine = true)
            }
        },
        confirmButton = { TextButton({ onSave(name.trim(), priceVal!!, cur.trim()) }, enabled = valid) { Text("Guardar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}
